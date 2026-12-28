"""Older rule receipts replay with their own code, read from the project history.

These tests need the full history and ``origin/main``. Without them they fail; they never skip.
"""
import copy
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest import mock

from lightyear_business_rules import engine, evaluator_history as history
from lightyear_business_rules.engine import replay, rules_from_mappings
from lightyear_business_rules.language import RuleError

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs/business-rules"
MAPPING = ROOT / "knowledge/mappings/carddemo-intcalc-executable.json"
# One stored receipt from each evaluator: fingerprint, folder, file prefix.
STORED = (
    (history.FIRST, DOCS / "evidence", "intcalc"),
    (history.SECOND, DOCS / "evidence-strength-v1", "new"),
    (history.THIRD, DOCS / "evidence-strength-v2", "new"),
)

# Replays the third evaluator's receipt inside a separate copy of the source.
REPLAY_COPY = """
import json, sys
from pathlib import Path
from lightyear_business_rules.engine import implementation_hash, replay, rules_from_mappings
from lightyear_business_rules.language import RuleError
read = lambda path: json.loads(Path(path).read_text(encoding="utf-8"))
mapping, receipt, records, key = sys.argv[1:]
try:
    result = replay(read(receipt), rules_from_mappings([read(mapping)]), read(records), Path(key).read_bytes())
    print(json.dumps([implementation_hash(), result["evaluator"]]))
except RuleError as error:
    print(json.dumps([implementation_hash(), str(error)]))
"""
CHANGED_ANSWER = '''

first_check = check


def check(*arguments, **options):
    result = first_check(*arguments, **options)
    result["rules"][0]["agree_count"] += 1
    return result
'''


def git(folder, *arguments):
    """Return the output of one Git command that must succeed."""
    return subprocess.run(["git", "-C", str(folder), *arguments], check=True, capture_output=True,
                          text=True, timeout=120).stdout.strip()


def stored(folder, prefix):
    """Read one stored receipt with its records and public key."""
    receipt, records = (json.loads((folder / f"{prefix}-{name}.json").read_bytes()) for name in ("receipt", "records"))
    return receipt, records, (folder / "judge-test.public.pem").read_bytes()


class ReceiptHistoryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.rules = rules_from_mappings([json.loads(MAPPING.read_text(encoding="utf-8"))])

    def refused(self, code, receipt, records, key, rules=None):
        with self.assertRaises(RuleError) as caught:
            replay(receipt, rules or self.rules, records, key)
        self.assertEqual(code, str(caught.exception))

    def repository(self, main=None):
        """Make an empty repository. With ``main``, it can read this project's history and has that ``origin/main``."""
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        root = Path(folder.name)
        git(root, "init", "--quiet")
        if main:
            objects = git(ROOT, "rev-parse", "--path-format=absolute", "--git-path", "objects")
            (root / ".git/objects/info/alternates").write_text(objects + "\n", encoding="utf-8", newline="\n")
            git(root, "update-ref", history.MAIN, main)
        return root

    def replay_edited_copy(self, edits):
        """Replay the third evaluator's receipt with text added to a copy of the source files."""
        root = self.repository(git(ROOT, "rev-parse", history.MAIN))
        shutil.copytree(ROOT / "src", root / "src", ignore=shutil.ignore_patterns("__pycache__"))
        for name, text in edits.items():
            with (root / history.PACKAGE / name).open("a", encoding="utf-8", newline="\n") as stream:
                stream.write(text)
        folder, prefix = STORED[2][1:]
        finished = subprocess.run(
            [sys.executable, "-B", "-c", REPLAY_COPY, str(MAPPING), str(folder / f"{prefix}-receipt.json"),
             str(folder / f"{prefix}-records.json"), str(folder / "judge-test.public.pem")],
            env={**os.environ, "PYTHONPATH": str(root / "src")}, cwd=root, check=True, capture_output=True,
            text=True, timeout=300)
        return json.loads(finished.stdout)

    def test_each_stored_receipt_replays_with_the_commit_that_issued_it(self):
        for fingerprint, folder, prefix in STORED:
            with self.subTest(folder=folder.name):
                receipt, records, key = stored(folder, prefix)
                self.assertEqual(fingerprint, receipt["evaluator_sha256"])
                result = replay(receipt, self.rules, records, key)
                self.assertEqual("passed", result["status"])
                self.assertEqual(history.RECORDED[fingerprint].commit, result["evaluator"])

    def test_only_the_first_two_evaluators_are_superseded(self):
        self.assertEqual({history.FIRST: True, history.SECOND: True, history.THIRD: False},
                         {fingerprint: evaluator.superseded for fingerprint, evaluator in history.RECORDED.items()})

    def test_an_altered_receipt_record_or_rule_is_refused(self):
        for _, folder, prefix in STORED:
            with self.subTest(folder=folder.name):
                receipt, records, key = stored(folder, prefix)
                altered = copy.deepcopy(receipt)
                altered["rules"][0]["agree_count"] += 1
                self.refused("invalid-rule-signature", altered, records, key)
                self.refused("rule-replay-mismatch", receipt, records[:-1], key)
                rules = copy.deepcopy(self.rules)
                rules[0]["statement"] += " Altered."
                self.refused("rule-replay-mismatch", receipt, records, key, rules)

    def test_missing_history_fails_even_where_a_copy_is_kept(self):
        with mock.patch.object(history, "ROOT", self.repository()):
            for _, folder, prefix in STORED:
                with self.subTest(folder=folder.name):
                    self.refused("evaluator-history-missing", *stored(folder, prefix))

    def test_a_commit_that_is_not_on_main_is_refused(self):
        for fingerprint, folder, prefix in STORED:
            with self.subTest(folder=folder.name):
                before = git(ROOT, "rev-parse", history.RECORDED[fingerprint].commit + "^")
                with mock.patch.object(history, "ROOT", self.repository(before)):
                    self.refused("evaluator-commit-not-on-main", *stored(folder, prefix))

    def test_a_commit_with_other_code_is_refused(self):
        wrong = history.Evaluator(history.RECORDED[history.SECOND].commit, history.FIRST_FILES, superseded=True)
        with mock.patch.object(history, "RECORDED", {history.FIRST: wrong}):
            self.refused("evaluator-code-mismatch", *stored(*STORED[0][1:]))

    def test_an_unrecorded_evaluator_is_refused(self):
        with mock.patch.object(history, "RECORDED", {}):
            self.refused("evaluator-not-recorded", *stored(*STORED[0][1:]))

    def test_a_slow_or_broken_evaluator_is_refused(self):
        with mock.patch.object(history, "RUN_SECONDS", 0.001):
            self.refused("evaluator-run-timed-out", *stored(*STORED[0][1:]))
        with mock.patch.object(history, "RUNNER", "raise SystemExit(1)"):
            self.refused("evaluator-run-failed", *stored(*STORED[0][1:]))

    def test_comment_and_layout_edits_pass(self):
        note = "\n\n\n# A note that changes no answer.\n"
        fingerprint, source = self.replay_edited_copy(dict.fromkeys(history.FILES, note))
        self.assertNotEqual(engine.implementation_hash(), fingerprint)
        self.assertEqual(history.RECORDED[history.THIRD].commit, source)

    def test_an_edit_that_changes_an_answer_fails(self):
        self.assertEqual("evaluator-answers-changed", self.replay_edited_copy({"engine.py": CHANGED_ANSWER})[1])

    def test_a_download_without_git_uses_a_kept_copy_only_while_it_matches(self):
        with tempfile.TemporaryDirectory() as folder, mock.patch.object(history, "ROOT", Path(folder)):
            for fingerprint, evidence, prefix in STORED:
                with self.subTest(folder=evidence.name):
                    receipt, records, key = stored(evidence, prefix)
                    copies = engine.KEPT_COPIES.get(fingerprint)
                    files = history.RECORDED[fingerprint].files
                    package = Path(engine.__file__).parent
                    if copies and history.code_fingerprint(package, files, copies) == fingerprint:
                        result = replay(receipt, self.rules, records, key)
                        self.assertEqual("kept-copy", result["evaluator"])
                    else:
                        self.refused("evaluator-history-missing", receipt, records, key)


if __name__ == "__main__":
    unittest.main()
