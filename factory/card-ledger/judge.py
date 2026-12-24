"""One deterministic comparison per frozen submission and session. Hosted only."""
import concurrent.futures
import json
import os
from pathlib import Path
import re
import resource
import subprocess
import sys
import tempfile
import time
import threading
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parent))
import base as b

JAVA = "eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630"
LIMIT = 1 << 20
COMMAND = """mkdir /tmp/bin || exit 87
javac -proc:none --release 21 -encoding US-ASCII -d /tmp/bin /src/Candidate.java </dev/null >/tmp/build.out 2>/tmp/build.err || exit 86
exec java -Xmx256m -cp /tmp/bin Candidate"""


def java(src, commands):
    tag = "harbor-" + uuid.uuid4().hex
    args = ["docker", "run", "--init", "--rm", "--pull=never", "--name", tag, "-i",
            "--user", "10001:10001", "--network", "none", "--read-only", "--log-driver", "none",
            "--tmpfs", "/tmp:rw,nosuid,nodev,noexec,size=64m,mode=1777", "--cap-drop", "ALL",
            "--security-opt", "no-new-privileges", "--cpus", "1", "--memory", "1g",
            "--memory-swap", "1g", "--pids-limit", "128", "--workdir", "/tmp",
            "--mount", f"type=bind,src={src},dst=/src/Candidate.java,readonly",
            JAVA, "sh", "-c", COMMAND]
    with tempfile.TemporaryFile() as stdout, tempfile.TemporaryFile() as stderr:
        try:
            proc = subprocess.Popen(args, stdin=subprocess.PIPE, stdout=stdout, stderr=stderr)
            try:
                proc.communicate(input=b.payload(commands), timeout=30)
            except subprocess.TimeoutExpired:
                proc.kill()
                proc.wait()
                subprocess.run(["docker", "rm", "-f", tag], check=True, capture_output=True, timeout=20)
                return "timeout", []
        except OSError as exc:
            raise RuntimeError("container startup") from exc
        rc = proc.returncode
        b.check(rc >= 0 and rc not in (87, 125, 126, 127), "container infrastructure failure")
        if max(stdout.tell(), stderr.tell()) >= LIMIT:
            return "output_limit", []
        stdout.seek(0)
        rows = stdout.read().splitlines(keepends=True)
        if rc == 86:
            return "build_failure", []
        return ("runtime_failure" if rc else "stderr" if stderr.tell() else "ok"), rows


def compare(expected, actual, status):
    flags = []
    for i, ref in enumerate(expected):
        if i >= len(actual):
            flags.append(["missing"])
        elif not b.LINE.fullmatch(actual[i]) or actual[i].count(b"|") != ref.count(b"|"):
            flags.append(["format"])
        else:
            pairs = zip(ref.split(b"|"), actual[i].split(b"|"), strict=True)
            flags.append([str(j) for j, (a, c) in enumerate(pairs, 1) if a != c])
    if len(actual) > len(expected):
        status = "extra_output"
    if status != "ok":
        flags = [row + [status] for row in flags]
    return flags


def checks():
    row = b"OK|00|010|00000000|0000000000|00|00|01\n"
    b.check(compare([row], [row], "ok") == [[]], "positive")
    b.check(compare([row], [row[:-3] + b"02\n"], "ok") == [["8"]], "last field")
    b.check(compare([row], [row.replace(b"010", b"020")], "ok") == [["3"]], "middle field")
    b.check(compare([row], [], "ok") == [["missing"]], "missing")
    b.check(compare([row], [b"x\n"], "ok") == [["format"]], "format")
    b.check(compare([row], [row, row], "ok") == [["extra_output"]], "extra output")
    b.check(compare([row], [row], "stderr") == [["stderr"]], "unexpected diagnostics")
    b.check(compare([row], [row.rstrip()], "ok") == [["format"]], "missing terminator")
    b.check(compare([row], [row[:-1]+b" \n"], "ok") == [["8"]], "whitespace")
    with tempfile.TemporaryDirectory() as tmp:
        sample = Path(tmp) / "Candidate.java"
        sample.write_text('public class Candidate {public static void main(String[] args) {'
                          'System.out.println("OK|00|010|00000000|0000000000|00|00|01");}}', encoding="ascii")
        sample.chmod(0o444)
        b.check(java(sample, ["S010100000000R001NE", "S020200000000G001NE"]) == ("ok", [row]), "Java positive control")
    b.emit("controls", dict(count=10, image=JAVA))


def category(cmd):
    return {"S": "setup", "D": "batch", "H": "batch", "Z": "state"}.get(cmd[0], "online")


OUTPUT_LOCK = threading.Lock()


def assess(group, arm, cases, expected):
    src = b.ROOT / group / arm / "Candidate.java"
    b.check(src.resolve() == src and src.is_file() and src.stat().st_size < 120000 and
            src.read_bytes().isascii(), "unexpected source")
    start = time.monotonic()
    totals = {k: [0, 0] for k in ("online", "batch", "state", "setup")}
    passed = executed = received = 0
    stopped = False
    for n, (inputs, ref) in enumerate(zip(cases, expected, strict=True), 1):
        if stopped:
            status, rows = "untested", []
        else:
            status, rows = java(src, inputs)
            executed += 1
            received += len(rows)
            stopped = status in ("build_failure", "timeout", "output_limit")
        flags = compare(ref, rows, status)
        passed += not any(flags)
        for cmd, errors in zip(inputs, flags, strict=True):
            count = totals[category(cmd)]
            count[0] += not errors
            count[1] += 1
        with OUTPUT_LOCK:
            b.emit("case", dict(group=group, arm=arm, n=n, status=status, size=len(ref),
                                received=len(rows), correct=flags.count([]), flags=flags))
    with OUTPUT_LOCK:
        b.emit("score", dict(group=group, arm=arm, sha=b.sha(src.read_bytes()), executed=executed,
                             received=received, passed=passed, total=len(cases), by_kind=totals,
                             seconds=round(time.monotonic()-start, 3)))


def main():
    b.start()
    b.check(sys.argv[1:] == ["development"], "stage")
    data = (b.ROOT / "development.txt").read_bytes()
    b.check(b.sha(data) == "9f3dfd550c141d8d76597b7ab52819a0be18cb8d92bd3078c8ef942e60f5b8bc", "frozen inputs")
    cases = [row.split(" ") for row in data.decode("ascii").splitlines()]
    b.check(len(cases) == 8 and sum(map(len, cases)) == 285 and
            len(set(map(tuple, cases))) == len(cases), "session inventory")
    for session in cases:
        b.payload(session)
        for cmd in session:
            b.check(all(int(cmd[j:j+2]) == 0 or 20 <= int(cmd[j:j+2]) <= 39
                        for j in (1, 3, 5)), "ID overlap")
    comparisons = [["first","A"],["first","B"],["first","C"],["first","D"]]
    with tempfile.TemporaryDirectory() as tmp:
        original = Path(tmp) / "desk"
        b.compile_original(original)
        reference = [b.reference(original, c) for c in cases]
    from collections import Counter
    outcomes = Counter(line[:4].decode("ascii") for session in reference for line in session)
    b.emit("coverage", dict(outcomes=dict(outcomes), sessions=len(reference)))
    resource.setrlimit(resource.RLIMIT_FSIZE, (LIMIT, LIMIT))
    checks()
    b.emit("reference", dict(inputs=b.sha(data), repeats=2, sizes=list(map(len, reference)),
                             sha=b.sha(b"".join(b"".join(r) for r in reference))))
    for n, lines in enumerate(reference, 1):
        b.emit("development", dict(n=n, responses=[r.decode("ascii")[:-1] for r in lines]))
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        jobs = [pool.submit(assess, group, arm, cases, reference) for group, arm in comparisons]
        for job in jobs:
            job.result()
    b.emit("complete", dict(head=os.environ["GITHUB_SHA"], comparisons=comparisons))


if __name__ == "__main__":
    main()
