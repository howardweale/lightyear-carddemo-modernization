"""Offline contract tests for the one-touch pair mandate."""
from copy import deepcopy
from unittest import TestCase

from .mandate import ACTIONS, SPEND, TASK_FREEZE, mandate, tower_freeze
from .schema import FUNDING, FREEZE_V2, PIN_FIELDS, PLAN_V2, Refused, canonical, digest, pair_key


def example():
    pins = dict.fromkeys((*PIN_FIELDS, "protocol", "venue_policy", "tower_authority", "result_policy"), "a"*64)
    pins["task_freeze"] = TASK_FREEZE
    return dict(schema=PLAN_V2, funding=FUNDING, pair=pair_key(FUNDING), pins=pins,
                venue_id=1485050244, chain=dict(hash="b"*64, public_key="cc"*48,
                scheme="bls-unchained-g1-rfc9380", genesis=1700000000, period=3),
                launch_not_before=1700000900, launch_before=1700001200, freeze_before=1700020520,
                reveal_round=7441, dispatch="concurrent", spend=deepcopy(SPEND),
                actions=list(ACTIONS), case_count=64, disclosure="digest-only", seed_rule="POSTTRAN-BEACON-SEED-v1")


class MandateTest(TestCase):
    def test_signed_dispatch_and_schedule(self):
        doc = example()
        for mode in ("concurrent", "fixed-alternation-on-off"):
            doc["dispatch"] = mode
            self.assertEqual(mandate(canonical(doc)), (doc, doc["launch_not_before"]))
        for changes in (dict(order_round=5), dict(dispatch="choose-after-first-send"),
                        dict(reveal_round=7440), dict(reveal_round=7442),
                        dict(launch_before=doc["launch_not_before"]), dict(freeze_before=1700020519),
                        dict(actions=ACTIONS[:-1]), dict(funding="d"*64)):
            with self.subTest(changes=changes), self.assertRaises(Refused):
                mandate(canonical(dict(doc, **changes)))

    def test_nontransferable_holds_and_exact_types(self):
        doc = example()
        edits = [dict(combined_cap_micro_usd=75340001), dict(combined_cap_micro_usd=75340000.0),
                 dict(provider_retries=False), dict(tier="standard"),
                 dict(arm_holds_micro_usd={"graph-on":37665000, "graph-off":37663000})]
        for edit in edits:
            with self.subTest(edit=edit), self.assertRaises(Refused):
                mandate(canonical(dict(doc, spend={**doc["spend"], **edit})))

    def test_freeze_requires_both_distinct_closures(self):
        raw = canonical(example())
        arm = dict(operation="0"*64,status="PUBLIC_FAIL",jar=None,build=None,lineage=None,
                   public_result="d"*64,models_closed="e"*64,provider_closed="f"*64,spend="8"*64)
        f = dict(schema=FREEZE_V2, funding=FUNDING, pair=pair_key(FUNDING),
                 commitment_sha256=digest(raw), dispatch="concurrent", tower_closure="4"*64,
                 spend_proof="5"*64, closure_proofs={"graph-on":"6"*64,"graph-off":"7"*64},
                 arms={"graph-on":arm, "graph-off":dict(arm,operation="1"*64)})
        frozen = canonical(f)
        self.assertEqual(tower_freeze(frozen, raw), f)
        from .audit import verify_automatic_freeze
        with self.assertRaisesRegex(Refused, "tower-verifier-required"):
            verify_automatic_freeze(frozen, raw, None, None)
        with self.assertRaisesRegex(Refused, "tower-projection"):
            verify_automatic_freeze(frozen, raw, None, lambda *_: canonical(dict(f, spend_proof="9"*64)))
        verify_automatic_freeze(frozen, raw, None, lambda *_: canonical(f))
        for edit in (dict(closure_proofs={"graph-on":"6"*64}), dict(dispatch="fixed-alternation-on-off"),
                     dict(closure_proofs=dict.fromkeys(f["arms"], "7"*64)), dict(commitment_sha256="c"*64)):
            with self.subTest(edit=edit), self.assertRaises(Refused):
                tower_freeze(canonical(dict(f, **edit)),raw)
