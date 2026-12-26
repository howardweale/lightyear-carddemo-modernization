"""Synthetic controls for hosted CI. No operator data or real signing service."""
from contextlib import closing
from copy import deepcopy
import hashlib
import json
import sqlite3
import unittest

from tests import test_decision_console_http as fixture
from lightyear_common.settlement import digest
from lightyear_control_tower.console import ConsoleService, provision
from lightyear_control_tower.decisions import canonical, DecisionConflict
from lightyear_judge.settlement import verify, replay
from lightyear_judge.settlement_report import project
from lightyear_knowledge_graph.settlement import trace, coverage
from lightyear_spectrum.settlement import contrast, observe, retrieve

SOURCE = b"balance net of frozen funds"
TARGET = b"send available cents"
CTX = dict(scope="demo", source="1"*40, configuration="2"*64)
PLAN = dict(initial=dict(merchant="synthetic", balance=0, frozen=0, fee=0, paid=0,
                         receipt="empty", revision=0, checkpoint=0),
            steps=[dict(entry="online", amount=20000, cut="none", id="p"),
                   dict(entry="dispute", amount=15800, cut="none", id="d"),
                   dict(entry="sweep", amount=0, cut="after", id="s"),
                   dict(entry="sweep", amount=0, cut="none", id="s")])
BIND = dict(CTX, challenge=digest(PLAN), candidate=hashlib.sha256(TARGET).hexdigest())


class Store:
    configuration = CTX["configuration"]

    def __init__(self, path, revision, fault=""):
        self.path, self.revision, self.fault = path, revision, fault

    def restore(self, image):
        with closing(sqlite3.connect(self.path)) as db, db:
            db.execute("create table if not exists ledger(image text)")
            db.execute("delete from ledger")
            db.execute("insert into ledger values (?)", (json.dumps(image),))

    def readback(self):
        with closing(sqlite3.connect(self.path)) as db:
            return json.loads(db.execute("select image from ledger").fetchone()[0])

    def restart(self):
        self.readback()  # Each operation opens a new connection.

    def execute(self, cmd):
        row = self.readback()
        reply = dict(status="ok", writer=cmd["entry"], fee=0, sent=0)
        if cmd["id"] == row["receipt"] and self.fault != "duplicate":
            reply.update(status="replay", writer="none")
        else:
            row.update(receipt=cmd["id"], revision=row["revision"]+1)
            if cmd["entry"] == "online":
                row["balance"] += cmd["amount"]
            elif cmd["entry"] == "dispute":
                row["frozen"] = cmd["amount"]
            else:
                available = row["balance"] - row["frozen"]
                row["fee"] = available // 200
                row["paid"] += available - row["fee"]
                row.update(balance=row["frozen"], checkpoint=row["revision"])
                reply.update(sent=available-row["fee"], fee=row["fee"])
        if self.fault == "writer":
            reply["writer"] = "other"
        if self.fault == "cent":
            row["paid"] += 1
        commit, ack = cmd["cut"] != "before", cmd["cut"] == "none"
        if commit:
            self.restore(row)
        if self.fault == "missing":
            raise OSError("Readback unavailable")
        return dict(commit=commit, ack=ack, reply=reply if ack else None)


def occurrence(name, entry, at, **extra):
    fields = dict(id=name, entry=entry, at=at, key="synthetic", product="one", first=1,
                  last=9, day=2, committed=True, condition=True, calls=[], route="main",
                  declared=[], bound=[], reads=[], observed=[], writes=[], dispatch=[],
                  conditional=[], source="source", line=1, sha256=hashlib.sha256(SOURCE).hexdigest())
    return dict(fields, **extra)


def inventory():
    return [occurrence("s", "sweep", 3, calls=["net"], reads=["balance"], dispatch=["owner"]),
            occurrence("net", "sweep", 3, declared=["unused"], bound=["unused"], conditional=["frozen"]),
            occurrence("d", "dispute", 2, writes=["frozen"], observed=["frozen"]),
            occurrence("p", "online", 1, writes=["balance"]),
            occurrence("unrelated", "dispute", 1, key="elsewhere", writes=["frozen"]),
            occurrence("rollback", "online", 1, committed=False, writes=["balance"]),
            occurrence("job", "sweep", 0, writes=["owner"]),
            occurrence("misleading", "online", 0, writes=["unused"])]


class SettlementTests(unittest.TestCase):
    make_request = fixture.HttpTests.make_request
    call = fixture.HttpTests.call
    payload = fixture.HttpTests.payload

    def setUp(self):
        fixture.HttpTests.setUp(self)
        authority = self.root.parent / "isolated" / "judge.json"
        provision(authority, "test-judge", "test", "Synthetic")
        self.judge = ConsoleService(self.root.parent / "judge", authority)
        self.addCleanup(self.judge.close)
        self.old = Store(self.root / "old.db", CTX["source"])
        self.new = Store(self.root / "new.db", BIND["candidate"])

    def test_graph_and_missing_coverage(self):
        rows = inventory()
        result = trace(rows, "s")
        by_id = {n["id"]: n["properties"] for n in result["graph"]["nodes"]}
        self.assertEqual({"s", "net", "d", "p", "job"},
                         {k for k, v in by_id.items() if v["disposition"] == "included"})
        self.assertEqual(["unused"], by_id["net"]["unused"])
        rows[0]["calls"].append("gone")
        self.assertIn("gone", trace(rows, "s")["missing"])
        rows[0]["calls"].pop()
        for row in (rows[2], rows[4]):
            row.update(binding="freeze", at=2, key="synthetic")
        self.assertEqual(["d", "unrelated"], trace(rows, "s")["missing"])
        risk = dict(owner="Reviewer", consequence="Wrong payment")
        gate = coverage(result, {"id"}, {"rule/fee": ["net"]}, {}, {}, TARGET, {"rule/fee": risk})
        self.assertFalse(gate["complete"])
        self.assertTrue({"call/d", "writer/d/frozen", "rule/fee", "observation/id"}
                        <= {g["id"] for g in gate["gaps"]})

    def test_sequence_pair_scope_and_tampering(self):
        package = observe(CTX, PLAN, self.old)
        rows = package["observations"]
        self.assertIsNone(rows[2]["reply"])
        self.assertEqual("replay", rows[3]["reply"]["status"])
        for row in rows:
            args = (package, CTX, row["input"]["entry"], row["id"])
            self.assertEqual(row, retrieve(*args, {row["id"]})[-1])
            with self.assertRaises(ValueError):
                retrieve(*args, set())
        with self.assertRaises(ValueError):
            retrieve(package, CTX, "online", rows[1]["id"], {rows[1]["id"]})
        rows[-1]["state"]["fee"] += 1
        with self.assertRaises(ValueError):
            retrieve(package, CTX, "sweep", rows[-1]["id"], {rows[-1]["id"]})
        cut = deepcopy(PLAN)
        cut["steps"][2]["cut"] = "before"
        rollback = observe(CTX, cut, self.old)["observations"][2]
        self.assertEqual([], rollback["changes"])
        self.assertFalse(rollback["commit"])

    def test_controls_and_replay(self):
        for fault, outcome in (("", "equivalent"), ("writer", "divergent"), ("cent", "divergent"),
                               ("duplicate", "divergent"), ("missing", "indeterminate")):
            self.new.fault = fault
            bundle = verify(BIND, PLAN, self.old, self.new, self.judge)
            self.assertEqual(outcome, replay(bundle, BIND, self.judge.public_key)["verdict"])
            bundle["record"]["legacy"][0]["state"]["fee"] += 1
            with self.assertRaises(ValueError):
                replay(bundle, BIND, self.judge.public_key)

    def test_report_through_http_and_open_gap(self):
        public = deepcopy(PLAN)
        public["initial"]["merchant"] = "public-control"
        pair = contrast(CTX, public, self.old, index=1, field="amount", alternative=0,
                        measure="state.paid", rivals={"protect": [4179,19900], "ignore": [19900,19900]})
        self.assertEqual("protect", pair["winner"])
        released = [b["observations"][-1]["id"] for b in pair["branches"]]
        review = dict(context=CTX, inventory=inventory(), target="s", implementation=TARGET,
                      required={"rule/fee":["net"], "writer/d/frozen":["d"], "call/s":["s"]},
                      packages=[], pairs=[pair], released=released, risks={}, links={}, sources={"source": SOURCE})
        bundle = verify(BIND, PLAN, self.old, self.new, self.judge)
        open_report = project(bundle, BIND, self.judge.public_key, review)
        self.assertFalse(open_report["gate"]["complete"])
        for gap in open_report["gate"]["gaps"]:
            key = gap["id"]
            ref = "net" if key == "rule/fee" else key.split("/")[1]
            review["links"][key] = dict(ref=ref, line=1)
        signed = project(bundle, BIND, self.judge.public_key, review)
        config = json.loads(self.authority.read_bytes())
        path = self.root / "evidence/settlement-review.json"
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        for snapshot, ready in ((open_report, False), (signed, True)):
            config["settlement"] = dict(public_key_pem=self.judge.public_key.decode(), sha256=digest(snapshot))
            self.authority.write_bytes(canonical(config))
            path.write_bytes(canonical(snapshot))
            status, raw = self.call("settlement")
            self.assertEqual(200, status)
            self.assertEqual(ready, json.loads(raw)["ready"])
            self.assertNotIn("synthetic", raw)
            request = dict(schema="tower-request/1", scope="demo", id="review",
                           kind="settlement-acceptance", proposed_by="fixture",
                           summary="Review report", bound={"settlement_report": digest(snapshot)},
                           evidence={"settlement_report":"evidence/settlement-review.json"})
            (self.root / "work/control-tower/requests/demo/review.json").write_bytes(canonical(request))
            action = self.payload(item_id="review", outcome="accepted")
            if ready:
                self.service.decide(self.token, action)
            else:
                with self.assertRaises(DecisionConflict):
                    self.service.decide(self.token, action)
        path.write_bytes(canonical(open_report))
        self.assertEqual(422, self.call("settlement")[0])
