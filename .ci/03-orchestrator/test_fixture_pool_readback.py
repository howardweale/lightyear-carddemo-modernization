import json
import sqlite3
import tempfile
import unittest
from pathlib import Path

from fixture_pool_readback import readback
from synthetic_worker_pool import FakeTransport, Job, SyntheticPool


class ReadbackTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        base = Path(tmp.name)
        self.path = base / "fake.db"
        self.transport = FakeTransport(base / "fake-inbox.db")
        self.pool = SyntheticPool.create(self.path, self.transport, capacity=2,
                                         run_cap_microdollars=5, jobs=[Job(5, 5, 2), Job(0, 0)])
        self.db = sqlite3.connect(self.path.as_uri() + "?mode=ro", uri=True)
        self.addCleanup(self.db.close)

    def test_waiting_and_stable_digest(self):
        first = readback(self.db)
        self.assertEqual(first, readback(self.db))
        self.assertEqual(json.loads(first[0])["occupied_slots"], 0)
        self.assertEqual(self.db.total_changes, 0)

    def test_ambiguous_dispatch_keeps_slot_and_reservation(self):
        c = self.pool.claim(0)
        self.pool.attest(c, self.transport.observe(c))
        self.pool.dispatch_intent(c)
        row = json.loads(readback(self.db)[0])
        self.assertEqual((row["occupied_slots"], row["held"], row["settled"]), (1, 5, 0))
        self.assertEqual(row["jobs"][0]["latest"], "dispatching")

    def test_fence_then_finish_preserves_generations(self):
        self.pool.fence(self.pool.claim(0))
        c = self.pool.claim(0)
        self.pool.attest(c, self.transport.observe(c))
        receipt = self.pool.deliver(self.pool.dispatch_intent(c))
        self.pool.reconcile(c)
        self.pool.finish(receipt)
        row = json.loads(readback(self.db)[0])
        self.assertEqual((row["occupied_slots"], row["held"], row["settled"]), (0, 0, 5))
        self.assertEqual(row["jobs"][0]["attempts"], 2)
        self.assertEqual(row["jobs"][0]["latest"], "finished")

    def test_inconsistent_fixture_state_refuses(self):
        self.pool.claim(0)
        with sqlite3.connect(self.path) as writer:
            writer.execute("UPDATE attempts SET held=0")
        with self.assertRaisesRegex(ValueError, "active-accounting"):
            readback(self.db)
