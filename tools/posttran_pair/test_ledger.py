from pathlib import Path
import sqlite3
import tempfile
import unittest
from tools.posttran_pair.ledger import PairLedger


class LedgerTests(unittest.TestCase):
    def test_unknown_send_fences_next_slot_and_arm(self):
        with tempfile.TemporaryDirectory() as directory:
            check = lambda: None
            led = PairLedger(Path(directory),"a"*64,("graph-on","graph-off"),check)
            try:
                led.claim("graph-on","b"*64)
                self.assertEqual(led.reserve("graph-on",0),2024000)
                with self.assertRaisesRegex(ValueError,"slot-sequence"):
                    led.reserve("graph-on",1)
                with self.assertRaisesRegex(ValueError,"first-closure"):
                    led.claim("graph-off","c"*64)
                with self.assertRaises(sqlite3.IntegrityError):
                    led.claim("graph-on","b"*64)
                self.assertEqual(led.db.execute("SELECT settled FROM slots").fetchall(),[(None,)])
            finally:
                led.db.close()

    def test_proof_refusal_before_creating_db(self):
        with tempfile.TemporaryDirectory() as directory:
            def refuse():
                raise ValueError("proof")
            with self.assertRaisesRegex(ValueError,"proof"):
                PairLedger(Path(directory),"a"*64,("graph-on","graph-off"),refuse)
            self.assertEqual(list(Path(directory).iterdir()),[])
