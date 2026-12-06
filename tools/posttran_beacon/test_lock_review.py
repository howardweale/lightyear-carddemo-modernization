import copy
from unittest import TestCase
from .lock_review import DEPLOYED, GATES, build_candidate, finalize, verify_installed
from .schema import Refused, canonical, digest


class LockTests(TestCase):
    def setUp(self):
        self.member = {"bytes":10,"sha256":"1"*64}
        self.source = canonical({"schema":"posttran-beacon-source-review/1",
            "roles":{k:["oracle"] for k in ("generator","coverage","oracle","exporter","verifier")}, "members":{"oracle":self.member}})
        self.measured = {"static_members":{"oracle":dict(self.member)},
                         "deployed":{k:dict(self.member) for k in DEPLOYED}}
        self.c = build_candidate(self.source, digest(self.source), self.measured)
        self.review = {"schema":"posttran-beacon-lock-review/1", "candidate":digest(self.c),
            "gates":{k:{"passed":True,"evidence_sha256":"2"*64} for k in GATES},
            "dummy_receipts":"3"*64,"human_decision":"4"*64,"measurement_cost_micro_usd":0,"provider_sends":0}
    def test_rebuild_and_member_tamper(self):
        r = canonical(self.review)
        lock = finalize(self.c,digest(self.c),r,digest(r))
        args = (self.source,digest(self.source),r,digest(r),digest(self.c))
        verify_installed(digest(lock),self.measured,*args)
        for group in self.measured:
            bad = copy.deepcopy(self.measured)
            bad[group][next(iter(bad[group]))]["sha256"] = "0"*64
            with self.assertRaises(Refused):
                verify_installed(digest(lock),bad,*args)
    def test_gate_missing_false_out_of_scope(self):
        for change in ("missing","false","send","cost","stale"):
            bad = copy.deepcopy(self.review)
            if change == "missing":
                del bad["gates"][GATES[0]]
            elif change == "false":
                bad["gates"][GATES[2]]["passed"] = False
            elif change == "send":
                bad["provider_sends"] = 1
            elif change == "cost":
                bad["measurement_cost_micro_usd"] = False
            else:
                bad["candidate"] = "0"*64
            r = canonical(bad)
            with self.assertRaises(Refused):
                finalize(self.c,digest(self.c),r,digest(r))
