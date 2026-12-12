from concurrent.futures import ThreadPoolExecutor
from dataclasses import replace
from pathlib import Path
import sqlite3
import subprocess
import sys
import tempfile
import threading
import unittest
from unittest.mock import patch

from lightyear_factory import synthetic_worker_pool as pool


class SyntheticPoolTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        root = Path(temp.name)
        self.scheduler_file = root / "scheduler.sqlite"
        self.worker_file = root / "fixture-inbox.sqlite"
        self.worker = pool.FakeTransport(self.worker_file)

    def create(self, jobs, capacity=2, cap=100):
        return pool.SyntheticPool.create(self.scheduler_file, self.worker, capacity=capacity,
                                         run_cap_microdollars=cap, jobs=jobs)

    def executions(self):
        db = sqlite3.connect(self.worker_file)
        try:
            return db.execute("SELECT count(*) FROM executions").fetchone()[0]
        finally:
            db.close()

    def message(self, scheduler, claim):
        scheduler.attest(claim, self.worker.observe(claim))
        return scheduler.dispatch_intent(claim)

    def test_n_plus_one_claims_compete_for_n_slots(self):
        scheduler = self.create([pool.Job(10, 10)] * 3)
        barrier = threading.Barrier(3)

        def compete(job_id):
            barrier.wait(timeout=10)
            try:
                return scheduler.claim(job_id)
            except pool.Refused as error:
                return str(error)

        with ThreadPoolExecutor(max_workers=3) as executor:
            outcomes = list(executor.map(compete, range(3)))
        self.assertEqual(outcomes.count("capacity"), 1)
        self.assertEqual(sum(isinstance(item, pool.Claim) for item in outcomes), 2)
        self.assertEqual(scheduler.accounting(), (20, 0))
        self.assertEqual(self.executions(), 0)

    def test_duplicate_delivery_executes_once_and_returns_same_receipt(self):
        scheduler = self.create([pool.Job(10, 10)])
        claim = scheduler.claim(0)
        message = self.message(scheduler, claim)
        with ThreadPoolExecutor(max_workers=2) as executor:
            receipts = list(executor.map(scheduler.deliver, [message, message]))
        self.assertEqual(receipts[0], receipts[1])
        self.assertEqual(receipts[0], scheduler.reconcile(claim))
        scheduler.finish(receipts[0])
        self.assertEqual(self.executions(), 1)
        self.assertEqual(scheduler.accounting(), (0, 10))

    def test_attestation_replay_refuses_on_same_and_new_generation(self):
        scheduler = self.create([pool.Job(10, 10, max_attempts=2)])
        first = scheduler.claim(0)
        proof = self.worker.observe(first)
        scheduler.attest(first, proof)
        with self.assertRaisesRegex(pool.Refused, "stale-or-invalid-attempt"):
            scheduler.attest(first, proof)
        scheduler.fence(first)
        second = scheduler.claim(0)
        self.assertGreater(second.generation, first.generation)
        with self.assertRaisesRegex(pool.Refused, "fixture-attestation"):
            scheduler.attest(second, proof)
        scheduler.attest(second, self.worker.observe(second))
        self.assertEqual(self.executions(), 0)

    def test_crash_after_send_before_ack_is_reconciled_without_redelivery(self):
        scheduler = self.create([pool.Job(10, 10), pool.Job(10, 10)], capacity=1)
        claim = scheduler.claim(0)
        message = self.message(scheduler, claim)
        # Kill just this synthetic dispatcher after the receiver committed its receipt.
        code = (
            "import os,sys; from pathlib import Path; sys.path.insert(0, sys.argv[1]); "
            "from lightyear_factory import synthetic_worker_pool as p; "
            "s=p.SyntheticPool(Path(sys.argv[2]),p.FakeTransport(Path(sys.argv[3]))); "
            "s.deliver(p.Delivery(p.Claim(0,1,sys.argv[4]),p.FIXTURE_DIGEST)); os._exit(73)"
        )
        result = subprocess.run([sys.executable, "-I", "-B", "-c", code,
                                 str(Path(pool.__file__).resolve().parents[1]), str(self.scheduler_file),
                                 str(self.worker_file), message.claim.challenge], timeout=20)
        self.assertEqual(result.returncode, 73)
        recovered = pool.SyntheticPool(self.scheduler_file, pool.FakeTransport(self.worker_file))
        with self.assertRaisesRegex(pool.Refused, "capacity"):
            recovered.claim(1)
        self.assertEqual(recovered.accounting(), (10, 0))
        recovered.finish(recovered.reconcile(claim))
        self.assertEqual(recovered.accounting(), (0, 10))
        self.assertEqual(self.executions(), 1)
        self.assertEqual(recovered.claim(1).job, 1)

    def test_fenced_late_result_cannot_complete_replacement(self):
        scheduler = self.create([pool.Job(20, 10, max_attempts=2)])
        first = scheduler.claim(0)
        message = self.message(scheduler, first)
        late = scheduler.deliver(message)
        scheduler.fence(first)
        second = scheduler.claim(0)
        scheduler.deliver(self.message(scheduler, second))
        receipt = scheduler.reconcile(second)
        with self.assertRaisesRegex(pool.Refused, "stale-or-invalid-attempt"):
            scheduler.finish(late)
        with self.assertRaisesRegex(pool.Refused, "stale-or-invalid-attempt"):
            scheduler.deliver(message)
        self.assertEqual(scheduler.accounting(), (10, 10))
        scheduler.finish(receipt)
        self.assertEqual(scheduler.accounting(), (0, 20))

    def test_unresolved_delivery_retains_reservation_until_confirmed_stop(self):
        scheduler = self.create([pool.Job(9, 9), pool.Job(9, 9)], capacity=1)
        first = scheduler.claim(0)
        message = self.message(scheduler, first)
        with self.assertRaisesRegex(pool.Refused, "delivery-unresolved"):
            scheduler.reconcile(first)
        with self.assertRaisesRegex(pool.Refused, "capacity"):
            scheduler.claim(1)
        scheduler.fence(first)
        with self.assertRaisesRegex(pool.Refused, "delivery-fenced"):
            self.worker._deliver(message)  # a copy already in transit reaches the fixture endpoint
        self.assertEqual(scheduler.accounting(), (0, 0))
        self.assertEqual(self.executions(), 0)

    def test_job_budget_counts_previous_attempt_after_fencing(self):
        scheduler = self.create([pool.Job(19, 10, max_attempts=2)], cap=100)
        first = scheduler.claim(0)
        scheduler.deliver(self.message(scheduler, first))
        scheduler.fence(first)
        with self.assertRaisesRegex(pool.Refused, "job-spend-cap"):
            scheduler.claim(0)
        self.assertEqual(scheduler.accounting(0), (0, 10))
        self.assertEqual(self.executions(), 1)

    def test_lost_stop_ack_holds_slot_and_budget_until_same_fence_reconciles(self):
        scheduler = self.create([pool.Job(10, 10), pool.Job(10, 10)], capacity=1)
        first = scheduler.claim(0)
        scheduler.deliver(self.message(scheduler, first))
        stop = self.worker.stop

        def lose_ack(claim):
            stop(claim)
            raise ConnectionError("synthetic lost acknowledgement")

        with patch.object(self.worker, "stop", side_effect=lose_ack):
            with self.assertRaises(ConnectionError):
                scheduler.fence(first)
        self.assertEqual(scheduler.accounting(), (10, 0))
        with self.assertRaisesRegex(pool.Refused, "capacity"):
            scheduler.claim(1)
        scheduler.fence(first)
        self.assertEqual(scheduler.accounting(), (0, 10))

    def test_run_cap_counts_live_reservations_and_settled_charges(self):
        scheduler = self.create([pool.Job(8, 8), pool.Job(5, 5), pool.Job(2, 2)], capacity=3, cap=10)
        first = scheduler.claim(0)
        with self.assertRaisesRegex(pool.Refused, "run-spend-cap"):
            scheduler.claim(1)
        last = scheduler.claim(2)  # equality with the cap is permitted
        self.assertEqual(scheduler.accounting(), (10, 0))
        for claim in (first, last):
            scheduler.deliver(self.message(scheduler, claim))
            scheduler.finish(scheduler.reconcile(claim))
        with self.assertRaisesRegex(pool.Refused, "run-spend-cap"):
            scheduler.claim(1)
        self.assertEqual(scheduler.accounting(), (0, 10))
        self.assertEqual(self.executions(), 2)

    def test_zero_cap_and_unapproved_context_stop_before_worker_execution(self):
        scheduler = self.create([pool.Job(0, 1), pool.Job(0, 0)], cap=0)
        with self.assertRaisesRegex(pool.Refused, "job-spend-cap"):
            scheduler.claim(0)
        claim = scheduler.claim(1)
        proof = self.worker.observe(claim)
        wrong = "0" * 64  # synthetic digest outside the single public fixture allowlist
        with self.assertRaisesRegex(pool.Refused, "fixture-attestation"):
            scheduler.attest(claim, replace(proof, input_digest=wrong))
        message = self.message(scheduler, claim)
        with self.assertRaisesRegex(pool.Refused, "public-fixture-required"):
            scheduler.deliver(replace(message, input_digest=wrong))
        self.assertEqual(self.executions(), 0)
        self.assertEqual(scheduler.accounting(), (0, 0))
