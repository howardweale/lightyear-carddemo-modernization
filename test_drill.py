"""Prospective Linux CI tests. Use only fresh disposable, synthetic databases."""
import json
import os
import shutil
import sqlite3
import tempfile
import unittest
from contextlib import closing, contextmanager
from pathlib import Path

from check import review
from drill import exercise


@contextmanager
def workspace(name):
    evidence = os.environ.get("SYNTHETIC_KILL_EVIDENCE")
    if evidence:
        yield Path(evidence).resolve() / name
    else:
        with tempfile.TemporaryDirectory() as temp:
            yield Path(temp) / name


class KillTest(unittest.TestCase):
    def test_recover_and_detect_tampering(self):
        with workspace("normal") as original, tempfile.TemporaryDirectory() as temp:
            root = original
            seed = "public-ci-1"
            exercise(root, seed, False)
            report = review(root, seed, False)
            self.assertEqual((report["done"], report["settled"], report["held"]), (1000, 60000, 0))
            print(json.dumps(report, sort_keys=True), flush=True)
            # Work on a copy after every writer is closed. Retain the original CI evidence.
            root = Path(temp) / "tamper"
            shutil.copytree(original, root)
            with closing(sqlite3.connect(root / "endpoint.sqlite")) as db:
                with db:
                    db.execute("UPDATE invoices SET units=units+1 WHERE j=0")
                    db.execute("UPDATE invoices SET units=units-1 WHERE j=1")
                with self.assertRaisesRegex(ValueError, "invoice identity/amount"):
                    review(root, seed, False)
                with db:
                    db.execute("UPDATE invoices SET units=60 WHERE j IN (0,1)")
            with closing(sqlite3.connect(root / "control.sqlite")) as db:
                with db:
                    db.execute("UPDATE snapshots SET held=held+1 WHERE seq=1")
                with self.assertRaisesRegex(ValueError, "prefix hierarchy"):
                    review(root, seed, False)

    def test_unqueryable_effect(self):
        with workspace("ambiguous") as root:
            seed = "public-ci-1"
            exercise(root, seed, True)
            report = review(root, seed, True)
            self.assertEqual((report["quarantined"], report["settled"], report["held"]),
                             (1, 59940, 100))
            self.assertEqual(report["fake_invoiced"], 60000)
            print(json.dumps(report, sort_keys=True), flush=True)
            with self.assertRaises(ValueError):
                review(root, seed, False)


if __name__ == "__main__":
    unittest.main()
