"""One maintenance task for the two passing transfer paths, with unchanged verifier."""
import json
import os
from pathlib import Path
import sys
import time
import zlib

ROOT = Path(__file__).resolve().parent
BASE = ROOT.parent / "conversion-reuse"
sys.path.insert(0, str(BASE))
import runner as r
import score_trial as trial

CHANGE = """
from pathlib import Path
import sys, subprocess, zlib
result = Path('/tmp/new.json')
Path('/tmp/original').mkdir()
Path('/tmp/original/transfer.json').write_bytes(Path('/original/transfer.json').read_bytes())
subprocess.run([sys.executable, '-I', '-B', '/source/change.py', '/tmp/original/transfer.json', str(result)],
               stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
if result.is_symlink() or not result.is_file() or result.stat().st_size > 8 * 1024 * 1024:
    sys.exit(1)
encoded = zlib.compress(result.read_bytes())
if len(encoded) > 500000:
    sys.exit(2)
print(encoded.hex())
"""


def main():
    r.require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted"
              and os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "first hosted run only")
    scratch = Path(os.environ["RUNNER_TEMP"]) / "changed-cases"
    scratch.mkdir(exist_ok=False)
    r.checked(BASE / "runner.py", "684c122418e9330f5767d68988e5796dfc7b5979b02ffbfd634d5d9366723beb")
    r.checked(r.PORT, "0ed793d09c1818fdea8c733514d54f99bbbbc5042a98a303578514ba674ee6c8")
    r.verify_pack(Path(os.environ["RUNNER_TEMP"]) / "transfer", "transfer")
    hashes = json.loads((ROOT / "freeze.json").read_bytes())
    r.require(set(hashes) == {"change.py", "A/Candidate.java", "C/Candidate.java"}, "unexpected scope")
    for name, sha in hashes.items():
        r.checked(ROOT / name, sha)
    original = r.checked(BASE / "submissions/create_cases.py",
                         "4ae1b3c81ee42c1d63b421750d557ee8827c1c86fedd3fc50b6da496dd9b9a77")
    controls = r.controls()
    before, cases = trial.make_cases(original, scratch)["transfer"]
    r.require(before == "867b1a200969d1f25322ab7ac3df3637e851419ff5291fd1570b1bb3daf22efa",
              "original reference drift")
    mounts = [(ROOT / "change.py", "/source/change.py"),
              (scratch / "transfer.json", "/original/transfer.json")]
    rc, out, err, _ = r.closed(r.PYTHON, mounts, ["python3", "-I", "-B", "-c", CHANGE], deadline=60)
    r.require(rc == 0 and not err, "change fixture failed")
    dec = zlib.decompressobj()
    data = dec.decompress(bytes.fromhex(out.decode("ascii")), 8*r.LIMIT + 1)
    r.require(len(data) <= 8*r.LIMIT and dec.eof and not dec.unused_data and not dec.unconsumed_tail,
              "invalid reference payload")
    path = scratch / "new.json"
    path.write_bytes(data)
    sha = r.digest(path)
    changed = r.reference(path, sha)
    baseline = {c["id"]: (c["requirement"], c["stdin"]) for c in cases}
    actual = {c["id"]: (c["requirement"], c["stdin"]) for c in changed}
    r.require(baseline.items() < actual.items(), "missing regression or additional input")
    trial.emit("controls", dict(head=os.environ["GITHUB_SHA"], controls=controls, original=before,
                                modified=sha, change=hashes["change.py"]))
    for method in "AC":
        name = method + "/Candidate.java"
        start = time.monotonic()
        rows = r.grade(ROOT / name, changed)
        elapsed = round(time.monotonic() - start, 3)
        trial.emit("summary", dict(method=method, submitted=hashes[name], reference=sha, seconds=elapsed,
                                   passed=sum(row["result"] == "pass" for row in rows), required=len(rows),
                                   original=sum(row["id"] in baseline for row in rows),
                                   added=sum(row["id"] not in baseline for row in rows)))
        for row in rows:
            trial.emit("case", dict(method=method, additional=row["id"] not in baseline, **row))
    trial.emit("complete", {"head": os.environ["GITHUB_SHA"], "submissions": 2})


if __name__ == "__main__":
    main()
