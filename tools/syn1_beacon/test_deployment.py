"""In-memory SYN1 review records. All artifacts are public fixture bytes."""
import unittest

from tools.posttran_beacon.lock_review import DEPLOYED, GATES
from tools.posttran_beacon.schema import Refused, canonical, decode, digest
from . import deployment, freeze
from . import test_harness


def records(put, harness):
    native = harness["native_verifier"]
    members = {name: {"bytes": 1, "sha256": native} for name in DEPLOYED}
    candidate = dict(schema="syn1-deployment-candidate/1", harness_lock=put(harness),
                     source_manifest=put(b"public source fixture"), members=members)
    subject = put(candidate)
    gates = {gate: put(dict(schema="syn1-deployment-gate/1", candidate=subject, gate=gate,
                            passed=True, evidence=put(("public " + gate).encode()))) for gate in GATES}
    review = dict(schema="syn1-deployment-review/1", candidate=subject, gates=gates)
    wrapper = dict(schema=deployment.LOCK, harness_lock=candidate["harness_lock"],
                   deployment_review=put(review))
    return candidate, review, wrapper


class DeploymentTests(unittest.TestCase):
    def setUp(self):
        f = test_harness.PublicHarnessTests()
        self.addCleanup(f.doCleanups)
        f.setUp()
        self.f = f
        self.candidate, self.review, self.wrapper = records(f.put, f.lock)

    def context(self, reviewer_pin):
        raw = canonical(self.wrapper)
        doc = dict(self.f.doc, execution_lock=digest(raw))
        return freeze.Context(canonical(doc), self.f.bindings, raw, self.f.store.__getitem__,
                              deployment_review=reviewer_pin)

    def test_versioned_binding_and_no_downgrade(self):
        sha = self.wrapper["deployment_review"]
        self.assertEqual(self.context(sha).lock, self.f.lock)
        with self.assertRaises(Refused):
            self.context(None)
        with self.assertRaisesRegex(Refused, "deployment-review-pin"):
            self.context(digest(b"unapproved"))
        with self.assertRaises(Refused):
            freeze.Context(canonical(self.f.doc), self.f.bindings, canonical(self.f.lock),
                           self.f.store.__getitem__, deployment_review=sha)

    def test_candidate_bytes_and_gate_substitutions_refuse(self):
        old = self.review["candidate"]
        self.f.store[old] = canonical(dict(self.candidate, members={}))
        with self.assertRaisesRegex(Refused, "retained-bytes"):
            self.context(self.wrapper["deployment_review"])
        self.f.store[old] = canonical(self.candidate)
        name = GATES[0]
        original = decode(self.f.store[self.review["gates"][name]])
        for change in ({"candidate":digest(b"other")}, {"passed":False}, {"gate":GATES[1]},
                       {"evidence":self.f.put(b"")}):
            with self.subTest(change=change), self.assertRaises(Refused):
                gates = dict(self.review["gates"])
                gates[name] = self.f.put(dict(original, **change))
                sha = self.f.put(dict(self.review, gates=gates))
                self.wrapper["deployment_review"] = sha
                self.context(sha)

    def test_missing_evidence_refuses(self):
        del self.f.store[self.review["gates"][GATES[-1]]]
        with self.assertRaises(KeyError):
            self.context(self.wrapper["deployment_review"])
