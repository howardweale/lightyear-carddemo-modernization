"""Synthetic applications, real process stops and an independent durable receiver."""
from contextlib import closing, contextmanager
from copy import deepcopy
import json
import os
from pathlib import Path
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from uuid import uuid4

from lightyear_common.settlement import canonical, digest
from lightyear_execution.effect_probe import probe
from lightyear_execution.settlement_process import ProcessWorker

FIXTURE = Path(__file__).resolve().with_name("prism_effect_fixture.py")
COMMAND = dict(id="wire7", cents=125, account="shop")
PLAN = dict(command=COMMAND, effect=dict(id="wire7", data=dict(cents=125, account="shop")),
            opening=digest([500, None]), posted=digest([375, "wire7"]),
            first=digest(dict(status="paid")), repeat=digest(dict(status="repeat")),
            builds={s: dict(binary=digest(s), decoder=digest("plain"), configuration=digest("db"))
                    for s in ("legacy", "target")})


def identifier():
    return uuid4().hex


@contextmanager
def connection(folder, *, create=False, writable=False):
    path = (folder / "state.db").as_uri()
    mode = "rwc" if create else "rw" if writable else "ro"
    with closing(sqlite3.connect(path + "?mode=" + mode, uri=True, timeout=0)) as db, db:
        yield db


class Station:
    def __init__(self, folder, side, fault):
        self.side, self.fault = side, fault
        self.local, self.remote = folder / "app", folder / "receiver"
        self.local.mkdir()
        self.remote.mkdir()
        self.a, self.b = identifier(), identifier()
        if fault == "alias":
            self.b = self.a
        self.reads = 0
        self.witnessed_cut_fault = False
        with connection(self.local, create=True) as db:
            if side == "legacy":
                db.execute("CREATE TABLE ledger (balance, last)")
                db.execute("INSERT INTO ledger VALUES (500,NULL)")
            else:
                db.execute("CREATE TABLE debits (id PRIMARY KEY, cents)")
        with connection(self.remote, create=True) as db:
            db.execute("CREATE TABLE deliveries (payload)")
            db.execute("CREATE TABLE payments (id,payload)")

    def stores(self):
        return self.a, self.b

    def local_read(self):
        with connection(self.local) as db:
            if self.side == "legacy":
                row = db.execute("SELECT balance,last FROM ledger").fetchone()
            else:
                row = db.execute("SELECT 500-coalesce(sum(cents),0), max(id) FROM debits").fetchone()
        return self.a, identifier(), digest(row)

    def remote_read(self):
        self.reads += 1
        if self.fault == "blind" and self.reads == 5:
            raise OSError("synthetic missing evidence")
        with connection(self.remote) as db:
            def events(table):
                cursor = db.execute("SELECT payload FROM " + table + " ORDER BY rowid LIMIT 65")
                return [json.loads(row[0]) for row in cursor]
            return self.b, identifier(), events("deliveries"), events("payments")

    def transaction_open(self):
        with connection(self.local, writable=True) as db:
            try:
                db.execute("BEGIN IMMEDIATE")
            except sqlite3.OperationalError as exc:
                if exc.sqlite_errorcode == sqlite3.SQLITE_BUSY:
                    if self.fault == "cut_exit":
                        self.child.stdin.write(b"exit\n")
                        self.child.stdin.flush()
                        if self.child.wait(timeout=15) != 4:
                            raise AssertionError("missing controlled self-exit")
                    if self.fault in ("cut_exit", "cut_tail"):
                        self.witnessed_cut_fault = True
                    return True
                raise
            db.rollback()
            return False

    def _args(self, role):
        exe = getattr(sys, "_base_executable", None) if os.name == "nt" else None
        return [exe or sys.executable, "-I", "-B", "-u", str(FIXTURE), role, self.fault]

    def start(self):
        writer = identifier()
        self.child = subprocess.Popen(self._args(self.side) + [writer], cwd=self.local,
                                      stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                      stderr=subprocess.DEVNULL)
        build = PLAN["builds"][self.side]
        worker = ProcessWorker(self.child, executable=build["binary"], decoder=build["decoder"],
                               configuration=build["configuration"], store=self.a,
                               process=identifier(), writer=writer)
        try:
            if (self.local / writer).read_text(encoding="ascii") != str(self.child.pid):
                raise AssertionError("the direct process must be the database writer")
        except BaseException:
            worker.terminate_and_wait()
            raise
        return worker

    def finish(self, worker):
        worker.child.stdin.close()
        worker.child.wait(timeout=15)
        if worker.child.stdout.read(1):
            raise ValueError("unexpected output")
        return True

    def deliver(self, message):
        subprocess.run(self._args("receive"), cwd=self.remote, input=canonical(message) + b"\n",
                       timeout=15, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def exercise(fault="", only_target=False):
    station = 0

    @contextmanager
    def provision(side):
        nonlocal station
        station += 1
        with tempfile.TemporaryDirectory() as path:
            mode = "" if only_target and side == "legacy" else fault
            if mode in ("cut_exit", "cut_tail") and station != 2:
                mode = ""
            controller = Station(Path(path).resolve(), side, mode)
            try:
                yield controller
            finally:
                if mode in ("cut_exit", "cut_tail") and not controller.witnessed_cut_fault:
                    raise AssertionError("test failed to reach the live transaction barrier")
    return probe(PLAN, digest(PLAN), provision)


class Recovery(unittest.TestCase):
    def test_interruptions_and_redelivery(self):
        report = exercise()
        self.assertEqual(report["status"], "matched", report)
        self.assertEqual(len(report["cases"]), 8)
        self.assertEqual(sum(c["forced"] for c in report["cases"]), 6)
        for case in report["cases"]:
            self.assertTrue(case["complete"])
            observations = case["observations"]
            self.assertEqual([o["applications"] for o in observations],
                             [0, 0, 1, 1, 1] if case["cut"] in ("control", "after_delivery")
                             else [0, 0, 0, 0, 1])
            if case["cut"] == "after_delivery":
                self.assertEqual(observations[-1]["attempts"], 2)
        self.assertNotIn("wire7", json.dumps(report))
        self.assertNotIn("shop", json.dumps(report))

    def test_correct_ledger_bad_receiver(self):
        for fault in ("double", "drop", "cent", "omit"):
            with self.subTest(fault=fault):
                report = exercise(fault, only_target=True)
                self.assertEqual(report["status"], "different", report)
                for case in report["cases"]:
                    fields = [field for _, field in case["differences"]]
                    self.assertNotIn("sender", fields)
                    self.assertEqual("receiver" in fields, case["side"] == "target")

    def test_correct_ledger_duplicate_only_on_redelivery(self):
        report = exercise("reapply", only_target=True)
        self.assertEqual(report["status"], "different")
        case = report["cases"][-1]
        self.assertEqual(case["cut"], "after_delivery")
        self.assertEqual(case["differences"], [["recovered", "receiver"]])
        self.assertEqual(case["observations"][-1]["applications"], 2)

    def test_suppressed_errors_still_block(self):
        @contextmanager
        def suppress(side):
            try:
                yield None
            except AttributeError:
                pass
        report = probe(PLAN, digest(PLAN), suppress)
        self.assertFalse(report["cases"][0]["complete"])
        self.assertEqual(report["status"], "indeterminate")

    def test_self_exit_and_trailing_byte_at_a_real_cut(self):
        for fault in ("cut_exit", "cut_tail"):
            with self.subTest(fault=fault):
                report = exercise(fault)
                self.assertEqual(report["status"], "indeterminate", report)
                control, interrupted = report["cases"]
                self.assertTrue(control["complete"])
                self.assertEqual(interrupted["cut"], "before_commit")
                self.assertFalse(interrupted["forced"])
                self.assertFalse(interrupted["complete"])
                self.assertEqual([o["point"] for o in interrupted["observations"]],
                                 ["baseline", "opened"])

    def test_missing_evidence_or_early_exit(self):
        for fault in ("early", "exit", "blind", "premature", "alias"):
            with self.subTest(fault=fault):
                report = exercise(fault)
                self.assertEqual(report["status"], "indeterminate", report)
                self.assertFalse(report["cases"][-1]["complete"])

    def test_preflight_before_launch(self):
        bad = deepcopy(PLAN)
        bad["effect"]["id"] = "other"
        with self.assertRaises(ValueError):
            probe(bad, digest(bad), self.fail)
        with self.assertRaises(ValueError):
            probe(PLAN, "0" * 64, self.fail)
