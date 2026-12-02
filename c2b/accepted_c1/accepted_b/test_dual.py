"""Post-run checks for the future isolated B reviewer; native writes must refuse."""
import os
import shutil
import sqlite3
import tempfile
import unittest
from contextlib import closing
from pathlib import Path

import psycopg

import endpoint
from offline import verify
from pg_control import session as control_session
from reference.stores import send_id


class DualTests(unittest.TestCase):
    def test_role_and_database_boundaries(self):
        for t in range(2):
            with endpoint.session(f"b_t{t}") as db:
                self.assertEqual(db.execute("SELECT count(*) FROM invoices").fetchone(), (500,))
                self.assertFalse(db.execute("SELECT has_database_privilege(current_user,%s,'CONNECT')",
                                            (os.environ["PARITY_DATABASE"],)).fetchone()[0])
                foreign_job = (1-t)*500
                self.assertIsNone(db.execute("SELECT 1 FROM effects WHERE j=%s", (foreign_job,)).fetchone())
                with self.assertRaises(psycopg.errors.InsufficientPrivilege), db.transaction():
                    db.execute("INSERT INTO calls(j,sid,payload) VALUES(%s,'probe','probe')",
                               (foreign_job,))
            with control_session(f"a_worker{t}") as db:
                self.assertFalse(db.execute("SELECT has_database_privilege(current_user,%s,'CONNECT')",
                                            (os.environ["ENDPOINT_DATABASE"],)).fetchone()[0])
        with endpoint.session("b_reader") as db:
            with self.assertRaises(psycopg.errors.InsufficientPrivilege), db.transaction():
                db.execute("INSERT INTO calls(j,sid,payload) VALUES(0,'probe','probe')")

    def test_collision_rolls_back_call(self):
        with endpoint.session("b_t0") as db:
            before = db.execute("SELECT count(*) FROM calls WHERE j=0").fetchone()
            with self.assertRaisesRegex(ValueError, "payload collision"):
                endpoint.delivery(db, 0, send_id("public-ci-1", 0), "different public payload")
            self.assertEqual(before, db.execute("SELECT count(*) FROM calls WHERE j=0").fetchone())
            self.assertEqual(db.execute("SELECT count(*) FROM invoices WHERE j=0").fetchone(), (1,))

    def test_tampered_exports(self):
        source = Path(os.environ["DUAL_EXPORT"])
        for name, sql in [
            ("endpoint", "UPDATE invoices SET units=CASE j WHEN 0 THEN 61 ELSE 59 END WHERE j IN (0,500)"),
            ("control", "UPDATE snapshots SET held=held+1 WHERE seq=1"),
            ("control", "UPDATE results SET value=(SELECT value FROM results WHERE j=500) WHERE j=0"),
        ]:
            with self.subTest(sql=sql), tempfile.TemporaryDirectory() as tmp:
                dest = Path(tmp) / source.name
                shutil.copytree(source, dest)
                with closing(sqlite3.connect(dest / (name + ".sqlite"))) as db, db:
                    if "UPDATE results" in sql:
                        first = db.execute("SELECT value FROM results WHERE j=0").fetchone()[0]
                    db.execute(sql)
                    if "UPDATE results" in sql:
                        db.execute("UPDATE results SET value=? WHERE j=500", (first,))
                with self.assertRaises(ValueError):
                    verify(dest, source.name)


if __name__ == "__main__":
    unittest.main()
