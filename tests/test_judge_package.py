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

    def test_only_code_the_judge_uses(self):
        packed = {name for name in self.files if name.startswith("src/")}
        judge = {name for name in self.entries
                 if name.startswith(package.JUDGE) and name.endswith(".py")}
        named = {name for name in package.NAMED if name.startswith("src/")}
        self.assertEqual(judge - set(package.LEFT_OUT) | named, packed)
        self.assertEqual({"__init__", "records", "source", "zos_bindings", "zos_bridge",
                          "zos_compare", "zos_evidence", "zos_intake", "zos_logs"},
                         {Path(name).stem for name in packed if "/lightyear_mainframe/" in name})
        reached, _ = package.follow(self.files, self.known)
        self.assertEqual({package.module(name) for name in packed}, reached)

    def test_a_file_the_judge_never_uses_stops_the_build(self):
        spare = "src/lightyear_mainframe/legacy_twin.py"
        files = {**self.files, spare: package.contents(
            package.ROOT, {spare: self.entries[spare]})[spare]}
        with self.assertRaisesRegex(ValueError, "never uses: lightyear_mainframe.legacy_twin"):
            package.check_imports(files, self.known)

    def test_a_judge_file_nothing_starts_or_imports_stops_the_build(self):
        files = {**self.files, package.JUDGE + "unused.py": b"VALUE = 1\n"}
        with self.assertRaisesRegex(ValueError, "never uses: lightyear_judge.unused"):
            package.check_imports(files, self.known)

    def test_a_changed_build_script_stops_the_build(self):
        self.assertEqual({"tools/build_judge_package.py", "src/lightyear_judge/__init__.py",
                          "src/lightyear_judge/portable.py"}, set(package.BUILDERS))
        with tempfile.TemporaryDirectory() as folder:
            for name, path in package.BUILDERS.items():
                changed = Path(folder) / "changed.py"
                changed.write_bytes(path.read_bytes() + b"# not committed\n")
                with self.subTest(name=name), patch.dict(package.BUILDERS, {name: changed}):
                    with self.assertRaisesRegex(ValueError, "different " + name):
                        package.build()
                older = {key: value for key, value in self.entries.items() if key != name}
                with self.subTest(older=name), self.assertRaisesRegex(ValueError, "different"):
                    package.check_builders(package.ROOT, older)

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

    def test_a_package_start_up_file_is_followed(self):
        for start in ("src/carddemo_oracle/__init__.py", "src/lightyear_mainframe/__init__.py"):
            files = {**self.files, start: self.files[start] + b"\nimport lightyear_factory\n"}
            with self.subTest(start=start), self.assertRaisesRegex(ValueError, "lightyear_factory"):
                package.check_imports(files, self.known)
            files = {name: raw for name, raw in self.files.items() if name != start}
            with self.subTest(missing=start), self.assertRaisesRegex(ValueError, "Unlisted"):
                package.check_imports(files, self.known)

    def test_loading_code_by_name_is_followed_or_refused(self):
        policy = "src/lightyear_judge/policy.py"
        for line, reason in (
            ("import_module('lightyear_factory')", "lightyear_factory"),
            ("__import__('lightyear_factory.contracts')", "lightyear_factory"),
            ("importlib.import_module(name)", "Can't tell"),
            ("importlib.import_module('.x', package)", "Can't tell"),
            ("load = importlib.import_module", "Can't tell"),
            ("exec(text)", "Can't tell"),
            ("from importlib import import_module as load", "imports a loader"),
            ("util.spec_from_file_location('x', name)", "Can't tell"),
            ("from builtins import __import__ as load; load('lightyear_factory')", "Can't tell"),
            ("from builtins import exec as go", "Can't tell"),
            ("import importlib.util", "imports a loader"),
            ("import pkgutil; pkgutil.resolve_name('lightyear_factory')", "imports a loader"),
            ("import runpy", "imports a loader"),
            ("import lightyear_mainframe.nowhere", "lightyear_mainframe.nowhere"),
            ("from lightyear_mainframe.nowhere import thing", "lightyear_mainframe.nowhere"),
        ):
            files = {**self.files, policy: self.files[policy] + b"\n" + line.encode() + b"\n"}
            with self.subTest(line=line), self.assertRaisesRegex(ValueError, reason):
                package.check_imports(files, self.known)

    def test_the_command_file_may_only_ask_whether_a_part_is_present(self):
        cli = "src/lightyear_judge/cli.py"
        for line in ("import importlib", "import importlib.util", "import importlib.machinery",
                     "from importlib.util import find_spec, module_from_spec",
                     "from importlib.util import find_spec as look"):
            files = {**self.files, cli: self.files[cli] + b"\n" + line.encode() + b"\n"}
            with self.subTest(line=line), self.assertRaisesRegex(ValueError, "imports a loader"):
                package.check_imports(files, self.known)
        policy = "src/lightyear_judge/policy.py"
        files = {**self.files, policy: self.files[policy] + package.MAY_ASK[1].encode() + b"\n"}
        with self.assertRaisesRegex(ValueError, "imports a loader"):
            package.check_imports(files, self.known)

    def test_a_listed_import_that_is_gone_stops_the_build(self):
        extra = {**package.ABSENT, ("lightyear_judge.http", "lightyear_factory"): "gone"}
        with patch.object(package, "ABSENT", extra):
            with self.assertRaisesRegex(ValueError, "listed but gone"):
                package.check_imports(self.files, self.known)

    def test_a_new_judge_file_is_chosen_and_a_moved_or_linked_one_stops_the_build(self):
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
        for command in ("self-test", "init", "serve", "grade", "replay", "import-decision", "inventory-budget"):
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
