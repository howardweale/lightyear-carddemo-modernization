"""Synthetic hosted matrix tests. No real credentials, processes or customer systems."""
from contextlib import closing
from copy import deepcopy
from hashlib import sha256
from itertools import count
import json
from pathlib import Path
import sqlite3
import subprocess
import sys
from tempfile import TemporaryDirectory, mkdtemp
import unittest
from unittest.mock import patch

from lightyear_common.settlement import canonical, digest
from lightyear_control_tower.console import ConsoleService, provision
from lightyear_judge.settlement import replay
from lightyear_judge.settlement_compare import _load, render
from lightyear_judge.settlement_matrix import audit, collect, observe_reference, preview
from lightyear_judge.settlement_scenarios import bindings, calibrate, checked, freeze
from tests import test_decision_console_settlement as demo
from tests import settlement_journal_fixture as journal
from tests import settlement_columns_fixture as columns


SEED = dict(initial=dict(demo.PLAN["initial"], balance=4000, merchant="private-id"),
            steps=[dict(entry="online", amount=10001, id="charge", cut="none"),
                   dict(entry="dispute", amount=2001, id="hold", cut="none"),
                   dict(entry="sweep", amount=0, id="close", cut="none")])
COMMON = {k: v for k, v in demo.BIND.items() if k not in ("candidate", "challenge", "replacement_decoder")}
BUILDERS = [dict(candidate=demo.BIND["candidate"], replacement_decoder=digest("SQLStore")),
            dict(candidate=sha256(Path(journal.__file__).read_bytes()).hexdigest(),
                 replacement_decoder=digest("JournalStore"))]


class IndependentReader(demo.Observed):
    """Decode SQLite independently of the adapter view bound into the observer proof."""
    _ticks = count(1)

    def attestation(self):
        # Simulated logical time establishes strict order even on coarse CI clocks.
        with patch.object(demo, "time") as clock:
            clock.time.return_value = getattr(self, "tick", next(self._ticks))
            return super().attestation()

    def mark_snapshot(self, marker):
        with closing(sqlite3.connect(self.adapter.path)) as db, db:
            db.execute("BEGIN IMMEDIATE")
            db.execute("CREATE TABLE IF NOT EXISTS observation(id INTEGER PRIMARY KEY, token TEXT)")
            db.execute("INSERT OR REPLACE INTO observation VALUES(1, ?)", (marker,))

    def measured_read(self):
        uri = self.adapter.path.resolve().as_uri() + "?mode=ro"
        with closing(sqlite3.connect(uri, uri=True)) as db:
            db.execute("BEGIN")
            token, = db.execute("SELECT token FROM observation WHERE id=1").fetchone()
            if type(self.adapter) is demo.Store:
                (row,) = db.execute("SELECT image FROM ledger").fetchall()
                return token, json.loads(row[0])
            if type(self.adapter) in (demo.SQLStore, columns.ColumnStore):
                db.row_factory = sqlite3.Row
                sql = "SELECT * FROM amounts" if type(self.adapter) is demo.SQLStore else "SELECT * FROM ledger"
                (row,) = db.execute(sql).fetchall()
                snapshot = dict(row)
                if type(self.adapter) is columns.ColumnStore and snapshot.pop("id") != 1:
                    raise ValueError("Unexpected ledger identity")
                return token, snapshot
            if type(self.adapter) is journal.JournalStore:
                events = db.execute(
                    "SELECT seq,kind,event FROM journal WHERE seq >= "
                    "(SELECT max(seq) FROM journal WHERE kind='open') ORDER BY seq"
                ).fetchall()
                sequence, _, opening = events[0]
                image = json.loads(opening)["set"]
                for pos, kind, raw in events[1:]:
                    if pos != sequence + 1 or kind not in ("online", "dispute", "sweep"):
                        raise ValueError("Journal gap")
                    sequence = pos
                    event = json.loads(raw)
                    if set(event) != {"set", "add"} or event["set"].keys() & event["add"].keys():
                        raise ValueError("Invalid event")
                    image = {**image, **event["set"]}
                    for k, amount in event["add"].items():
                        image[k] += amount
                return token, image
            raise ValueError("Unsupported synthetic reader")


class Scenarios(unittest.TestCase):
    def test_bounded_json_profile(self):
        with TemporaryDirectory() as folder:
            path = Path(folder).resolve(strict=True) / "record"
            example = {"label": '}"[' * 10}
            path.write_bytes(canonical(example))
            self.assertEqual(example, _load(path))
            for invalid in (b"1.0", b"1e9999", b"9223372036854775808", b'{"n":1,"n":2}',
                            b"[" * 17 + b"]" * 17, b'"' + b"a" * 1025 + b'"',
                            b'\xef\xbb\xbf{}', b'"\\udfff"', b'{}{}', b'\xff'):
                path.write_bytes(invalid)
                with self.assertRaises(ValueError):
                    _load(path)

    def test_schedule_and_calibration(self):
        profile = freeze(COMMON, BUILDERS, SEED)
        cases = profile["cases"]
        self.assertEqual(18, len({digest(c["plan"]) for c in cases}))
        self.assertEqual(72, sum(len(c["plan"]["steps"]) for c in cases))
        for case in cases:
            steps = case["plan"]["steps"]
            for index, cmd in enumerate(steps):
                if cmd["cut"] != "none":
                    self.assertEqual(dict(cmd, cut="none"), steps[index + 1])
        with patch("lightyear_judge.settlement_scenarios.compare",
                   return_value=dict(verdict="equivalent", differences=[], steps=1)):
            with self.assertRaises(ValueError):
                calibrate()
        self.assertEqual(profile["controls"], calibrate())
        with patch("lightyear_judge.settlement_scenarios.qualify", return_value="0" * 64):
            with self.assertRaises(ValueError):
                calibrate()

    def test_schedule_drift_fails_before_adapter(self):
        for mutate in (lambda p: p["cases"].pop(), lambda p: p["cases"].reverse(),
                       lambda p: p.update(controls="1" * 64),
                       lambda p: p["cases"][1]["plan"]["steps"][1].update(id="different"),
                       lambda p: p["builders"][1].update(p["builders"][0]),
                       lambda p: p["builders"][1].update(replacement_decoder=COMMON["legacy_decoder"]),
                       lambda p: p["cases"][0]["plan"]["steps"][0].update(amount=True),
                       lambda p: p["cases"][0]["plan"]["steps"][0].update(id="hold")):
            profile = freeze(COMMON, BUILDERS, SEED)
            mutate(profile)
            with self.assertRaises(ValueError):
                collect(profile, digest(profile), self.fail, None, None, reference={}, reference_pin=None)
        with self.assertRaises(ValueError):
            checked(freeze(COMMON, BUILDERS, SEED), "0" * 64)


class Matrix(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        work = TemporaryDirectory()
        cls.addClassCleanup(work.cleanup)
        cls.folder = Path(work.name).resolve(strict=True)
        for role in ("judge", "observer"):
            path = cls.folder / "isolated" / (role + ".json")
            provision(path, "test-" + role, "fixture", "Synthetic")
            service = ConsoleService(cls.folder / role, path)
            cls.addClassCleanup(service.close)
            setattr(cls, role, service)
        cls.profile = freeze(COMMON, BUILDERS, SEED)
        def host(i):
            return IndependentReader(demo.Store(cls.folder / f"baseline-{i}", COMMON["source"]), cls.observer)
        original = observe_reference(cls.profile, digest(cls.profile), host, cls.observer.public_key)
        cls.reference = dict(reference=original, reference_pin=digest(original))
        cls.evidence, cls.inventory = cls.capture()
        cls.trust = (cls.judge.public_key, cls.observer.public_key)

    @classmethod
    def capture(cls, change=None, *, profile=None, reference=None):
        profile = cls.profile if profile is None else profile
        reference = cls.reference if reference is None else reference
        folder = Path(mkdtemp(dir=cls.folder))
        def hosts(b, i):
            left = demo.Store(folder / f"old-{b}-{i}", COMMON["source"])
            file = folder / f"new-{b}-{i}"
            artifact = profile["builders"][b]["candidate"]
            if b == 0:
                right = demo.SQLStore(file, artifact)
            else:
                adapter = journal.JournalStore if b == 1 else columns.ColumnStore
                right = adapter(file, artifact, COMMON["configuration"])
            pair = IndependentReader(left, cls.observer), IndependentReader(right, cls.observer)
            if change:
                change(b, i, *pair)
            return pair
        return collect(profile, digest(profile), hosts, cls.judge, cls.observer.public_key, **reference)

    def examine(self, data=None, inventory=None):
        ledger = self.inventory if inventory is None else inventory
        return audit(self.profile, digest(self.profile), ledger, digest(ledger),
                     self.evidence if data is None else data, *self.trust, **self.reference)

    def test_complete_matrix_and_legacy_receipt_replay(self):
        reference_pin = digest(self.reference["reference"])
        report = self.examine(json.loads(canonical(self.evidence)))
        self.assertEqual(reference_pin, digest(self.reference["reference"]))
        self.assertFalse(report["release_authority"])
        for item in report["builders"]:
            self.assertEqual((18, 0), (item["matched_cases"], item["divergent_cases"]))
            self.assertEqual(("equivalent", 18, 72, 0, 0),
                             tuple(item[k] for k in ("verdict", "expected_cases", "checked_steps",
                                                     "differences", "cases_with_gaps")))
        self.assertNotIn("private-id", json.dumps(report))
        self.assertEqual(COMMON["legacy_binary"], report["legacy_sha256"])
        self.assertEqual(COMMON["configuration"], report["configuration_sha256"])
        with self.assertRaises(ValueError):
            replay(report, bindings(self.profile, 0, 0), *self.trust)
        saved = self.evidence[0][2]
        self.assertEqual("equivalent", replay(saved, bindings(self.profile, 0, 2), *self.trust)["verdict"])
        rows = self.evidence[0][0]["record"]["legacy"]
        self.assertEqual((60, 11940, 3), tuple(rows[-1]["state"][k] for k in ("fee", "paid", "checkpoint")))
        self.assertEqual(59, self.evidence[0][14]["record"]["legacy"][-1]["state"]["fee"])

    def test_independent_implementations_and_second_settlement(self):
        third = dict(candidate=sha256(Path(columns.__file__).read_bytes()).hexdigest(),
                     replacement_decoder=digest("ColumnStore"))
        profile = freeze(COMMON, [*BUILDERS, third], SEED)
        folder = Path(mkdtemp(dir=self.folder))
        def host(i):
            return IndependentReader(demo.Store(folder / f"trio-{i}", COMMON["source"]), self.observer)
        original = observe_reference(profile, digest(profile), host, self.trust[1])
        reference = dict(reference=original, reference_pin=digest(original))
        data, ledger = self.capture(profile=profile, reference=reference)
        result = audit(profile, digest(profile), ledger, digest(ledger), data, *self.trust, **reference)
        self.assertEqual([18, 18, 18], [b["matched_cases"] for b in result["builders"]])
        self.assertTrue(result["scope_limits"]["non_authoritative"])
        for supplier in data:
            for i, expected in ((16, (0, 60, 23882, 6)), (17, (2000, 50, 21892, 6))):
                final = supplier[i]["record"]["replacement"][-1]["state"]
                self.assertEqual(expected, tuple(final[k] for k in ("balance", "fee", "paid", "checkpoint")))

    def test_missing_write_and_unobserved_write_are_distinct(self):
        source = self.evidence[0][0]["record"]
        rows = deepcopy(source["replacement"])
        rows[-1]["state"]["paid"] = rows[-1]["before"]["paid"]
        result = preview(source["plan"], source["legacy"], rows)
        self.assertEqual("divergent", result["verdict"])
        self.assertEqual(["state.paid"], [d["field"] for d in result["differences"]])
        del rows[-1]["state"]["paid"]
        self.assertEqual("indeterminate", preview(source["plan"], source["legacy"], rows)["verdict"])
        self.assertNotIn("private-id", json.dumps(result))

    def test_delayed_post_with_same_final_row_and_reply(self):
        record = self.evidence[0][2]["record"]
        rows = deepcopy(record["replacement"])
        rows[0]["state"] = rows[1]["before"] = rows[0]["before"]
        self.assertEqual(rows[-1], record["legacy"][-1])
        result = preview(record["plan"], record["legacy"], rows)
        self.assertEqual("divergent", result["verdict"])
        self.assertEqual([(step, f"{section}.{field}") for step, section in
                          ((1, "state"), (2, "before")) for field in ("balance", "receipt", "revision")],
                         [(d["step"], d["field"]) for d in result["differences"]])

    def test_retains_real_differences_when_one_capture_is_missing(self):
        def change(b, i, left, right):
            if b == 0 and i in (0, 2, 3, 7):
                right.adapter.fault = {0: "writer", 2: "duplicate", 3: "missing", 7: "cent"}[i]
            if b == 0 and i == 10:
                raise OSError("private-id")
        report = self.examine(*self.capture(change))
        a, b = report["builders"]
        self.assertEqual(("indeterminate", "equivalent"), (a["verdict"], b["verdict"]))
        self.assertEqual(2, a["cases_with_gaps"])
        self.assertTrue(a["observed_differences"] and a["incomplete"])
        self.assertEqual((13, 3), (a["matched_cases"], a["divergent_cases"]))
        cells = a["cases"]
        self.assertIn("reply.writer", {d["field"] for d in cells[0]["differences"]})
        self.assertIn(("retry", "state.balance"),
                      {(d["phase"], d["field"]) for d in cells[2]["differences"]})
        self.assertIn("state.paid", {d["field"] for d in cells[7]["differences"]})
        self.assertEqual(["incomplete-observation"], cells[3]["gaps"])
        self.assertEqual("indeterminate", cells[3]["receipt_verdict"])
        self.assertEqual(["missing-capture"], cells[10]["gaps"])
        self.assertNotIn("private-id", json.dumps(report))

    def test_no_cross_supplier_pooling_or_unpinned_results(self):
        data = deepcopy(self.evidence)
        data[1][3] = deepcopy(data[0][3])
        data[0][5]["record"]["legacy"][0]["state"]["paid"] += 1
        data[1][7]["receipt"]["verdict"] = "divergent"
        pins = deepcopy(self.inventory)
        for receipt, partial in ((1, None), (None, "0"*64), ("0"*64, "host-mismatch"), ("0"*64, [])):
            pins["receipts"][0][1], pins["partials"][0][1] = receipt, partial
            with self.assertRaises(ValueError):
                self.examine(data, pins)
        pins["receipts"][0][1] = pins["partials"][0][1] = None
        a, b = self.examine(data, pins)["builders"]
        self.assertEqual(["missing-receipt-pin"], a["cases"][1]["gaps"])
        for cell in (a["cases"][5], b["cases"][3], b["cases"][7]):
            self.assertIn("unverified-evidence", cell["gaps"])
            self.assertEqual(0, cell["checked_steps"])
        with self.assertRaises(ValueError):
            self.examine(data[:1])
        with self.assertRaises(ValueError):
            audit(self.profile, digest(self.profile), pins, digest(self.inventory), self.evidence, *self.trust, **self.reference)
        with self.assertRaises(ValueError):
            audit(self.profile, digest(self.profile), self.inventory, digest(self.inventory), self.evidence, *reversed(self.trust), **self.reference)

    def test_late_capture_failure_keeps_early_warning_outside_the_receipt(self):
        def change(b, i, left, right):
            if (b, i) != (0, 0):
                return
            execute = right.adapter.execute
            def stop(cmd):
                if cmd["entry"] == "sweep":
                    raise sqlite3.OperationalError("private-id")
                result = execute(cmd)
                if cmd["entry"] == "online":
                    result["reply"]["writer"] = "other"
                return result
            right.adapter.execute = stop
        data, ledger = self.capture(change)
        report = self.examine(data, ledger)["builders"][0]
        cell = report["cases"][0]
        self.assertEqual(1, report["cases_with_gaps"])
        self.assertEqual((2, 0, "indeterminate", []),
                         (cell["diagnostic_steps"], cell["checked_steps"], cell["verdict"], cell["differences"]))
        self.assertEqual([dict(step=1, entry="online", phase="none", field="reply.writer")],
                         cell["unverified_differences"])
        self.assertEqual(1, report["incomplete_with_unverified_differences"])
        self.assertEqual("indeterminate", replay(data[0][0]["bundle"], bindings(self.profile, 0, 0),
                                                 *self.trust)["verdict"])
        data[0][0]["prefix"][0]["reply"]["writer"] = "online"
        altered = self.examine(data, ledger)["builders"][0]["cases"][0]
        self.assertEqual(["unverified-evidence"], altered["gaps"])
        self.assertEqual([], altered["unverified_differences"])

    def test_distinct_runs_and_comparable_baselines(self):
        def change(b, i, left, right):
            if i in (8, 14) and b == 0:
                right.adapter.fault = "writer"
                host = right if i == 8 else left
                attest = host.attestation
                def swapped_roles():
                    host.events[-1].update(writer="other", reader="tx")
                    return attest()
                host.attestation = swapped_roles
            if i == 4:
                restore = right.restore
                def repeat(image):
                    restore(image)
                    right.run = "shared"
                right.restore = repeat
            if b == 1 and i == 9:
                left.adapter.fault = "writer"
        a, b = self.examine(*self.capture(change))["builders"]
        for item in (a, b):
            self.assertEqual("indeterminate", item["verdict"])
            self.assertIn("reused-run", item["cases"][4]["gaps"])
        self.assertIn("fee-boundary-unobserved", a["cases"][0]["gaps"])
        self.assertIn("legacy-disagreement", b["cases"][9]["gaps"])
        self.assertIn("unverified-evidence", a["cases"][8]["gaps"])
        self.assertEqual("divergent", a["cases"][8]["receipt_verdict"])
        self.assertTrue(a["cases"][8]["differences"])
        self.assertNotIn("legacy-disagreement", a["cases"][9]["gaps"])

    def test_incomplete_pairs_cannot_hide_reuse_or_differences(self):
        def change(b, i, left, right):
            if i == 7:
                left.adapter.path = left.adapter.path.with_name("shared-old")
                if b:
                    right.adapter.execute = unittest.mock.Mock(side_effect=OSError)
            if i == 1:
                execute = right.adapter.execute
                def leak(cmd):
                    execute(dict(cmd, cut="none"))
                    return dict(commit=bool(b), ack=False, reply=None)
                right.adapter.execute = leak
            if b:
                return
            if i == 2:
                right.adapter.fault = "duplicate"
                execute = right.adapter.execute
                right.adapter.execute = lambda cmd: dict(execute(cmd), reply=None)
            if i == 6:
                right.adapter.fault = "writer"
                right.attestation = lambda: {}
            if i == 3:
                left.adapter.fault = right.adapter.fault = "writer"
            if i == 4:
                right.tick = max(s["proof"]["completed"] for s in self.reference["reference"]["samples"])
            if i == 5:
                right.revision = left.revision
        report = self.examine(*self.capture(change))
        html = render(report)
        self.assertIn("Against frozen original", html)
        self.assertIn("Unverified difference", html)
        self.assertNotIn("private-id", html)
        a, b = report["builders"]
        for item in (a, b):
            self.assertIn("reused-store", item["cases"][7]["gaps"])
        cells = a["cases"]
        cut = b["cases"][1]
        self.assertEqual(("indeterminate", 0), (cut["verdict"], cut["checked_steps"]))
        self.assertTrue({"commit", "state.balance"} <= {d["field"] for d in cut["unverified_differences"]})
        self.assertIn("rollback-changed-state", cells[1]["gaps"])
        self.assertIn("state.balance", {d["field"] for d in cells[1]["unverified_differences"]})
        self.assertEqual((2, 0, []), tuple(cells[2][k] for k in ("diagnostic_steps", "checked_steps", "differences")))
        self.assertIn(("retry", "state.balance"), {(d["phase"], d["field"]) for d in cells[2]["unverified_differences"]})
        self.assertEqual(0, cells[6]["checked_steps"])
        self.assertEqual("reply.writer", cells[6]["unverified_differences"][0]["field"])
        self.assertEqual(("equivalent", "indeterminate"), (cells[3]["receipt_verdict"], cells[3]["verdict"]))
        self.assertEqual("reply.writer", cells[3]["reference_differences"][0]["field"])
        self.assertTrue(a["observed_differences"])
        self.assertIn("before-reference", cells[4]["gaps"])
        self.assertEqual(["host-mismatch"], cells[5]["gaps"])

    def test_unstable_readbacks_and_unexercised_controls(self):
        def change(b, i, left, right):
            if b == 0 and i == 5:
                original = right.adapter.readback
                def stale():
                    image = original()
                    if image["revision"]:
                        image["balance"] += 1
                    return image
                right.adapter.readback = stale
            if not b and i == 3:
                read = right.measured_read
                def unstable():
                    token, state = read()
                    if right.events:
                        state["revision"] += 1
                        right.measured_read = read
                    return token, state
                right.measured_read = unstable
            if b and i == 8:
                read = right.measured_read
                def cached():
                    token, image = read()
                    return ("stale" if right.events else token), image
                right.measured_read = cached
            if b and i == 16:
                reply = dict(status="ok", writer="none", sent=0, fee=0)
                left.adapter.execute = lambda cmd: dict(ack=True, commit=True, reply=reply)
            if i == 2:
                left.adapter.fault = "duplicate"
        a, b = self.examine(*self.capture(change))["builders"]
        for item, index in ((a, 3), (a, 5), (b, 8)):
            self.assertEqual(["incomplete-observation"], item["cases"][index]["gaps"])
        self.assertIn("unexercised-write", b["cases"][16]["gaps"])
        for item in (a, b):
            self.assertEqual(["legacy-disagreement", "unconfirmed-recovery"], item["cases"][2]["gaps"])
            self.assertEqual("divergent", item["cases"][2]["receipt_verdict"])
            self.assertEqual("indeterminate", item["cases"][2]["verdict"])

    def test_legacy_preflight_blocks_substitution_before_first_candidate(self):
        sample = deepcopy(self.reference["reference"])
        sample["samples"][0]["rows"][0]["state"]["paid"] += 1
        for pin in (self.reference["reference_pin"], digest(sample)):
            with self.assertRaises(ValueError):
                collect(self.profile, digest(self.profile), self.fail, self.judge, self.trust[1],
                        reference=sample, reference_pin=pin)

    def test_judge_failure_stops_collection(self):
        with patch.object(self.judge, "sign", side_effect=RuntimeError("unavailable")) as sign:
            with self.assertRaisesRegex(RuntimeError, "unavailable"):
                self.capture()
            sign.assert_called_once()

    def test_wrong_contract_and_aliased_stores(self):
        with self.assertRaises(ValueError):
            audit(self.profile, "0" * 64, self.inventory, digest(self.inventory),
                  self.evidence, *self.trust, **self.reference)

        def change(b, i, left, right):
            if i in (6, 7, 8):
                right.adapter.path = right.adapter.path.with_name(f"reused-{i}")
                if b and i != 6:
                    attest = right.attestation
                    def inconsistent():
                        if i == 7:
                            right.events[0]["reader"] = right.events[0]["writer"]
                        else:
                            right.rows[0]["before"]["balance"] += 1
                        return attest()
                    right.attestation = inconsistent
        for item in self.examine(*self.capture(change))["builders"]:
            for i in (6, 7, 8):
                self.assertIn("reused-store", item["cases"][i]["gaps"])
                self.assertEqual("indeterminate", item["cases"][i]["verdict"])

    def test_same_status_boundary_drift_and_missing_fee_contrast(self):
        def fault(b, i, left, right):
            if b == 0 and i == 14:
                original = right.adapter.execute
                def drift(cmd):
                    result = original(cmd)
                    if cmd["entry"] == "sweep":
                        result["reply"]["fee"] += 1
                    return result
                right.adapter.execute = drift
        a, b = self.examine(*self.capture(fault))["builders"]
        self.assertEqual(("divergent", "equivalent"), (a["verdict"], b["verdict"]))
        self.assertEqual([dict(step=3, entry="sweep", phase="none", field="reply.fee")],
                         a["cases"][14]["differences"])
        data = deepcopy(self.evidence)
        data[0][14] = None
        report = self.examine(data)
        self.assertIn("lost-bundle", report["builders"][0]["cases"][14]["gaps"])
        self.assertIn("isolation-unconfirmed", report["builders"][1]["cases"][0]["gaps"])
        self.assertEqual("indeterminate", report["builders"][1]["verdict"])
        self.assertIn("fee-boundary-unobserved", report["builders"][0]["cases"][0]["gaps"])

    def test_cli_and_private_error_handling(self):
        def invoke(*args):
            return subprocess.run([sys.executable, "-B", "-m", "lightyear_judge.settlement_compare",
                                   *args], capture_output=True, timeout=45)
        work = self.folder
        for name, value in (("contract", self.profile), ("inventory", self.inventory),
                            ("reference", self.reference["reference"]), ("evidence", self.evidence),
                            ("seed", dict(common=COMMON, builders=BUILDERS, seed=SEED))):
            (work / name).write_bytes(canonical(value))
        (work / "public").write_bytes(self.trust[0])
        (work / "monitor").write_bytes(self.trust[1])
        frozen = invoke("freeze", work / "seed")
        self.assertEqual(self.profile, json.loads(frozen.stdout))
        self.assertIn(digest(self.profile).encode(), frozen.stderr)
        paths = [work / k for k in ("contract", "reference", "inventory", "evidence", "public", "monitor")]
        result = invoke("audit", *paths, digest(self.profile), self.reference["reference_pin"], digest(self.inventory), "--html")
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn(b"Replacement 2", result.stdout)
        self.assertNotIn(b"private-id", result.stdout)
        (work / "inventory").write_bytes(b'{"a":"private-id","a":1}')
        denied = invoke("audit", *paths, digest(self.profile), self.reference["reference_pin"], digest(self.inventory))
        self.assertEqual((2, b""), (denied.returncode, denied.stdout))
        self.assertNotIn(b"private-id", denied.stderr)
        def change(b, i, left, right):
            if not b and not i:
                right.adapter.fault = "writer"
        evidence, pins = self.capture(change)
        (work / "inventory").write_bytes(canonical(pins))
        cell = self.evidence[0][0]["record"]
        public = deepcopy({key: cell[key] for key in ("plan", "legacy", "replacement")})
        public["replacement"][-1]["reply"]["fee"] += 1
        for code, verdict in ((1, "divergent"), (2, "indeterminate")):
            if code == 2:
                evidence[0][1] = None
                del public["replacement"][-1]["reply"]["fee"]
            (work / "preview").write_bytes(canonical(public))
            result = invoke("preview", work / "preview")
            self.assertEqual(code, result.returncode, result.stderr)
            self.assertEqual(verdict, json.loads(result.stdout)["verdict"])
            self.assertNotIn(b"private-id", result.stdout)
            (work / "evidence").write_bytes(canonical(evidence))
            result = invoke("audit", *paths, digest(self.profile), self.reference["reference_pin"], digest(pins))
            self.assertEqual(code, result.returncode, result.stderr)
            self.assertEqual(verdict, json.loads(result.stdout)["builders"][0]["verdict"])
