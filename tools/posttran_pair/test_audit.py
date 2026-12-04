from datetime import datetime, timezone
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from tools.posttran_pair.audit_bundle import close
from tools.posttran_pair.journal import existing, verify_sitting
from tools.posttran_pair.protocol import FREEZE, FUNDING, canonical, issue, sha


class AuditTests(unittest.TestCase):
    def test_issue_then_close_and_import_idempotency(self):
        now = datetime(2026,12,3,19,tzinfo=timezone.utc)
        decision = dict(schema="posttran-attended-decision/1",action="offline-check",
                        operation="1"*64,arm="none",funding=FUNDING,freeze=FREEZE,
                        valid_from="2026-12-03T18:59:00+00:00",valid_until="2026-12-03T20:59:00+00:00",
                        bindings={k:"2"*64 for k in ("dummy","kit","sandbox")})
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            digest = sha(canonical(decision))
            with self.assertRaisesRegex(ValueError,"confirmation"):
                issue(root,decision,"offline-check",report=lambda msg: None,confirm=lambda:"wrong",clock=lambda:now)
            self.assertEqual(list(root.iterdir()), [])
            issue(root,decision,"offline-check",report=lambda msg:None,confirm=lambda:digest[:16],clock=lambda:now)
            anchor = close(root,"mac-check","1"*64,"closed")
            raw = (root/"SITTING.json").read_bytes()
            payload = verify_sitting(raw,anchor)
            self.assertEqual(payload["receipts"],[{"action":"offline-check","sha256":digest}])
            event = dict(kind="posttran_sitting_receipts_recorded",payload=payload,content_sha256="3"*64)
            self.assertEqual(existing([event],payload),"3"*64)
            with self.assertRaisesRegex(ValueError,"sitting-conflict"):
                existing([event],{**payload,"terminal":"refused"})
            with self.assertRaisesRegex(ValueError,"sitting-digest"):
                verify_sitting(raw+b" ",anchor)
