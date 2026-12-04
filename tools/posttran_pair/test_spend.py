"""Production arm ingress. Public test-only authorities; no login, signing or provider access."""
from types import SimpleNamespace
from unittest import TestCase
from unittest.mock import Mock, patch
from tools.posttran_pair import arm
from tools.posttran_pair.protocol import canonical, sha
from tools.posttran_pair.spend import authenticate, details, pair_plan


class SpendTests(TestCase):
    def setUp(self):
        self.raw = canonical({"schema":"heldout-public-commitment/1","commitment_sha256":"1"*64})
        self.publication = dict(release_id=1,asset_id=2,sha256=sha(self.raw),effective_at="2026-12-04T01:00:00Z")
        self.plan = pair_plan("2"*64,self.raw,self.publication,"3"*64)
        self.contract = dict(program="POSTTRAN",kind="model-spend-approval",details=details(self.plan))
        from datetime import datetime, timedelta, timezone
        due = (datetime.now(timezone.utc).date() + timedelta(days=1)).isoformat()
        event = {"content_sha256":"4"*64, "payload":{"review_after":due}}
        self.proof = dict(schema="tower-decision-proof/1", decision_sha256="4"*64, journal={"events":[event]})

    def test_pair_plan_is_one_phase(self):
        auth = Mock()
        for _arm in ("graph-off","graph-on"):
            self.assertEqual(authenticate(self.plan,self.contract,self.proof,
                             authority_required=True,authority_loader=lambda:auth),"4"*64)
        self.assertEqual(auth.spend.call_count,2)
        auth.spend.assert_called_with(self.plan,self.proof,self.contract,phase=1)
        self.assertEqual(sum(self.plan["nontransferable_micro_usd"].values()),75328000)

    def test_zero_state_on_each_proof_refusal(self):
        for failure in ("missing","wrong-plan","old-head","review-due","authority-removed"):
            with self.subTest(failure=failure):
                s = Mock()
                contract = {**self.contract,"details":dict(self.contract["details"])}
                if failure == "wrong-plan":
                    contract["details"]["plan_sha256"] = "0"*64
                p = SimpleNamespace(id="2"*64,publication_bytes=self.raw,publication_digest=sha(self.raw),
                    publication=self.publication,client="3"*64,operation="5"*64,spend_contract=contract,
                    staged_proof=None if failure=="missing" else self.proof,authority_required=True)
                s.verify_pair.return_value = p
                authority = Mock()
                if failure == "review-due":
                    from copy import deepcopy
                    p.staged_proof = deepcopy(self.proof)
                    p.staged_proof["journal"]["events"][0]["payload"]["review_after"] = "2000-01-01"
                if failure == "old-head":
                    authority.spend.side_effect = ValueError("stale-journal-head")
                with patch("tools.posttran_pair.spend.configured_authority",
                           return_value=None if failure=="authority-removed" else authority):
                    with self.assertRaises(ValueError):
                        arm.run("first",s)
                s.open_new_arm.assert_not_called()
                s.arm_balance.assert_not_called()
                s.claim_once.assert_not_called()
                s.measure_and_close.assert_not_called()


    def test_signing_and_offline_refusals(self):
        from contextlib import redirect_stderr
        import io
        from tools.posttran_pair import sign_pair
        from tools.posttran_pair.cli import command
        from tools.posttran_pair.launcher_codes import LAUNCHER_CODES
        from tools.posttran_pair.offline_check import child_refusal

        with patch.object(sign_pair.sys, "argv", ["sign_pair"]), redirect_stderr(io.StringIO()) as err:
            self.assertEqual(command("PAIR-SIGNING-REFUSED", sign_pair.main, LAUNCHER_CODES), 2)
            self.assertEqual(err.getvalue(), "PAIR-SIGNING-REFUSED operator-control-pin\n")
        self.assertEqual(child_refusal(b"MAC-CHECK-REFUSED rehearsal-pin\n"), "rehearsal-pin")
        for untrusted in (b"MAC-CHECK-REFUSED /private/file\n", b"private\nMAC-CHECK-REFUSED wire-replay\n"):
            self.assertEqual(child_refusal(untrusted), "sandbox-child")
