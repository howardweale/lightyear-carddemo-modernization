"""Prove all former CandidateGateTests and the fixed-case-set negative ran."""
import hashlib
import json
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PREFIX = "test_intcalc_candidate_gate.CandidateGateTests."
# Deliberately independent of discovery. Deleting/renaming a test must be visible.
REQUIRED = (
    "test_complete_frozen_inventory",
    "test_mutated_case_manifest_refused",
    "test_changed_artifact_refused",
    "test_unpinned_runtime_and_invalid_deadline_refused",
    "test_unreviewed_binding_cannot_start",
    "test_findings_refuse_before_candidate",
    "test_original_deadline_and_attempt_separation",
    "test_nonzero_without_diagnostic_does_not_satisfy_refusal",
    "test_cleanup_fault_stops_later_cases",
    "test_unassigned_bytes_remain_visible_and_verdict_bearing",
    "test_bad_output_inventory_is_candidate_failure",
    "test_candidate_output_faults_do_not_stop_later_cases",
    "test_infrastructure_and_deadline_stop_attempt",
    "test_partial_numeric_and_non_ascii_output_have_failing_verdicts",
    "test_named_report_only_regions_are_fully_reported_without_changing_verdict",
    "test_report_only_policy_needs_exact_scope_and_expiry",
    "test_candidate_exec_transport_fault_never_scores_expected_refusal",
    "test_candidate_timeout_is_timeout_and_stops_later_cases",
    "test_explicit_platform_binding_passed_to_execution",
    "test_only_adopted_case_set_even_with_fresh_binding_digest",
)
BINDING_SHA256 = "92aa133e6000e5dd9b34ddbbdbf822e4613002f47e0e42f5e76ac8b2a4bfbfae"
SCOPE = ("public cases PC-01..PC-16 only; no hidden cases; not a P5 route; "
         "no run, release or qualification authority")


def coverage(report):
    if (report["schema"] != "ci-test-execution/1" or report["accepted"] is not True
            or report["errors"]):
        raise ValueError("full-discovery-refused")
    required = {PREFIX + name for name in REQUIRED}
    seen = set()
    for row in report["tests"]:
        name = row["test_id"]
        if name in required:
            if (name in seen or row["outcome"] != "passed" or row["started"] is not True
                    or row["skips"] != []):
                raise ValueError("gate-test-not-passed:" + name)
            seen.add(name)
    if seen != required:
        raise ValueError("gate-tests-missing:" + ",".join(sorted(required - seen)))
    return sorted(seen)


def inventory(record, archive_sha256, manifest_sha256):
    if (record["schema"] != "intcalc-public-gate-receipt/1" or record["scope"] != SCOPE
            or record["complete"] is not True or record["all_cases_match"] is not True
            or record["total"] != 16 or record["match"] != 16
            or record["archive_sha256"] != archive_sha256
            or record["reference"]["manifest_sha256"] != manifest_sha256):
        raise ValueError("fixture-receipt")
    ids = []
    for index, row in enumerate(record["cases"], 1):
        if (row["id"] != f"PC-{index:02d}" or row["scope"] != SCOPE
                or row["verdict"] != "MATCH" or row["cleanup"] is not True
                or row["compare_output_files"] is not (index not in (10, 11, 12))):
            raise ValueError("fixture-case")
        ids.append(row["id"])
    if len(ids) != 16:
        raise ValueError("fixture-inventory")
    return ids


def main():
    folder = ROOT / "work/ci/test-execution"
    report = (folder / "report.json").read_bytes()
    data = json.loads(report)
    tests = coverage(data)
    raw = (ROOT / "spec/public-answer-key-loader/2026-11-18-r1/RELEASE-BINDING.json").read_bytes()
    if hashlib.sha256(raw).hexdigest() != BINDING_SHA256:
        raise ValueError("release-binding-changed")
    binding = json.loads(raw)
    with (Path(os.environ["RUNNER_TEMP"]) / binding["asset_name"]).open("rb") as stream:
        archive = stream.read(binding["zip_bytes"] + 1)
    if len(archive) != binding["zip_bytes"] or hashlib.sha256(archive).hexdigest() != binding["zip_sha256"]:
        raise ValueError("public-key-changed")
    fixture = (Path(os.environ["RUNNER_TEMP"]) / "intcalc-public-fixture.json").read_bytes()
    ids = inventory(json.loads(fixture), binding["zip_sha256"], binding["reviewed_key"]["manifest_sha256"])
    with (folder / "intcalc-public-fixture.json").open("xb") as stream:
        stream.write(fixture)
    receipt = dict(schema="intcalc-public-coverage/1", scope=SCOPE, tests=tests,
                   observations="synthetic worker with independent public hand observations",
                   fixture_sha256=hashlib.sha256(fixture).hexdigest(),
                   context=data["context"]["platform"], checkout=data["context"]["checkout"],
                   report_sha256=hashlib.sha256(report).hexdigest(), release_binding_sha256=BINDING_SHA256,
                   archive_sha256=binding["zip_sha256"], manifest_sha256=binding["reviewed_key"]["manifest_sha256"],
                   case_ids=ids)
    with (folder / "intcalc-public-coverage.json").open("x", encoding="utf-8", newline="\n") as stream:
        print(json.dumps(receipt, indent=2, sort_keys=True), file=stream)
    print("INTCALC PUBLIC COVERAGE", len(tests), "PASSED", receipt["manifest_sha256"])


if __name__ == "__main__":
    main()
