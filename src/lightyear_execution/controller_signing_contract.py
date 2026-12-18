"""Inactive external-controller contract. No signer, handoff, transport or admission.

Only the synthetic tests construct these objects. The trusted owner supplies ONE
protected registry, original lifecycle and clocks, independently authenticated
role pins, revocations and evidence. No field is learned from a returned packet.
Replacing or rolling back the registry is outside this contract's trust boundary.
"""
from contextlib import closing
from dataclasses import asdict, dataclass
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import sqlite3
from threading import Lock, current_thread

from lightyear_control_tower.decisions import canonical
from lightyear_factory.contracts import RUN_RECEIPT_SCHEMA_VERSION, canonical_hash
from .external_signing import (
    SigningRefused, SigningWindow, _hex, _sha, _time, controller_payload,
)
from .human_signing_packet import MAX_DIRECT_ED25519_BYTES
from .mac_owner_lifecycle import OwnerLifecycleBinding
from .signing_designation import verify_designation
from .signing_handoff import VerifiedPublicReply, _plain

MODE = "external-controller-contract/1"


@dataclass(frozen=True)
class RolePins:
    """File digests of both public returns and the derived single signers line."""

    designation_id: str
    designation_sha256: str
    controller_pem_sha256: str
    candidate_pem_sha256: str
    candidate_allowed_signers_sha256: str


@dataclass(frozen=True)
class Revocations:
    as_of: str
    valid_until: str
    revoked_raw_key_sha256: frozenset[str]


@dataclass(frozen=True)
class Attempt:
    owner: OwnerLifecycleBinding
    window: SigningWindow
    tower_context_sha256: str
    pins: RolePins

    def __post_init__(self):
        if (type(self.owner) is not OwnerLifecycleBinding or type(self.window) is not SigningWindow
                or type(self.pins) is not RolePins or self.owner.signing.attempt != 1):
            raise SigningRefused("original-one-attempt-context-required")
        _hex(self.tower_context_sha256, 64)

    def check(self, designation, snapshot):
        binding = self.owner.signing
        self.window.check(binding)
        if (type(snapshot) is not Revocations
                or not _time(snapshot.as_of) <= datetime.now(timezone.utc) < _time(snapshot.valid_until)):
            raise SigningRefused("current-revocation-state-required")
        pins = self.pins
        prepared = verify_designation(
            designation, binding=binding, expected_sha256=pins.designation_sha256,
            expected_designation_id=pins.designation_id,
            revoked_raw_key_sha256=snapshot.revoked_raw_key_sha256)
        for raw, expected in (
                (prepared.controller_public_key, pins.controller_pem_sha256),
                (prepared.candidate_public_key, pins.candidate_pem_sha256),
                (prepared.candidate_allowed_signers, pins.candidate_allowed_signers_sha256)):
            if _sha(raw) != _hex(expected, 64):
                raise SigningRefused("independent-role-pin-mismatch")


@dataclass(frozen=True)
class TerminalPins:
    """From independently checked local evidence, including the exact receipt file."""

    receipt_sha256: str
    ledger_head_sha256: str
    candidate_commit: str
    candidate_reply_sha256: str
    candidate_payload_sha256: str
    history_audit_sha256: str
    package_tree_sha256: str
    package_finalization_sha256: str
    build_result_sha256: str

    def __post_init__(self):
        for key, value in asdict(self).items():
            _hex(value, 40 if key == "candidate_commit" else 64)


@dataclass(frozen=True)
class Statement:
    """Retain binding_record locally. Only body would go to request_controller."""

    binding_record: bytes
    body: bytes
    payload_sha256: str


def _check_content(value):
    if (type(value) is not dict
            or value.get("content_sha256") != canonical_hash(value, {"content_sha256"})):
        raise SigningRefused("terminal-self-digest")


def _join_receipt(raw, binding, pins):
    if type(raw) is not bytes or _sha(raw) != pins.receipt_sha256:
        raise SigningRefused("terminal-file-digest")
    try:
        receipt = json.loads(raw)
        # The producer writes sorted indented JSON with a final LF. This also
        # rules out duplicate keys, invalid numbers and trailing bytes.
        if (json.dumps(receipt, sort_keys=True, indent=2, allow_nan=False) + "\n").encode() != raw:
            raise SigningRefused("terminal-file-format")
        _check_content(receipt)
        package = receipt["candidate_package_finalization"]
        build = receipt["factory_build_receipt"]
        history = receipt["candidate_authorship"]
        _check_content(package)
        _check_content(build)
        for result in (receipt, build):
            if (result["run_id"] != binding.run_id
                    or result["work_order_sha256"] != binding.work_order_sha256
                    or type(result["attempts"]) is not int or result["attempts"] != 1
                    or type(result["repair_loops"]) is not int or result["repair_loops"] != 0
                    or result["status"] != "passed"):
                raise SigningRefused("terminal-run-binding")
        verification = receipt["verification"]
        gates = verification["gates"]
        if (receipt["receipt_type"] != "lightyear-autonomous-factory-run"
                or receipt["schema_version"] != RUN_RECEIPT_SCHEMA_VERSION
                or receipt["ledger_head_sha256"] != pins.ledger_head_sha256
                or verification["status"] != "passed" or type(gates) is not list or not gates
                or any(g["status"] != "passed" for g in gates)
                or build["schema"] != "factory-build-receipt/1"
                or build["qualifies_for_factory_receipt"] is not True or build["reasons"] != []
                or build["content_sha256"] != pins.build_result_sha256
                or build["candidate_package_sha256"] != pins.package_finalization_sha256):
            raise SigningRefused("terminal-build-binding")
        if (package["schema"] != "factory-candidate-package-finalization/1"
                or package["run_id"] != binding.run_id
                or package["content_sha256"] != pins.package_finalization_sha256
                or package["current_authorship_audit_sha256"] != pins.history_audit_sha256
                or package["candidate_commit"] != pins.candidate_commit
                or package["tree_sha256"] != pins.package_tree_sha256
                or history["signature_and_provenance_verified"] is not True
                or history["candidate_commit"] != pins.candidate_commit
                or history["final_package_tree_sha256"] != pins.package_tree_sha256):
            raise SigningRefused("terminal-history-binding")
        # The earlier export audit and the final re-audit are distinct events.
        _hex(history["audit_sha256"], 64)
        _hex(package["package_manifest_sha256"], 64)
    except SigningRefused:
        raise
    except (ValueError, TypeError, KeyError, RecursionError, OverflowError) as exc:
        raise SigningRefused("terminal-file-format") from exc


def _statement(attempt, receipt, pins, candidate):
    binding = attempt.owner.signing
    if (type(pins) is not TerminalPins or type(candidate) is not VerifiedPublicReply
            or candidate.purpose != "candidate-commit" or type(candidate.reply) is not bytes
            or not candidate.reply or candidate.verified_identity != pins.candidate_commit
            or candidate.reply_sha256 != pins.candidate_reply_sha256
            or candidate.payload_sha256 != pins.candidate_payload_sha256
            or _sha(candidate.reply) != pins.candidate_reply_sha256):
        raise SigningRefused("terminal-candidate-binding")
    header = b"commit " + str(len(candidate.reply)).encode() + b"\0"
    if hashlib.sha1(header + candidate.reply).hexdigest() != pins.candidate_commit:
        raise SigningRefused("terminal-candidate-object")
    _join_receipt(receipt, binding, pins)
    record = canonical(dict(
        schema="controller-terminal-binding/1", mode=MODE,
        attempt_identity_sha256=attempt.owner.attempt_identity_sha256,
        context_sha256=_sha(canonical(asdict(attempt))),
        designation_sha256=attempt.pins.designation_sha256,
        tower_context_sha256=attempt.tower_context_sha256,
        **asdict(pins)))
    body = canonical(dict(
        schema="controller-terminal-statement/1", outcome="passed",
        candidate_commit=pins.candidate_commit, receipt_sha256=pins.receipt_sha256,
        binding_record_sha256=_sha(record)))
    # Preview the exact single wrapping. Do not hand a pre-wrapped body to the handoff.
    payload = controller_payload(body, binding, attempt.pins.controller_pem_sha256)
    if len(payload) > MAX_DIRECT_ED25519_BYTES:
        raise SigningRefused("direct-controller-payload-too-large")
    return Statement(record, body, _sha(payload))


class AttemptBook:
    """One protected, preselected directory per authority. No caller-selected slot.

    The logical run/case and the independently assigned attempt identity are
    BOTH unique. Neither a changed request nor another handoff filename buys
    a new claim. Existing rows can only block, never resume, an attempt.
    """

    def __init__(self, root):
        root = Path(root)
        if not root.is_absolute() or ".." in root.parts:
            raise SigningRefused("absolute-trusted-root-required")
        self._lock = Lock()
        self._roots = {p: _plain(p, directory=True) for p in (root, *root.parents)}
        self._path = root / "controller-attempts.sqlite3"
        try:
            fd = os.open(self._path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
        except FileExistsError:
            fresh = False
        else:
            os.close(fd)
            fresh = True
        self._identity = _plain(self._path)
        with closing(self._connect()) as db:
            if fresh:
                db.execute("""CREATE TABLE attempts (
                    run TEXT NOT NULL, case_id TEXT NOT NULL,
                    identity TEXT NOT NULL UNIQUE, context BLOB NOT NULL,
                    consumed INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (run, case_id))""")
            else:
                db.execute("SELECT run, case_id, identity, context, consumed FROM attempts LIMIT 0")

    def _check_path(self):
        if (any(_plain(p, directory=True) != ident for p, ident in self._roots.items())
                or _plain(self._path) != self._identity):
            raise SigningRefused("controller-attempt-store-changed")
        for suffix in ("-journal", "-shm", "-wal"):
            if os.path.lexists(str(self._path) + suffix):
                raise SigningRefused("controller-attempt-store-busy-or-uncertain")

    def _connect(self):
        self._check_path()
        db = sqlite3.connect(self._path.as_uri() + "?mode=rw", uri=True,
                             isolation_level=None, timeout=0)
        try:
            db.execute("PRAGMA trusted_schema=OFF")
            db.execute("PRAGMA synchronous=EXTRA")
            db.execute("PRAGMA fullfsync=ON")
            if (db.execute("PRAGMA journal_mode").fetchone() != ("delete",)
                    or db.execute("PRAGMA synchronous").fetchone() != (3,)
                    or db.execute("PRAGMA fullfsync").fetchone() != (1,)):
                raise SigningRefused("controller-attempt-durability")
            self._check_path()
            return db
        except BaseException:
            db.close()
            raise

    def claim(self, *, mode, max_attempts, candidate_signing_paths, attempt,
              designation, snapshot):
        if (type(mode) is not str or mode != MODE or candidate_signing_paths is not None
                or type(max_attempts) is not int or max_attempts != 1
                or type(attempt) is not Attempt):
            raise SigningRefused("exclusive-external-one-attempt-mode-required")
        attempt.check(designation, snapshot)
        binding = attempt.owner.signing
        row = (binding.run_id, binding.case_id, attempt.owner.attempt_identity_sha256,
               canonical(asdict(attempt)))
        try:
            with self._lock, closing(self._connect()) as db:
                db.execute("INSERT INTO attempts(run,case_id,identity,context) VALUES(?,?,?,?)", row)
        except sqlite3.IntegrityError as exc:
            raise SigningRefused("attempt-already-claimed") from exc
        self._check_path()
        attempt.check(designation, snapshot)
        return _Owner(self, row, attempt, designation, snapshot)

    def _consume(self, row):
        with self._lock, closing(self._connect()) as db:
            changed = db.execute("""UPDATE attempts SET consumed=1
                WHERE run=? AND case_id=? AND identity=? AND context=? AND consumed=0""", row)
            if changed.rowcount != 1:
                raise SigningRefused("attempt-consumed-or-changed")
        self._check_path()


class _Owner:
    """Process- and thread-bound. No reload API and no handoff in this revision."""

    def __init__(self, book, row, attempt, designation, snapshot):
        self._book, self._row, self._attempt = book, row, attempt
        self._designation, self._snapshot = designation, snapshot
        self._pid, self._thread = os.getpid(), current_thread()
        self._used = False

    def _require_owner(self):
        if os.getpid() != self._pid or current_thread() is not self._thread:
            raise SigningRefused("wrong-attempt-owner")

    def _live(self, snapshot):
        self._require_owner()
        self._book._check_path()
        if canonical(asdict(self._attempt)) != self._row[3]:
            raise SigningRefused("attempt-context-changed")
        self._attempt.check(self._designation, snapshot)
        now, then = _time(snapshot.as_of), _time(self._snapshot.as_of)
        if now < then or (now == then and snapshot != self._snapshot):
            raise SigningRefused("revocation-snapshot-regression")

    def prepare_once(self, *, receipt, pins, candidate, snapshot):
        """Consume before parsing. Even malformed inputs exhaust this owner."""
        if self._used:
            raise SigningRefused("controller-owner-exhausted")
        self._used = True
        # A foreign owner must not even update the journal. The claim itself
        # already prevents a new owner after any refusal or crash.
        self._require_owner()
        self._book._consume(self._row)
        self._live(snapshot)
        result = _statement(self._attempt, receipt, pins, candidate)
        self._live(snapshot)
        return result
