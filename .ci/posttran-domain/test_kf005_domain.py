import copy
import json
import tempfile
import unittest
from hashlib import sha256
from pathlib import Path
from unittest.mock import patch
from zipfile import ZipFile, ZIP_STORED

import kf005_domain as dom
import make_public_fixtures as gen

class TestDomainBinding(unittest.TestCase):
    def setUp(self):
        temp=tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.out=Path(temp.name)/"fixtures"
        self.policy=dom.HERE/dom.NAMES["public"]
        self.request=copy.deepcopy(dom.PUBLIC_REQUEST)

    def materialize(self):
        return gen.make(self.out,self.policy,self.request)

    def test_16_unchanged_and_adverse_cases(self):
        record=self.materialize()
        self.assertEqual(record,dom.verify_public(self.out))
        self.assertFalse(record["run_authority"])
        self.assertEqual(sha256((self.out/"catalog.json").read_bytes()).hexdigest(),dom.PUBLIC_CATALOG)
        with ZipFile(self.out/"public-fixtures.zip") as z:
            c=json.loads(z.read("catalog.json"))["cases"]
            self.assertEqual(c["W08"]["dds"]["ACCTFILE"]["records"],0)
            daily=z.read("W15/DALYTRAN.fb")
            self.assertEqual(len(daily),700)
            self.assertEqual(daily[:16],daily[350:366])
            self.assertEqual(c["W16"]["absent_dds"],["DALYTRAN"])
            self.assertNotIn("W16/DALYTRAN.fb",z.namelist())

    def test_public_generator_rejects_injection_before_creation(self):
        self.request["runtime_interventions"]=[{"site":"CBTRN02C:554","operation":"REWRITE","status":"23"}]
        with patch.object(gen,"materialize",side_effect=AssertionError("must not construct fixtures")):
            with self.assertRaisesRegex(ValueError,"runtime-intervention"):
                self.materialize()
        self.assertFalse(self.out.exists())

    def test_heldout_plan_rejects_same_injection(self):
        self.request["runtime_interventions"]=["554-rewrite-error"]
        with self.assertRaisesRegex(ValueError,"runtime-intervention"):
            dom.heldout_contract(dom.HERE/dom.NAMES["heldout"],self.request)

    def test_generator_plan_cannot_expand_before_only_operations(self):
        for scope in ("public","heldout"):
            for change in ({"input_operations":["construct-before-images","delete-account-after-read"]},
                           {"store":"shared-writer"},{"fault_overrides":{}},{"outcome_filter":"skip-on-109"}):
                with self.subTest(scope=scope,change=change), self.assertRaises(ValueError):
                    dom.validate_case_plan(dict(self.request,**change),scope=scope)

    def test_policy_widening_refused_at_entry(self):
        for scope in ("public","heldout"):
            path=dom.HERE/dom.NAMES[scope]
            altered=self.out.with_suffix(".json")
            altered.write_bytes(dom.json_bytes(dict(dom.read_object(path),permitted_runtime_interventions=["109"])))
            with self.subTest(scope=scope),self.assertRaisesRegex(ValueError,"runtime-intervention"):
                dom.reviewed_plan(altered,scope)

    def test_holder_policy_swap_and_unbound_producer_refused(self):
        with self.assertRaisesRegex(ValueError,"generator-scope"):
            gen.make(self.out,dom.HERE/dom.NAMES["heldout"],self.request)
        with self.assertRaisesRegex(ValueError,"generator-scope"):
            dom.heldout_contract(self.policy,self.request)
        path=self.out.with_suffix(".json")
        policy=dom.read_object(dom.HERE/dom.NAMES["heldout"])
        path.write_bytes(dom.json_bytes(dict(policy,generator_sha256="1"*64)))
        with self.assertRaisesRegex(ValueError,"generator-policy-pin"):
            dom.heldout_contract(path,self.request)

    def test_heldout_contract_review_cannot_admit(self):
        row=dom.heldout_contract(dom.HERE/dom.NAMES["heldout"],self.request)
        self.assertEqual(row["status"],"PENDING_FROZEN_PRODUCER")
        self.assertIsNone(row["generator_sha256"])
        self.assertFalse(row["run_authority"])

    def test_replaced_admission_refused(self):
        row=self.materialize()
        (self.out/"PUBLIC-ADMISSION.json").write_bytes(dom.json_bytes(dict(row,domain_policy_sha256="0"*64)))
        with self.assertRaisesRegex(ValueError,"admission-bytes"):
            dom.verify_public(self.out)

    def test_identical_catalog_alone_is_insufficient(self):
        self.materialize()
        path=self.out/"public-fixtures.zip"
        with ZipFile(path) as archive:
            data={name:archive.read(name) for name in archive.namelist()}
        data["W03/ACCTFILE.fb"]=b" "*len(data["W03/ACCTFILE.fb"])
        with ZipFile(path,"w",compression=ZIP_STORED) as archive:
            for name,value in data.items(): archive.writestr(name,value)
        with self.assertRaisesRegex(ValueError,"dd-join"):
            dom.verify_public(self.out)

    def test_unexpected_failures_are_retained(self):
        self.assertEqual(dom.evaluation_disposition("reference_account_rewrite_invalid_key"),"stop-preserve-review")
        self.assertEqual(dom.evaluation_disposition("unknown"),"stop-preserve-review")
        self.assertEqual(dom.evaluation_disposition("candidate_account_rewrite_invalid_key"),"compare-all-channels")
        with self.assertRaises(ValueError): dom.evaluation_disposition("resample")

    def test_duplicate_keys_refused(self):
        with self.assertRaisesRegex(ValueError,"duplicate-field"):
            dom.parse(b'{"scope":"heldout","scope":"public"}')

if __name__=="__main__":
    unittest.main()
