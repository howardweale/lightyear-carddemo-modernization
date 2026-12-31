"""The standalone judge package: exact contents, repeatable bytes, no hidden imports."""

import hashlib
import io
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch
from zipfile import ZipFile

from tools import build_judge_package as package


class JudgePackageTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.payload = package.build()
        with ZipFile(io.BytesIO(cls.payload)) as archive:
            cls.files = {name: archive.read(name) for name in archive.namelist()}
        cls.entries = package.tracked(package.ROOT, "HEAD")
        cls.known = {package.module(name) for name in cls.entries
                     if name.startswith("src/") and name.endswith(".py")}

    def test_same_commit_gives_the_same_bytes(self):
        self.assertEqual(self.payload, package.build())

    def test_every_file_is_listed_and_committed(self):
        listed = dict(reversed(line.split("  ", 1))
                      for line in self.files["SHA256SUMS"].decode("ascii").splitlines())
        self.assertEqual(set(self.files) - {"SHA256SUMS"}, set(listed))
        for name, expected in listed.items():
            self.assertEqual(expected, hashlib.sha256(self.files[name]).hexdigest(), name)
        made = {"README.md", "PACKAGE.json", "pyproject.toml", "SHA256SUMS"}
        committed = package.contents(package.ROOT, {
            name: self.entries[name] for name in set(self.files) - made})
        for name, raw in committed.items():
            self.assertEqual(raw, self.files[name], name)

    def test_no_code_that_writes_programs(self):
        packed = {name.split("/")[1] for name in self.files if name.startswith("src/")}
        self.assertEqual({"carddemo_oracle", "lightyear_common", "lightyear_control_tower",
                          "lightyear_judge", "lightyear_mainframe", "lightyear_toolkit"}, packed)
        self.assertFalse(set(package.LEFT_OUT) & set(self.files))

    def test_record_names_the_exact_commit(self):
        head = package.git(package.ROOT, "rev-parse", "HEAD").decode("ascii").strip()
        record = json.loads(self.files["PACKAGE.json"])
        self.assertEqual(head, record["source_commit"])
        self.assertIn("factory decisions", record["left_out"])

    def test_an_unlisted_import_stops_the_build(self):
        files = dict(self.files)
        files["src/lightyear_judge/policy.py"] += b"\ndef later():\n    import lightyear_factory\n"
        with self.assertRaisesRegex(ValueError, "lightyear_factory"):
            package.check_imports(files, self.known)
        files["src/lightyear_judge/policy.py"] = b"import requests\n"
        with self.assertRaisesRegex(ValueError, "requests"):
            package.check_imports(files, self.known)

    def test_a_listed_import_that_is_gone_stops_the_build(self):
        extra = {**package.ABSENT, ("lightyear_judge.http", "lightyear_factory"): "gone"}
        with patch.object(package, "ABSENT", extra):
            with self.assertRaisesRegex(ValueError, "listed but gone"):
                package.check_imports(self.files, self.known)

    def test_a_new_judge_file_is_packed_and_a_moved_or_linked_one_stops_the_build(self):
        new = package.JUDGE + "added.py"
        self.assertIn(new, package.choose({**self.entries, new: ("100644", "0" * 40)}))
        with self.assertRaisesRegex(ValueError, "plain files"):
            package.choose({**self.entries, new: ("120000", "0" * 40)})
        moved = {k: v for k, v in self.entries.items() if k != package.NAMED[0]}
        with self.assertRaisesRegex(ValueError, "out of date"):
            package.choose(moved)

    def test_commands_without_the_left_out_parts(self):
        with tempfile.TemporaryDirectory() as folder:
            with ZipFile(io.BytesIO(self.payload)) as archive:
                archive.extractall(folder)
            # -S hides installed packages, so only the unpacked files can be found.
            shown = subprocess.run(
                [sys.executable, "-S", "-B", "-m", "lightyear_judge.cli", "--help"],
                cwd=folder, env={**os.environ, "PYTHONPATH": str(Path(folder) / "src")},
                capture_output=True, text=True)
        self.assertEqual(0, shown.returncode, shown.stderr)
        for command in ("init", "serve", "replay", "import-decision", "inventory-budget"):
            self.assertIn(command, shown.stdout)
        for command in ("graph-project", "graph-leak-check", "rule-check"):
            self.assertNotIn(command, shown.stdout)

    def test_commands_with_every_part_present(self):
        shown = subprocess.run(
            [sys.executable, "-B", "-m", "lightyear_judge.cli", "--help"],
            env={**os.environ, "PYTHONPATH": str(package.ROOT / "src")},
            capture_output=True, text=True)
        self.assertEqual(0, shown.returncode, shown.stderr)
        for command in ("graph-project", "graph-leak-check", "rule-check", "rule-mode"):
            self.assertIn(command, shown.stdout)


if __name__ == "__main__":
    unittest.main()
