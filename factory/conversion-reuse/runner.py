"""Run one isolated conversion or grade sealed submissions in approved hosted CI only."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import resource
import shutil
import subprocess
import tempfile
import time
import uuid

JAVA = "eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630"
PYTHON = "python:3.13-slim@sha256:8ecf205d1da0963036b80808e1d91b2a92c6eb305ecf9e663b5b4934e33d0f1f"
HERE = Path(__file__).resolve().parent
PORT = HERE / "common/Port.java"
LIMIT = 1 << 20
PACKS = {
    "development": "3b8973db66e6495f8fc39d2e251ef2fd8be1325fc4eaa41ab62295e35b9e1290",
    "transfer": "a06fcc5503bd717cd525ae74314ccd83e3056e280e2b609efca0733085651166",
}
TOKEN = re.compile(r"[A-Za-z0-9_-]{1,64}")
SYMBOL = re.compile(r"[A-Z0-9_]{1,32}")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def checked(path, expected, size=LIMIT):
    require(path.is_file() and not path.is_symlink() and path.stat().st_size <= size, "invalid frozen file")
    require(digest(path) == expected, "file changed after freeze")
    return path


def verify_pack(folder, stage):
    inv = checked(folder / "INVENTORY.json", PACKS[stage])
    files = json.loads(inv.read_bytes())["sha256"]
    paths = list(folder.rglob("*"))
    require(not any(p.is_symlink() for p in paths), "unexpected link")
    names = {p.relative_to(folder).as_posix() for p in paths if p.is_file()}
    require(names == set(files) | {inv.name}, "input file list changed")
    for name, expected in files.items():
        checked(folder / name, expected)
    checked(PORT, files["Port.java"])
    return files


def cap():
    resource.setrlimit(resource.RLIMIT_FSIZE, (LIMIT, LIMIT))


def closed(image, mounts, command, data=b"", deadline=30):
    name = "reuse-" + uuid.uuid4().hex
    argv = ["docker", "run", "--init", "--rm", "--pull=never", "-i", "--name", name,
            "--user", "10001:10001", "--network", "none", "--read-only", "--log-driver", "none",
            "--tmpfs", "/tmp:rw,nosuid,nodev,noexec,size=64m,mode=1777", "--cap-drop", "ALL",
            "--security-opt", "no-new-privileges", "--cpus", "1", "--memory", "1g",
            "--memory-swap", "1g", "--pids-limit", "128", "--workdir", "/tmp"]
    for path, destination in mounts:
        require(not path.is_symlink() and "," not in str(path.resolve()), "unsafe mount")
        argv += ["--mount", f"type=bind,src={path.resolve()},dst={destination},readonly"]
    start = time.monotonic()
    with tempfile.TemporaryFile() as out, tempfile.TemporaryFile() as err:
        try:
            proc = subprocess.run(argv + [image] + command, input=data, stdout=out, stderr=err,
                                  timeout=deadline, preexec_fn=cap)
            rc = proc.returncode
        except subprocess.TimeoutExpired:
            subprocess.run(["docker", "rm", "-f", name], capture_output=True, timeout=20, check=True)
            rc = "timeout"
        if rc in (125, 126, 127) or (isinstance(rc, int) and rc < 0):
            raise RuntimeError("container infrastructure failure")
        if max(out.tell(), err.tell()) >= LIMIT:
            rc = "overflow"
        out.seek(0)
        err.seek(0)
        return rc, out.read(), err.read(), round(time.monotonic() - start, 3)


# Only two bounded regular files can leave the isolated converter. Nothing is unpacked.
EMIT = r"""
import json, subprocess, sys
from pathlib import Path
target = Path('/tmp/out')
target.mkdir()
p = subprocess.run([sys.executable, '-I', '-B', '/tool/convert.py', '/input', str(target)],
                   stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
if p.returncode not in (0, 2):
    sys.exit(3)
files = {}
for f in target.iterdir():
    if f.name not in ('Candidate.java', 'trace.json') or f.is_symlink() or not f.is_file():
        sys.exit(4)
    if f.stat().st_size > 400000:
        sys.exit(4)
    files[f.name] = f.read_bytes().decode('ascii')
print(json.dumps([p.returncode, files]))
"""


def generate(folder, stage, converter, sha, dest):
    entries = verify_pack(folder, stage)
    checked(converter, sha)
    rc, out, err, elapsed = closed(PYTHON, [(folder, "/input"), (converter, "/tool/convert.py")],
                                   ["python3", "-I", "-B", "-c", EMIT], deadline=60)
    result = dict(stage=stage, pack=PACKS[stage], converter=sha, seconds=elapsed, image=PYTHON)
    if rc != 0 or err:
        return dict(result, status="generation_failed", exit=rc)
    code, files = json.loads(out)
    require(code in (0, 2), "invalid converter exit")
    names = {"trace.json"} if code == 2 else {"Candidate.java", "trace.json"}
    require(set(files) == names, "missing generated file")
    trace = json.loads(files["trace.json"])
    status = trace["status"]
    require(status in (["unsupported"] if code == 2 else ["complete", "partial"]), "invalid status")
    require(isinstance(trace["mappings"], list) and isinstance(trace["unsupported"], list), "invalid trace")
    require(all(isinstance(v, str) and v.strip() for v in trace["unsupported"]), "invalid gap")
    require(bool(trace["unsupported"]) == (status != "complete"), "inconsistent gaps")
    if code == 0:
        require(files["Candidate.java"].strip() and trace["mappings"], "empty generation")
    for m in trace["mappings"]:
        require(all(isinstance(m[k], str) and m[k].strip() for k in ("source", "rule", "construct")),
                "invalid mapping")
        require(m["source"].startswith("source/") and m["source"] in entries, "unknown source")
    hashes = {}
    for name in sorted(names):
        with (dest / name).open("xb") as f:
            f.write(files[name].encode("ascii"))
        hashes[name] = digest(dest / name)
    return dict(result, status=status, hashes=hashes, mappings=len(trace["mappings"]),
                gaps=len(trace["unsupported"]))


JAVA_COMMAND = """mkdir /tmp/classes || exit 87
javac -proc:none --release 21 -encoding US-ASCII -d /tmp/classes /src/Port.java /src/Candidate.java </dev/null >/tmp/compiler.out 2>/tmp/compiler.err || exit 86
exec java -cp /tmp/classes Port"""


def java(source, payload):
    with tempfile.TemporaryDirectory() as tmp:
        folder = Path(tmp)
        shutil.copyfile(PORT, folder / "Port.java")
        shutil.copyfile(source, folder / "Candidate.java")
        for p in folder.iterdir():
            p.chmod(0o444)
        folder.chmod(0o755)
        return closed(JAVA, [(folder, "/src")], ["sh", "-c", JAVA_COMMAND], payload)


def valid_frame(line):
    parts = line.split("\t")
    if len(parts) < 3 or not SYMBOL.fullmatch(parts[0]):
        return False
    names = []
    for f in parts[2:]:
        cells = f.split(":")
        if len(cells) != 6 or not SYMBOL.fullmatch(cells[0]) or cells[4] not in ("P", "E"):
            return False
        if not all(re.fullmatch(r"[1-9][0-9]?", n) for n in cells[1:4]):
            return False
        r, col, width = map(int, cells[1:4])
        if r > 24 or col+width > 81 or not re.fullmatch(r"[0-9a-f]{%d}" % (2*width), cells[5]):
            return False
        if not all(32 <= c <= 126 for c in bytes.fromhex(cells[5])):
            return False
        names.append(cells[0])
    return names == sorted(set(names)) and (parts[1] == "-" or parts[1] in names)


def compare(stdout, stderr, expected, audit):
    """Retain one result per required response even after a mismatch."""
    n = len(expected) - 1
    frames = stdout.decode("ascii", errors="replace").split("\n", n + 1)
    reads = stderr.decode("ascii", errors="replace").split("\n", n + 1)
    results = []
    for index in range(n):
        if index >= len(frames) - 1 or index >= len(reads) - 1:
            result = "missing"
        elif not valid_frame(frames[index]):
            result = "malformed"
        elif not reads[index].startswith("IO\t0\t"):
            result = "write_or_bad_audit"
        elif frames[index] != expected[index]:
            result = "display_mismatch"
        elif reads[index] != audit[index]:
            result = "read_mismatch"
        else:
            result = "pass"
        results.append(result)
    if len(frames) > n + 1 or len(reads) > n + 1 or (len(frames) == n+1 and frames[n]) or (len(reads) == n+1 and reads[n]):
        results.append("unexpected_output")
    first = next((i for i, r in enumerate(results) if r != "pass"), None)
    return dict(result=results[first] if first is not None else "pass",
                first_difference=first + 1 if first is not None else None, responses=results)


def reference(path, sha):
    cases = json.loads(checked(path, sha, 8*LIMIT).read_bytes())
    require(isinstance(cases, list) and 6 <= len(cases) <= 50, "invalid case count")
    seen = set()
    for c in cases:
        require(set(c) == {"id", "requirement", "stdin", "stdout", "stderr"}, "case schema")
        require(all(isinstance(x, str) and x.isascii() for x in c.values()), "case text")
        require(TOKEN.fullmatch(c["id"]) and TOKEN.fullmatch(c["requirement"]), "case label")
        require(c["id"] not in seen, "duplicate case")
        seen.add(c["id"])
        require(all(c[k].endswith("\n") and "\r" not in c[k] for k in ("stdin", "stdout", "stderr")),
                "case line ending")
        events = [v for v in c["stdin"].split("\n") if v.startswith("KEY\t")]
        require(events and events[0] == "KEY\tOPEN\t" and "KEY\tOPEN\t" not in events[1:], "case start")
        expected, audit = c["stdout"].split("\n"), c["stderr"].split("\n")
        require(len(events)+1 == len(expected) == len(audit), "case length")
        require(compare(c["stdout"].encode(), c["stderr"].encode(), expected, audit)["result"] == "pass",
                "invalid reviewed case")
    return cases


def grade(src, cases):
    rows = []
    stopped = False
    for c in cases:
        row = dict(id=c["id"], requirement=c["requirement"])
        rows.append(row)
        expected = c["stdout"].split("\n")
        if stopped:
            row.update(result="untested", responses=["untested"] * (len(expected)-1))
            continue
        rc, out, err, elapsed = java(src, c["stdin"].encode("ascii"))
        if rc == 87:
            raise RuntimeError("container scratch directory unavailable")
        row.update(compare(out, err, expected, c["stderr"].split("\n")), seconds=elapsed)
        if rc:
            status = {86: "build_failure", "timeout": "timeout", "overflow": "output_limit"}.get(rc, "runtime_failure")
            row.update(result=status)
            if rc == 86:
                row.update(first_difference=None, responses=["untested"] * (len(expected)-1))
            stopped = rc in (86, "timeout", "overflow")
    return rows


def controls():
    # This one-cell fixture has no application inputs. It exercises the real Store and Port.
    sample = """public final class Candidate implements Port.App {
        public Port.Frame step(String key, String id, Port.Store db) {
            byte[] r = db.read("ONE","7");
            if (r == null || r[0] != 65) throw new AssertionError();
            r[0] = 0;
            if (db.read("ONE","7")[0] != 65) throw new AssertionError();
            var scan = db.scan("MANY","K");
            if (scan.size()!=2 || scan.get(0)[0]!=66 || scan.get(1)[0]!=67) throw new AssertionError();
            var row = db.select("ITEM",4);
            if (row.code()!=0 || !"D".equals(row.values().get("LABEL"))) throw new AssertionError();
            if (db.select("ITEM",5).code()!=100) throw new AssertionError();
            if ("WRITE".equals(key)) {
                try { db.write("ONE"); } catch (UnsupportedOperationException denied) { }
            }
            String value = "WRONG".equals(key) ? "B" : "A";
            return new Port.Frame("TEST","-",java.util.Map.of("F",new Port.Field(1,1,1,false,value)));
        }
    }"""
    payload = (b"RAW\tONE\t7\t41\nRAW\tMANY\tK2\t43\nRAW\tMANY\tK1\t42\nRAW\tMANY\tZ1\t44\n"
               b"ROW\tITEM\t4\tLABEL\tD\nKEY\tOPEN\t\n")
    frame = "TEST\t-\tF:1:1:1:P:41"
    log = "IO\t0\tREAD/ONE/7,READ/ONE/7,SCAN/MANY/K,SELECT/ITEM/4,SELECT/ITEM/5"
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "Candidate.java"
        src.write_text(sample, encoding="ascii")
        rc, out, err, _ = java(src, payload)
        require(rc == 0 and out == (frame+"\n").encode() and err == (log+"\n").encode(), "Java control failed")
        expected, audit = [frame, ""], [log, ""]
        require(compare(out, err, expected, audit)["result"] == "pass", "valid control rejected")
        require(compare(b"TEST\n", err, expected, audit)["result"] == "malformed", "malformed control")
        rc, bad, diag, _ = java(src, payload+b"KEY\tWRONG\t\n")
        diff = compare(bad, diag, [frame, frame, frame, ""], [log, log, log, ""])
        require(rc == 0 and diff["responses"] == ["pass", "display_mismatch", "missing"]
                and diff["first_difference"] == 2, "wrong field or missing response")
        rc, rejected, diag, _ = java(src, payload+b"KEY\tWRITE\t\n")
        require(rc == 1 and rejected == out and b"Protocol violation" in diag and b"Port.check" in diag,
                "attempted write was not rejected by the port")
        changed = sample.replace('db.select("ITEM",5)', 'db.select("ITEM",6)')
        src.write_text(changed, encoding="ascii")
        rc, out, err, _ = java(src, payload)
        require(rc == 0 and compare(out, err, expected, audit)["result"] == "read_mismatch", "wrong read")
    return ["valid", "malformed", "wrong_field", "missing", "caught_write", "read_scan_select", "wrong_read"]


def main():
    require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted",
            "hosted CI only")
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["generate", "score", "controls"])
    ap.add_argument("--dest", type=Path, required=True)
    ap.add_argument("--stage", choices=PACKS)
    ap.add_argument("--pack", type=Path)
    ap.add_argument("--file", type=Path)
    ap.add_argument("--sha")
    ap.add_argument("--cases", type=Path)
    ap.add_argument("--cases-sha")
    args = ap.parse_args()
    args.dest.mkdir(parents=True, exist_ok=False)
    require(digest(PORT) == "0ed793d09c1818fdea8c733514d54f99bbbbc5042a98a303578514ba674ee6c8", "interface drift")
    report = dict(commit=os.environ["GITHUB_SHA"], runner=digest(Path(__file__)), mode=args.mode,
                  interface=digest(PORT), java=JAVA, controls=controls())
    if args.mode != "controls":
        require(args.stage and args.file and args.sha and args.pack, "missing freeze")
        verify_pack(args.pack, args.stage)
        checked(args.file, args.sha)
        report.update(stage=args.stage, pack=PACKS[args.stage], submission=args.sha)
        if args.mode == "generate":
            report["generation"] = generate(args.pack, args.stage, args.file, args.sha, args.dest)
        else:
            require(args.cases and args.cases_sha, "missing reference")
            cases = reference(args.cases, args.cases_sha)
            rows = grade(args.file, cases)
            report.update(reference=args.cases_sha, required=len(cases), cases=rows,
                          passed=sum(r["result"] == "pass" for r in rows))
    (args.dest / "receipt.json").write_text(json.dumps(report, indent=2) + "\n", encoding="ascii")
    # A red submission is an observation, distinct from a broken harness.
    if report.get("generation", {}).get("status") == "generation_failed":
        raise SystemExit("No generation produced; see receipt")
    if args.mode == "score" and report["passed"] != report["required"]:
        raise SystemExit("Incomplete pass; see receipt")


if __name__ == "__main__":
    main()
