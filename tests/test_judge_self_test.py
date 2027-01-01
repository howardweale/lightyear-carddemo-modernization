"""The judge's self-test passes on a sound judge and names what is wrong with a broken one."""

import contextlib
from io import StringIO
import json
import os
from pathlib import Path
import shutil
from subprocess import CompletedProcess, TimeoutExpired
import sys
import tempfile
import unittest
from unittest.mock import patch

from lightyear_judge import cli, evaluation, self_test
from lightyear_mainframe import records, zos_bridge


class SelfTestTests(unittest.TestCase):
    def setUp(self):
        # Every judge machine has Java, and the grader records its hash. Any file will do here.
        java = patch("shutil.which", return_value=sys.executable)
        java.start()
        self.addCleanup(java.stop)

    def check(self):
        with tempfile.TemporaryDirectory() as folder:
            return self_test.check(folder)

    def test_a_sound_judge_gets_every_answer_right(self):
        before = evaluation.run, evaluation.evidence.ARRIVALS
        self.assertEqual((len(self_test.CASES), []), self.check())
        self.assertEqual(before, (evaluation.run, evaluation.evidence.ARRIVALS))

    def test_the_handwritten_records_are_well_formed(self):
        for letter, code in self_test.EBCDIC.items():
            self.assertEqual(letter, bytes([code]).decode("cp037"))
        for record, length in (
            (self_test.account("00000000101", "-78.90"), 300),
            (self_test.transaction("2022071800000001", "15.43"), 350),
        ):
            self.assertEqual(length, len(self_test.mainframe(record)))
            self.assertEqual(self_test.plain(record),
                             self_test.mainframe(record).decode("cp037") + "\n")
        self.assertEqual(b"\xf7\xf8\xf9\xd0", self_test.mainframe([self_test.amount("-78.90", 4)]))
        self.assertEqual("789}\n", self_test.plain([self_test.amount("-78.90", 4)]))
        self.assertEqual(b"\xf1\xf5\xf4\xc3", self_test.mainframe([self_test.amount("15.43", 4)]))

    def test_each_broken_judge_is_caught_by_the_right_cases(self):
        read = records._number

        def reading(change):
            """Misread every amount on both sides in the same way."""
            def number(*args):
                result = read(*args)
                return {**result, "value": change(result["value"])}
            return patch.object(records, "_number", number)

        same = dict(added=0, deleted=0, changed=0, before_records=2, after_records=2,
                    fields=[], identical=True)
        for broken, expected in (
            (patch.object(zos_bridge, "compare_records", return_value=same),
             {"one cent", "wrong sign", "missing record", "extra record"}),
            (reading(lambda value: value.lstrip("-")), {"wrong sign", "reading"}),
            # Both sides are wrong by the same factor, so every verdict still looks right.
            (reading(lambda value: value.replace(".", "")), {"reading"}),
            (patch.object(evaluation, "replay"),
             {"changed program output", "changed mainframe record", "changed verdict"}),
            (patch.object(evaluation, "intake", side_effect=OSError("disk fault")),
             set(self_test.CASES)),
        ):
            with self.subTest(expected=expected), broken:
                self.assertEqual(expected, {row.split(":")[0] for row in self.check()[1]})

    def test_a_right_verdict_with_the_wrong_evidence_is_caught(self):
        evaluate = evaluation.evaluate

        def no_evidence(*args, **more):
            return (*evaluate(*args, **more)[:2], [])

        def other_program(root, delivery, jar, signer, **more):
            return evaluate(root, delivery, Path(__file__), signer, **more)

        def other_files(root, delivery, jar, signer, **more):
            """Change an interest rate, which these prepared answers don't depend on."""
            copy = root / "other"
            shutil.copytree(delivery, copy)
            rates = next(copy.rglob("before/DISCGRP.bin"))
            old, new = (self_test.mainframe([self_test.amount(rate, 6)])
                        for rate in ("15.00", "16.00"))
            self.assertEqual(1, rates.read_bytes().count(old))
            rates.write_bytes(rates.read_bytes().replace(old, new))
            return evaluate(root, copy, jar, signer, **more)

        for broken, problem in ((no_evidence, "the saved evidence is missing"),
                                (other_program, "the saved evidence is about another program"),
                                (other_files, "the saved evidence is about other test files")):
            with self.subTest(problem=problem), patch.object(evaluation, "evaluate", broken):
                finished, found = self.check()
                self.assertEqual(len(self_test.CASES), finished)
                self.assertEqual([f"{name}: {problem}" for name in self_test.CASES], found)

    def test_a_folder_in_use_is_refused_and_left_alone(self):
        with tempfile.TemporaryDirectory() as tmp:
            (Path(tmp) / "delivery").mkdir()
            with self.assertRaisesRegex(ValueError, "self-test-folder-not-empty"):
                self_test.check(tmp)
            self.assertEqual(["delivery"], [path.name for path in Path(tmp).rglob("*")])

    def test_only_a_full_pass_counts(self):
        full = json.dumps(self_test.PASSED).encode()
        fewer = json.dumps({**self_test.PASSED, "cases": 1}).encode()
        both = full.replace(b"{", b'{"status": "failed", ')
        for code, printed, passes in ((0, full + b"\n", True), (1, full, False),
                                      (0, b"", False), (0, fewer, False), (0, b"[]", False),
                                      (0, both, False)):
            with self.subTest(code=code, printed=printed), patch.object(
                self_test.subprocess, "run", return_value=CompletedProcess([], code, printed, b"")
            ) as started:
                if passes:
                    self_test.require_self_test()
                else:
                    with self.assertRaisesRegex(ValueError, "self-test-failed"):
                        self_test.require_self_test()
                self.assertEqual([sys.executable, "-P", "-m", "lightyear_judge.self_test"],
                                 started.call_args.args[0][:-1])

    def test_the_command_reports_what_went_wrong(self):
        every = len(self_test.CASES)
        for finished, problems, expected in (
            (every, [], self_test.PASSED),
            (every, ["one cent: missed"], {"status": "failed", "problems": ["one cent: missed"]}),
            (1, [], {"status": "failed", "problems": [f"only 1 of {every} cases were finished"]}),
        ):
            code = 0 if expected == self_test.PASSED else 1
            with (self.subTest(finished=finished, problems=problems),
                  patch.object(self_test, "check", return_value=(finished, list(problems))),
                  contextlib.redirect_stdout(StringIO()) as printed):
                self.assertEqual(code, self_test.main("unused"))
                self.assertEqual(expected, json.loads(printed.getvalue()))
            # The operator's command passes on what the separate process found.
            with (self.subTest(command=expected),
                  patch.object(self_test, "outcome", return_value=expected),
                  contextlib.redirect_stdout(StringIO()) as printed):
                self.assertEqual(code, cli.main(["self-test"]))
                self.assertEqual(expected, json.loads(printed.getvalue()))

    def test_code_in_the_working_folder_is_never_loaded(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp).resolve()
            trap = f"open({str(folder / 'loaded')!r}, 'w').close()\n"
            (folder / "lightyear_judge").mkdir()
            for name in ("json.py", "lightyear_judge/__init__.py", "lightyear_judge/self_test.py"):
                (folder / name).write_text(trap)
            java = folder / "bin" / ("java.exe" if os.name == "nt" else "java")
            java.parent.mkdir()
            java.write_bytes(b"any file will do")
            java.chmod(0o755)
            source = str(Path(self_test.__file__).resolve().parents[1])
            with contextlib.chdir(folder), patch.dict(
                os.environ, PYTHONPATH=os.pathsep.join(["", ".", str(folder), source]),
                PATH=os.pathsep.join([str(java.parent), os.environ["PATH"]]),
            ):
                self.assertEqual(self_test.PASSED, self_test.outcome())
            self.assertFalse((folder / "loaded").exists())

    def test_the_judge_refuses_search_paths_outside_its_installation(self):
        home = Path(self_test.__file__).resolve().parents[2]
        inside, outside = str(home / "src"), str(home.parent / "another-folder")
        for paths, allowed in (
            ([], True), ([inside], True), ([inside, str(home)], True), ([outside, inside], False),
            ([inside, outside], False), (["src"], False), ([".", inside], False), ([inside, ""], False),
            ([str(home / ".." / "another-folder")], False),
        ):
            with self.subTest(paths=paths), patch.dict(os.environ, PYTHONPATH=os.pathsep.join(paths)):
                if allowed:
                    self_test.require_own_path()
                else:
                    with self.assertRaisesRegex(ValueError, "python-path-outside-installation"):
                        self_test.require_own_path()

    def test_a_stopped_self_test_fails_and_leaves_no_files(self):
        for ending, problem in (
            (TimeoutExpired("self-test", self_test.TIME_LIMIT), "no answer in 20 seconds"),
            (CompletedProcess([], -9, b"", b"killed"), "it stopped without a full result"),
        ):
            used = []

            def stopped(*args, **more):
                used.append(Path(args[0][-1]))
                (used[0] / "authority.pem").write_bytes(b"half-written")
                if isinstance(ending, Exception):
                    raise ending
                return ending

            with (self.subTest(problem=problem),
                  patch.object(self_test.subprocess, "run", side_effect=stopped) as started):
                result = self_test.outcome()
                self.assertEqual(("failed", problem), (result["status"], result["problems"][0]))
                self.assertEqual(self_test.TIME_LIMIT, started.call_args.kwargs["timeout"])
                self.assertFalse(used[0].exists())


if __name__ == "__main__":
    unittest.main()
