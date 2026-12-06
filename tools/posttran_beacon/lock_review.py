"""Assemble a proposed beacon execution lock from independently reviewed bytes."""
import hashlib
import os
import stat

from .schema import canonical, decode, digest, fields, pin, require

DEPLOYED = ("quicknet_native", "go_toolchain", "blst_native_closure", "reference_image",
            "candidate_runtime", "supervisor_runtime", "operator_python", "installation_adapter",
            "client_closure", "publisher_environment", "scoring_sandbox")
GATES = ("exclusive_legacy_retirement", "independent_head_and_backfill", "original_terminal_writer",
         "provider_owner_fence", "public_venue", "one_signature", "no_provider_route",
         "atomic_pair_reservation", "single_freeze_dispatch", "early_pulse_refusal",
         "expired_freeze_refusal", "exact_pulse_verification", "diligence_replay")


def measure_files(paths):
    """Read regular files from the reviewed immutable installation namespace."""
    measured = {}
    for name, path in sorted(paths.items()):
        require(path.is_absolute() and not path.is_symlink(), "member-path")
        with path.open("rb") as f:
            info = os.fstat(f.fileno())
            require(stat.S_ISREG(info.st_mode) and info.st_size > 0, "member-file")
            hashed = hashlib.file_digest(f, "sha256").hexdigest()
            end = os.fstat(f.fileno())
            require((info.st_size, info.st_mtime_ns) == (end.st_size, end.st_mtime_ns), "member-changed")
        measured[name] = {"bytes":info.st_size, "sha256":hashed}
    return measured


def require_members(want, observed):
    fields(observed, want)
    for name, value in observed.items():
        fields(value, ("bytes", "sha256"))
        require(type(value["bytes"]) is int and 0 < value["bytes"], "member-length")
        pin(value["sha256"])
        require(value == want[name], "member-pin")


def build_candidate(source_map, source_pin, measured):
    require(digest(source_map) == source_pin, "review-source-map")
    static = decode(source_map)
    require(static["schema"] == "posttran-beacon-source-review/1", "review-version")
    fields(static["roles"], ("generator","coverage","oracle","exporter","verifier"))
    for names in static["roles"].values():
        require(isinstance(names,list) and names and len(set(names)) == len(names)
                and set(names) <= set(static["members"]), "role-closure")
    fields(measured, ("static_members","deployed"))
    require_members(static["members"], measured["static_members"])
    fields(measured["deployed"], DEPLOYED)
    for value in measured["deployed"].values():
        fields(value, ("bytes", "sha256"))
        require(type(value["bytes"]) is int and value["bytes"] > 0, "deployed-length")
        pin(value["sha256"])
    return canonical({"schema":"posttran-beacon-lock-candidate/1", "source_map":source_pin,
                      "roles":static["roles"], "members":measured})


def finalize(candidate, expected_candidate, review, expected_review):
    # All expected pins come from the reviewer independently of the packet.
    require(digest(candidate) == expected_candidate and digest(review) == expected_review, "review-anchor")
    c = decode(candidate)
    row = decode(review)
    require(c["schema"] == "posttran-beacon-lock-candidate/1", "candidate")
    fields(row, ("schema","candidate","gates","dummy_receipts","measurement_cost_micro_usd",
                 "provider_sends","human_decision"))
    require(row["schema"] == "posttran-beacon-lock-review/1" and row["candidate"] == expected_candidate,
            "review-subject")
    fields(row["gates"], GATES)
    for outcome in row["gates"].values():
        fields(outcome, ("passed","evidence_sha256"))
        require(outcome["passed"] is True, "gate-refused")
        pin(outcome["evidence_sha256"])
    pin(row["human_decision"])
    pin(row["dummy_receipts"])
    for field in ("measurement_cost_micro_usd","provider_sends"):
        require(type(row[field]) is int and row[field] == 0, "dummy-only")
    return canonical({"schema":"posttran-beacon-execution-lock/1",
                      "candidate":expected_candidate, "review":expected_review,
                      "source_map":c["source_map"], "roles":c["roles"], "members":c["members"]})


def verify_installed(expected_lock, measured, source_map, source_pin, review, review_pin, candidate_pin):
    candidate = build_candidate(source_map, source_pin, measured)
    raw = finalize(candidate, candidate_pin, review, review_pin)
    require(digest(raw) == expected_lock, "installation-lock")
    return decode(raw)
