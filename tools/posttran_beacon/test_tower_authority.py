"""Public fixtures for review against the PR 1 dynamic-round dependency."""
import base64
import hashlib
import json
import sqlite3
import tempfile
import threading
import unittest
from contextlib import ExitStack
from datetime import datetime, timezone
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec, ed25519

from lightyear_control_tower.decisions import DecisionService
from lightyear_control_tower.verification import DecisionVerificationError
from tools.posttran_beacon.history import DOMAIN
from tools.posttran_beacon.schema import ENVELOPE, Refused, canonical, digest
from tools.posttran_beacon.test_dynamic_round import dynamic
from lightyear_control_tower import posttran_beacon_authority as route


class AuthorityTests(unittest.TestCase):
    def setUp(self):
        stack = ExitStack()
        self.addCleanup(stack.close)
        self.tmp = Path(stack.enter_context(tempfile.TemporaryDirectory()))
        s = self.service = DecisionService.__new__(DecisionService)
        s.database, s.scope, s.lock = self.tmp / "db", "factory", threading.RLock()
        s.key = ed25519.Ed25519PrivateKey.generate()
        s.public_key = s.key.public_key().public_bytes(serialization.Encoding.PEM,
                                                       serialization.PublicFormat.SubjectPublicKeyInfo)
        s.key_id = hashlib.sha256(s.public_key).hexdigest()
        with sqlite3.connect(s.database) as db:
            db.execute("CREATE TABLE events(sequence INTEGER PRIMARY KEY,envelope TEXT NOT NULL)")
        with s.transaction() as db:
            s.append(db, "fixture_genesis", {}, {"kind": "fixture"})
        self.trust = SimpleNamespace(signed_only=True, public_key=s.public_key)
        self.anchor()
        stack.enter_context(patch.object(route, "configured_authority", return_value=self.trust))
        self.key = ec.generate_private_key(ec.SECP256R1())
        spki = self.key.public_key().public_bytes(serialization.Encoding.DER,
                                                  serialization.PublicFormat.SubjectPublicKeyInfo)
        self.doc = dynamic()
        now = int(datetime.now(timezone.utc).timestamp())
        self.doc.update(launch_not_before=now-300, launch_before=now+300, freeze_before=now+20500)
        self.doc["pins"]["tower_authority"] = route.authority_pin(SimpleNamespace(role="campaign-authorizer",
            purpose="posttran-beacon-pair", actor_id="fixture", publisher_sha256=digest(spki),
            client_sha256="5"*64), s.public_key)
        self.raw = canonical(self.doc)
        self.envelope = canonical(dict(schema=ENVELOPE, statement_b64=base64.b64encode(self.raw).decode(),
                                        signature_der_hex=self.key.sign(DOMAIN + self.raw, ec.ECDSA(hashes.SHA256())).hex()))
        args = SimpleNamespace(phase="reservation", plan_sha256=digest(self.raw),
                               policy_sha256=self.doc["pins"]["venue_policy"])
        self.install = SimpleNamespace(actor_id="fixture", role="campaign-authorizer", scope="factory",
            purpose="posttran-beacon-pair", spki=spki, publisher_sha256=digest(spki),
            pins=self.doc["pins"], chain=self.doc["chain"], venue_id=self.doc["venue_id"],
            client_sha256="5"*64, reservation_audit_inputs=lambda _: args,
            verify_exclusive_entitlement=lambda _: "6"*64, verify_current_flex_and_rate_caps=lambda _: "7"*64)
        stack.enter_context(patch.object(route, "audit", return_value={
            "files": {"COMMITMENT.json": {"sha256": digest(self.raw)}}}))

    def events(self):
        with self.service.connect() as db:
            return self.service.events(db)

    def anchor(self):
        self.trust.head = self.events()[-1]["content_sha256"]

    def issue(self):
        return route.issue(self.service, self.install, self.envelope)

    def reserve(self, proof):
        return route.reserve(self.service, self.install, self.envelope, proof)

    def journal(self):
        self.anchor()
        return self.service.sign(dict(record_type="tower-journal-export/1", scope="factory",
                                      journal_head_sha256=self.trust.head, events=self.events()))

    def test_roles_before_parsing(self):
        for role in ("agent", "auditor"):
            self.install.role = role
            with self.assertRaisesRegex(Refused, "publisher-role"):
                route.issue(self.service, self.install, b"invalid")
        self.assertEqual(len(self.events()), 1)

    def test_bad_signature_or_migration_before_issue(self):
        env = json.loads(self.envelope)
        env["signature_der_hex"] = "00"
        with self.assertRaisesRegex(Refused, "mandate-signature"):
            route.issue(self.service, self.install, canonical(env))
        self.install.verify_exclusive_entitlement = lambda _: None
        with self.assertRaises(Refused):
            self.issue()
        self.assertEqual(len(self.events()), 1)

    def test_head_refresh_and_no_second_reservation(self):
        proof = self.issue()
        with self.assertRaisesRegex(DecisionVerificationError, "stale-journal-head"):
            self.reserve(proof)
        self.anchor()
        with self.assertRaisesRegex(Refused, "already-issued"):
            self.issue()
        self.assertEqual(len(self.events()), 2)
        hold = self.reserve(proof)
        self.assertEqual(hold["payload"]["holds"], {"graph-on": 37664000, "graph-off": 37664000})
        with self.assertRaisesRegex(Refused, "head-changed"):
            self.reserve(proof)
        self.assertEqual(len(self.events()), 3)

    def test_wrong_proof_and_changed_rate_basis_zero_holds(self):
        proof = self.issue()
        self.anchor()
        with self.assertRaisesRegex(Refused, "spend-binding"):
            self.reserve(dict(proof, event="0"*64))
        self.install.verify_current_flex_and_rate_caps = lambda _: "8"*64
        with self.assertRaisesRegex(Refused, "spend-binding"):
            self.reserve(proof)
        self.assertEqual(len(self.events()), 2)

    def test_tampered_journal_zero_holds(self):
        proof = self.issue()
        self.anchor()
        proof["journal"]["events"][-1]["payload"]["spend"]["provider_retries"] = 1
        with self.assertRaisesRegex(DecisionVerificationError, "invalid-export-signature"):
            self.reserve(proof)
        self.assertEqual(len(self.events()), 2)

    def test_racing_reservations_one_pair(self):
        from concurrent.futures import ThreadPoolExecutor
        proof = self.issue()
        self.anchor()
        barrier = threading.Barrier(2)
        def submit():
            barrier.wait(timeout=5)
            try:
                self.reserve(proof)
                return "reserved"
            except Refused as exc:
                return str(exc)
        with ThreadPoolExecutor(max_workers=2) as pool:
            out = list(pool.map(lambda _: submit(), range(2)))
        self.assertCountEqual(out, ["reserved", "head-changed"])
        self.assertEqual(len(self.events()), 3)

    def test_projection_reexport_and_duplicate_terminal(self):
        proof = self.issue()
        self.anchor()
        reservation = self.reserve(proof)
        for arm in route.ARMS:
            with self.assertRaisesRegex(Refused, "closure-count"):
                route.project_freeze(self.raw, self.journal())
            result = dict(operation=reservation["payload"]["operations"][arm], status="PUBLIC_FAIL",
                          jar=None, build=None, lineage=None, public_result="3"*64,
                          models_closed="4"*64, provider_closed="5"*64, spend="6"*64)
            payload = dict(pair=self.doc["pair"], arm=arm, reservation=reservation["content_sha256"],
                           result=result, settled_micro_usd=0, key_process_reaped=True,
                           further_sends_possible=False)
            with self.service.transaction() as db:
                last = self.service.append(db, route.CLOSED, payload, route.MACHINE)
        frozen = route.project_freeze(self.raw, self.journal())
        self.assertEqual(json.loads(frozen)["terminal_utc_second"],
                         int(datetime.fromisoformat(last["occurred_at"]).timestamp()))
        with self.service.transaction() as db:
            self.service.append(db, "fixture_unrelated", {}, {"kind": "fixture"})
        self.assertEqual(frozen, route.project_freeze(self.raw, self.journal()))
        with self.service.transaction() as db:
            self.service.append(db, route.CLOSED, payload, route.MACHINE)
        with self.assertRaisesRegex(Refused, "closure-count"):
            route.project_freeze(self.raw, self.journal())

    def test_both_directions_of_legacy_fence(self):
        from lightyear_control_tower.beacon_entitlement import refuse_beacon_authority
        proof = self.issue()
        with self.assertRaisesRegex(ValueError, "beacon-entitlement-issued"):
            refuse_beacon_authority(proof["journal"]["events"], self.doc["funding"])
        refuse_beacon_authority(proof["journal"]["events"], "f"*64)
        self.anchor()
        previous = {"kind": "model-spend-approval", "outcome": "approve",
                    "validation": {"contract": {"program": "POSTTRAN"}}}
        with self.service.transaction() as db:
            self.service.append(db, "tower_decision", previous, {"kind": "human"})
        self.anchor()
        with self.assertRaisesRegex(ValueError, "legacy-spend-overlap"):
            self.issue()
        self.assertFalse(any(e["kind"] == route.HELD for e in self.events()))
