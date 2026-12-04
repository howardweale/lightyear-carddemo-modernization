import base64
from contextlib import nullcontext
from unittest import TestCase
from unittest.mock import Mock
from lightyear_control_tower.posttran_receipt_export import close_and_export
from lightyear_control_tower.decisions import canonical


class ClosedExportTests(TestCase):
    def test_original_float_bytes_and_closed_head(self):
        service = Mock(scope="factory", lock=nullcontext())
        session = dict(id="session",actor=dict(id="howard",kind="human"))
        service._write_access.return_value = session
        service.sessions = {"token": session}
        service.transaction.return_value = nullcontext(None)
        def event(n, kind, outcome):
            return {"kind":"tower_decision","content_sha256":str(n)*64,"actor":session["actor"],
                    "payload":{"kind":kind,"outcome":outcome,
                    "validation":{"contract":{"program":"POSTTRAN","details":{"business_coverage":1.0}}}}}
        one = event(1,"model-spend-approval","approve")
        two = event(2,"factory-decision-backfill","accept")
        service.events.return_value = [two,one]
        service.append.return_value = {"kind":"session_ended","content_sha256":"3"*64}
        service.sign.side_effect = lambda obj:obj
        result = close_and_export(service,"token",{"spend":"1"*64,"backfill":"2"*64})
        self.assertNotIn("token",service.sessions)
        for label, n in (("spend",1),("backfill",2)):
            raw = base64.b64decode(result[label],validate=True)
            self.assertIn(b'"business_coverage":1.0',raw)
            self.assertIn(b'"decision_sha256":'+canonical(str(n)*64),raw)
            self.assertIn(b'"journal_head_sha256":'+canonical("3"*64),raw)
