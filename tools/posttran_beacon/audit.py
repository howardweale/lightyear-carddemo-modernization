"""Read-only reviewer CLI. Run as python -m tools.posttran_beacon.audit --help."""
import argparse
import json
from pathlib import Path
import re
import sys

from .evidence import archive, ots_status, timestamp
from .mandate import mandate, tower_freeze
from .round_lock import derive_round_lock
from .history import History, publisher
from .schema import FILENAMES, FREEZE, FREEZE_V2, FREEZE_V3, PLAN, PLAN_V2, PLAN_V3, Refused, decode, digest, fields, freeze, pin, plan, require


def bounded(path, cap=4 * 1024 * 1024):
    with path.open("rb") as stream:
        raw = stream.read(cap + 1)
    require(len(raw) <= cap, "evidence-size")
    return raw


def pinned(path, expected):
    pin(expected)
    raw = bounded(path)
    require(digest(raw) == expected, "independent-pin")
    return raw


def verify_automatic_freeze(frozen, raw, base, verify_tower_freeze):
    tower_freeze(frozen, raw)
    # The integration obtains authenticated closure records from an independent
    # Tower authority and derives the whole projection without reading frozen.
    require(verify_tower_freeze is not None, "tower-verifier-required")
    require(verify_tower_freeze(raw, base) == frozen, "tower-projection")


def audit(args, *, verify_tower_freeze=None):
    # policy, observed tip/protection/HTTP metadata and Bitcoin headers come from
    # the reviewer, independently of the publisher's evidence folder.
    policy = decode(pinned(args.policy, args.policy_sha256))
    observed = decode(pinned(args.observations, args.observations_sha256))
    fields(policy, ("repository", "repository_id", "branch", "genesis", "publisher_spki_sha256",
                    "tsa", "calendars"))
    fields(policy["tsa"], ("ca_file_sha256", "leaf_der_sha256", "oid", "absent_accuracy_bound_seconds"))
    require(re.fullmatch(r"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+", policy["repository"]) and
            type(policy["repository_id"]) is int and policy["repository_id"] > 0 and
            policy["branch"] == "main", "venue-policy")
    require(observed["repository"] == policy["repository"] and
            observed["repository_id"] == policy["repository_id"] and observed["branch"] == "main" and
            all(observed[k] is True for k in ("anonymous", "protected", "force_push_blocked",
                                              "deletion_blocked", "admins_enforced")), "venue-observation")
    base = args.evidence
    raw = pinned(base / FILENAMES[PLAN], args.plan_sha256)
    schema = decode(raw).get("schema")
    dynamic = schema == PLAN_V3
    single_signature = schema in (PLAN_V2, PLAN_V3)
    if single_signature:
        registered, commitment_cutoff = mandate(raw)
        require(registered["pins"]["venue_policy"] == args.policy_sha256, "signed-venue-policy")
        require(policy["tsa"]["absent_accuracy_bound_seconds"] is None, "signed-accuracy-required")
    else:
        registered, commitment_cutoff = plan(raw)
    require(registered["venue_id"] == policy["repository_id"], "plan-venue")
    expected = {registered["schema"]: raw}
    round_lock = None
    if args.phase == "score":
        require(single_signature, "score-phase-version")
    if args.phase in ("freeze", "score", "final"):
        frozen = bounded(base / FILENAMES[FREEZE])
        if single_signature:
            verify_automatic_freeze(frozen, raw, base, verify_tower_freeze)
            expected[FREEZE_V3 if dynamic else FREEZE_V2] = frozen
            if dynamic:
                round_lock = bounded(base / "ROUND-LOCK.json")
        else:
            freeze(frozen, raw)
            expected[FREEZE] = frozen
    key = publisher(bounded(base / "publisher.spki"), policy["publisher_spki_sha256"])
    digests = History(args.repository).audit(branch="main", genesis=policy["genesis"],
                prior=observed["previously_retained_tip"], tip=observed["tip"], key=key,
                expected=expected, round_lock=round_lock, external=(bounded(path) for path in args.extra_signed))
    receipts = {}
    for kind, doc in expected.items():
        name = FILENAMES[kind]
        cutoff = commitment_cutoff if kind in (PLAN, PLAN_V2, PLAN_V3) else registered["freeze_before"]
        url = f"https://raw.githubusercontent.com/{policy['repository']}/main/pairs/{registered['pair']}/{name}"
        folder = base / (name + ".proof")
        # The archived body/URL pair derives its provenance from the independent
        # acquisition receipt, rather than metadata supplied by the publisher.
        receipt = observed["files"][name]
        require(receipt["tsa_status_at_issuance"] == "verified-good" and
                receipt["wayback_body_sha256"] == digest(doc) and
                receipt["live_body_sha256"] == digest(doc), "independent-readback")
        replay = archive(doc, bounded(folder / "live.bin"), bounded(folder / "wayback.bin"),
                         receipt["http"], url, cutoff)
        query = bounded(folder / "request.tsq")
        response = bounded(folder / "response.tsr")
        when = timestamp(doc, query, response,
                         bounded(base / "tsa-ca.pem"), policy["tsa"], cutoff,
                         max_accuracy_seconds=1 if single_signature else None)
        ots = ots_status(doc, pinned(folder / "proof.ots", receipt["ots_proof_sha256"]), observed["bitcoin_headers"],
                         policy["calendars"], args.phase == "final")
        receipts[name] = {"sha256": digests[kind], "wayback": replay, "tsa_utc": when, "ots": ots}
        if kind == FREEZE_V3:
            record, public_deadline, round_number = derive_round_lock(registered, doc, query, response, when)
            require(record == round_lock, "round-lock-mismatch")
            lock_name = "ROUND-LOCK.json"
            lock_receipt = observed["files"][lock_name]
            lock_proof = base / (lock_name + ".proof")
            require(lock_receipt["live_body_sha256"] == digest(record)
                    and lock_receipt["wayback_body_sha256"] == digest(record), "round-lock-readback")
            replay_lock = archive(record, bounded(lock_proof/"live.bin"), bounded(lock_proof/"wayback.bin"),
                                  lock_receipt["http"], url.rsplit("/", 1)[0]+"/"+lock_name, public_deadline)
            receipts[lock_name] = {"sha256": digest(record), "wayback": replay_lock, "round": round_number}
    audit_version = {PLAN: 1, PLAN_V2: 2, PLAN_V3: 3}[schema]
    return {"schema": f"posttran-venue-audit/{audit_version}", "phase": args.phase, "tip": observed["tip"],
            "files": receipts, "observations_sha256": args.observations_sha256,
            "policy_sha256": args.policy_sha256}


def main():
    p = argparse.ArgumentParser(description="Audit locally retained public venue evidence")
    p.add_argument("phase", choices=("reservation", "freeze", "score", "final"))
    for name in ("repository", "evidence", "policy", "observations"):
        p.add_argument("--" + name, type=Path, required=True)
    for name in ("policy-sha256", "observations-sha256", "plan-sha256"):
        p.add_argument("--" + name, required=True)
    p.add_argument("--extra-signed", type=Path, action="append", default=[])
    args = p.parse_args()
    try:
        result = audit(args)
    except Exception as exc:
        # Malformed ASN.1, OTS and Git inputs have library-specific exception types.
        print("VENUE REFUSED", str(exc) if isinstance(exc, Refused) else type(exc).__name__,
              file=sys.stderr)
        return 2
    print(json.dumps(result, sort_keys=True))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
