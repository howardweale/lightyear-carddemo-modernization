"""The judge's self-test passes on a sound judge and names what is wrong with a broken one."""

import contextlib
from io import StringIO
import json
from subprocess import CompletedProcess
import sys
import unittest
from unittest.mock import patch

from lightyear_judge import evaluation, self_test
from lightyear_mainframe import records, zos_bridge


class SelfTestTests(unittest.TestCase):
    def setUp(self):
        # Every judge machine has Java, and the grader records its hash. Any file will do here.
        java = patch("shutil.which", return_value=sys.executable)
        java.start()
        self.addCleanup(java.stop)

    def test_a_sound_judge_gets_every_answer_right(self):
        before = evaluation.run, evaluation.evidence.ARRIVALS
        self.assertEqual([], self_test.check())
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
                self.assertEqual(expected, {row.split(":")[0] for row in self_test.check()})

    def test_only_a_full_pass_counts(self):
        full = json.dumps(self_test.PASSED).encode()
        fewer = json.dumps({**self_test.PASSED, "cases": 1}).encode()
        for code, printed, passes in ((0, full + b"\n", True), (1, full, False),
                                      (0, b"", False), (0, fewer, False)):
            with self.subTest(code=code, printed=printed), patch.object(
                self_test.subprocess, "run", return_value=CompletedProcess([], code, printed)
            ) as started:
                if passes:
                    self_test.require_self_test()
                else:
                    with self.assertRaisesRegex(ValueError, "self-test-failed"):
                        self_test.require_self_test()
                self.assertEqual([sys.executable, "-m", "lightyear_judge.self_test"],
                                 started.call_args.args[0])

    def test_the_command_reports_what_went_wrong(self):
        for problems, code, status in (([], 0, "passed"), (["one cent: missed"], 1, "failed")):
            with patch.object(self_test, "check", return_value=problems):
                with contextlib.redirect_stdout(StringIO()) as printed:
                    self.assertEqual(code, self_test.main())
            result = json.loads(printed.getvalue())
            self.assertEqual(status, result["status"])
            self.assertEqual(problems, result.get("problems", []))


if __name__ == "__main__":
    unittest.main()
