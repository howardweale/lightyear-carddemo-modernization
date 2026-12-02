"""Read-only observations stay in the supervisor. No observer data enters worker recovery."""
from datetime import datetime, timezone
import json
import os
import time

import psycopg

from audit import SID, TABLES, h, target, validate_server
from cluster import identity_matches, require
from endpoint import session as endpoint_session
from pg_control import session


def save(path, value):
    with path.open("x", encoding="ascii", newline="\n") as f:
        json.dump(value, f, sort_keys=True, separators=(",", ":"))
        f.write("\n")
        f.flush()
        os.fsync(f.fileno())


COLUMNS = {
    "ctl.jobs": "j,sid,state,gen,priority,tenant", "ctl.money": "seq,j,event,sid,held,paid",
    "ep.calls": "seq,j,sid,payload", "ep.invoices": "sid,j,units", "ep.effects": "sid,j,payload"
}


def prefix():
    rows = {}
    for schema, opener, role in (("ctl", session, "a_reader"), ("ep", endpoint_session, "b_reader")):
        with opener(role) as db, db.transaction():
            db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
            for table in TABLES[schema]:
                key = schema + "." + table
                cols = COLUMNS.get(key, "*")
                rows[key] = [list(r) for r in sorted(db.execute(f"SELECT {cols} FROM {table}"))]
    return rows


def prove_down(cluster, handles):
    broken = []
    for label, db in handles:
        try:
            db.execute("SELECT 1")
        except psycopg.OperationalError:
            require(db.broken, "old session must be broken")
            broken.append(label)
        else:
            raise ValueError("old session survived")
    try:
        with cluster.db():
            pass
    except psycopg.OperationalError:
        return dict(broken=broken, probe_refused=True)
    raise ValueError("server still accepts connections")


def admit(before, after, crash, resume):
    identity_matches((before["storage"], before["system"]), (after["storage"], after["system"]))
    validate_server(before, after, crash)
    return resume()


class Monitor:
    def __init__(self, server, mode, variant):
        self.server, self.mode, self.variant = server, mode, variant
        self.root = server.root
        self.journal = self.root / "events.jsonl"
        self.journal.touch(exist_ok=False)
        self.seq = 0
        self.initial = server.observe()
        self.event("opened", server=self.initial)

    def event(self, name, **fields):
        record = dict(nonce=self.server.nonce, seq=self.seq, mode=self.mode, variant=self.variant,
                      job=327, sid=SID, event=name, utc=datetime.now(timezone.utc).isoformat(),
                      monotonic_ns=time.monotonic_ns(), **fields)
        with self.journal.open("a", encoding="ascii") as f:
            f.write(json.dumps(record, sort_keys=True) + "\n")
            f.flush()
            os.fsync(f.fileno())
        self.seq += 1

    def paused(self, pids):
        require(len(pids) == len(set(pids)) == 51, "scheduler and workers")
        self.event("parked", pids=pids)

    def cut(self, ctl, remote, sid, gen, worker):
        require((sid, gen) == (SID, 1), "target generation")
        original = prefix()
        target(original, self.variant, False)
        path = self.root / "before.json"
        save(path, original)
        before = self.server.observe()
        validate_server(self.initial, before, False)
        self.event("prefix", snapshot=h(path), server=before, worker=worker, fence=gen,
                   sessions=[ctl.info.backend_pid, remote.info.backend_pid])
        self.cut_start = time.monotonic()
        self.event("cut")
        crash = self.mode == "restart"
        if crash:
            self.event("server-dead", death=self.server.crash())
            self.event("down", **prove_down(self.server, [("control", ctl), ("endpoint", remote)]))
            identity_matches(before["storage"], self.server.storage())
            self.event("restart", storage=self.server.storage())
            self.server.start()
            self.server.await_ready()
        after = self.server.observe()
        restored = admit(before, after, crash, prefix)
        require(original == restored, "prefix changed while intake stopped")
        path = self.root / "after.json"
        save(path, restored)
        require(time.monotonic() - self.cut_start < 120, "restart deadline before fence")
        self.event("validated", snapshot=h(path), server=after)

    def routed(self, ctl, remote):
        sessions = []
        for db in (ctl, remote):
            user, dbname, pid, backend_start = db.execute(
                "SELECT current_user,current_database(),pg_backend_pid(),backend_start::text "
                "FROM pg_stat_activity WHERE pid=pg_backend_pid()").fetchone()
            sessions.append(dict(role=user, database=dbname, pid=pid, start=backend_start))
        self.event("routed", sessions=sessions)

    def reconciled(self, sid, disposition, gen):
        require(sid == SID and gen == 2, "recovered target")
        rows = prefix()
        target(rows, self.variant, True)
        path = self.root / "target.json"
        save(path, rows)
        require(time.monotonic() - self.cut_start <= 120, "reconciliation deadline")
        self.event("reconciled", snapshot=h(path), disposition=disposition, fence=gen)
