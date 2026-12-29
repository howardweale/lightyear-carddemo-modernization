"""A changed Python file may keep its findings, but may not gain one."""

from __future__ import annotations

import contextlib
import io
import subprocess
import tempfile
import unittest
from collections import Counter
from collections.abc import Iterable
from pathlib import Path
from unittest.mock import patch

from tools import check_changed_python as check


LONG = "".join(f"line_{number} = {number}\n" for number in range(30))


def marks(revision: str, paths: Iterable[str]) -> dict[str, check.Findings]:
    """Stand in for Ruff: every '# E702' style mark in a file is one finding."""
    found = {}
    for path in paths:
        findings = check.Findings()
        for number, line in enumerate(check.git("show", f"{revision}:{path}").decode("utf-8").splitlines(), 1):
            if "# " in line:
                rule = line.split("# ")[1]
                findings.counts[rule] += 1
                findings.lines.setdefault(rule, []).append(number)
        found[path] = findings
    return found


class ChangedPythonTests(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        inside = contextlib.chdir(folder.name)
        inside.__enter__()
        self.addCleanup(inside.__exit__, None, None, None)
        self.git("init", "-q")

    def git(self, *arguments: str) -> None:
        subprocess.run(
            ["git", "-c", "user.name=test", "-c", "user.email=test@example.invalid", "-c", "core.autocrlf=false",
             "-c", "commit.gpgsign=false", *arguments],
            check=True, stdout=subprocess.DEVNULL,
        )

    def commit(self, files: dict[str, str | None]) -> str:
        for name, text in files.items():
            path = Path(name)
            if text is None:
                path.unlink()
            else:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8", newline="\n")
        self.git("add", "-A")
        self.git("commit", "-q", "--allow-empty", "-m", "change")
        return check.git("rev-parse", "HEAD").decode("ascii").strip()

    def compare(self, before: dict[str, str | None], after: dict[str, str | None]) -> list[tuple[object, ...]]:
        return check.problems(self.commit(before), self.commit(after), marks)

    def test_an_existing_file_keeps_its_findings_but_gains_none(self) -> None:
        self.assertEqual([], self.compare({"a.py": "x # E702\n"}, {"a.py": "y # E702\n"}))
        self.assertEqual([("a.py", "E702", 1, 2, [1, 2])], self.compare({}, {"a.py": "y # E702\nz # E702\n"}))

    def test_one_rule_cannot_pay_for_another(self) -> None:
        self.assertEqual(
            [("a.py", "F401", 0, 1, [1])], self.compare({"a.py": "x # E702\ny # E702\n"}, {"a.py": "x # F401\n"})
        )

    def test_one_existing_file_cannot_pay_for_another(self) -> None:
        self.assertEqual(
            [("b.py", "E702", 0, 1, [1])],
            self.compare({"a.py": "x # E702\n", "b.py": "x\n"}, {"a.py": "x\n", "b.py": "x # E702\n"}),
        )

    def test_a_new_file_starts_clean(self) -> None:
        self.assertEqual([("new.py", "F401", 0, 1, [2])], self.compare({"a.py": "x\n"}, {"new.py": "x\ny # F401\n"}))

    def test_moved_findings_are_allowed_once(self) -> None:
        before = {"a.py": "x # E702\ny # E702\n"}
        after = {"a.py": "x\n", "b.py": "1 # E702\n2 # E702\n", "c.py": "3 # E702\n"}
        self.assertEqual([("c.py", "E702", 0, 1, [1])], self.compare(before, after))

    def test_a_renamed_file_is_compared_with_its_old_name(self) -> None:
        self.assertEqual([], self.compare({"old.py": LONG + "x # E702\n"}, {"old.py": None, "new.py": LONG + "x # E702\n"}))
        found = self.compare({}, {"new.py": None, "newer.py": LONG + "x # E702\ny # E702\n"})
        self.assertEqual([("newer.py", "E702", 1, 2, [31, 32])], found)

    def test_a_deleted_file_is_no_problem(self) -> None:
        self.assertEqual([], self.compare({"a.py": "x # E702\n", "b.py": "x\n"}, {"a.py": None}))

    def test_stored_attempts_and_other_files_are_left_out(self) -> None:
        name = check.EXCLUDED[0] + "-stage-9/model/a.py"
        self.assertEqual([], self.compare({"a.py": "x\n"}, {name: "x # E702\n", "notes.md": "x # E702\n"}))

    def test_warnings_do_not_fail_and_errors_do(self) -> None:
        version = subprocess.CompletedProcess([], 0, stdout=f"ruff {check.RUFF_VERSION}\n")
        for rules, code in ((("C901",), 0), (("C901", "E702"), 1), ((), 0)):
            rows = [("a.py", rule, 0, 1, [7]) for rule in rules]
            with (
                self.subTest(rules=rules),
                patch.object(check, "problems", return_value=rows),
                patch.object(check.subprocess, "run", return_value=version),
                patch("sys.argv", ["check", "--base", "A", "--head", "B"]),
                contextlib.redirect_stdout(io.StringIO()) as printed,
            ):
                self.assertEqual(code, check.main())
                self.assertEqual("C901" in rules, "::warning file=a.py,line=7::C901" in printed.getvalue())
                self.assertEqual("E702" in rules, "::error file=a.py,line=7::E702" in printed.getvalue())

    def test_a_missed_control_or_another_version_stops_the_check(self) -> None:
        silent = subprocess.CompletedProcess([], 0, stdout=b"[]")
        with patch.object(check.subprocess, "run", return_value=silent), self.assertRaises(RuntimeError):
            check.ruff("HEAD", [])
        other = subprocess.CompletedProcess([], 0, stdout="ruff 0.0.1\n")
        with (
            patch.object(check.subprocess, "run", return_value=other),
            patch("sys.argv", ["check", "--base", "A", "--head", "B"]),
            self.assertRaises(RuntimeError),
        ):
            check.main()

    def test_every_warning_rule_is_checked(self) -> None:
        self.assertEqual(Counter(), Counter(rule for rule in check.WARN_ONLY if not rule.startswith(check.RULES)))


if __name__ == "__main__":
    unittest.main()
