"""Zero-model security regressions. Linux tests use real files, locks and signatures."""

import base64
import concurrent.futures
import contextlib
import json
import os
from pathlib import Path
import shutil
import tempfile
import threading
import time
import unittest
import uuid
from unittest.mock import MagicMock, patch

from lightyear_judge.policy import disclosure, project, fingerprint
from lightyear_judge.source_check import files_sha256, inventory
from lightyear_control_tower.decisions import canonical, digest, verify_envelope
from lightyear_control_tower.status_export import atomic_new
from lightyear_mainframe.zos_evidence import read_json


class PolicyTests(unittest.TestCase):
    def test_non_fixture_cannot_enable_fields(self):
        self.assertEqual("confidential", disclosure({}))
        self.assertEqual("confidential", disclosure({"fixture": False}))
        self.assertEqual("field", disclosure({"fixture": True}))
        for config in (
            {"fixture": "false"},
            {"disclosure_mode": "field"},
            {"disclosure_mode": "unknown"},
        ):
            with self.assertRaises(ValueError):
                disclosure(config)

    def test_deliberate_field_band_kind_encoding_collapses(self):
        for field in ("SECRET-ACCOUNT", "SECRET-BALANCE"):
            for kind in ("value-differs", "missing-record", "abend"):
                for count in ("1", "2-10", ">10"):
                    raw = [
                        {
                            "dataset": "STEP15/ACCTFILE",
                            "field": field,
                            "kind": kind,
                            "count_band": count,
                        }
                    ]
                    self.assertEqual(
                        [{"dataset": "STEP15/ACCTFILE", "kind": "differs"}],
                        project(raw * 3, "confidential"),
                    )
        with self.assertRaises(ValueError):
            project([{"dataset": "SECRET"}], "confidential")

    def test_fingerprint_assets_bwrap_and_whole_runtime(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            paths = [
                root / "src/lightyear_judge/test.py",
                root / "spec/mainframe/test.cpy",
                root / "bwrap",
                root / "runtime/bin/java",
                root / "runtime/lib/modules",
            ]
            for p in paths:
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_bytes(b"original")
            with patch(
                "lightyear_judge.policy.shutil.which",
                side_effect=lambda name: str(
                    root / ("bwrap" if name == "bwrap" else "runtime/bin/java")
                ),
            ):
                original = fingerprint(root / "src")
                for p in paths:
                    p.write_bytes(b"changed")
                    self.assertNotEqual(original, fingerprint(root / "src"), p)
                    p.write_bytes(b"original")


@unittest.skipUnless(os.name == "posix", "Real Linux process locks required")
class ServiceTests(unittest.TestCase):
    def setUp(self):
        from lightyear_judge import service

        self.service = service
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.base = Path(self.tmp.name).resolve()
        self.eval = self.base / "evaluation"
        self.eval.mkdir()
        (self.eval / "input").write_bytes(b"protected-value-82746")
        self.tower = self.base / "tower"
        self.tower.mkdir()
        source = self.base / "source"
        source.mkdir()
        (source / "program.cob").write_bytes(b"synthetic")
        statement = self.base / "statement.json"
        statement.write_bytes(canonical({
            "schema": "source-use-statement/1", "builder": "Synthetic builder",
            "used": inventory(source), "left_out": {},
        }))
        self.source_check = {"source": str(source), "statement": str(statement),
                             "approved_sha256": files_sha256(inventory(source))}
        for name, value in (
            ("require_isolation", None),
            ("require_trusted_installation", None),
            ("implementation", {"test": "a" * 64}),
            ("require_self_test", None),
            ("require_own_path", None),
        ):
            p = patch.object(service, name, return_value=value)
            p.start()
            self.addCleanup(p.stop)
        p = patch(
            "lightyear_judge.ledger.ledger_directory", return_value=self.base / "ledger"
        )
        p.start()
        self.addCleanup(p.stop)

    def judge(self, name="task", **extra):
        root = self.base / name
        config = dict(
            task_id=name,
            evaluation=str(self.eval),
            agent_uid=65534,
            exports=str(self.tower / (name + "-exports")),
            tower_workspace=str(self.tower),
            public_task={},
            source_check=self.source_check,
            **extra,
        )
        self.service.initialize(root, config)
        j = self.service.Judge(root, task=name)
        self.addCleanup(j.close)
        return j

    def reserve(self, j, status="equipment-failure"):
        attempt = "attempt-" + uuid.uuid4().hex
        reservation = j.ledger.reserve(j.config["content_sha256"], attempt)
        from lightyear_toolkit.workspace import sha

        artifact = j.root / "artifacts" / (attempt + ".jar")
        artifact.parent.mkdir(exist_ok=True)
        artifact.write_bytes(b"PKsynthetic")
        accepted = j.append(
            "accepted",
            attempt_id=attempt,
            attempt_number=len(j.accepted()) + 1,
            request_id=str(uuid.uuid4()),
            artifact_sha256=sha(artifact.read_bytes()),
            inventory_reservation=reservation,
        )
        j.finish(accepted, "indeterminate", [], [], status)
        return attempt

    def test_new_task_and_concurrent_reservations_share_budget(self):
        one = self.judge()
        two = self.judge("other", submissions=100, attempt_slots=100)

        def reserve(n):
            try:
                (one if n % 2 else two).ledger.reserve("f" * 64, str(n))
                return True
            except ValueError:
                return False

        with concurrent.futures.ThreadPoolExecutor(max_workers=12) as pool:
            self.assertEqual(5, sum(pool.map(reserve, range(30))))
        self.assertEqual(0, one.budget()["submissions_left"])
        self.assertEqual(0, two.budget()["submissions_left"])
        self.assertEqual(0, self.judge("third").budget()["submissions_left"])

    def test_two_processes_cannot_overbook_inventory(self):
        import subprocess
        import sys

        j = self.judge()
        code = """from pathlib import Path
import sys
from lightyear_judge.ledger import Ledger
ledger = Ledger(sys.argv[2], 100, directory=Path(sys.argv[1]))
for i in range(5):
    try:
        ledger.reserve('a' * 64, sys.argv[3] + str(i))
        print('accepted', flush=True)
    except ValueError:
        print('refused', flush=True)
"""
        args = [
            sys.executable,
            "-c",
            code,
            str(self.base / "ledger"),
            j.config["evaluation_inventory_sha256"],
        ]
        processes = [
            subprocess.Popen(
                args + [str(n)], stdout=subprocess.PIPE, stderr=subprocess.PIPE
            )
            for n in range(2)
        ]
        accepted = 0
        for process in processes:
            out, err = process.communicate(timeout=15)
            self.assertEqual(0, process.returncode, err)
            accepted += out.count(b"accepted")
        self.assertEqual(5, accepted)
        self.assertEqual((5, 5), j.ledger.budget())

    def test_async_pending_idempotency_confidential_receipts(self):
        j = self.judge()
        gate = threading.Event()
        self.addCleanup(gate.set)

        def worker(*args, **kwargs):
            gate.wait(5)
            attempt = args[0][-1]
            atomic_new(
                j.root / "worker-results" / (attempt + ".json"),
                j.signer.sign(
                    dict(
                        task=j.config["content_sha256"],
                        attempt_id=attempt,
                        verdict="divergent",
                        runs=[],
                        diagnostics=[
                            dict(
                                dataset="STEP15/ACCTFILE",
                                field="SECRET",
                                kind="value-differs",
                                count_band=">10",
                            )
                        ],
                    )
                ),
            )

        with patch.object(self.service.subprocess, "run", side_effect=worker):
            args = dict(
                request_id=str(uuid.uuid4()),
                artifact=base64.b64encode(b"PKjar").decode(),
            )
            result = j.invoke("submit_candidate", args)
            self.assertTrue(result["ok"], result)
            attempt = result["attempt_id"]
            self.assertEqual(
                "pending", j.invoke("get_verdict", {"attempt_id": attempt})["verdict"]
            )
            self.assertEqual(4, j.invoke("get_budget", {})["submissions_left"])
            self.assertEqual(attempt, j.invoke("submit_candidate", args)["attempt_id"])
            self.assertFalse(
                j.invoke(
                    "submit_candidate",
                    {**args, "artifact": base64.b64encode(b"PKother").decode()},
                )["ok"]
            )
            gate.set()
            j.pool.shutdown(wait=True)
        public = j.invoke("get_receipt", {"attempt_id": attempt})["receipt"]
        self.assertTrue(verify_envelope(public, j.signer.public))
        self.assertNotIn("SECRET", json.dumps(public))
        self.assertNotIn("evidence_sha256", public)
        self.assertEqual(
            [{"dataset": "STEP15/ACCTFILE", "kind": "differs"}], public["diagnostics"]
        )
        self.assertFalse(
            j.invoke(
                "propose_normalization",
                dict(attempt_id=attempt, dataset="STEP15/ACCTFILE", field="SECRET"),
            )["ok"]
        )

    def test_a_task_keeps_its_own_copy_of_the_test_files(self):
        j = self.judge()
        own = Path(j.config["evaluation"])
        self.assertEqual(j.root / "evaluation", own)
        (self.eval / "input").write_bytes(b"replaced by mistake")
        self.assertEqual(b"protected-value-82746", (own / "input").read_bytes())
        self.assertEqual(j.config["evaluation_inventory"], self.service.inventory(own))
        (own / "input").write_bytes(b"changed inside the task")
        with patch.object(self.service.subprocess, "run") as worker:
            sent = j.invoke("submit_candidate", dict(
                request_id=str(uuid.uuid4()), artifact=base64.b64encode(b"PKjar").decode()))
        self.assertFalse(sent["ok"])
        worker.assert_not_called()
        self.assertEqual(5, j.budget()["submissions_left"])

        real = self.service.shutil.copytree

        def altered(source, target):
            real(source, target)
            (target / "input").write_bytes(b"changed on the way")

        with patch.object(self.service.shutil, "copytree", altered):
            with self.assertRaisesRegex(ValueError, "changed-while-copied"):
                self.judge("second")
        self.assertFalse((self.base / "second/task.json").exists())

    def test_a_failed_self_test_stops_a_new_task_and_a_submission(self):
        j = self.judge()
        self.service.require_self_test.assert_called_once_with()
        with (patch.object(self.service, "require_self_test", side_effect=ValueError("self-test-failed")),
              patch.object(self.service.subprocess, "run") as worker):
            with self.assertRaisesRegex(ValueError, "self-test-failed"):
                self.judge("second")
            sent = j.invoke("submit_candidate", dict(
                request_id=str(uuid.uuid4()), artifact=base64.b64encode(b"PKjar").decode()))
        self.assertFalse((self.base / "second").exists())
        self.assertFalse(sent["ok"])
        worker.assert_not_called()
        self.assertEqual([], j.accepted())
        self.assertFalse((j.root / "artifacts").exists())
        self.assertEqual(5, j.budget()["submissions_left"])

    def test_the_machine_is_checked_before_the_self_test_starts(self):
        def no_java(folder, user):
            if folder == self.eval:
                raise ValueError("sandbox-runtime-unavailable")

        with patch.object(self.service, "require_isolation", side_effect=no_java):
            with self.assertRaisesRegex(ValueError, "sandbox-runtime-unavailable"):
                self.judge()
        self.service.require_trusted_installation.assert_not_called()
        with patch.object(self.service, "require_trusted_installation",
                          side_effect=ValueError("installation-writable")):
            with self.assertRaisesRegex(ValueError, "installation-writable"):
                self.judge()
        with patch.object(self.service, "require_own_path",
                          side_effect=ValueError("python-path-outside-installation")):
            with self.assertRaisesRegex(ValueError, "python-path-outside-installation"):
                self.judge()
        self.service.require_self_test.assert_not_called()
        self.assertFalse((self.base / "task").exists())

    def test_losing_the_last_shared_attempt_leaves_no_program_behind(self):
        j = self.judge(submissions=1, attempt_slots=1)
        other = self.judge("other", submissions=1, attempt_slots=1)
        with (patch.object(self.service, "require_self_test",
                           side_effect=lambda: other.ledger.reserve("f" * 64, "other")),
              patch.object(self.service.subprocess, "run") as worker):
            sent = j.invoke("submit_candidate", dict(
                request_id=str(uuid.uuid4()), artifact=base64.b64encode(b"PKjar").decode()))
        self.assertFalse(sent["ok"])
        worker.assert_not_called()
        self.assertEqual([], j.accepted())
        self.assertEqual([], list((j.root / "artifacts").iterdir()))

    def test_the_grader_never_loads_code_from_the_working_folder(self):
        import sys

        j = self.judge()
        with (patch.dict(os.environ, PYTHONPATH=":.:src:/home/builder"),
              patch.object(self.service.subprocess, "run") as worker):
            sent = j.invoke("submit_candidate", dict(
                request_id=str(uuid.uuid4()), artifact=base64.b64encode(b"PKjar").decode()))
            j.pool.shutdown(wait=True)
        self.assertTrue(sent["ok"], sent)
        self.assertEqual([sys.executable, "-P", "-m", "lightyear_judge.worker"],
                         worker.call_args.args[0][:4])
        self.assertEqual(str(Path(self.service.__file__).resolve().parents[1]),
                         worker.call_args.kwargs["env"]["PYTHONPATH"])

    def sealed(self, name="sealed", **extra):
        private = patch("lightyear_judge.sealed.require_isolation")
        private.start()
        self.addCleanup(private.stop)
        return self.judge(name, sealed=True, **extra)

    def test_a_sealed_task_has_one_try_no_service_and_little_to_say(self):
        from lightyear_judge import cli, sealed

        j = self.sealed()
        self.assertIs(True, j.config["sealed"])
        self.assertEqual(1, j.budget()["submissions_left"])

        def worker(args, **kwargs):
            atomic_new(j.root / "worker-results" / (args[-1] + ".json"), j.signer.sign(dict(
                task=j.config["content_sha256"], attempt_id=args[-1], verdict="divergent",
                runs=[], diagnostics=[dict(dataset="STEP15/ACCTFILE", field="SECRET",
                                           kind="value-differs", count_band=">10")])))

        with patch.object(self.service.subprocess, "run", side_effect=worker):
            receipt = sealed.grade(j, b"PKjar")
        self.assertTrue(verify_envelope(receipt, j.signer.public))
        self.assertEqual("divergent", receipt["verdict"])
        self.assertEqual([{"dataset": "STEP15/ACCTFILE", "kind": "differs"}], receipt["diagnostics"])
        with self.assertRaisesRegex(ValueError, "sealed-tests-already-used"):
            sealed.grade(j, b"PKjar")
        j.close()
        with patch.object(sealed, "require_isolation", side_effect=ValueError("opened-up")) as private:
            with self.assertRaisesRegex(ValueError, "opened-up"):
                self.service.Judge(j.root, task="sealed")
        private.assert_called_once_with(self.base, 65534)
        moved = self.base / "elsewhere/sealed"  # Its results would still go to the old place.
        shutil.copytree(j.root, moved)
        with self.assertRaisesRegex(ValueError, "sealed-results-must-stay-private"):
            self.service.Judge(moved, task="sealed")
        with patch.object(cli, "create_server") as server:
            with self.assertRaisesRegex(ValueError, "sealed-task-is-never-served"):
                cli.main(["serve", "--data-root", str(j.root), "--task", "sealed"])
        server.assert_not_called()

    def test_only_a_sealed_match_ends_without_an_error_code(self):
        from lightyear_judge import cli, sealed

        program = self.base / "program.jar"
        program.write_bytes(b"PKjar")
        command = ["grade", "--data-root", "unused", "--task", "sealed", "--program", str(program)]
        for verdict, code in (("equivalent", 0), ("divergent", 1), ("indeterminate", 1)):
            with (self.subTest(verdict=verdict), patch.object(cli, "Judge") as judge,
                  patch.object(sealed, "grade", return_value={"verdict": verdict}) as grade,
                  patch("builtins.print")):
                self.assertEqual(code, cli.main(command))
                grade.assert_called_once_with(judge.return_value, b"PKjar")
                judge.return_value.close.assert_called_once_with()
        with self.assertRaisesRegex(ValueError, "task-not-sealed"):
            sealed.grade(self.judge(), b"PKjar")

    def test_a_sealed_task_refuses_settings_that_would_weaken_it(self):
        from lightyear_judge import sealed

        private = self.base / "private"
        good = dict(sealed=True, agent_uid=65534, exports=str(private / "results/exports"),
                    tower_workspace=str(private / "results"))
        with patch.object(sealed, "require_isolation") as isolated:
            self.assertEqual({**good, "submissions": 1, "attempt_slots": 1},
                             sealed.settings(good, private / "session"))
            isolated.assert_called_once_with(private, 65534)
            for change, reason in (
                (dict(sealed="yes"), "sealed-must-be-true-or-false"),
                (dict(fixture=True), "sealed-test-cannot-use-practice-mode"),
                (dict(submissions=2), "sealed-test-has-one-try"),
                (dict(attempt_slots=5), "sealed-test-has-one-try"),
                (dict(exports=str(self.base / "tower/exports")), "sealed-results-must-stay-private"),
                (dict(tower_workspace=str(private / "..")), "sealed-results-must-stay-private"),
            ):
                with self.subTest(change=change), self.assertRaisesRegex(ValueError, reason):
                    sealed.settings({**good, **change}, private / "session")
            with contextlib.chdir(self.base):  # Grading may start in another folder.
                short = {**good, "exports": "private/results/exports"}
                self.assertEqual(good["exports"],
                                 sealed.settings(short, private / "session")["exports"])
        with self.assertRaisesRegex(ValueError, "sealed-must-be-true-or-false"):
            self.judge(sealed="yes")
        self.assertFalse((self.base / "task").exists())

    def test_a_sealed_task_needs_test_files_nobody_has_used(self):
        from lightyear_judge import sealed

        use, two, three = {}, {"new_limit": 2}, {"new_limit": 3}
        for first_limit, events, allowed in (
            (1, [], True), (1, [use], False), (5, [], False), (5, [use] * 4, False),
            (1, [use, two], True),  # A person approved one more try after an equipment failure.
            (1, [use, two, use], False), (1, [use, two, use, three], True),
            (1, [two, use], False), (1, [use, three], False), (1, [use, three, use], False),
        ):
            ledger = MagicMock()
            ledger.read.return_value = ({"attempt_slots": first_limit}, events)
            with self.subTest(first_limit=first_limit, events=events):
                if allowed:
                    sealed.require_unused(ledger)
                else:
                    with self.assertRaisesRegex(ValueError, "sealed-tests-already-used"):
                        sealed.require_unused(ledger)
        self.judge()
        with self.assertRaisesRegex(ValueError, "sealed-tests-already-used"):
            self.sealed()
        self.assertFalse((self.base / "sealed").exists())

    def test_a_refused_sealed_task_leaves_the_number_of_tries_alone(self):
        (self.base / "taken").mkdir()
        with self.assertRaises(FileExistsError):
            self.sealed("taken")
        with self.assertRaisesRegex(ValueError, "requires-confidential-mode"):
            self.sealed(disclosure_mode="field")
        self.assertFalse((self.base / "sealed").exists())
        self.assertFalse((self.base / "ledger").exists())
        self.assertEqual(5, self.judge().budget()["submissions_left"])

    def test_a_sealed_task_looks_again_before_it_grades(self):
        from lightyear_judge import sealed

        j = self.sealed()
        other = self.judge("other")  # It shares the files, and their one try.
        other.ledger.reserve("f" * 64, "other")
        with patch.object(self.service.subprocess, "run") as worker:
            with self.assertRaisesRegex(ValueError, "sealed-tests-already-used"):
                sealed.grade(j, b"PKjar")
        worker.assert_not_called()
        self.assertEqual([], j.accepted())

    def test_a_result_from_other_test_files_gives_no_verdict(self):
        """The copy that was graded must match the task's list, here and in replay."""
        from lightyear_toolkit.workspace import sha

        j = self.judge()
        arrival = j.root / "arrivals/arrival-one"
        run = arrival / "runs/run-001"
        (run / "candidate").mkdir(parents=True)
        listed = j.config["evaluation_inventory"]
        other = {**listed, "input": "0" * 64}
        jar = b"PKjar"
        (run / "candidate/execution.json").write_bytes(canonical({"jar_sha256": sha(jar)}))

        def copied(files):
            (arrival / "manifest.json").write_bytes(canonical({"files": [
                {"path": name, "sha256": value} for name, value in files.items()]}))

        def worker(*args, **kwargs):
            attempt = args[0][-1]
            atomic_new(j.root / "worker-results" / (attempt + ".json"), j.signer.sign(dict(
                task=j.config["content_sha256"], attempt_id=attempt, verdict="equivalent",
                runs=[{"path": str(run)}], diagnostics=[])))

        def grade(files):
            copied(files)
            with (patch.object(self.service.subprocess, "run", side_effect=worker),
                  patch.object(j.pool, "submit", side_effect=lambda call, *args: call(*args))):
                sent = j.invoke("submit_candidate", dict(
                    request_id=str(uuid.uuid4()), artifact=base64.b64encode(jar).decode()))
            self.assertTrue(sent["ok"], sent)
            receipt = j.receipt(sent["attempt_id"])
            return receipt["status"], receipt["verdict"]

        self.assertEqual(("completed", "equivalent"), grade(listed))
        self.assertEqual(("equipment-failure", "indeterminate"), grade(other))
        with (patch.object(self.service, "replay_intcalc"),
              patch.object(self.service, "summarize", return_value=("equivalent", []))):
            copied(listed)
            again = (j.root, j.signer.public, j.events[-1]["content_sha256"])
            self.assertEqual("verified", self.service.replay(*again)["status"])
            copied(other)
            with self.assertRaisesRegex(ValueError, "not-the-approved"):
                self.service.replay(*again)

    def test_invalid_and_unauthenticated_flood_is_bounded(self):
        from lightyear_judge.http import create_server
        import http.client

        j = self.judge()
        before = len(j.events)
        for _ in range(3000):
            j.invoke("bogus", {})
            j.ingress("unauthorized")
        self.assertEqual(before, len(j.events))
        self.assertEqual({"invalid", "unauthorized"}, set(j.ingress_counts))
        server = create_server(j)
        thread = threading.Thread(target=server.serve_forever)
        thread.start()
        try:
            client = http.client.HTTPConnection("127.0.0.1", server.server_port)
            client.request(
                "POST",
                "/get_budget",
                body="{}",
                headers={"Authorization": "Bearer " + j.token},
            )
            self.assertEqual(429, client.getresponse().status)
            client.close()
            client = http.client.HTTPConnection("127.0.0.1", server.server_port)
            client.request(
                "POST", "/get_budget", body="{}", headers={"Authorization": "\xff"}
            )
            self.assertEqual(401, client.getresponse().status)
            client.close()
        finally:
            server.shutdown()
            server.server_close()
            thread.join()
        j.flush_ingress(force=True)
        self.assertEqual(before + 1, len(j.events))

    def console(self, scope):
        from lightyear_control_tower.console import ConsoleService, provision

        authority = self.base / "console/authority.json"
        credential = provision(authority, scope, "howard", "Howard").read_text().strip()
        console = ConsoleService(self.tower, authority)
        self.addCleanup(console.close)
        console.grant_roles(
            "howard", ["operator", "campaign-authorizer"], reason="Test fixture"
        )
        return console, console.login(credential)["token"]

    def decide(self, console, token, attempt, outcome):
        item = console.review(token, "review-" + attempt)
        e = console.decide(
            token,
            dict(
                item_id=item["id"],
                bound=item["bound"],
                outcome=outcome,
                reason="Investigated synthetic interruption",
                previous_decision_sha256=None,
                request_id=str(uuid.uuid4()),
            ),
        )
        proof = console.proof(token, e["content_sha256"])
        return proof, proof["journal"]["journal_head_sha256"]

    def test_tower_continue_void_are_receipt_bound_and_consume_attempts(self):
        from lightyear_judge.review import queue_decision

        console, token = self.console("task")
        j = self.judge(tower_public_key=console.public_key.decode())
        for outcome in ("continue", "void"):
            attempt = self.reserve(j)
            self.assertTrue(j.unresolved())
            proof, head = self.decide(console, token, attempt, outcome)
            with self.assertRaises(ValueError):
                queue_decision(j.root, attempt, proof, "0" * 64)
            queue_decision(j.root, attempt, proof, head)
            j.consume_decisions()
            self.assertFalse(j.unresolved())
            self.assertEqual("equipment-failure", j.receipt(attempt)["status"])
        self.assertEqual(3, j.budget()["submissions_left"])
        other = self.reserve(j)
        with self.assertRaises(ValueError):
            queue_decision(j.root, other, proof, head)
        replay = self.service.replay(
            j.root, j.signer.public, j.events[-1]["content_sha256"]
        )
        self.assertEqual(3, replay["attempts"])

    def test_only_signed_tower_grant_can_raise_cumulative_budget(self):
        from lightyear_judge.review import inventory_budget

        console, token = self.console("task")
        j = self.judge(tower_public_key=console.public_key.decode())
        self.reserve(j)
        requested = inventory_budget(j.root, 7)
        item = console.review(token, requested["request_id"])
        event = console.decide(
            token,
            dict(
                item_id=item["id"],
                bound=item["bound"],
                outcome="approved",
                reason="Explicit synthetic grant",
                previous_decision_sha256=None,
                request_id=str(uuid.uuid4()),
            ),
        )
        proof = console.proof(token, event["content_sha256"])
        head = proof["journal"]["journal_head_sha256"]
        with self.assertRaises(ValueError):
            inventory_budget(j.root, 8, proof=proof, expected_head=head)
        with self.assertRaises(ValueError):
            inventory_budget(j.root, 7, proof=proof)
        inventory_budget(j.root, 7, proof=proof, expected_head=head)
        self.assertEqual((7, 1), j.ledger.budget())
        self.assertEqual(
            4, j.budget()["submissions_left"], "Task's original limit remains"
        )
        with self.assertRaises(ValueError):
            inventory_budget(j.root, 7, proof=proof, expected_head=head)
        fresh = self.judge("fresh", attempt_slots=100, submissions=100)
        self.assertEqual(6, fresh.budget()["submissions_left"])

    def test_restart_consumes_interruption_and_preserves_pending_review(self):
        j = self.judge()
        attempt = "attempt-" + uuid.uuid4().hex
        reservation = j.ledger.reserve(j.config["content_sha256"], attempt)
        j.append(
            "accepted",
            attempt_id=attempt,
            attempt_number=1,
            request_id=str(uuid.uuid4()),
            artifact_sha256="a" * 64,
            inventory_reservation=reservation,
        )
        j.close()
        restarted = self.service.Judge(j.root, task="task")
        self.addCleanup(restarted.close)
        self.assertEqual("interrupted", restarted.receipt(attempt)["status"])
        self.assertEqual(4, restarted.budget()["submissions_left"])
        self.assertTrue(restarted.unresolved())
        self.assertTrue(
            (
                self.tower
                / "work/control-tower/requests/task"
                / ("review-" + attempt + ".json")
            ).exists()
        )

    def test_completed_receipt_cannot_be_operator_voided(self):
        from lightyear_judge.review import queue_decision

        console, token = self.console("task")
        j = self.judge(tower_public_key=console.public_key.decode())
        attempt = self.reserve(j)
        proof, head = self.decide(console, token, attempt, "void")
        receipt = j.receipt(attempt)
        body = {
            k: v for k, v in receipt.items() if k not in {"signature", "content_sha256"}
        }
        body["status"] = "completed"
        (j.root / "receipts" / (attempt + ".json")).write_bytes(
            canonical(j.signer.sign(body))
        )
        with self.assertRaises(ValueError):
            queue_decision(j.root, attempt, proof, head)

    def test_unknown_receipt_is_rejected_before_filesystem_read(self):
        j = self.judge()
        with patch.object(self.service, "read_json") as read:
            with self.assertRaisesRegex(ValueError, "attempt-unavailable"):
                j.public_receipt("../../secret")
            read.assert_not_called()

    def test_runtime_change_refused_before_reservation(self):
        j = self.judge()
        with patch.object(
            self.service, "implementation", return_value={"changed": True}
        ):
            self.assertFalse(
                j.invoke(
                    "submit_candidate",
                    dict(request_id=str(uuid.uuid4()), artifact="UEtqYXI="),
                )["ok"]
            )
        self.assertEqual(5, j.budget()["submissions_left"])


if __name__ == "__main__":
    unittest.main()
