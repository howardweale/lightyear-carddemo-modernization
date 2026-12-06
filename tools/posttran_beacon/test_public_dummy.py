"""Synthetic contract replay only. Every external service is replaced at its boundary."""
import base64
from contextlib import ExitStack, nullcontext
from datetime import datetime, timezone
from pathlib import Path
from tempfile import TemporaryDirectory
from types import SimpleNamespace
from unittest import TestCase
from unittest.mock import Mock, patch
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from . import paired_run as run
from .history import DOMAIN
from .schema import ENVELOPE, FREEZE_V3, canonical, decode, digest
from .test_dynamic_round import dynamic
from tools.posttran_private.generator import WIDTHS


class DummySitting(TestCase):
    def sitting(self, mode, fault=None):
        with ExitStack() as ctx:
            root = Path(ctx.enter_context(TemporaryDirectory()))
            def replace(obj,name,**kw):
                return ctx.enter_context(patch.object(obj,name,**kw))
            doc = dynamic()
            doc["dispatch"] = mode
            doc["pins"]["result_policy"] = digest(Path(run.__file__).with_name("result-policy.json").read_bytes())
            raw = canonical(doc)
            c = doc["launch_not_before"] + 15
            sign_key = ec.generate_private_key(ec.SECP256R1())
            spki = sign_key.public_key().public_bytes(serialization.Encoding.DER,
                                                      serialization.PublicFormat.SubjectPublicKeyInfo)
            i = Mock(effect_database=root/"effects",spki=spki,publisher_sha256=digest(spki))
            events = []
            def sign(_, data):
                events.append("touch")
                return canonical({"schema":ENVELOPE,"statement_b64":base64.b64encode(data).decode(),
                    "signature_der_hex":sign_key.sign(DOMAIN+data,ec.ECDSA(hashes.SHA256())).hex()})
            replace(run,"operator_sign",side_effect=sign)
            i.post_commitment_and_proofs.return_value = b"public-commit-readback"
            issue = replace(run.tower,"issue",return_value={"fixture":1})
            if fault == "proof":
                issue.side_effect = ValueError("proof")
            reserve = replace(run.tower,"reserve",return_value={"fixture":2})
            owners = {a:Mock(turn=Mock(return_value=True)) for a in ("graph-on","graph-off")}
            i.isolated_owners.return_value = nullcontext(owners)
            arm = dict(operation="1"*64,status="PUBLIC_COMPLETE_HIDDEN_PENDING",jar="2"*64,build="3"*64,
                       lineage="4"*64,public_result="5"*64,models_closed="6"*64,provider_closed="7"*64,spend="8"*64)
            frozen = canonical({"schema":FREEZE_V3,"pair":doc["pair"],"funding":doc["funding"],
                "commitment_sha256":digest(raw),"tower_closure":"a"*64,"spend_proof":"9"*64,
                "closure_proofs":{"graph-on":"b"*64,"graph-off":"c"*64},"terminal_utc_second":c,
                "arms":{"graph-on":arm,"graph-off":dict(arm,operation="f"*64)},"dispatch":mode})
            replace(run.tower,"project_freeze",return_value=frozen)
            moment = datetime.fromtimestamp(c+10,timezone.utc).isoformat()
            replace(run,"timestamp",return_value=moment)
            i.new_nonce_query.return_value = b"dummy query"
            i.timestamp_once.return_value = b"dummy response"
            if fault == "reply":
                i.timestamp_once.side_effect = TimeoutError("uncertain reply")
            def publish(f,l,*args):
                self.assertEqual(f,frozen)
                (root/"ROUND-LOCK.json").write_bytes(l)
                events.append("public-selector")
                return b"fixture archive"
            i.post_atomic_freeze_lock_and_archive.side_effect = publish
            i.audit_inputs.return_value = SimpleNamespace(phase="score", evidence=root, plan_sha256=digest(raw),
                                                          policy_sha256=doc["pins"]["venue_policy"])
            def audit(args,verify_tower_freeze):
                self.assertEqual(verify_tower_freeze(raw,root),frozen)
                lock = (root/"ROUND-LOCK.json").read_bytes()
                return {"files":{"COMMITMENT.json":{"ots":"calendar-pending"},
                    "PAIR-FREEZE.json":{"ots":"calendar-pending","sha256":digest(frozen)},
                    "ROUND-LOCK.json":{"sha256":digest(lock),"round":decode(lock)["reveal_round"]}}}
            replace(run,"audit",side_effect=audit)
            def pulse(chain,r):
                self.assertIn("public-selector",events)
                return {"round":r,"signature":"00"*48}
            i.wait_exact_pulse.side_effect = pulse
            replace(run,"derive",return_value=bytes(32))
            def obs(inputs):
                return dict(dds={n:(base64.b64encode(inputs[n]).decode() if n in inputs else None)
                                 for n in WIDTHS},rc=0,stdout="",stderr="")
            i.capture_ordinary.side_effect = lambda inputs,_:obs(inputs)
            i.capture_pinned_jar.side_effect = lambda a,o,j,inputs:obs(inputs)
            i.retain_case_evidence.side_effect = lambda index,b:digest(b)
            i.post_result_and_verify.side_effect = lambda raw: raw
            if fault:
                with self.assertRaises((TimeoutError,ValueError)):
                    run.sign_and_go(i,raw)
                void = decode(i.post_result_and_verify.call_args.args[0])
                self.assertEqual(void["status"],"VOID_UNSCORED")
                self.assertNotIn("arms",void)
                i.post_result_and_verify.assert_called_once()
                if fault == "proof":
                    reserve.assert_not_called()
                    i.isolated_owners.assert_not_called()
                else:
                    i.timestamp_once.assert_called_once()
                    i.wait_exact_pulse.assert_not_called()
                import sqlite3
                with self.assertRaises(sqlite3.IntegrityError):
                    run.sign_and_go(i,raw)
            else:
                result = decode(run.sign_and_go(i,raw))
                self.assertEqual(result["arms"],dict.fromkeys(owners,{"matched":64,"total":64}))
                self.assertEqual(i.capture_ordinary.call_count,128)
                self.assertEqual(i.capture_pinned_jar.call_count,128)
                self.assertEqual(i.retain_case_evidence.call_count,64)
                i.post_result_and_verify.assert_called_once_with(canonical(result))
                self.assertEqual(i.timestamp_once.call_count,1)
            self.assertEqual(events.count("touch"),1)

    def test_concurrent(self):
        self.sitting("concurrent")

    def test_alternating(self):
        self.sitting("fixed-alternation-on-off")

    def test_proof_refusal(self):
        self.sitting("concurrent","proof")

    def test_ambiguous_timestamp(self):
        self.sitting("concurrent","reply")
