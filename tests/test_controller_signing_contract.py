"""Synthetic contract fixtures only. No signing, device, agent or live authority."""
from concurrent.futures import ThreadPoolExecutor
from dataclasses import replace
from datetime import datetime, timedelta, timezone
import hashlib
import json
import os
from pathlib import Path
import sqlite3
from tempfile import TemporaryDirectory
import time
import unittest
from unittest.mock import patch

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey

from lightyear_control_tower.decisions import canonical
from lightyear_execution import controller_signing_contract as contract
from lightyear_execution.external_signing import (
    SigningBinding, SigningRefused, SigningWindow, controller_payload,
)
from lightyear_execution.mac_owner_lifecycle import OwnerLifecycleBinding
from lightyear_execution.signing_designation import prepare_designation
from lightyear_execution.signing_handoff import VerifiedPublicReply
from lightyear_factory.contracts import RUN_RECEIPT_SCHEMA_VERSION, canonical_hash


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def synthetic_pem(tag):
    return Ed25519PublicKey.from_public_bytes(bytes([tag]) * 32).public_bytes(
        serialization.Encoding.PEM, serialization.PublicFormat.SubjectPublicKeyInfo)


def sealed(record):
    return dict(record, content_sha256=canonical_hash(record, {"content_sha256"}))


def encoded(record):
    return (json.dumps(sealed(record), sort_keys=True, indent=2) + "\n").encode()


class ControllerContractTests(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name).resolve()
        self.book = contract.AttemptBook(self.root)
        self.now = datetime.now(timezone.utc)
        deadline = self.offset(300)
        self.window = SigningWindow(deadline, time.monotonic() + 300)
        self.binding = SigningBinding("1" * 40, "2" * 64, "run", "case", 1, deadline)
        self.owner = OwnerLifecycleBinding(self.binding, *[x * 64 for x in "34567"])
        self.snapshot = contract.Revocations(self.offset(-60), deadline, frozenset())
        self.designation = prepare_designation(
            synthetic_pem(11), synthetic_pem(22), designation_id="synthetic",
            source_commit=self.binding.source_commit, work_order_sha256=self.binding.work_order_sha256,
            host_label="fixture", custodian="test", revocation_contact="test")
        self.roles = contract.RolePins(
            "synthetic", self.designation.sha256, sha(synthetic_pem(11)), sha(synthetic_pem(22)),
            sha(self.designation.candidate_allowed_signers))
        self.attempt = contract.Attempt(self.owner, self.window, "8" * 64, self.roles)
        self.options = dict(mode=contract.MODE, candidate_signing_paths=None, max_attempts=1,
                            attempt=self.attempt, designation=self.designation.record, snapshot=self.snapshot)

        # This stands in for an independently verified handoff result. No signature.
        reply = b"synthetic public fixture"
        header = b"commit " + str(len(reply)).encode() + b"\0"
        oid = hashlib.sha1(header + reply).hexdigest()
        self.candidate = VerifiedPublicReply("candidate-commit", "9" * 64, sha(reply), oid, reply)
        package = sealed(dict(
            schema="factory-candidate-package-finalization/1", run_id="run",
            candidate_commit=oid, package_manifest_sha256="a" * 64,
            current_authorship_audit_sha256="b" * 64, tree_sha256="c" * 64))
        common = dict(run_id="run", work_order_sha256="2" * 64, status="passed",
                      attempts=1, repair_loops=0)
        build = sealed(dict(
            schema="factory-build-receipt/1", qualifies_for_factory_receipt=True,
            candidate_package_sha256=package["content_sha256"], reasons=[], **common))
        self.receipt = dict(
            schema_version=RUN_RECEIPT_SCHEMA_VERSION, receipt_type="lightyear-autonomous-factory-run",
            verification=dict(status="passed", gates=[dict(status="passed")]),
            candidate_authorship=dict(signature_and_provenance_verified=True,
                                      audit_sha256="d" * 64, candidate_commit=oid,
                                      final_package_tree_sha256="c" * 64),
            ledger_head_sha256="e" * 64, candidate_package_finalization=package,
            factory_build_receipt=build, **common)
        self.raw = encoded(self.receipt)
        self.pins = contract.TerminalPins(
            sha(self.raw), "e" * 64, oid, sha(reply), "9" * 64, "b" * 64, "c" * 64,
            package["content_sha256"], build["content_sha256"])
        self.inputs = dict(receipt=self.raw, pins=self.pins, candidate=self.candidate,
                           snapshot=self.snapshot)

    def offset(self, seconds):
        return (self.now + timedelta(seconds=seconds)).isoformat()

    def claim(self, **changes):
        return self.book.claim(**{**self.options, **changes})

    def test_closed_statement_single_wrap_and_no_outbox(self):
        owner = self.claim()
        result = owner.prepare_once(**self.inputs)
        record = json.loads(result.binding_record)
        self.assertEqual(record["attempt_identity_sha256"], self.owner.attempt_identity_sha256)
        self.assertEqual(record["tower_context_sha256"], self.attempt.tower_context_sha256)
        self.assertEqual(record["candidate_reply_sha256"], self.candidate.reply_sha256)
        self.assertEqual(record["designation_sha256"], self.roles.designation_sha256)
        self.assertEqual(result.body, canonical(dict(
            schema="controller-terminal-statement/1", outcome="passed",
            candidate_commit=self.pins.candidate_commit, receipt_sha256=sha(self.raw),
            binding_record_sha256=sha(result.binding_record))))
        wrapped = controller_payload(result.body, self.binding, self.roles.controller_pem_sha256)
        self.assertEqual(sha(wrapped), result.payload_sha256)
        self.assertLessEqual(len(wrapped), 1024)
        self.assertEqual([p.name for p in self.root.iterdir()], ["controller-attempts.sqlite3"])
        with self.assertRaises(SigningRefused):
            owner.prepare_once(**self.inputs)

    def test_absent_other_mixed_and_excess_attempt_modes(self):
        for changes in (dict(mode=None), dict(mode="ci"), dict(mode="external-controller-contract/2"),
                        dict(candidate_signing_paths=()), dict(max_attempts=True), dict(max_attempts=2)):
            with self.subTest(changes=changes), self.assertRaises(SigningRefused):
                self.claim(**changes)
        with self.assertRaises(SigningRefused):
            replace(self.attempt, owner=replace(self.owner, signing=replace(self.binding, attempt=2)))

    def test_each_independent_pin_and_designation_scope(self):
        for key in vars(self.roles):
            roles = replace(self.roles, **{key: "f" * 64})
            with self.subTest(key=key), self.assertRaises(SigningRefused):
                self.claim(attempt=replace(self.attempt, pins=roles))
        for binding in (replace(self.binding, source_commit="f" * 40),
                        replace(self.binding, work_order_sha256="f" * 64)):
            with self.assertRaises(SigningRefused):
                self.claim(attempt=replace(self.attempt, owner=replace(self.owner, signing=binding)))
        with self.assertRaises(SigningRefused):
            self.claim(designation=self.designation.record + b"\n")

    def test_both_roles_revocable_before_claim_and_before_preparation(self):
        for role in json.loads(self.designation.record)["roles"]:
            revoked = replace(self.snapshot, as_of=self.offset(-1),
                              revoked_raw_key_sha256=frozenset({role["raw_ed25519_sha256"]}))
            with self.assertRaisesRegex(SigningRefused, "revoked"):
                self.claim(snapshot=revoked)
            owner = replace(self.owner, signing=replace(self.binding, case_id=role["role"]),
                            attempt_identity_sha256=sha(role["role"].encode()))
            holder = self.claim(attempt=replace(self.attempt, owner=owner))
            with self.assertRaisesRegex(SigningRefused, "revoked"):
                holder.prepare_once(**{**self.inputs, "snapshot": revoked})

    def test_current_snapshot_mandatory(self):
        for snapshot in (None, replace(self.snapshot, as_of=self.offset(60)),
                         replace(self.snapshot, valid_until=self.offset(-1)),
                         replace(self.snapshot, revoked_raw_key_sha256=set())):
            with self.assertRaises(SigningRefused):
                self.claim(snapshot=snapshot)
        stale = replace(self.snapshot, as_of=self.offset(-120))
        with self.assertRaisesRegex(SigningRefused, "regression"):
            self.claim().prepare_once(**{**self.inputs, "snapshot": stale})

    def test_reopening_or_changing_context_cannot_reset_either_identity(self):
        self.claim()
        self.book = contract.AttemptBook(self.root)
        for owner in (self.owner, replace(self.owner, attempt_identity_sha256="f" * 64),
                      replace(self.owner, signing=replace(self.binding, run_id="different"))):
            with self.assertRaisesRegex(SigningRefused, "already-claimed"):
                self.claim(attempt=replace(self.attempt, owner=owner, tower_context_sha256="f" * 64))
        deadline = self.offset(600)
        later = replace(self.owner, signing=replace(self.binding, expires_at=deadline))
        with self.assertRaisesRegex(SigningRefused, "already-claimed"):
            self.claim(attempt=replace(self.attempt, owner=later,
                                       window=SigningWindow(deadline, time.monotonic() + 600)))

    def test_competing_claims_have_only_one_owner(self):
        def compete(_):
            try:
                self.claim()
                return True
            except (SigningRefused, sqlite3.OperationalError):
                return False
        with ThreadPoolExecutor(max_workers=2) as pool:
            self.assertEqual(sum(pool.map(compete, range(2))), 1)

    def test_wrong_process_and_no_second_use(self):
        holder = self.claim()
        with patch.object(contract.os, "getpid", return_value=os.getpid() + 1):
            with self.assertRaisesRegex(SigningRefused, "wrong-attempt-owner"):
                holder.prepare_once(**self.inputs)
        with self.assertRaises(SigningRefused):
            holder.prepare_once(**self.inputs)

    def test_wrong_thread(self):
        holder = self.claim()
        with ThreadPoolExecutor(max_workers=1) as pool:
            with self.assertRaisesRegex(SigningRefused, "wrong-attempt-owner"):
                pool.submit(holder.prepare_once, **self.inputs).result()

    def test_expired_wall_and_monotonic_equality(self):
        deadline = self.offset(-1)
        earlier = replace(self.owner, signing=replace(self.binding, expires_at=deadline))
        with self.assertRaisesRegex(SigningRefused, "window-closed"):
            self.claim(attempt=replace(self.attempt, owner=earlier,
                                       window=replace(self.window, expires_at=deadline)))
        holder = self.claim()
        with patch.object(time, "monotonic", return_value=self.window.monotonic_deadline):
            with self.assertRaisesRegex(SigningRefused, "window-closed"):
                holder.prepare_once(**self.inputs)

    def test_uncertain_claim_does_not_resume(self):
        with patch.object(contract, "_Owner", side_effect=OSError("lost acknowledgement")):
            with self.assertRaises(OSError):
                self.claim()
        with self.assertRaisesRegex(SigningRefused, "already-claimed"):
            contract.AttemptBook(self.root).claim(**self.options)

    def test_changed_candidate_exhausts_attempt(self):
        owner = self.claim()
        with self.assertRaisesRegex(SigningRefused, "candidate-binding"):
            owner.prepare_once(**{**self.inputs, "candidate": replace(self.candidate, reply=b"altered")})
        with self.assertRaisesRegex(SigningRefused, "exhausted"):
            owner.prepare_once(**self.inputs)

    def test_wrong_role_and_object(self):
        for candidate in (replace(self.candidate, purpose="controller-receipt"),
                          replace(self.candidate, verified_identity="f" * 40),
                          replace(self.candidate, payload_sha256="f" * 64)):
            with self.assertRaises(SigningRefused):
                contract._statement(self.attempt, self.raw, self.pins, candidate)
        fake = replace(self.candidate, reply=b"other", reply_sha256=sha(b"other"))
        with self.assertRaisesRegex(SigningRefused, "candidate-object"):
            contract._statement(self.attempt, self.raw, replace(self.pins, candidate_reply_sha256=sha(b"other")), fake)

    def test_terminal_pins_individually_bound(self):
        for key, original in vars(self.pins).items():
            with self.subTest(key=key), self.assertRaises(SigningRefused):
                contract._statement(self.attempt, self.raw, replace(self.pins, **{key: "f" * len(original)}),
                                    self.candidate)

    def test_rehashed_receipt_still_needs_verified_terminal_bindings(self):
        for change in (dict(status="blocked"), dict(attempts=True), dict(attempts=2),
                       dict(run_id="elsewhere"), dict(work_order_sha256="f" * 64),
                       dict(verification=dict(status="passed", gates=[])),
                       dict(candidate_authorship=dict(self.receipt["candidate_authorship"],
                                                       signature_and_provenance_verified=False))):
            raw = encoded({**self.receipt, **change})
            with self.assertRaises(SigningRefused):
                contract._statement(self.attempt, raw, replace(self.pins, receipt_sha256=sha(raw)), self.candidate)

    def test_wire_limit_applies_after_wrapping_no_truncation(self):
        real = controller_payload

        def at_size(limit):
            def wrap(*args):
                return real(*args).ljust(limit, b" ")
            return patch.object(contract, "controller_payload", side_effect=wrap)
        with at_size(1024):
            contract._statement(self.attempt, self.raw, self.pins, self.candidate)
        with at_size(1025), self.assertRaisesRegex(SigningRefused, "too-large"):
            self.claim().prepare_once(**self.inputs)

    def test_sidecar_or_corrupt_existing_registry_never_reinitialized(self):
        path = self.root / "controller-attempts.sqlite3"
        original = path.read_bytes()
        sidecar = path.with_name(path.name + "-journal")
        sidecar.write_bytes(b"uncertain")
        with self.assertRaisesRegex(SigningRefused, "busy-or-uncertain"):
            self.claim()
        self.assertEqual(path.read_bytes(), original)
        child = self.root / "corrupt"
        child.mkdir()
        invalid = child / path.name
        invalid.write_bytes(b"corrupt")
        with self.assertRaises(sqlite3.DatabaseError):
            contract.AttemptBook(child)
        self.assertEqual(invalid.read_bytes(), b"corrupt")

    def test_reject_changed_bytes_even_if_internal_hash_still_matches(self):
        with self.assertRaisesRegex(SigningRefused, "terminal-file-digest"):
            self.claim().prepare_once(**{**self.inputs, "receipt": self.raw + b" "})

    def test_no_rollback_after_lost_consumption_acknowledgement(self):
        owner = self.claim()
        original = self.book._consume

        def lose_ack(row):
            original(row)
            raise OSError("lost acknowledgement")

        with patch.object(self.book, "_consume", side_effect=lose_ack), self.assertRaises(OSError):
            owner.prepare_once(**self.inputs)
        with self.assertRaises(SigningRefused):
            owner.prepare_once(**self.inputs)
        with self.assertRaisesRegex(SigningRefused, "already-claimed"):
            self.claim()

    def test_wrong_final_audit_even_if_nested_digests_recomputed(self):
        package = sealed(dict(self.receipt["candidate_package_finalization"],
                              current_authorship_audit_sha256="f" * 64))
        build = sealed(dict(self.receipt["factory_build_receipt"],
                            candidate_package_sha256=package["content_sha256"]))
        raw = encoded(dict(self.receipt, candidate_package_finalization=package,
                           factory_build_receipt=build))
        pins = replace(self.pins, receipt_sha256=sha(raw),
                       package_finalization_sha256=package["content_sha256"],
                       build_result_sha256=build["content_sha256"])
        with self.assertRaisesRegex(SigningRefused, "history-binding"):
            contract._statement(self.attempt, raw, pins, self.candidate)

    def test_deadline_during_preparation_loses_statement(self):
        holder = self.claim()
        original = contract._statement

        def cross_deadline(*args):
            statement = original(*args)
            clock.return_value = self.window.monotonic_deadline
            return statement

        with patch.object(time, "monotonic", return_value=time.monotonic()) as clock:
            with patch.object(contract, "_statement", side_effect=cross_deadline):
                with self.assertRaisesRegex(SigningRefused, "window-closed"):
                    holder.prepare_once(**self.inputs)
        with self.assertRaisesRegex(SigningRefused, "exhausted"):
            holder.prepare_once(**self.inputs)
