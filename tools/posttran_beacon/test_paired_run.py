from pathlib import Path
from tempfile import TemporaryDirectory
from threading import Event
from unittest import TestCase
from unittest.mock import Mock

from .run_record import RunRecord
from .scheduler import dispatch
from .schema import Refused, digest
from .score import aggregate, observation


class ProtocolTests(TestCase):
    def test_unknown_dispatch_never_repeated(self):
        with TemporaryDirectory() as d:
            path = Path(d) / "effects"
            pair, commit = "1"*64, "2"*64
            call = Mock(side_effect=TimeoutError)
            with self.assertRaises(TimeoutError):
                RunRecord(path,pair,commit).once("freeze-tsa-dispatch", commit, call)
            import sqlite3
            with self.assertRaises(sqlite3.IntegrityError):
                RunRecord(path,pair,commit).once("freeze-tsa-dispatch", commit, call)
            call.assert_called_once()
            with self.assertRaises(Refused):
                RunRecord(path,pair,"3"*64)

    def test_fixed_order_and_stop(self):
        names = ("graph-on","graph-off")
        log = []
        def owner(arm):
            def turn(slot, deadline, stop):
                log.append((arm,slot))
                return slot == (0 if arm == names[0] else 2)
            return Mock(turn=turn)
        dispatch("fixed-alternation-on-off", {a:owner(a) for a in names}, Event())
        self.assertEqual(log, [(names[0],0),(names[1],0),(names[1],1),(names[1],2)])
        bad = {a:Mock() for a in names}
        bad[names[0]].turn.side_effect = TimeoutError
        stop = Event()
        with self.assertRaises(TimeoutError):
            dispatch("fixed-alternation-on-off",bad,stop)
        self.assertTrue(stop.is_set())
        bad[names[1]].turn.assert_not_called()

    def test_concurrent_owners(self):
        from threading import Barrier
        both = Barrier(2,timeout=3)
        def first(slot,deadline,stop):
            self.assertEqual(slot,0)
            both.wait()
            return True
        owners = {a:Mock(turn=Mock(side_effect=first)) for a in ("graph-on","graph-off")}
        dispatch("concurrent", owners, Event())
        for worker in owners.values():
            worker.turn.assert_called_once()

    def test_common_population_scoring_and_absence(self):
        import base64
        from tools.posttran_private.generator import WIDTHS
        def obs(inputs, rc=0):
            return {"dds":{k:base64.b64encode(inputs[k]).decode() if k in inputs else None for k in WIDTHS},
                    "rc":rc, "stdout":"", "stderr":""}
        row = {"jar":"e"*64,"operation":"a"*64,"status":"PUBLIC_COMPLETE_HIDDEN_PENDING"}
        freeze = {"arms":{"graph-on":row,"graph-off":dict(row,operation="b"*64)}}
        seen = {"graph-on":[],"graph-off":[]}
        def candidate(arm,op,jar,inputs):
            seen[arm].append(tuple(inputs.items()))
            actual = obs(inputs)
            if arm == "graph-off" and "DALYTRAN" not in inputs:
                actual["dds"]["DALYTRAN"] = ""
            return actual
        oracle = Mock(side_effect=lambda inputs,i:obs(inputs))
        scores, trace = aggregate(freeze, bytes(32), oracle, candidate)
        self.assertEqual((scores["graph-on"]["matched"],scores["graph-off"]["matched"]),(64,60))
        self.assertEqual(seen["graph-on"],seen["graph-off"])
        self.assertEqual(oracle.call_count,128)
        self.assertEqual(len(trace),64)
        freeze["arms"]["graph-off"] = dict(row,status="PUBLIC_FAIL",jar=None)
        scores,_ = aggregate(freeze,bytes(32),oracle,candidate)
        self.assertEqual(scores["graph-off"],{"status":"PUBLIC_FAIL","total":0})

    def test_reference_disagreement_stops_both(self):
        from tools.posttran_private.generator import WIDTHS
        outputs = {"dds":dict.fromkeys(WIDTHS,""),"stdout":"","stderr":"","rc":0}
        freeze = {"arms":{"graph-on":{"status":"PUBLIC_COMPLETE_HIDDEN_PENDING","jar":"c"*64}}}
        worker = Mock()
        with self.assertRaisesRegex(Refused,"oracle-nondeterminism"):
            aggregate(freeze,bytes(32),Mock(side_effect=[outputs,dict(outputs,rc=12)]),worker)
        worker.assert_not_called()

    def test_finish_pair_locks_the_verified_fractional_timestamp(self):
        from contextlib import ExitStack, nullcontext
        from unittest.mock import patch
        from . import paired_run
        from .schema import canonical, decode

        when = "1970-01-01T00:21:40.500000+00:00"
        pair = "a" * 64
        plan = {"pair": pair, "dispatch": "fixed-alternation-on-off",
                "launch_not_before": 1000, "launch_before": 1200,
                "freeze_before": 5000, "chain": {"genesis": 1000, "period": 3, "hash": "b" * 64}}
        raw = canonical(plan)
        frozen = canonical({"terminal_utc_second": 1300, "commitment_sha256": digest(raw)})
        install = Mock()
        owners = {arm: Mock(turn=Mock(return_value=True)) for arm in ("graph-on", "graph-off")}
        install.isolated_owners.return_value = nullcontext(owners)
        install.new_nonce_query.return_value = b"query"
        install.timestamp_once.return_value = b"response"
        install.post_atomic_freeze_lock_and_archive.return_value = b"published"
        with TemporaryDirectory() as tmp, ExitStack() as patches:
            record = RunRecord(Path(tmp) / "effects", pair, digest(raw))
            patches.enter_context(patch.object(paired_run.tower, "issue", return_value={"proof": 1}))
            patches.enter_context(patch.object(paired_run.tower, "reserve", return_value={"holds": 2}))
            patches.enter_context(patch.object(paired_run, "verified_projection", return_value=frozen))
            patches.enter_context(patch.object(paired_run, "timestamp", return_value=when))
            patches.enter_context(patch.object(paired_run, "score", return_value=b"scored"))
            result = paired_run.finish_pair(install, record, raw, b"envelope", plan)
        self.assertEqual(result, b"scored")
        freeze_bytes, lock_bytes, query, reply, deadline = install.post_atomic_freeze_lock_and_archive.call_args.args
        self.assertEqual((freeze_bytes, query, reply, deadline), (frozen, b"query", b"response", 2200))
        lock = decode(lock_bytes)
        self.assertEqual(lock["reveal_round"], 702)
        self.assertEqual(lock["gen_time_utc"], when)
        install.require_before_cutoff_and_no_early_round.assert_called_once_with(2200, plan["chain"], 702)
