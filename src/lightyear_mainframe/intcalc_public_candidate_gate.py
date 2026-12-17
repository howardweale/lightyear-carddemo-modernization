"""Public INTCALC gate. No command, model, launcher or private-case interface.

The caller supplies the independently reviewed binding digest and a trusted
worker port. The port must enforce the selected runtime, build identity, limits
and cleanup. The port receives no reference, case selector or evidence path.
"""
import math
from pathlib import Path
import re
import tempfile
import time

from lightyear_factory import public_evaluator_adapter as adapter
from lightyear_factory import public_repair_answer_key as key
from lightyear_mainframe import intcalc_retirement as retirement
from lightyear_mainframe.intcalc_candidate_gate import require_exec_transport
from tools.intcalc_public_freeze_wrapper import unpack

ROOT = Path(__file__).resolve().parents[2]
SUITE = ROOT / "tests/fixtures/reference-execution/public-cases"
ADOPTION = "spec/reference-qualification/2026-11-17-public-adoption-r1/ADOPTION.json"
ADOPTION_SHA256 = "ba11a3ddeba33896cb3703bab102cbf2868d4e61b8ce3442ba6c70fb51b9882f"
RELEASE = "spec/public-answer-key-loader/2026-11-18-r1/RELEASE-BINDING.json"
TAG = "full-intcalc-public-answer-key-20261118-r1"
SCOPE = ("public cases PC-01..PC-16 only; no hidden cases; not a P5 route; "
         "no run, release or qualification authority")
CASE_IDS = tuple(f"PC-{i:02d}" for i in range(1, 17))
STREAM_ONLY = frozenset(("PC-10", "PC-11", "PC-12"))
POLICY = "exact-compared-bytes-and-exit/1"
BINDING_FIELDS = frozenset((
    "schema", "attempt", "case_ids", "suite_sha256", "manifest_sha256",
    "adoption_sha256", "jar_sha256", "build_receipt_sha256", "runtime_platform",
    "runtime_image", "max_elapsed_seconds", "comparison_policy",
))
RESULT_FIELDS = frozenset(adapter.CHANNELS) | {
    "artifact_sha256", "build_receipt_sha256", "receipt_sha256",
    "cleanup", "timed_out", "output_capped",
}


class Refused(ValueError):
    pass


def require(ok, code):
    if not ok:
        raise Refused(code)


def _binding(raw, reviewed_sha256):
    require(type(raw) is bytes and len(raw) <= key.MANIFEST_BYTES
            and key.digest(reviewed_sha256) and key.sha(raw) == reviewed_sha256, "binding-hash")
    row = key.strict(raw)
    require(type(row) is dict and set(row) == BINDING_FIELDS
            and row["schema"] == "intcalc-public-candidate/1", "binding-schema")
    require(row["case_ids"] == list(CASE_IDS)
            and row["suite_sha256"] == adapter.PUBLIC_SUITE, "adopted-cases-only")
    require(row["comparison_policy"] == POLICY, "comparison-policy")
    require(type(row["attempt"]) is str
            and re.fullmatch(r"attempt-[1-9][0-9]{0,8}", row["attempt"]), "attempt")
    require(row["runtime_platform"] in ("linux/amd64", "linux/arm64")
            and type(row["runtime_image"]) is str
            and re.fullmatch(r"sha256:[0-9a-f]{64}", row["runtime_image"]), "runtime")
    seconds = row["max_elapsed_seconds"]
    require(type(seconds) is int and 1 <= seconds <= adapter.PUBLIC_PHASE_SECONDS, "deadline")
    return row


def _reference(row, archive):
    retirement._verify_closed_registry(Refused)
    root = key.root_path(ROOT)
    adoption = key.read(root, ADOPTION, key.MANIFEST_BYTES)
    require(key.sha(adoption) == ADOPTION_SHA256 == row["adoption_sha256"], "adoption")
    decision = key.strict(adoption)
    require(decision["adopt_reference"] is True
            and decision["public_suite_sha256"] == adapter.PUBLIC_SUITE
            and decision["qualification_receipt"]["sha256"] == key.QUALIFICATION["qualification_sha256"]
            and decision["reference_binding"]["sha256"] == key.QUALIFICATION["binding_sha256"],
            "qualification")
    for pin in (decision["decision"], decision["reference_binding"]):
        require(key.sha(key.read(root, pin["path"])) == pin["sha256"], "adoption-join")
    release = key.read(root, RELEASE, key.MANIFEST_BYTES)
    review = key.published_key(release, TAG, archive)
    require(review.manifest_sha256 == row["manifest_sha256"], "manifest")
    # The loader authenticates all descriptors and copies bounded bytes into
    # memory. Remove the temporary reference before invoking any worker.
    with tempfile.TemporaryDirectory() as directory:
        folder = Path(directory).resolve() / "key"
        unpack(archive, folder)
        cases, provenance = key.load(folder, SUITE, review)
    require(key.CASE_IDS == CASE_IDS and len(cases) == len(CASE_IDS), "case-inventory")
    for name, case in zip(CASE_IDS, cases, strict=True):
        expected = case["expected"]
        files = name not in STREAM_ONLY
        require(case["compare_output_files"] is files
                and set(expected) == set(adapter.CHANNELS if files else adapter.CHANNELS[2:])
                and expected["exit"] == (0 if files else 12), "case-policy")
    return cases, provenance


def _built(row, jar, raw):
    # The public worker calls the source identity artifact_sha256. Its compile
    # receipt separately identifies the executable JAR. Preserve both joins.
    require(type(jar) is bytes and 0 < len(jar) <= 16 * 1024 * 1024
            and key.sha(jar) == row["jar_sha256"], "artifact-hash")
    require(type(raw) is bytes and len(raw) <= key.MANIFEST_BYTES
            and key.sha(raw) == row["build_receipt_sha256"], "build-hash")
    receipt = key.strict(raw)
    require(type(receipt) is dict and receipt.get("schema") == "public-worker-receipt/1"
            and receipt.get("public_only") is True and receipt.get("operation") == "compile"
            and key.digest(receipt.get("cleanup_sha256"))
            and receipt.get("jre_sha256") == row["runtime_image"][7:], "build-receipt")
    result = receipt.get("result")
    require(type(result) is dict and result.get("phase") == "javac"
            and type(result.get("exit_code")) is int and result["exit_code"] == 0
            and result.get("timed_out") is False
            and all(result.get(k) is True for k in ("daemon_ok", "image_match", "tool_hash_match"))
            and result.get("jar_sha256") == row["jar_sha256"]
            and key.digest(result.get("artifact_sha256")), "build-result")
    return dict(status="BUILT", artifact_sha256=result["artifact_sha256"],
                build_receipt_sha256=row["build_receipt_sha256"], jar_sha256=row["jar_sha256"],
                runtime_platform=row["runtime_platform"], runtime_image=row["runtime_image"])


def _hash_channels(values):
    return {name: value if name == "exit" else key.sha(value)
            for name, value in values.items()}


def _observe(result, built, case, row):
    require(type(result) is dict and set(result) == RESULT_FIELDS, "worker-envelope")
    row["cleanup"] = result["cleanup"] is True
    require(row["cleanup"], "cleanup-unconfirmed")
    require(result["artifact_sha256"] == built["artifact_sha256"]
            and result["build_receipt_sha256"] == built["build_receipt_sha256"]
            and key.digest(result["receipt_sha256"])
            and type(result["timed_out"]) is bool and type(result["output_capped"]) is bool
            and type(result["exit"]) is int
            and all(type(result[k]) is bytes and len(result[k]) <= adapter.OUTPUT_BYTES
                    for k in adapter.CHANNELS[:-1]), "worker-response")
    actual = {k: result[k] for k in adapter.CHANNELS}
    row.update(worker_receipt_sha256=result["receipt_sha256"], observed=_hash_channels(actual),
               timed_out=result["timed_out"], output_capped=result["output_capped"])
    if result["timed_out"]:
        return "TIMEOUT"
    require_exec_transport({"rc": actual["exit"], "stderr": actual["stderr"]}, "candidate")
    if result["output_capped"]:
        return "OUTPUT_LIMIT"
    # No repair feedback or diagnostic view can affect this comparison.
    if case["compare_output_files"] and (len(actual["ACCTFILE"]) % 300
                                        or len(actual["TRANSACT"]) % 350):
        return "OUTPUT_CONTRACT_VIOLATION"
    return "MATCH" if all(actual[k] == v for k, v in case["expected"].items()) else "DIFFERENT"


def _worker_matches(worker, built, index):
    # The existing arm64 port also rechecks the JAR inside its child. Keep
    # the worker unchanged and reject a different build or a case out of order.
    from lightyear_factory import public_repair_worker as native

    if type(worker) is native.PublicWorker:
        receipt = built["build_receipt_sha256"]
        artifact = worker.built.get(receipt)
        return (built["runtime_platform"] == "linux/arm64"
                and built["runtime_image"] == "sha256:" + native.JRE
                and "--platform=linux/arm64" in native.COMMON
                and artifact is not None and artifact[0] == built["artifact_sha256"]
                and artifact[2] == built["jar_sha256"] and not worker.failed
                and worker.next_case.get(receipt) == index)
    return (worker.runtime_platform == built["runtime_platform"]
            and worker.runtime_image == built["runtime_image"])


def _case(worker, built, case, row, end, clock):
    start = clock()
    try:
        execution, cleanup = adapter.case_deadlines(start, end)
    except adapter.Refused:
        row["reason"] = "deadline"
        return "TIMEOUT"
    limits = dict(execution_deadline=execution, cleanup_deadline=cleanup,
                  output_bytes=adapter.OUTPUT_BYTES)
    try:
        if not _worker_matches(worker, built, CASE_IDS.index(row["id"])):
            row["reason"] = "worker-runtime"
            return "FAULT"
        result = worker.run_public(dict(built), dict(case["inputs"]), case["timestamp"],
                                   case["processing_date"], cleanup, limits)
        try:
            status = _observe(result, built, case, row)
        except Refused as error:
            row["reason"] = str(error)
            return "FAULT"
    except Exception:
        # Transport diagnostics, credentials and exception text are never receipts.
        row["reason"] = "worker-fault"
        return "FAULT"
    finally:
        finish = clock()
        row["elapsed_ms"] = int((finish - start) * 1000)
        row["cleanup_allowance_seconds"] = adapter.CASE_CLEANUP_SECONDS
    if not start <= finish <= cleanup or finish >= end:
        row["reason"] = "deadline"
        return "TIMEOUT"
    return status


def _retain(root, name, record):
    data = key.canonical(record) + b"\n"
    with (root / name).open("xb") as stream:
        stream.write(data)
    require(key.read(root, name) == data, "receipt-readback")
    return key.sha(data)


def evaluate(binding, reviewed_sha256, *, archive, jar, build_receipt, worker,
             evidence_root, clock=time.monotonic):
    """Evaluate one public attempt through a trusted port, never the retired gate."""
    started = clock()
    require(math.isfinite(started), "clock")
    reviewed = _binding(binding, reviewed_sha256)
    end = started + reviewed["max_elapsed_seconds"]
    built = _built(reviewed, jar, build_receipt)
    cases, provenance = _reference(reviewed, archive)
    folder = key.root_path(evidence_root) / reviewed["attempt"]
    folder.mkdir(mode=0o700)
    record = dict(schema="intcalc-public-gate-receipt/1", scope=SCOPE,
                  binding_sha256=reviewed_sha256, binding=reviewed, built=built,
                  release_binding_sha256=key.RELEASE_BINDING_SHA256,
                  archive_sha256=key.sha(archive), reference=provenance,
                  retirement_registry_sha256=retirement.REGISTRY_SHA256)
    rows = []
    stopped = False
    for name, case in zip(CASE_IDS, cases, strict=True):
        row = dict(scope=SCOPE, id=name, binding_sha256=reviewed_sha256,
                   expected=_hash_channels(case["expected"]), cleanup=None,
                   compare_output_files=case["compare_output_files"])
        verdict = "NOT_RUN" if stopped else _case(worker, built, case, row, end, clock)
        row["verdict"] = verdict
        stopped |= verdict in ("FAULT", "TIMEOUT")
        row["receipt_sha256"] = _retain(folder, name + ".json", row)
        rows.append(row)
    matches = sum(entry["verdict"] == "MATCH" for entry in rows)
    record.update(cases=rows, match=matches, total=len(rows), complete=not stopped,
                  all_cases_match=matches == len(CASE_IDS))
    require(started <= clock() < end or stopped, "deadline")
    _retain(folder, "receipt.json", record)
    return record
