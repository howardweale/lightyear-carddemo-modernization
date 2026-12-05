"""Read-only reviewer CLI. Run as python -m tools.posttran_beacon.audit --help."""
import argparse
import json
from pathlib import Path
import re
import sys

from .evidence import archive, ots_status, timestamp
from .history import History, publisher
from .schema import FILENAMES, FREEZE, PLAN, Refused, decode, digest, fields, freeze, pin, plan, require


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


def audit(args):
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
    registered, order_time = plan(raw)
    require(registered["venue_id"] == policy["repository_id"], "plan-venue")
    expected = {PLAN: raw}
    if args.phase in ("freeze", "final"):
        frozen = bounded(base / FILENAMES[FREEZE])
        freeze(frozen, raw)
        expected[FREEZE] = frozen
    key = publisher(bounded(base / "publisher.spki"), policy["publisher_spki_sha256"])
    digests = History(args.repository).audit(branch="main", genesis=policy["genesis"],
                prior=observed["previously_retained_tip"], tip=observed["tip"], key=key,
                expected=expected, external=(bounded(path) for path in args.extra_signed))
    receipts = {}
    for kind, doc in expected.items():
        name = FILENAMES[kind]
        cutoff = order_time if kind == PLAN else registered["freeze_before"]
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
        when = timestamp(doc, bounded(folder / "request.tsq"), bounded(folder / "response.tsr"),
                         bounded(base / "tsa-ca.pem"), policy["tsa"], cutoff)
        ots = ots_status(doc, pinned(folder / "proof.ots", receipt["ots_proof_sha256"]), observed["bitcoin_headers"],
                         policy["calendars"], args.phase == "final")
        receipts[name] = {"sha256": digests[kind], "wayback": replay, "tsa_utc": when, "ots": ots}
    return {"schema": "posttran-venue-audit/1", "phase": args.phase, "tip": observed["tip"],
            "files": receipts, "observations_sha256": args.observations_sha256,
            "policy_sha256": args.policy_sha256}


def main():
    p = argparse.ArgumentParser(description="Audit locally retained public venue evidence")
    p.add_argument("phase", choices=("reservation", "freeze", "final"))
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
