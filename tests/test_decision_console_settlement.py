"""Synthetic controls for hosted CI. No operator data or real signing service."""
from contextlib import closing
from copy import deepcopy
import hashlib
import json
import sqlite3
import unittest
from unittest.mock import patch
import time
import uuid

from tests import test_decision_console_http as fixture
from lightyear_common.settlement import digest, capture
from lightyear_control_tower.console import ConsoleService, provision
from lightyear_control_tower.decisions import canonical
from lightyear_judge.settlement import verify, replay, compare
from lightyear_judge.settlement_report import project, inventory_id
from lightyear_knowledge_graph.settlement import trace, coverage
from lightyear_spectrum.settlement import contrast, observe, retrieve, prediction

SOURCE = b"balance net of frozen funds"
CONFIG = b"synthetic-rate-1-in-200"
TARGET = b"""UPDATE amounts SET
balance=CASE :entry WHEN 'online' THEN balance+:amount WHEN 'sweep' THEN frozen ELSE balance END,
frozen=CASE :entry WHEN 'dispute' THEN :amount ELSE frozen END,
paid=CASE :entry WHEN 'sweep' THEN paid + (balance-frozen) - (balance-frozen)/200 ELSE paid END,
fee=CASE :entry WHEN 'sweep' THEN (balance-frozen)/200 ELSE fee END,
checkpoint=CASE :entry WHEN 'sweep' THEN revision+1 ELSE checkpoint END,
revision=revision+1,
receipt=:id"""
CTX = dict(scope="demo", source="1"*40, configuration=hashlib.sha256(CONFIG).hexdigest())
PLAN = dict(initial=dict(merchant="synthetic", balance=0, frozen=0, fee=0, paid=0,
                         receipt="empty", revision=0, checkpoint=0),
            steps=[dict(entry="online", amount=20000, cut="none", id="p"),
                   dict(entry="dispute", amount=15800, cut="none", id="d"),
                   dict(entry="sweep", amount=0, cut="after", id="s"),
                   dict(entry="sweep", amount=0, cut="none", id="s")])
BIND = dict(CTX, challenge=digest(PLAN), candidate=hashlib.sha256(TARGET).hexdigest(),
            legacy_binary=digest("fixture"), legacy_decoder=digest("Store"), replacement_decoder=digest("SQLStore"))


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


class SQLStore(Store):
    """Independent column-based SQL fixture with its own encoder and calculation."""

    def restore(self, image):
        with closing(sqlite3.connect(self.path)) as db, db:
            db.execute("CREATE TABLE IF NOT EXISTS amounts(merchant, balance, frozen, paid, fee, revision, checkpoint, receipt)")
            db.execute("DELETE FROM amounts")
            db.execute("INSERT INTO amounts VALUES(:merchant,:balance,:frozen,:paid,:fee,:revision,:checkpoint,:receipt)", image)

    def readback(self):
        with closing(sqlite3.connect(self.path)) as db:
            db.row_factory = sqlite3.Row
            return dict(db.execute("SELECT * FROM amounts").fetchone())

    def execute(self, cmd):
        with closing(sqlite3.connect(self.path)) as db, db:
            db.execute("BEGIN IMMEDIATE")
            before = db.execute("SELECT paid, receipt FROM amounts").fetchone()
            duplicate = before[1] == cmd["id"] and self.fault != "duplicate"
            if not duplicate:
                db.execute(TARGET.decode(), cmd)
            paid, fee = db.execute("SELECT paid,fee FROM amounts").fetchone()
            if self.fault == "cent":
                db.execute("UPDATE amounts SET paid=paid+1")
            if cmd["cut"] == "before":
                db.rollback()
            if self.fault == "missing":
                raise OSError("unavailable")
        reply = dict(status="replay" if duplicate else "ok", writer="none" if duplicate else cmd["entry"],
                     fee=fee if cmd["entry"] == "sweep" and not duplicate else 0, sent=paid-before[0])
        if self.fault == "writer":
            reply["writer"] = "other"
        return dict(commit=cmd["cut"] != "before", ack=cmd["cut"] == "none",
                    reply=reply if cmd["cut"] == "none" else None)


class Observed:
    """Synthetic monitor. Process labels simulate restarts, not operating system proof."""
    configuration = CTX["configuration"]
    registration = None

    def __init__(self, adapter, observer):
        self.adapter, self.observer = adapter, observer
        self.revision = adapter.revision

    def bind(self, registration):
        self.registration = registration

    def restore(self, initial):
        self.adapter.restore(initial)
        self.run = uuid.uuid4().hex
        self.plan = dict(initial=initial, steps=[])
        self.rows, self.events = [], []
        self.process = "start"

    def restart(self):
        self.adapter.restart()
        self.process = self.events[-1]["restart"] = uuid.uuid4().hex

    def readback(self):
        return self.adapter.readback()

    def execute(self, cmd):
        before = self.adapter.readback()
        result = self.adapter.execute(cmd)
        after = self.adapter.readback()
        self.plan["steps"].append(cmd)
        self.rows.append(dict(result, input=cmd, before=before, state=after))
        self.events.append(dict(process=self.process, restart=None, writer="tx", reader="other",
                                readback=digest(after), commit=result["commit"], ack=result["ack"]))
        return result

    def attestation(self):
        now = int(time.time())
        measured = BIND["legacy_binary"] if self.revision == CTX["source"] else self.revision
        proof = self.observer.sign(dict(schema="settlement-witness/1", context=CTX, executable=measured,
            decoder=digest(type(self.adapter).__name__), store=self.adapter.path.name, run=self.run,
            snapshot=digest(self.plan["initial"]), plan=digest(self.plan), rows=digest(self.rows),
            started=now, completed=now, events=self.events, registration=self.registration))
        self.registration = None
        return proof


FRAGMENTS = {
    "s": ("sweep", 3, "procedure division.\nmove balance to work\ncall owner"),
    "net": ("sweep", 3, "procedure division using unused.\nif frozen > 0\nmove 1 to flag\nend-if"),
    "d": ("dispute", 2, "procedure division.\nmove 1 to frozen"),
    "p": ("online", 1, "procedure division.\nmove 1 to balance"),
    "job": ("sweep", 0, "procedure division.\nmove 1 to owner"),
}
SOURCES = {k:(v[2] + "\ngoback.").encode() for k,v in FRAGMENTS.items()}


def schedule():
    return [dict(id=k, key="synthetic", product="one", day=2, first=1, last=9, route="main",
                 at=v[1], entry=v[0], committed=True, condition=True, observed=[], source=k, initial={},
                 sha256=hashlib.sha256(SOURCES[k]).hexdigest(), targets={"owner":"net"} if k=="s" else {})
            for k,v in FRAGMENTS.items()]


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
        # macOS may put the temporary directory under the /var symlink.
        # Resolve only the fixture root so archive links still fail validation.
        self.vault = self.root.parent.resolve(strict=True) / "vault"
        for name in ("judge", "observer", "reviewer", "custodian"):
            authority = self.root.parent / "isolated" / (name + ".json")
            provision(authority, "test-" + name, "test", "Synthetic")
            service = ConsoleService(self.root.parent / name, authority)
            self.addCleanup(service.close)
            setattr(self, name, service)
        self.old = Observed(Store(self.root / "old.db", CTX["source"]), self.observer)
        self.new = Observed(SQLStore(self.root / "new.db", BIND["candidate"]), self.observer)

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
        self.assertEqual(["d", "net/frozen", "unrelated"], trace(rows, "s")["missing"])
        risk = dict(owner="Reviewer", consequence="Wrong payment")
        gate = coverage(result, {"id"}, {"rule/fee": ["net"]}, {}, {}, TARGET, {"rule/fee": risk}, {})
        self.assertFalse(gate["complete"])
        self.assertTrue({"call/d", "writer/d/frozen", "rule/fee", "observation/id"}
                        <= {g["id"] for g in gate["gaps"]})

    def test_sequence_pair_scope_and_tampering(self):
        package = observe(CTX, PLAN, self.old)
        rows = package["observations"]
        self.assertIsNone(rows[2]["reply"])
        self.assertEqual("replay", rows[3]["reply"]["status"])
        for n, row in enumerate(rows, 1):
            args = (package, CTX, row["input"]["entry"], row["id"])
            self.assertEqual(row, retrieve(*args, {row["id"]:digest(rows[:n])})[-1])
            with self.assertRaises(ValueError):
                retrieve(*args, {})
            if n > 1:
                with self.assertRaises(ValueError):
                    retrieve(*args, {row["id"]:digest(rows[n-1:n])})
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
            self.new.adapter.fault = fault
            bundle = self.compare()
            self.assertEqual(outcome, self.replay(bundle)["verdict"])
            self.assertEqual(self.replay(bundle), self.replay(json.loads(canonical(bundle))))
            bundle["record"]["legacy"][0]["state"]["fee"] += 1
            with self.assertRaises(ValueError):
                self.replay(bundle)

    def test_portable_replay(self):
        import subprocess
        import sys
        from zipfile import ZipFile
        from lightyear_judge.portable import build

        work = self.root.parent / "independent audit"
        work.mkdir()
        kit = work / "prism.pyz"
        kit.write_bytes(build())
        self.assertEqual(kit.read_bytes(), build())
        with ZipFile(kit) as z:
            members = sorted(["__main__.py", "lightyear_common/__init__.py",
                              "lightyear_common/settlement.py", "lightyear_common/settlement_proof.py",
                              "lightyear_judge/__init__.py", "lightyear_judge/settlement.py",
                              "lightyear_judge/settlement_io.py"])
            self.assertEqual(sorted(members + ["SHA256SUMS"]), z.namelist())
            self.assertEqual(z.read("SHA256SUMS"), "".join(
                f"{hashlib.sha256(z.read(k)).hexdigest()}  {k}\n" for k in members).encode("ascii"))
            for name in z.namelist():
                self.assertNotIn(b"lightyear_control_tower", z.read(name))
                self.assertNotIn(b"\r", z.read(name))

        (work / "bindings").write_bytes(canonical(BIND))
        (work / "judge").write_bytes(self.judge.public_key)
        (work / "observer").write_bytes(self.observer.public_key)

        def invoke(pin, judge="judge", observer="observer", refuse=False, second=None):
            cmd = [sys.executable, "-I", "-B", str(kit), "bundle", "bindings", judge, observer]
            if pin is not None:
                cmd.extend(["--receipt-sha256", pin])
            if second is not None:
                cmd.append("--receipt-sha256=" + second)
            proc = subprocess.run(cmd, cwd=work, capture_output=True, timeout=30)
            if refuse:
                self.assertEqual(2, proc.returncode)
                self.assertEqual(b"", proc.stdout)
                self.assertNotIn(b"synthetic", proc.stderr)
                self.assertNotIn(b"Traceback", proc.stderr)
                if second is not None:
                    self.assertEqual(b"Replay refused. Supply only one receipt digest.", proc.stderr.strip())
            else:
                self.assertEqual(0, proc.returncode, proc.stderr)
                return json.loads(proc.stdout)

        for fault, verdict in (("missing", "indeterminate"), ("duplicate", "divergent"), ("", "equivalent")):
            self.new.adapter.fault = fault
            bundle = self.compare()
            (work / "bundle").write_bytes(canonical(bundle))
            pin = bundle["receipt"]["content_sha256"]
            result = invoke(pin)
            self.assertEqual(verdict, result["verdict"])
            self.assertEqual(self.replay(bundle), result)
        invoke(None, refuse=True)
        invoke("0" * 64, refuse=True)
        invoke("0" * 64, second=pin, refuse=True)
        invoke(pin, second="0" * 64, refuse=True)
        invoke(pin, second=pin, refuse=True)
        invoke(pin, "observer", "judge", refuse=True)
        invoke(pin, "judge", "judge", refuse=True)
        (work / "bindings").write_bytes(canonical(dict(BIND, candidate="a"*64)))
        invoke(pin, refuse=True)
        (work / "bindings").write_bytes(canonical(BIND))
        altered = deepcopy(bundle)
        altered["receipt"]["signature"]["value"] = "AAAA"
        (work / "bundle").write_bytes(canonical(altered))
        invoke(pin, refuse=True)
        (work / "bundle").write_bytes(b'{"record":{},' + canonical(bundle)[1:])
        invoke(pin, refuse=True)
        bundle["record"]["legacy"][0]["state"]["fee"] += 1
        (work / "bundle").write_bytes(canonical(bundle))
        invoke(pin, refuse=True)

    def test_module_rejects_multiple_pins_before_reading_any_evidence(self):
        import io
        import sys
        from lightyear_judge.settlement import main
        paths = ["prism", "bundle", "bindings", "judge", "observer"]
        for required in (False, True):
            args = paths + ["--receipt-sha256", "a"*64, "--receipt-sha256", "b"*64]
            with patch.object(sys, "argv", args), patch.object(sys, "stderr", io.StringIO()), \
                    patch("lightyear_judge.settlement_io.read_bounded") as read:
                with self.assertRaises(SystemExit) as refusal:
                    main(require_pin=required)
                self.assertEqual(2, refusal.exception.code)
                read.assert_not_called()

    def test_duplicate_replays_from_canonical_archive(self):
        from lightyear_judge.settlement_archive import archive, recover
        self.new.adapter.fault = "duplicate"
        _, complete = self.draft()
        self.pin(complete)
        result = self.replay(self.bundle)
        self.assertEqual("divergent", result["verdict"])
        self.assertEqual([[3, "state", "checkpoint"], [3, "state", "fee"], [3, "state", "revision"],
                          [3, "reply", "status"], [3, "reply", "writer"]], result["differences"])
        journal = self.service.export_session(self.token)
        path = self.vault / "divergence.json"
        pin = archive(path, self.custodian, self.bundle, self.snapshot, journal, self.policy, ["first"], b"build")
        recovered = recover(path, pin, self.custodian.public_key, self.service.public_key, self.policy,
                            journal["journal_head_sha256"], digest(["first"]), b"build")
        self.assertEqual(result, recovered)
        self.assertFalse(json.loads(self.call("settlement")[1])["ready"])

    def test_matching_invalid_captures(self):
        plan = deepcopy(PLAN)
        plan["steps"][2]["cut"] = "before"
        rows = capture(plan, self.old)
        self.assertEqual("equivalent", compare(plan, rows, rows)["verdict"])
        rows[2]["state"]["balance"] += 1
        self.assertEqual("indeterminate", compare(plan, rows, rows)["verdict"])
        with patch.object(self.new, "attestation", return_value={}):
            bundle = self.compare()
            self.assertEqual("indeterminate", self.replay(bundle)["verdict"])
        bundle = self.compare()
        proof = bundle["record"]["proofs"]["replacement"]
        proof["events"][2]["restart"] = None
        with self.assertRaises(ValueError):
            self.replay(bundle)

    def compare(self):
        return verify(BIND, PLAN, self.old, self.new, self.judge, self.observer.public_key)

    def replay(self, bundle):
        return replay(bundle, BIND, self.judge.public_key, self.observer.public_key)

    def draft(self):
        public = deepcopy(PLAN)
        public["initial"]["merchant"] = "public-control"
        self.review = dict(context=CTX, schedule=schedule(), target="s", implementation=TARGET,
                           required={"rule/fee":["net"], "writer/d/frozen":["d"], "call/s":["s"]},
                           risks={}, links={}, anchors={}, sources=SOURCES)
        test = dict(index=1, field="amount", alternative=0, measure="state.paid",
                    rivals={"protect": [4179,19900], "ignore": [19900,19900]})
        _, forecast = prediction(CTX, public, **test)
        registered = self.reviewer.sign(dict(schema="spectrum-registration/1", prediction=forecast,
                   issued_at=int(time.time())-1, inventory=inventory_id(self.review)))
        pair = contrast(CTX, public, self.old, registered, self.reviewer.public_key,
                        self.observer.public_key, **test)
        self.assertEqual("protect", pair["winner"])
        released = {b["observations"][-1]["id"]:digest(b["observations"]) for b in pair["branches"]}
        self.review.update(pairs=[pair], released=released)
        self.bundle = self.compare()
        self.review["risks"]["rule/fee"] = dict(owner="Review", consequence="Wrong payment", extra="private")
        incomplete = self.project()
        self.assertNotIn("private", json.dumps(incomplete))
        self.assertFalse(incomplete["gate"]["complete"])
        target_lines = dict(p=2, d=3, net=5, s=4, job=6)
        entries = {r["id"]:r["input"]["entry"] for b in pair["branches"] for r in b["observations"]}
        for gap in incomplete["gate"]["gaps"]:
            key = gap["id"]
            ref = "net" if key == "rule/fee" else key.split("/")[1]
            line = target_lines.get(ref) or {"online":2,"dispute":3,"sweep":4}[entries[ref]]
            source = 1 if key.startswith("call/") else 3 if key in {
                "dispatch/s/owner", "calls/s/net", "writer/net/flag"} else 2
            self.review["links"][key] = dict(ref=ref, line=line, source_line=source)
            self.review["anchors"][key] = hashlib.sha256(TARGET.splitlines()[line-1]).hexdigest()
        self.review["risks"].clear()
        complete = self.project()
        self.assertTrue(complete["gate"]["complete"], complete["gate"])
        return incomplete, complete

    def project(self):
        return project(self.bundle, BIND, self.judge.public_key, self.observer.public_key,
                       self.reviewer.public_key, self.review)

    def test_context_and_initial_sources(self):
        from lightyear_knowledge_graph.settlement_source import discover
        def missing(rows, files):
            return trace(discover(rows, files, PLAN["initial"]), "s")["missing"]
        for change in ({"key":"else"}, {"first":3}, {"product":"two"},
                       {"committed":False}, {"condition":False}, {"at":4}):
            rows = schedule()
            rows[-1].update(change)
            self.assertIn("s/owner", missing(rows, SOURCES))
        rows = [row for row in schedule() if row["id"] != "p"]
        files = dict(SOURCES, s=SOURCES["s"].replace(b"division.", b"division using balance."))
        rows[0].update(sha256=hashlib.sha256(files["s"]).hexdigest())
        self.assertIn("s/balance", missing(rows, files))
        rows[0]["initial"] = {"balance":digest([PLAN["initial"], "balance"])}
        self.assertEqual([], missing(rows, files))
        rows[0]["initial"]["balance"] = "0"*64
        with self.assertRaises(ValueError):
            missing(rows, files)

    def test_missing_dispatch_pooled_journeys_and_placeholder(self):
        self.draft()
        self.assertIn("s/owner", trace(inventory()[:-2], "s")["missing"])
        baseline = deepcopy(self.review)
        for link in self.review["links"].values():
            link.update(line=1, source_line=1)
        self.assertFalse(self.project()["gate"]["complete"])
        self.review = deepcopy(baseline)
        self.review["schedule"].pop()
        with self.assertRaises(ValueError):
            self.project()
        self.review = deepcopy(baseline)
        pair = self.review["pairs"][0]
        self.review["packages"] = pair["branches"]
        with self.assertRaises(ValueError):
            self.project()
        self.review["packages"] = []
        pair["rivals"]["ignore"][0] = 1
        with self.assertRaises(ValueError):
            self.project()
        self.review = deepcopy(baseline)
        self.review["released"].popitem()
        with self.assertRaises(ValueError):
            self.project()
        self.bundle["receipt"]["signature"]["extra"] = "private"
        with self.assertRaises(ValueError):
            self.project()

    def pin(self, body, version=1, lifetime=600):
        now = int(time.time())
        self.snapshot = self.reviewer.sign(dict(body, version=version, issued_at=now, expires_at=now+lifetime))
        config = json.loads(self.authority.read_bytes())
        self.policy = config["settlement"] = dict(public_key_pem=self.judge.public_key.decode(),
            witness_key_pem=self.observer.public_key.decode(), review_key_pem=self.reviewer.public_key.decode(),
            sha256=digest(self.snapshot), bindings=BIND, controls=body["receipt"]["controls"],
            inventory=body["inventory"], version=version)
        self.authority.write_bytes(canonical(config))
        self.path = self.root / "evidence/settlement-review.json"
        self.path.write_bytes(canonical(self.snapshot))
        self.request = dict(schema="tower-request/1", scope="demo", id="review", kind="settlement-acceptance",
                            proposed_by="fixture", summary="Review report", bound={"settlement_report": digest(self.snapshot)},
                            evidence={"settlement_report":"evidence/settlement-review.json"})
        (self.root / "work/control-tower/requests/demo/review.json").write_bytes(canonical(self.request))

    def test_report_access_rechecked_after_assembly(self):
        from lightyear_control_tower import settlement
        _, complete = self.draft()
        self.pin(complete)
        status, body = self.call("settlement")
        self.assertEqual(200, status)
        self.assertEqual(self.policy["sha256"], json.loads(body)["digest"])
        view = settlement.view

        for roles in ([], ["agent"]):
            self.service.grant_roles("howard", ["operator"], reason="Restore access")

            def change_access(service):
                report = view(service)
                service.grant_roles("howard", roles, reason="Withdraw report access")
                return report

            with self.subTest(roles=roles), patch.object(settlement, "view", side_effect=change_access) as build:
                status, body = self.call("settlement")
                build.assert_called_once_with(self.service)
                self.assertEqual(403, status)
                self.assertEqual({"error": "role-or-session-refused"}, json.loads(body))

        with patch.object(settlement, "view") as build:
            self.assertEqual({"available": False}, json.loads(self.call("settlement")[1]))
            build.assert_not_called()

    def test_inconsistent_or_expired_even_when_countersigned(self):
        _, ok = self.draft()
        self.pin(ok, lifetime=0)
        self.assertEqual(422, self.call("settlement")[0])
        for bad in ("pairs", "paths", "risk", "steps"):
            body = deepcopy(ok)
            if bad == "pairs":
                body["pairs"] = []
            if bad == "paths":
                body["paths"][0]["disposition"] = "unresolved"
            if bad == "risk":
                body["gate"]["private"] = "hidden"
            if bad == "steps":
                body["steps"][1]["predecessor"] = "f"*64
            self.pin(body)
            status, raw = self.call("settlement")
            self.assertTrue(status == 422 or (status == 200 and not json.loads(raw)["ready"]))
            self.assertNotIn("hidden", raw)

    def test_acceptance_requires_the_trusted_settlement_validator_and_commit_check(self):
        from lightyear_control_tower.decisions import DecisionConflict
        _, complete = self.draft()
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        self.pin(complete)
        self.service.review(self.token, "review")
        action = self.payload(item_id="review", outcome="accepted", view=False)
        with patch.object(self.service, "settlement_validator", None):
            with self.assertRaisesRegex(DecisionConflict, "validator is not configured"):
                self.service.decide(self.token, action)
        valid = dict(receipt=self.snapshot["receipt"]["content_sha256"],
                     review=self.policy["sha256"], version=self.policy["version"])
        def confirm():
            return valid["receipt"]

        for metadata, callback in (
            (valid, None), ({"receipt": valid["receipt"]}, confirm),
            (dict(valid, receipt="bad"), confirm), (dict(valid, receipt="f"*64), confirm),
            (dict(valid, review="f"*64), confirm), (dict(valid, version=True), confirm),
            (dict(valid, version=2), confirm), (dict(valid, extra="hidden"), confirm),
            (valid, lambda: None),
        ):
            with self.subTest(metadata=metadata), patch.object(
                    self.service.settlement_validator, "prepare_acceptance",
                    return_value=(metadata, callback)):
                with self.assertRaisesRegex(DecisionConflict, "validation incomplete"):
                    self.service.decide(self.token, action)
        with self.service.transaction() as db:
            self.assertNotIn("tower_decision", [e["kind"] for e in self.service.events(db)])

    def test_acceptance_binds_one_policy_even_when_report_digest_does_not_change(self):
        from lightyear_control_tower import settlement
        _, complete = self.draft()
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        self.pin(complete)
        self.service.review(self.token, "review")
        action = self.payload(item_id="review", outcome="accepted", view=False)
        valid = json.loads(self.authority.read_bytes())
        rotated = deepcopy(valid)
        rotated["settlement"]["witness_key_pem"] = self.custodian.public_key.decode()
        self.assertEqual(valid["settlement"]["sha256"], rotated["settlement"]["sha256"])
        prepare = settlement.prepare_acceptance

        def transient_policy(service, item, events):
            # A second read during preparation would see the old matching key.
            # At append the rotated policy would be back in force.
            with patch.object(service, "_authority", side_effect=[rotated, valid]):
                return prepare(service, item, events)

        self.authority.write_bytes(canonical(rotated))
        with patch.object(settlement, "prepare_acceptance", side_effect=transient_policy):
            with self.assertRaisesRegex(ValueError, "Untrusted settlement evidence"):
                self.service.decide(self.token, action)

        def rotate_before_append(service, item, events):
            prepared = prepare(service, item, events)
            self.authority.write_bytes(canonical(rotated))
            return prepared

        self.authority.write_bytes(canonical(valid))
        with patch.object(settlement, "prepare_acceptance", side_effect=rotate_before_append):
            with self.assertRaises(settlement.SettlementConflict):
                self.service.decide(self.token, action)
        with self.service.connect() as db:
            self.assertNotIn("tower_decision", [e["kind"] for e in self.service.verified_events(db)])

    def test_acceptance_prepares_reads_before_lock_and_rechecks_at_append(self):
        from lightyear_control_tower import requests
        from lightyear_control_tower.settlement import SettlementConflict
        _, complete = self.draft()
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        self.pin(complete)
        original = requests.read_bytes
        seen = set()

        def checked(path):
            self.assertFalse(self.service.lock._is_owned(), str(path))
            seen.add(path.name)
            return original(path)

        live = self.service._live_write
        staged = self.path.with_suffix(".replacement")
        staged.write_bytes(self.path.read_bytes())

        def replace(*args, **kwargs):
            session = live(*args, **kwargs)
            staged.replace(self.path)
            return session

        with patch.object(requests, "read_bytes", checked):
            self.service.review(self.token, "review")
            action = self.payload(item_id="review", outcome="accepted", view=False)
            with patch.object(self.service, "_live_write", side_effect=replace):
                with self.assertRaises(SettlementConflict):
                    self.service.decide(self.token, action)
            with self.service.connect() as db:
                self.assertNotIn("tower_decision", [e["kind"] for e in self.service.verified_events(db)])
            self.service.review(self.token, "review")
            action = self.payload(item_id="review", outcome="accepted", view=False)
            self.assertEqual("accepted", self.service.decide(self.token, action)["payload"]["outcome"])
        self.assertTrue({self.authority.name, "review.json", self.path.name} <= seen)

    def test_auditor_confirmation_binds_report_runtime_and_receipt(self):
        from lightyear_control_tower.settlement import inspect
        _, complete = self.draft()
        self.pin(complete)
        config = json.loads(self.authority.read_bytes())
        receipt = complete["receipt"]
        pins = dict(order="2"*64, verifier="3"*64, python="3.13.0", cryptography="46.0.1")
        result = dict(pins, schema="prism-audit/1", replay="reproduced", receipt=receipt["content_sha256"],
                      verdict=receipt["verdict"], steps=receipt["steps"], differences=0,
                      release_authorized=False)
        evidence = dict(schema="settlement-audit/1", review=self.policy["sha256"],
                        at=int(time.time()), result=result)
        policy = config["settlement"]
        policy["offline"] = dict(pins, public_key_pem=self.custodian.public_key.decode(),
                                 attestation=self.custodian.sign(evidence))
        self.authority.write_bytes(canonical(config))
        status, body = self.call("settlement")
        self.assertEqual(status, 200)
        audit = json.loads(body)["audit"]
        self.assertEqual(audit["replay"], "auditor confirmed")
        self.assertEqual((audit["decision"], audit["release"]), ("pending", "separate check required"))
        self.assertNotIn("BEGIN PUBLIC KEY", body)
        for change in (dict(review="0"*64), dict(at=0),
                       dict(result=dict(result, python="3.12.1")),
                       dict(result=dict(result, receipt="9"*64)),
                       dict(result=dict(result, release_authorized=True))):
            policy["offline"]["attestation"] = self.custodian.sign(dict(evidence, **change))
            with self.assertRaises(ValueError):
                inspect(self.snapshot, policy, self.service.public_key, "demo", time.time())
        policy["offline"].update(public_key_pem=self.judge.public_key.decode(),
                                 attestation=self.judge.sign(evidence))
        with self.assertRaises(ValueError):
            inspect(self.snapshot, policy, self.service.public_key, "demo", time.time())

    def test_human_projection_requires_matching_identity_and_review(self):
        from lightyear_control_tower.settlement import view
        self.pin(self.draft()[1])
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        action = self.payload(item_id="review", outcome="rejected")
        self.assertEqual(200, self.call("decide", data=action)[0])
        events = self.service.export_session(self.token)["events"]
        event = events[-1]
        self.assertEqual("tower_decision", event["kind"])
        def replacement(**changes):
            body = {k: v for k, v in event.items() if k not in {"signature", "content_sha256"}}
            return self.service.sign(dict(body, **changes))
        p = event["payload"]
        agent = dict(event["actor"], kind="agent")
        customer = dict(event["actor"], kind="customer")
        for change in [dict(actor=agent, payload=dict(p, actor=agent)), dict(actor=dict(agent, kind="service")),
                       dict(actor=customer, payload=dict(p, actor=customer)),
                       dict(actor=dict(event["actor"], id="other")), dict(session_id="other"),
                       dict(session_id="other", payload=dict(p, session_id="other")),
                       dict(payload=dict(p, channel="other")), dict(payload=dict(p, scope="other"))]:
            with self.assertRaises(ValueError):
                view(self.service, events[:-1] + [replacement(**change)])
        later = replacement(payload=dict(p, bound=dict(p["bound"], settlement_report="a"*64)),
                            sequence=len(events)+1, previous_sha256=event["content_sha256"])
        self.assertEqual(view(self.service, events + [later])["audit"]["decision"], "not accepted")

    def test_report_through_http_and_open_gap(self):
        from lightyear_control_tower.settlement import require_release
        from lightyear_judge.settlement_archive import archive, recover, export_events
        incomplete, complete = self.draft()
        self.service.grant_roles("howard", ["qualification-approver"], reason="Fixture")
        for body, ready in ((incomplete, False), (complete, True)):
            self.pin(body, version=2)
            status, raw = self.call("settlement")
            self.assertEqual(200, status)
            self.assertEqual(ready, json.loads(raw)["ready"])
            self.assertEqual({"decision":"pending", "operator":None, "replay":"not attested here",
                              "release":"separate check required"}, json.loads(raw)["audit"])
            self.assertNotIn("synthetic", raw)
            self.assertEqual(200, self.call("review", data={"id":"review"})[0])
            action = self.payload(item_id="review", outcome="accepted", view=False)
            code, response = self.call("decide", data=action)
            events = self.service.export_session(self.token)["events"]
            decisions = [e for e in events if e["kind"] == "tower_decision"]
            if not ready:
                self.assertEqual((409, {"error":"settlement-evidence-incomplete-or-changed"}),
                                 (code, json.loads(response)))
                self.assertEqual([], decisions)
                self.assertEqual("tower_item_viewed", events[-1]["kind"])
            else:
                self.assertEqual(200, code, response)
                self.assertEqual([json.loads(response)], decisions)
                status, after = self.call("settlement")
                self.assertEqual(200, status)
                self.assertEqual({"decision":"accepted", "operator":decisions[0]["actor"]["id"],
                                  "replay":"not attested here",
                                  "release":"separate check required"}, json.loads(after)["audit"])
        proof = self.service.proof(self.token, decisions[0]["content_sha256"])
        journal = proof["journal"]
        head = journal["journal_head_sha256"]
        args = (proof, self.service.public_key, "demo", head, self.policy, self.snapshot, self.request)
        self.assertEqual("accepted", require_release(*args, TARGET, CONFIG)["outcome"])
        self.assertEqual(hashlib.sha256(self.observer.public_key).hexdigest(),
                         self.snapshot["receipt"]["witness_key_sha256"])
        rotated = dict(self.policy, witness_key_pem=self.custodian.public_key.decode())
        with self.assertRaises(ValueError):
            require_release(proof, self.service.public_key, "demo", head, rotated, self.snapshot,
                            self.request, TARGET, CONFIG)
        with self.assertRaises(ValueError):
            replay(self.bundle, BIND, self.judge.public_key, self.custodian.public_key)
        config = json.loads(self.authority.read_bytes())
        self.authority.write_bytes(canonical(dict(config, settlement=rotated)))
        self.assertEqual(422, self.call("settlement")[0])
        self.authority.write_bytes(canonical(config))
        self.assertEqual(200, self.call("settlement")[0])
        for candidate, config in ((TARGET+b" ", CONFIG), (TARGET, CONFIG+b" ")):
            with self.assertRaises(ValueError):
                require_release(*args, candidate, config)
        audit = self.vault / "record.json"
        pin = archive(audit, self.custodian, self.bundle, self.snapshot, journal, self.policy, ["epoch1"], b"build")
        params = (audit, pin, self.custodian.public_key, self.service.public_key, self.policy,
                  head, digest(["epoch1"]), b"build")
        from lightyear_judge import settlement_archive as custody
        with patch.object(custody, "read_bounded", wraps=custody.read_bounded) as reader, patch.object(
                type(audit), "read_bytes", side_effect=AssertionError("Archive reopened")):
            self.assertEqual("equivalent", recover(*params)["verdict"])
            reader.assert_called_once_with(audit, custody.MAX_BYTES)
        with patch.object(custody, "MAX_BYTES", audit.stat().st_size - 1):
            with self.assertRaisesRegex(ValueError, "size bound"):
                recover(*params)
        audit.write_bytes(audit.read_bytes()+b" ")
        with self.assertRaises(ValueError):
            recover(*params)
        outbox = audit.parent / "outbox"
        for _ in range(2):
            self.assertEqual(len(journal["events"]), export_events(outbox, journal, self.service.public_key,
                                                                    "demo", head, self.custodian))
        for event in outbox.rglob("*.json"):
            self.assertNotIn("howard", event.read_text())
        self.pin(complete, version=1)
        self.assertEqual(422, self.call("settlement")[0])
