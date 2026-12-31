"""Every source file is used or explained; a missed one stops the sealed test."""

import contextlib
import copy
import io
import json
import os
from pathlib import Path
import shutil
import tempfile
import unittest
from unittest.mock import patch

from lightyear_judge import service
from lightyear_judge.source_check import (
    JSON_LIMIT, PRACTICE, check, files_sha256, inventory, list_files, main, require_complete,
)
from lightyear_toolkit.workspace import sha

SELECTIONS = Path(__file__).parent / "fixtures/source_check/clearinghouse-selections.json"
RUNS = Path(__file__).parent / "mainframe/fixtures/arrival-rehearsal"
MISSED_BY_ALL = {"ainsert.cob", "bclaims.cob", "bcover.cob", "bledger.cob", "bsource.cob",
                 "bstamps.cob", "bwallet.cob", "dacct.cob", "dmerch.cob"}


def statement(files, left_out=()):
    """Say every file was used except the named ones, which a person excused."""
    return {
        "schema": "source-use-statement/1", "builder": "Builder One",
        "used": {path: value for path, value in files.items() if path not in left_out},
        "left_out": {path: {"sha256": files[path], "reason": "Prints a report nobody uses",
                            "approved_by": "Reviewer Two"} for path in left_out},
    }


class SourceCheckTests(unittest.TestCase):
    def setUp(self):
        self.files = {name: sha(name.encode()) for name in ("main.cob", "post.cob", "print.cob")}

    def problems(self, value, **options):
        result = check(self.files, value, **options)
        self.assertEqual("incomplete", result["status"])
        return result["problems"]

    def test_used_or_explained_is_complete(self):
        result = check(self.files, statement(self.files, ["print.cob"]))
        self.assertEqual(("complete", {}, 3, 2), (
            result["status"], result["problems"], len(result["source"]), result["used"]))
        self.assertEqual("Reviewer Two", result["left_out"][0]["approved_by"])

    def test_each_kind_of_gap(self):
        good = statement(self.files, ["print.cob"])
        for kind, path, change in (
            ("unexplained", "post.cob", lambda s: s["used"].pop("post.cob")),
            ("not_in_source", "ghost.cob", lambda s: s["used"].update({"ghost.cob": "0" * 64})),
            ("different_version", "post.cob", lambda s: s["used"].update({"post.cob": "0" * 64})),
            ("different_version", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(sha256="0" * 64)),
            ("listed_twice", "print.cob",
             lambda s: s["used"].update({"print.cob": self.files["print.cob"]})),
            ("reason_or_name_missing", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(reason="  ")),
            ("reason_or_name_missing", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(approved_by="")),
            ("excused_by_builder", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(approved_by=" builder  ONE")),
            # Characters that show nothing are not a reason, a name or a different person.
            ("reason_or_name_missing", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(reason="\u200b")),
            ("reason_or_name_missing", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(approved_by="\u3164")),
            ("excused_by_builder", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(approved_by="Builder\u200b One\ufe0f")),
            # Shown right to left, this would read as the builder's own name.
            ("reason_or_name_missing", "print.cob",
             lambda s: s["left_out"]["print.cob"].update(approved_by="\u202eenO redliuB\u202c")),
        ):
            with self.subTest(kind=kind, path=path):
                value = copy.deepcopy(good)
                change(value)
                self.assertEqual({kind: [path]}, self.problems(value))

    def test_malformed_statements_are_refused(self):
        good = statement(self.files, ["print.cob"])
        for change in (
            {"schema": "other/1"}, {"builder": " "}, {"builder": "\u200b"}, {"builder": "\u2066One\u2069"}, {"builder": None}, {"used": ["main.cob"]},
            {"used": {"main.cob": None}}, {"left_out": {"print.cob": "not needed"}},
            {"left_out": {"print.cob": {"reason": "x", "approved_by": "y"}}}, {"extra": 1},
            {"builder": "B" * 201},
            {"left_out": {"print.cob": {**good["left_out"]["print.cob"], "approved_by": "R" * 201}}},
            {"left_out": {"print.cob": {**good["left_out"]["print.cob"], "reason": "r" * 2001}}},
        ):
            with self.subTest(change=change), self.assertRaisesRegex(ValueError, "invalid"):
                check(self.files, {**good, **change})
        with self.assertRaisesRegex(ValueError, "invalid"):
            check(self.files, [])

    def test_clearinghouse_builds_would_all_have_been_stopped(self):
        """Twelve real builds each skipped 16 of 56 programs. File contents are stand-ins."""
        record = json.loads(SELECTIONS.read_bytes())
        self.files = {name: sha(name.encode()) for name in record["offered"]}
        self.assertEqual((56, 12), (len(self.files), len(record["not_requested"])))
        for build, skipped in record["not_requested"].items():
            with self.subTest(build=build):
                value = statement(self.files)
                for name in skipped:
                    del value["used"][name]
                found = self.problems(value)
                self.assertEqual({"unexplained": skipped}, found)
                self.assertEqual(16, len(skipped))
                self.assertLessEqual(MISSED_BY_ALL, set(skipped))

    def test_uncalled_program_that_writes_data_is_caught_and_listed_first(self):
        self.files["zpost.cob"] = sha(b"planted")
        value = statement(self.files)
        for name in ("post.cob", "zpost.cob"):
            del value["used"][name]
        self.assertEqual({"unexplained": ["post.cob", "zpost.cob"]}, self.problems(value))
        nodes = [{"id": name, "name": name.upper(), "properties": {"path": name}}
                 for name in self.files] + [{"id": "ledger", "name": "LEDGER"}]
        edges = [
            {"relation": "CALLS", "source": "main.cob", "target": "post.cob",
             "evidence": [{"path": "main.cob"}]},
            {"relation": "WRITES", "source": "zpost.cob", "target": "ledger",
             "evidence": [{"path": "zpost.cob"}]},
        ]
        result = check(self.files, value, {"nodes": nodes, "edges": edges})
        self.assertEqual(["zpost.cob", "post.cob"], result["problems"]["unexplained"])
        self.assertEqual({"in_graph": True, "writes": ["LEDGER"], "called_by": []},
                         result["clues"]["zpost.cob"])
        self.assertEqual({"in_graph": True, "writes": [], "called_by": ["main.cob"]},
                         result["clues"]["post.cob"])

    def test_callers_are_found_in_the_graph_the_clearinghouse_builds_used(self):
        """That graph names a program's file only in its evidence, not as a property."""
        value = statement(self.files)
        for name in ("post.cob", "print.cob"):
            del value["used"][name]
        nodes = [{"id": name, "kind": "program", "name": name[:-4].upper(),
                  "properties": {"visibility": "public"},
                  "evidence": [{"source_id": name, "path": name, "line_start": 1}]}
                 for name in ("main.cob", "post.cob")]
        edges = [{"relation": "CALLS", "source": "main.cob", "target": "post.cob",
                  "evidence": [{"source_id": "main.cob", "path": "main.cob", "line_start": 9}]}]
        clues = check(self.files, value, {"nodes": nodes, "edges": edges})["clues"]
        self.assertEqual({"in_graph": True, "writes": [], "called_by": ["main.cob"]},
                         clues["post.cob"])
        self.assertFalse(clues["print.cob"]["in_graph"])


class SourceFolderTests(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.base = Path(folder.name)
        self.source = self.base / "source"
        (self.source / "copybooks").mkdir(parents=True)
        (self.source / "main.cob").write_bytes(b"main")
        (self.source / "copybooks/area.cpy").write_bytes(b"area")
        self.named = self.base / "statement.json"
        self.save(statement(inventory(self.source)))
        self.config = {"source_check": {
            "source": str(self.source), "statement": str(self.named),
            "approved_sha256": files_sha256(inventory(self.source))}}

    def save(self, value):
        self.named.write_text(json.dumps(value), encoding="utf-8")

    def run_main(self):
        shown = io.StringIO()
        with contextlib.redirect_stdout(shown):
            code = main(["--source", str(self.source), "--statement", str(self.named)])
        return code, json.loads(shown.getvalue())

    def test_command_reports_a_file_added_later(self):
        self.assertEqual((0, "complete"), (self.run_main()[0], self.run_main()[1]["status"]))
        (self.source / "copybooks/new.cpy").write_bytes(b"new")
        code, result = self.run_main()
        self.assertEqual((1, {"unexplained": ["copybooks/new.cpy"]}), (code, result["problems"]))

    def test_command_gives_the_fingerprint_to_approve(self):
        shown = io.StringIO()
        with contextlib.redirect_stdout(shown):
            self.assertEqual(0, main(["--source", str(self.source)]))
        self.assertEqual({"files": 2, "source_sha256":
                          self.config["source_check"]["approved_sha256"]},
                         json.loads(shown.getvalue()))

    def test_a_repeated_key_is_refused(self):
        self.named.write_text('{"builder": "One", "builder": "Two"}', encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "repeated"):
            require_complete(self.config, {})

    def test_a_huge_or_unusual_statement_is_refused(self):
        with self.named.open("wb") as stream:
            stream.truncate(JSON_LIMIT + 1)
        with self.assertRaisesRegex(ValueError, "too-large"):
            require_complete(self.config, {})
        self.named.unlink()
        with self.assertRaisesRegex(ValueError, "unreadable"):
            require_complete(self.config, {})
        self.named.mkdir()
        with self.assertRaisesRegex(ValueError, "not-a-file|unreadable"):
            require_complete(self.config, {})
        self.named.rmdir()
        if os.name == "posix":
            os.mkfifo(self.named)
            with self.assertRaisesRegex(ValueError, "not-a-file"):
                require_complete(self.config, {})
            self.named.unlink()
            (self.base / "elsewhere.json").write_text("{}", encoding="utf-8")
            self.named.symlink_to(self.base / "elsewhere.json")
            with self.assertRaisesRegex(ValueError, "not-a-file"):
                require_complete(self.config, {})

    def test_the_copy_that_is_graded_must_match_the_approved_files(self):
        arrival = self.base / "arrival"
        arrival.mkdir()
        runs = [{"path": str(arrival / "runs/run-001")}]
        approved = {"run1/run.json": "a" * 64, "run1/after/ACCTFILE.bin": "b" * 64}

        def keep(files):
            (arrival / "manifest.json").write_text(json.dumps({"files": [
                {"path": path, "bytes": 1, "sha256": value} for path, value in files.items()]}))

        keep(approved)
        service.require_approved(runs, approved)
        for name, files in (
            ("changed", {**approved, "run1/run.json": "c" * 64}),
            ("added", {**approved, "run2/run.json": "c" * 64}),
            ("missing", {"run1/run.json": "a" * 64}),
        ):
            keep(files)
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "not-the-approved"):
                service.require_approved(runs, approved)

    def test_empty_folder_and_links_are_refused(self):
        (self.base / "empty").mkdir()
        with self.assertRaisesRegex(ValueError, "empty"):
            inventory(self.base / "empty")
        if os.name == "posix":
            (self.base / "linked").symlink_to(self.source, target_is_directory=True)
            with self.assertRaisesRegex(ValueError, "link"):
                inventory(self.base / "linked")
            (self.source / "link.cob").symlink_to(self.source / "main.cob")
            with self.assertRaisesRegex(ValueError, "link"):
                inventory(self.source)

    def test_nothing_unreadable_or_unusual_is_skipped(self):
        """The judge's own test files are listed the same way, so both are checked."""
        real = Path.iterdir

        def refuse(folder):
            if folder.name == "copybooks":
                raise PermissionError(13, "Permission denied")
            return real(folder)

        for listing, kind in ((inventory, "source"), (service.inventory, "evaluation")):
            with patch.object(Path, "iterdir", refuse):
                with self.assertRaisesRegex(ValueError, "^" + kind + "-unreadable$"):
                    listing(self.source)
            with self.assertRaisesRegex(ValueError, "^" + kind + "-unreadable$"):
                listing(self.base / "nowhere")
        if os.name == "posix":
            os.mkfifo(self.source / "copybooks/pipe")
            with self.assertRaisesRegex(ValueError, "special-file"):
                inventory(self.source)
            (self.source / "copybooks/pipe").unlink()
            if os.geteuid() != 0:
                (self.source / "copybooks").chmod(0)
                self.addCleanup((self.source / "copybooks").chmod, 0o700)
                with self.assertRaisesRegex(ValueError, "unreadable"):
                    inventory(self.source)

    def test_only_the_public_practice_runs_may_skip_it(self):
        self.assertEqual(PRACTICE, {files_sha256(list_files(run, "practice"))
                                    for run in RUNS.glob("INTCALC-run*")})
        tests = self.base / "evaluation"
        shutil.copytree(RUNS / "INTCALC-run1-2026-10-05", tests / "run1")
        practice = {"fixture": True}
        self.assertIs(practice, require_complete(practice, service.inventory(tests)))
        for config in ({}, {"fixture": False}, {"fixture": "true"}, {"source_check": None}):
            with self.subTest(config=config), self.assertRaisesRegex(ValueError, "required"):
                require_complete(config, service.inventory(tests))
        for name in ("run1/note.txt", "run1/extra.bin", "private/before/ACCTFILE.bin"):
            changed = {**service.inventory(tests), name: sha(b"private")}
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "required"):
                require_complete(practice, changed)
        with self.assertRaisesRegex(ValueError, "required"):
            require_complete(practice, {})

    def test_a_complete_check_is_recorded_from_one_reading(self):
        real, readings = os.open, []

        def once(path, *args, **options):
            readings.append(str(path))
            return real(path, *args, **options)

        with patch.object(os, "open", once):
            result = require_complete(self.config, {})["source_check"]
        self.assertEqual(1, readings.count(str(self.named)))
        self.assertEqual("complete", result["status"])
        self.assertEqual(inventory(self.source), result["source"])
        self.assertEqual(sha(self.named.read_bytes()), result["statement_sha256"])
        self.assertEqual(self.config["source_check"]["approved_sha256"], result["source_sha256"])

    def test_only_the_approved_source_counts(self):
        (self.source / "copybooks/area.cpy").unlink()
        self.save(statement(inventory(self.source)))
        self.assertEqual(0, self.run_main()[0])
        with self.assertRaisesRegex(ValueError, "approved"):
            require_complete(self.config, {})
        del self.config["source_check"]["approved_sha256"]
        with self.assertRaisesRegex(ValueError, "approved"):
            require_complete(self.config, {})

    def test_judge_refuses_before_creating_anything(self):
        tests, root = self.base / "evaluation", self.base / "session"
        tests.mkdir()
        (tests / "private.bin").write_bytes(b"private")
        task = {"evaluation": str(tests), "agent_uid": 65534}
        complete = {**task, **self.config}
        # The folder must be private before anything in it is read.
        with patch.object(service, "require_isolation", side_effect=ValueError("not private")) as private:
            with patch.object(service, "require_complete") as reading:
                with self.assertRaisesRegex(ValueError, "not private"):
                    service.initialize(root, complete)
        private.assert_called_once_with(self.source, 65534)
        reading.assert_not_called()
        self.assertFalse(root.exists())
        (self.source / "missed.cob").write_bytes(b"missed")
        self.config["source_check"]["approved_sha256"] = files_sha256(inventory(self.source))
        made_up = {"fixture": True, "synthetic_sha256": files_sha256(service.inventory(tests))}
        for config, reason in (
            (task, "required"), (complete, "incomplete"),
            # Practice mode on other data: refused, unless that exact data is named as made
            # up. Even then the source check still counts.
            ({**complete, "fixture": True}, "practice-data"),
            ({**complete, **made_up, "synthetic_sha256": "0" * 64}, "practice-data"),
            ({**task, **made_up}, "required"), ({**complete, **made_up}, "incomplete"),
        ):
            with self.subTest(reason=reason), patch.object(service, "require_isolation"):
                with self.assertRaisesRegex(ValueError, reason):
                    service.initialize(root, config)
            self.assertFalse(root.exists())


if __name__ == "__main__":
    unittest.main()
