"""Database negatives against a completed synthetic replay; preserve all committed rows."""
import os
import sqlite3
import shutil
import tempfile
import unittest
from contextlib import closing
from pathlib import Path

import psycopg

from evidence import compare_logical, canonical
from pg_control import advance, session, state_of
from reference import check
from replay import prefix


class ControlChecks(unittest.TestCase):
    def test_role_visibility_and_denial(self):
        for tenant in range(2):
            other = (1 - tenant) * 500
            with session(f"a_worker{tenant}") as db:
                self.assertEqual(db.execute("SELECT count(*) FROM jobs").fetchone(), (500,))
                self.assertEqual(db.execute("SELECT 1 FROM jobs WHERE j=%s", (other,)).fetchall(), [])
                self.assertEqual(db.execute("UPDATE jobs SET gen=gen WHERE j=%s", (other,)).rowcount, 0)
                with self.assertRaises(psycopg.errors.InsufficientPrivilege), db.transaction():
                    db.execute("INSERT INTO audit(j,gen,kind) VALUES(%s,1,'fenced')", (other,))
        with session("a_reader") as reader:
            self.assertEqual(reader.execute("SELECT count(*) FROM jobs").fetchone(), (1000,))
            with self.assertRaises(psycopg.errors.InsufficientPrivilege), reader.transaction():
                reader.execute("UPDATE jobs SET gen=gen WHERE j=0")

    def test_invalid_duplicate_invoice_and_atomic_cap(self):
        with session("a_worker0") as db:
            gen, state, sid = state_of(db, 0)
            self.assertEqual(state, "done")
            count = db.execute("SELECT count(*) FROM audit").fetchone()
            with self.assertRaisesRegex(ValueError, "invoice binding"):
                advance(db, 0, gen, "ack", "settled", (sid, 0, 61))
            self.assertEqual(db.execute("SELECT count(*) FROM audit").fetchone(), count)
            balances = db.execute("SELECT held,paid FROM balances WHERE scope='job/0'").fetchone()
            with self.assertRaises(psycopg.errors.CheckViolation), db.transaction():
                db.execute("UPDATE balances SET paid=paid-1 WHERE scope='job/0'")
                db.execute("UPDATE balances SET held=101 WHERE scope='job/0'")
            self.assertEqual(db.execute("SELECT held,paid FROM balances WHERE scope='job/0'").fetchone(),
                             balances)

    def test_offsetting_endpoint_invoices(self):
        source = Path(os.environ["PARITY_TEST_REFERENCE"]).resolve()
        with tempfile.TemporaryDirectory() as scratch:
            copy = Path(scratch) / source.name
            shutil.copytree(source, copy)
            with closing(sqlite3.connect(copy / "endpoint.sqlite")) as endpoint, endpoint:
                endpoint.execute("UPDATE invoices SET units=units+1 WHERE j=0")
                endpoint.execute("UPDATE invoices SET units=units-1 WHERE j=500")
            with self.assertRaisesRegex(ValueError, "invoice identity/amount"):
                check.review(copy, "public-ci-1", source.name == "ambiguous")

    def test_corrupt_reference_prefix_and_tenant_assignment(self):
        path = Path(os.environ["PARITY_TEST_REFERENCE"]).resolve() / "control.sqlite"
        with closing(sqlite3.connect(path.as_uri() + "?mode=ro", uri=True)) as original:
            with closing(sqlite3.connect(":memory:")) as altered, session("a_reader") as reader:
                original.backup(altered)
                # Compare snapshots first: a correct final balance cannot conceal a false prefix.
                altered.execute("UPDATE snapshots SET held=held+1 WHERE seq=1")
                with self.assertRaisesRegex(ValueError, "snapshots at"):
                    prefix(reader, altered, 1, 1)
                expected = canonical(original)
                # Swap two result payloads across tenants, keeping every amount and row count.
                altered.execute("""UPDATE results SET value=CASE j
                  WHEN 0 THEN (SELECT value FROM results WHERE j=500)
                  ELSE ? END WHERE j IN (0,500)""",
                                (original.execute("SELECT value FROM results WHERE j=0").fetchone()[0],))
                with self.assertRaisesRegex(ValueError, "results row"):
                    compare_logical(canonical(altered), expected)


if __name__ == "__main__":
    unittest.main()
