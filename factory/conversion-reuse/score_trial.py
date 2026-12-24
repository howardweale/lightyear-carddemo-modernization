"""Score only the frozen public inquiry submissions, never execute them on the host."""
import hashlib
import json
import os
from pathlib import Path
import sys
import time
import zlib

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
import runner as r

# The generator receives only its own file in the isolated container.
REFERENCE = """
from pathlib import Path
import subprocess, sys, zlib
dest = Path('/tmp/cases')
dest.mkdir()
subprocess.run([sys.executable, '-I', '-B', '/source/create_cases.py', str(dest)],
               stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
packed = []
for name in ('development.json','transfer.json'):
    p = dest / name
    if p.is_symlink() or not p.is_file() or p.stat().st_size > 8 * 1024 * 1024:
        sys.exit(1)
    packed.append(zlib.compress(p.read_bytes()))
if sum(map(len, packed)) > 500000:
    sys.exit(2)
for encoded in packed:
    print(encoded.hex())
"""


def make_cases(source, scratch):
    rc, out, err, _ = r.closed(r.PYTHON, [(source, "/source/create_cases.py")],
                               ["python3", "-I", "-B", "-c", REFERENCE], deadline=60)
    lines = out.splitlines()
    r.require(rc == 0 and not err and len(lines) == 2, "reference generation failed")
    results = {}
    for stage, line in zip(("development", "transfer"), lines):
        target = scratch / (stage + ".json")
        decoder = zlib.decompressobj()
        data = decoder.decompress(bytes.fromhex(line.decode("ascii")), 8 * r.LIMIT + 1)
        r.require(len(data) <= 8 * r.LIMIT and decoder.eof and
                  not decoder.unused_data and not decoder.unconsumed_tail, "invalid reference stream")
        with target.open("xb") as f:
            f.write(data)
        sha = hashlib.sha256(data).hexdigest()
        results[stage] = (sha, r.reference(target, sha))
    return results


def emit(kind, payload):
    print("TRIAL1", kind, json.dumps(payload, ensure_ascii=True, separators=(",", ":")), flush=True)


def main():
    r.require(os.environ.get("GITHUB_ACTIONS") == "true" and
              os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted", "hosted CI only")
    r.require(os.environ["GITHUB_RUN_ATTEMPT"] == "1", "no retries")
    scratch = Path(os.environ["RUNNER_TEMP"]) / "public-inquiry"
    scratch.mkdir(exist_ok=False)
    r.checked(ROOT / "runner.py", "684c122418e9330f5767d68988e5796dfc7b5979b02ffbfd634d5d9366723beb")
    r.checked(r.PORT, "0ed793d09c1818fdea8c733514d54f99bbbbc5042a98a303578514ba674ee6c8")
    frozen = json.loads((ROOT / "submissions.json").read_bytes())
    expected = {f"{stage}/{method}/Candidate.java" for stage in r.PACKS for method in "ABC"}
    r.require(set(frozen) == expected | {"create_cases.py"}, "submission set changed")
    release = ROOT / "submissions"
    r.require(not any(p.is_symlink() for p in release.rglob("*")), "unexpected link")
    files = {p.relative_to(release).as_posix() for p in release.rglob("*") if p.is_file()}
    r.require(files == set(frozen) | {".gitattributes"}, "unexpected file in scoring material")
    for name, sha in frozen.items():
        r.checked(release / name, sha)
    for stage in r.PACKS:
        r.verify_pack(Path(os.environ["RUNNER_TEMP"]) / stage, stage)
    controls = r.controls()
    emit("controls", dict(head=os.environ["GITHUB_SHA"], controls=controls,
                          java=r.JAVA, python=r.PYTHON, runner=r.digest(ROOT / "runner.py"),
                          source=frozen["create_cases.py"], packs=r.PACKS))
    refs = make_cases(release / "create_cases.py", scratch)
    for stage in ("development", "transfer"):
        sha, cases = refs[stage]
        total_steps = sum(c["stdout"].count("\n") for c in cases)
        for method in "ABC":
            name = f"{stage}/{method}/Candidate.java"
            start = time.monotonic()
            rows = r.grade(release / name, cases)
            elapsed = round(time.monotonic() - start, 3)
            passed = sum(c["result"] == "pass" for c in rows)
            skipped = sum(c["result"] == "untested" for c in rows)
            record = dict(stage=stage, method=method, submitted=frozen[name], reference=sha,
                          passed=passed, required=len(rows), untested=skipped,
                          responses=total_steps, seconds=elapsed)
            emit("summary", record)
            for row in rows:
                emit("case", dict(stage=stage, method=method, **row))
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
                f.write(f"\n* {stage} {method} — {passed}/{len(rows)} cases passed, {skipped} untested.\n")
    # Workflow success describes complete scoring. Scores above give the candidate verdicts.
    emit("complete", {"head": os.environ["GITHUB_SHA"], "submissions": 6})


if __name__ == "__main__":
    main()
