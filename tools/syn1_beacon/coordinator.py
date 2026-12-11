"""Coordinate once-only effects using an installation-owned ledger and independent readbacks."""
from contextlib import closing

from lightyear_control_tower.verification import verify_journal
from tools.posttran_beacon.run_record import RunRecord
from tools.posttran_beacon.schema import canonical, digest, pin, require
from . import freeze
from .terminal import operation, retained


class Coordinator:
    def __init__(self, database, adapter, envelope, journal):
        self.adapter, self.envelope, self.journal = adapter, envelope, journal
        self.ctx = adapter.ctx
        self.ledger = RunRecord(database, self.ctx.doc["pair"], self.ctx.commitment)

    def once(self, name, binding, observe, dispatch):
        """Only the transaction creating the intent may dispatch. Absence after a crash is uncertain."""
        key = (self.ledger.pair, name)
        with closing(self.ledger.connect()) as db, db:
            db.execute("BEGIN IMMEDIATE")
            row = db.execute("SELECT input,output FROM effects WHERE pair=? AND name=?", key).fetchone()
            seen = observe()
            if row is not None:
                require(row[0] == binding, "intent-conflict")
                require(seen is not None, "uncertain-effect")
                pin(seen)
                require(row[1] in (None, seen), "ack-conflict")
                db.execute("UPDATE effects SET output=? WHERE pair=? AND name=?", (seen, *key))
                return seen
            require(seen is None, "unclaimed-effect")
            db.execute("INSERT INTO effects VALUES(?,?,?,NULL)", (*key, binding))
        ack = dispatch()
        pin(ack)
        with closing(self.ledger.connect()) as db, db:
            db.execute("BEGIN IMMEDIATE")
            require(observe() == ack, "effect-readback")
            updated = db.execute("UPDATE effects SET output=? WHERE pair=? AND name=? AND input=? "
                                 "AND (output IS NULL OR output=?)", (ack, *key, binding, ack))
            require(updated.rowcount == 1, "intent-conflict")
        return ack

    def events(self):
        export, trust = self.journal()
        require(trust.signed_only and digest(trust.public_key) == self.ctx.lock["tower_key"], "trusted-key")
        pin(trust.head)
        return verify_journal(export, trust.public_key, scope="factory", expected_head=trust.head)

    def admission_event(self, kind, expected):
        ctx = self.ctx
        events = self.events()
        for event in events:
            if event["kind"] == freeze.ISSUE and event["payload"].get("entitlement") == ctx.doc["entitlement"]:
                require(event["payload"].get("pair") == ctx.doc["pair"], "competing-event")
        issues = ctx.relevant(events, freeze.ISSUE)
        holds = ctx.relevant(events, freeze.HOLD)
        require(len(issues) <= 1 and len(holds) <= 1, "competing-event")
        if holds:
            ctx.reservation(events)  # Also checks the issuer, operations, time and ordering.
        rows = issues if kind == freeze.ISSUE else holds
        if not rows:
            return None
        event = rows[0]
        require(event["actor"] == freeze.service_actor(ctx.lock["authority"])
                and event.get("session_id") is None and canonical(event["payload"]) == canonical(expected)
                and ctx.doc["launch_not_before"] <= freeze.event_time(event) < ctx.doc["launch_before"],
                "competing-event")
        return event["content_sha256"]

    def admit(self):
        expected = self.ctx.issue_payload()
        issue = self.once("issue", digest(canonical(expected)),
                          lambda: self.admission_event(freeze.ISSUE, expected),
                          lambda: self.adapter.issue(self.envelope))
        hold = self.ctx.reservation_payload(issue)
        return self.once("reserve", digest(canonical(hold)),
                         lambda: self.admission_event(freeze.HOLD, hold),
                         lambda: self.adapter.reserve(self.envelope, issue))

    def terminal_event(self, arm, hold):
        ctx = self.ctx
        events = self.events()
        reservation = ctx.reservation(events)
        require(reservation["content_sha256"] == hold, "reservation-binding")
        rows = [e for e in ctx.relevant(events, freeze.CLOSE) if e["payload"]["arm"] == arm]
        if not rows:
            return None
        require(len(rows) == 1, "terminal-count")
        event = rows[0]
        require(event["actor"] == freeze.service_actor(ctx.lock["writers"][arm])
                and event.get("session_id") is None, "terminal-writer")
        original = event["payload"]["original"]
        require(event["sequence"] > reservation["sequence"], "terminal-order")
        _, run = ctx.checked(retained(ctx.read, original), arm, reservation)
        require(run["end"] <= freeze.event_time(event) < ctx.doc["freeze_before"], "closure-time")
        return event["content_sha256"]

    def run(self, run_arm, venue):
        """run_arm returns the original's Tower acknowledgement. Venue readback is independent."""
        hold = self.admit()
        for arm in freeze.ARMS:
            op = operation(self.ctx.doc, arm)
            self.once(arm, digest(canonical([hold, op])), lambda: self.terminal_event(arm, hold),
                      lambda: run_arm(arm, op, hold))
        frozen = freeze.project(self.ctx, *self.journal())
        sha = digest(frozen)

        def observe_freeze():
            stored = venue.read(self.ledger.pair)
            if stored is None:
                return None
            require(stored == frozen, "freeze-conflict")
            return sha

        self.once("freeze", sha, observe_freeze, lambda: venue.publish(self.ledger.pair, frozen))
        return frozen
