"""A single repair regression against the original public inquiry contracts."""
import json
import os
from pathlib import Path
import re
import sys

HERE = Path(__file__).resolve().parent
BASE = HERE.parent / "conversion-reuse"
sys.path.insert(0, str(BASE))
import score_trial as trial

r = trial.r
# From the initial independent scoring job, before any repair work.
REFERENCES = {
    "development": ("af4c7b0be475457186fcedcb8323c7afaba504fe2f7585fdc05879c7431eb3bc", 11, 56),
    "transfer": ("867b1a200969d1f25322ab7ac3df3637e851419ff5291fd1570b1bb3daf22efa", 12, 71),
}
ORIGINAL = "074fd72d9a15ce3d4badc616f79060775dde5bf14cc0600f227582e496fab98b"
GENERATOR = "4ae1b3c81ee42c1d63b421750d557ee8827c1c86fedd3fc50b6da496dd9b9a77"


def emit(kind, **payload):
    print("REPAIR1", kind, json.dumps(payload, ensure_ascii=True, separators=(",", ":")), flush=True)


def diagnostic(rc, out, err):
    # Never forward raw Java, exception messages, observed values, or fixture data.
    error = re.search(rb'^Exception in thread "main" java\.lang\.([A-Za-z]{1,64})(?:[:\n]|$)', err, re.M)
    lines = re.findall(rb'^\s*at Candidate(?:\$\w+)?\.\w+\(Candidate\.java:(\d{1,7})\)$', err, re.M)
    return dict(exit=rc, frames=out.count(b"\n"),
                exception=error[1].decode("ascii") if error else None,
                source_lines=[int(n) for n in lines[:8]])


def display_difference(actual, expected):
    # Report only field names from the reviewed reference and categories of difference.
    a, b = actual.split("\t"), expected.split("\t")
    if len(a) < 3 or len(b) < 3:
        return {}
    fields = {f.split(":", 1)[0]: f for f in a[2:]}
    different = [f.split(":", 1)[0] for f in b[2:] if fields.get(f.split(":", 1)[0]) != f]
    return dict(map_changed=a[0] != b[0], cursor_changed=a[1] != b[1],
                fields=different[:12], field_count_changed=len(a) != len(b))


def observe(src, cases):
    """Capture diagnostics in the same invocation. Return the original grading data untouched."""
    original = r.java
    seen = []

    def with_diagnostic(candidate, payload):
        case = cases[len(seen)]
        r.require(payload == case["stdin"].encode("ascii"), "case order changed")
        result = original(candidate, payload)
        rc, out, err, _ = result
        seen.append((diagnostic(rc, out, err), out))
        return result

    r.java = with_diagnostic
    try:
        rows = r.grade(src, cases)
    finally:
        r.java = original

    r.require(len(rows) == len(cases), "missing case records")
    r.require(len(seen) == sum(row["result"] != "untested" for row in rows), "execution count")
    for i, (row, case) in enumerate(zip(rows, cases)):
        r.require(row["id"] == case["id"], "case order")
        if i >= len(seen) or row["result"] == "pass":
            continue
        diag, raw = seen[i]
        row["diagnostic"] = diag
        n = row.get("first_difference")
        keys = [s.split("\t")[1] for s in case["stdin"].split("\n") if s.startswith("KEY\t")]
        if n and n <= len(keys):
            diag["event"] = keys[n-1]
            if row["responses"][n-1] == "display_mismatch":
                actual = raw.decode("ascii", errors="replace").split("\n")[n-1]
                diag.update(display_difference(actual, case["stdout"].split("\n")[n-1]))
    return rows


def regression(stage, refs, temp, work, converter, sha):
    ref, cases = refs[stage]
    steps = sum(c["stdout"].count("\n") for c in cases)
    r.require((ref, len(cases), steps) == REFERENCES[stage], "reference changed")
    dest = work / stage
    dest.mkdir()
    receipt = r.generate(temp / stage, stage, converter, sha, dest)
    emit("generation", **receipt)
    if receipt["status"] in ("complete", "partial"):
        src = r.checked(dest / "Candidate.java", receipt["hashes"]["Candidate.java"])
        rows = observe(src, cases)
    else:
        rows = [dict(id=c["id"], result="untested", responses=["untested"] * c["stdout"].count("\n"))
                for c in cases]
    for row in rows:
        emit("case", stage=stage, **row)
    passed = sum(c["result"] == "pass" for c in rows)
    untested = sum(c["result"] == "untested" for c in rows)
    correct = sum(c["responses"].count("pass") for c in rows)
    emit("summary", stage=stage, reference=ref, passed=passed, required=len(cases),
         untested=untested, correct=correct, responses=steps)
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
        f.write(f"* {stage} — {passed}/{len(cases)} cases, {correct}/{steps} responses, {untested} untested.\n")
    return passed == len(cases) and correct == steps and not untested


def main():
    r.require(os.environ.get("GITHUB_ACTIONS") == "true" and
              os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
              os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "hosted first attempt only")
    temp = Path(os.environ["RUNNER_TEMP"])
    work = temp / "repair"
    work.mkdir()
    r.checked(BASE / "score_trial.py", "1ebea610b72eac12208a7a6df1f648cfb039e1ee839d7d2de148aad5abf416e7")
    r.checked(BASE / "runner.py", "684c122418e9330f5767d68988e5796dfc7b5979b02ffbfd634d5d9366723beb")
    r.checked(r.PORT, "0ed793d09c1818fdea8c733514d54f99bbbbc5042a98a303578514ba674ee6c8")
    old = r.checked(BASE / "submissions/transfer/B/Candidate.java", ORIGINAL)
    generator = r.checked(BASE / "submissions/create_cases.py", GENERATOR)
    sha = (HERE / "repaired.sha256").read_text(encoding="ascii").strip()
    converter = r.checked(temp / "repaired.py", sha)
    converter.chmod(0o444)
    emit("controls", head=os.environ["GITHUB_SHA"], controls=r.controls(), packs=r.PACKS,
         runner=r.digest(BASE / "runner.py"), source=GENERATOR, converter=sha, java=r.JAVA, python=r.PYTHON)

    # Standalone minimal reproduction. Never replace or rescore the first submission.
    rc, out, err, _ = r.java(old, b"KEY\tOPEN\t\n")
    emit("probe", submitted=ORIGINAL, **diagnostic(rc, out, err))
    refs = trial.make_cases(generator, work)
    scores = [regression(stage, refs, temp, work, converter, sha) for stage in REFERENCES]
    emit("complete", head=os.environ["GITHUB_SHA"], accepted=all(scores))
    if not all(scores):
        raise SystemExit("Repair did not clear both original regression suites")


if __name__ == "__main__":
    main()
