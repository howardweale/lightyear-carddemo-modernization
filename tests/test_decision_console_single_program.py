"""Hosted-only process controls. No operator program, private data or live authority."""
from contextlib import closing
from copy import deepcopy
import json
import os
from pathlib import Path
import sqlite3
import subprocess
import sys
import tempfile
import unittest
import uuid
from unittest.mock import Mock, patch

from lightyear_common.settlement import digest
from lightyear_control_tower.console import ConsoleService, provision
from lightyear_execution.settlement_process import ProcessWorker
from lightyear_judge.single_program import fingerprint, order, record_effort, run_once
from tests.test_decision_console_settlement import CTX, PLAN


# Public fixture code only. The two workers use independent layouts and update logic.
START = r"""
import json, sqlite3, sys
db = sqlite3.connect("ledger.db")
db.row_factory = sqlite3.Row
for line in sys.stdin.buffer:
    req = json.loads(line)
    op = req["op"]
    if op == "open":
        response = "ready"
    elif op == "stage":
        db.execute("begin immediate")
        cmd = req["command"]
        if set(cmd) != {"id", "amount", "entry"}:
            raise ValueError()
        reply = dict(status="ok", writer=cmd["entry"], fee=0, sent=0)
"""
END = r"""
        response = "staged"
    elif op == "commit":
        db.commit()
        response = "committed"
    elif op == "reply":
        response = reply
    print(json.dumps(dict(op=op, ticket=req["ticket"], value=response)), flush=True)
"""
OLD = START + r"""
        row = json.loads(db.execute("select image from state").fetchone()[0])
        if row["receipt"] == cmd["id"]:
            reply.update(status="replay", writer="none")
        else:
            row["revision"] += 1
            row["receipt"] = cmd["id"]
            if cmd["entry"] == "online":
                row["balance"] += cmd["amount"]
            elif cmd["entry"] == "dispute":
                row["frozen"] = cmd["amount"]
            else:
                gross = row["balance"] - row["frozen"]
                row["fee"] = gross // 200
                row["paid"] += gross - row["fee"]
                row.update(balance=row["frozen"], checkpoint=row["revision"])
                reply.update(fee=row["fee"], sent=gross-row["fee"])
            db.execute("update state set image=?", (json.dumps(row),))
""" + END
NEW = START + r"""
        before = db.execute("select * from ledger").fetchone()
        if before["receipt"] == cmd["id"]:
            reply.update(status="replay", writer="none")
        else:
            db.execute("update ledger set receipt=:id, revision=revision+1", cmd)
            if cmd["entry"] == "sweep":
                db.execute("update ledger set fee=(balance-frozen)/200, checkpoint=revision")
                db.execute("update ledger set paid=paid+balance-frozen-fee, balance=frozen")
                row = db.execute("select fee,paid from ledger").fetchone()
                reply.update(fee=row["fee"], sent=row["paid"]-before["paid"])
            elif cmd["entry"] == "online":
                db.execute("update ledger set balance=balance+:amount", cmd)
            else:
                db.execute("update ledger set frozen=:amount", cmd)
""" + END


class Controller:
    def __init__(self, directory, source, columnar):
        self.directory, self.binary = directory, source.encode()
        self.columnar = columnar
        self.query = "select * from ledger" if columnar else "select image from state"
        self.path = directory / "ledger.db"
        self.worker = None
        self.starts = 0

    def restore(self, initial):
        self.directory.mkdir()
        (self.directory / "worker.py").write_bytes(self.binary)
        with closing(sqlite3.connect(self.path)) as db, db:
            if self.columnar:
                db.execute("create table ledger(merchant,balance,frozen,fee,paid,revision,receipt,checkpoint)")
                db.execute("insert into ledger values(:merchant,:balance,:frozen,:fee,:paid,:revision,"
                           ":receipt,:checkpoint)", initial)
            else:
                db.execute("create table state(image)")
                db.execute("insert into state values (?)", (json.dumps(initial),))
        return self.directory.name

    def readback(self):
        with closing(sqlite3.connect(self.path)) as db:
            db.row_factory = sqlite3.Row
            row = db.execute(self.query).fetchone()
            image = dict(row) if self.columnar else json.loads(row[0])
            return self.directory.name, uuid.uuid4().hex, image

    def barrier(self, worker, phase):
        # Each synthetic database has only one permitted writer. Check its
        # reservation on a separate connection rather than trusting stdout.
        if worker is not self.worker or worker.child.poll() is not None:
            return False
        with closing(sqlite3.connect(self.path, timeout=0)) as probe:
            try:
                probe.execute("begin immediate")
            except sqlite3.OperationalError as exc:
                return phase == "staged" and exc.sqlite_errorcode == sqlite3.SQLITE_BUSY
            probe.rollback()
            return phase == "committed"

    def start(self):
        self.starts += 1
        exe = fingerprint((self.directory / "worker.py").read_bytes())
        env = {k: os.environ[k] for k in ("SYSTEMROOT", "SystemDrive", "WINDIR") if k in os.environ}
        child = subprocess.Popen([sys.executable, "-I", "-B", "-u", "worker.py"], env=env,
                                 cwd=self.directory, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                 stderr=subprocess.DEVNULL)
        self.worker = ProcessWorker(child, executable=exe, decoder=digest(self.query),
                                    configuration=CTX["configuration"], store=self.directory.name,
                                    process=f"pid-{child.pid}-{uuid.uuid4().hex}", writer=uuid.uuid4().hex)
        return self.worker

    def close(self):
        if self.worker and self.worker.phase != "closed":
            self.worker.terminate_and_wait()


class PilotMeasurements(unittest.TestCase):
    def test_original_denominator_with_regressions(self):
        from lightyear_execution.pilot_measurements import intcalc_progress
        def ledger(start, count):
            return dict(contract=digest("fixed"), faults={
                digest(k): digest(["witness", k]) if start <= k < start+count else None for k in range(424)})
        prior = ledger(0, 311)
        self.assertEqual(intcalc_progress(prior, digest(prior), prior)["shortfall"], 71)
        progress = intcalc_progress(prior, digest(prior), ledger(1, 382))
        self.assertEqual((progress["newly_detected"], progress["lost_detections"]), (72, 1))
        self.assertTrue(progress["floor_met"])
        self.assertFalse(progress["release_authorized"])
        changed = ledger(0, 382)
        changed["faults"][digest(424)] = changed["faults"].pop(digest(0))
        with self.assertRaises(ValueError):
            intcalc_progress(prior, digest(prior), changed)

    def test_read_only_inventory_and_missing_scheduled_writer(self):
        from lightyear_execution.pilot_measurements import workflow_gaps
        from tests.test_decision_console_settlement import schedule, SOURCES
        def assess(rows):
            return workflow_gaps(rows, SOURCES, PLAN["initial"], "s", {"s": ["owner", "balance"]})
        result = assess(schedule())
        self.assertEqual(result["entries"], ["dispute", "online", "sweep"])
        self.assertFalse(result["gaps"])
        self.assertNotIn("synthetic", json.dumps(result))
        self.assertIn("s/owner", assess([r for r in schedule() if r["id"] != "job"])["gaps"])
        with self.assertRaises(ValueError):
            workflow_gaps(schedule(), SOURCES, PLAN["initial"], "s", {"s": iter(["missing"])})

    def test_ungraded_arm_does_not_count_as_zero_misses(self):
        from lightyear_execution.pilot_measurements import paired_summary, ARMS
        conditions = digest("same workload, builder, budget and grader")
        design = dict(waves=1, conditions=conditions, critical=["fee", "dispatch"])
        rows = [dict(trial=digest(arm), arm=arm, wave=1, conditions=conditions,
                     assessed=["fee", "dispatch"], missed=[], declared=[], wrong_writes=0,
                     recovery_failures=0, first_pass=True, acceptable=True, bytes=100,
                     review_seconds=20, cost_cents=7) for arm in ARMS]
        rows[0].update(missed=["fee", "dispatch"], declared=["dispatch"], acceptable=False, first_pass=False)
        summary = paired_summary(design, digest(design), rows)["arms"]
        self.assertEqual(summary["neither"]["silent"], 1)
        self.assertIsNone(summary["neither"]["cost_per_acceptable_cents"])
        for change in (dict(assessed=["fee"]), dict(conditions=digest("changed")), dict(arm=ARMS[1])):
            with self.assertRaises(ValueError):
                paired_summary(design, digest(design), [dict(rows[0], **change)] + rows[1:])


class SingleProgram(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name).resolve()
        for role in ("judge", "observer"):
            auth = self.root / (role + ".json")
            provision(auth, "test-" + role, "test", "Synthetic")
            service = ConsoleService(self.root / role, auth)
            self.addCleanup(service.close)
            (self.root / (role + ".pem")).write_bytes(service.public_key)
            setattr(self, role, service)
        self.old = Controller(self.root / "original", OLD, False)
        self.new = Controller(self.root / "replacement", NEW, True)
        self.plan = deepcopy(PLAN)
        self.plan["steps"].insert(0, dict(self.plan["steps"][0], cut="before"))
        self.freeze()

    def freeze(self):
        bindings = dict(CTX, challenge=digest(self.plan), candidate=fingerprint(self.new.binary),
                        legacy_binary=fingerprint(self.old.binary), legacy_decoder=digest(self.old.query),
                        replacement_decoder=digest(self.new.query))
        self.order = order(bindings, self.judge.public_key, self.observer.public_key)
        self.pin = digest(self.order)

    def execute(self):
        return run_once(self.root, self.order, self.pin, self.plan, self.old, self.new,
                        self.judge, self.observer)

    def audit(self, result, *extra, refuse=False):
        cmd = [sys.executable, "-I", "-B", str(Path(__file__).resolve().parents[1] / "tools" / "prism_audit.py"),
               str(self.root / self.pin), str(self.root / "judge.pem"), str(self.root / "observer.pem"),
               "--order-sha256", self.pin, "--verifier-sha256", result["verifier"],
               "--receipt-sha256", result["receipt"], *extra]
        proc = subprocess.run(cmd, cwd=self.root, capture_output=True, timeout=90)
        if refuse:
            self.assertEqual(proc.returncode, 2)
            self.assertEqual(proc.stdout, b"")
            self.assertNotIn(str(self.root).encode(), proc.stderr)
        else:
            self.assertEqual(proc.returncode, 0, proc.stderr)
            recorded = json.loads(proc.stdout)
            self.assertEqual(recorded["verdict"], result["verdict"])
            self.assertEqual(recorded["receipt"], result["receipt"])
            self.assertFalse(recorded["release_authorized"])
            self.assertNotIn(b"merchant", proc.stdout)

    def test_both_commit_boundaries_and_independent_replay(self):
        result = self.execute()
        self.assertEqual(result["verdict"], "equivalent")
        self.assertEqual((self.old.starts, self.new.starts), (3, 3))
        folder = self.root / self.pin
        evidence = json.loads((folder / "bundle.json").read_bytes())["record"]
        for side in ("legacy", "replacement"):
            rows = evidence[side]
            self.assertEqual([row["state"]["revision"] for row in rows], [0, 1, 2, 3, 3])
            self.assertEqual([row["ack"] for row in rows], [False, True, True, False, True])
            self.assertEqual(rows[-1]["reply"]["status"], "replay")
            self.assertEqual(rows[-1]["state"]["paid"], 4179)
        self.audit(result)
        self.audit(result, "--order-sha256", self.pin, refuse=True)
        self.audit(dict(result, receipt="0"*64), refuse=True)
        with self.assertRaises(FileExistsError):
            self.execute()
        (folder / "prism.pyz").write_bytes(b"invalid")
        self.audit(result, refuse=True)

    def test_one_cent_difference_is_reproducible(self):
        self.new.binary = self.new.binary.replace(b"paid+balance-frozen-fee", b"paid+balance-frozen-fee+1")
        self.freeze()
        result = self.execute()
        self.assertEqual(result["verdict"], "divergent")
        receipt = json.loads((self.root / self.pin / "bundle.json").read_bytes())["receipt"]
        self.assertEqual(receipt["differences"], [[3, "state", "paid"],
                                                  [4, "before", "paid"], [4, "state", "paid"]])
        self.audit(result)

    def test_unobserved_transition_is_indeterminate(self):
        with patch.object(self.old, "readback", side_effect=OSError("missing")):
            result = self.execute()
        self.assertEqual(result["verdict"], "indeterminate")
        self.audit(result)
        effort = record_effort(self.root, self.pin, [dict(stage="custody", seconds=21),
                                                    dict(stage="replay", seconds=70)])
        self.assertEqual((effort["operator_seconds"], effort["manual_steps"]), (91, 2))
        self.assertEqual(effort["missing"], ["legacy witness"])
        with self.assertRaises(FileExistsError):
            record_effort(self.root, self.pin, [])

    def test_restart_must_preserve_the_interrupted_image(self):
        read = self.old.readback
        def change_after_restart():
            store, reader, image = read()
            if self.old.starts == 2:
                image["paid"] += 1
            return store, reader, image
        with patch.object(self.old, "readback", side_effect=change_after_restart):
            self.assertEqual(self.execute()["verdict"], "indeterminate")

    def test_worker_transport_failure_is_terminal(self):
        self.old.binary = b"import sys\nfor line in sys.stdin: print('invalid', flush=True)"
        self.freeze()
        self.assertEqual(self.execute()["verdict"], "indeterminate")
        self.assertEqual(self.old.starts, 1)

    def test_false_commit_signal_is_indeterminate(self):
        self.new.binary = self.new.binary.replace(b"db.commit()", b"pass")
        self.freeze()
        result = self.execute()
        self.assertEqual(result["verdict"], "indeterminate")
        self.audit(result)

    def test_early_reply_at_cut_invalidates_the_capture(self):
        self.new.binary = self.new.binary.replace(
            b", flush=True)", b""" + ('\\n' + json.dumps(reply) if op == 'commit' and cmd['entry'] == 'sweep' else ''), flush=True)""")
        self.freeze()
        self.assertEqual(self.execute()["verdict"], "indeterminate")
        self.assertEqual(self.new.starts, 2)

    def test_wrong_ticket_on_reply_is_indeterminate(self):
        self.new.binary = self.new.binary.replace(
            b'ticket=req["ticket"]', b'ticket="old" if op=="reply" else req["ticket"]')
        self.freeze()
        self.assertEqual(self.execute()["verdict"], "indeterminate")

    def test_nonzero_self_exit_does_not_prove_interruption(self):
        from lightyear_execution.settlement_process import _interrupt
        child = Mock(pid=123, _handle=1)
        child.wait.return_value = 23
        if os.name == "nt":
            with patch("_winapi.TerminateProcess"):
                self.assertFalse(_interrupt(child, 1))
        else:
            with patch("os.kill") as send, patch("os.waitpid", return_value=(123, 23 << 8)):
                self.assertFalse(_interrupt(child, 1))
                self.assertEqual(send.call_count, 1)

    def test_extra_retry_or_cut_refused_before_reservation(self):
        steps = deepcopy(self.plan["steps"])
        for extra in ([steps[-1]], [steps[1]], [dict(s, id="extra") for s in steps[:2]],
                      [dict(s, id="extra") for s in steps[-2:]]):
            self.plan["steps"] = steps + extra
            self.freeze()
            with self.assertRaises(ValueError):
                self.execute()
            self.assertFalse((self.root / self.pin).exists())
        self.assertEqual(self.old.starts + self.new.starts, 0)

    def test_replay_rejects_changed_completion_and_wrong_runtime(self):
        result = self.execute()
        folder = self.root / self.pin
        (folder / "complete.json").write_bytes(b"{}")
        self.audit(result, refuse=True)
        self.order["python"] = "0.0.0"
        self.pin = digest(self.order)
        with self.assertRaises(ValueError):
            self.execute()
        self.assertFalse((self.root / self.pin).exists())

    def test_incomplete_attempt_and_admission_guards(self):
        self.order["bindings"]["configuration"] = "0"*64
        with self.assertRaises(ValueError):
            self.execute()
        self.plan["steps"][1]["id"] = "changed"
        self.freeze()
        with self.assertRaises(ValueError):
            self.execute()
        self.assertEqual(self.old.starts + self.new.starts, 0)
        self.plan["steps"][1]["id"] = "p"
        self.freeze()
        with patch("lightyear_judge.single_program.verify", side_effect=OSError()):
            with self.assertRaises(OSError):
                self.execute()
        self.assertFalse((self.root / self.pin / "complete.json").exists())
        self.assertEqual(record_effort(self.root, self.pin, [])["missing"], ["bundle.json", "complete.json"])
        with self.assertRaises(FileExistsError):
            self.execute()
