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
FROZEN = "ae800d0a4278893ca428b52bcd80c9a8dd182dcdec5d0c4e859d45b2d0d24c91"
LIMIT = 1 << 20
COMMAND = """mkdir /tmp/bin || exit 87
javac -proc:none --release 21 -encoding US-ASCII -d /tmp/bin /src/Candidate.java </dev/null >/tmp/build.out 2>/tmp/build.err || exit 86
exec java -Xmx256m -cp /tmp/bin Candidate"""


def java(src, commands):
    tag = "desk-" + uuid.uuid4().hex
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
    categories = ["status", "selection", "stock", "charge", "total", "undo", "read", "write"]
    flags = []
    for n, ref in enumerate(expected):
        if n >= len(actual):
            flags.append(["missing"])
        elif not b.LINE.fullmatch(actual[n]):
            flags.append(["format"])
        else:
            pairs = zip(ref.split(b"|"), actual[n].split(b"|"), strict=True)
            flags.append([categories[i] for i, (a, c) in enumerate(pairs) if a != c])
    if len(actual) > len(expected):
        status = "extra_output"
    if status != "ok":
        flags = [sorted(set(row + [status])) for row in flags]
    return flags


def checks():
    row = b"OK|00|010|00000000|0000000000|00|00|01\n"
    b.check(compare([row], [row], "ok") == [[]], "positive")
    b.check(compare([row], [row[:-3] + b"02\n"], "ok") == [["write"]], "wrong store")
    b.check(compare([row], [row.replace(b"010", b"020")], "ok") == [["stock"]], "wrong stock")
    b.check(compare([row], [], "ok") == [["missing"]], "missing")
    b.check(compare([row], [b"x\n"], "ok") == [["format"]], "format")
    b.check(compare([row], [row, row], "ok") == [["extra_output"]], "extra output")
    b.check(compare([row], [row], "stderr") == [["stderr"]], "unexpected diagnostics")
    with tempfile.TemporaryDirectory() as tmp:
        sample = Path(tmp) / "Candidate.java"
        sample.write_text('public class Candidate {public static void main(String[] args) {'
                          'System.out.println("OK|00|010|00000000|0000000000|00|00|01");}}', encoding="ascii")
        sample.chmod(0o444)
        b.check(java(sample, ["S01010S0000"]) == ("ok", [row]), "Java positive control")
    b.emit("controls", dict(count=8, image=JAVA))


def read_cases(final):
    path = b.ROOT / ("final/sessions.json" if final else "development.json")
    data = path.read_bytes()
    if final:
        b.check(b.sha(data) == FROZEN, "sealed inputs changed")
    cases = json.loads(data)
    b.check((len(cases), sum(map(len, cases))) == ((24, 394) if final else (8, 50)), "coverage")
    b.check(len({tuple(c) for c in cases}) == len(cases), "duplicate sessions")
    for case in cases:
        b.check(5 <= len(case) <= 22 and case[0].startswith("S"), "session shape")
        used, loading = set(), True
        for line in case:
            b.check(re.fullmatch(r"[SIQBUCX][0-9]{5}[SGPX][0-9]{4}", line), "command format")
            depot = int(line[1:3])
            b.check(not depot or (11 <= depot <= 99 if final else 4 <= depot <= 10), "overlap")
            if line[0] == "S":
                b.check(loading and depot and depot not in used and line[6] == "S", "load order")
                used.add(depot)
            else:
                loading = False
                b.check(line[7:] == "0000", "unexpected price")
    return cases, b.sha(data)


OUTPUT_LOCK = threading.Lock()


def send(kind, row):
    with OUTPUT_LOCK:
        b.emit(kind, row)


def assess(group, ident, path, cases, references):
    src = b.ROOT / path
    b.check(src.resolve() == src and src.is_file() and src.name == "Candidate.java" and
            src.stat().st_size < 80000 and src.read_bytes().isascii(), "unexpected source")
    start = time.monotonic()
    totals = {}
    ok, passed, executed = 0, 0, 0
    stopped = False
    for n, (inputs, ref) in enumerate(zip(cases, references, strict=True), 1):
        if stopped:
            status, rows = "untested", []
        else:
            status, rows = java(src, inputs)
            executed += 1
            stopped = status in ("build_failure", "timeout", "output_limit")
        flags = compare(ref, rows, status)
        passed += not any(flags)
        correct = flags.count([])
        ok += correct
        for row in flags:
            for flag in row:
                totals[flag] = totals.get(flag, 0) + 1
        send("case", dict(group=group, arm=ident, n=n, status=status, size=len(ref),
                            correct=correct, flags=flags))
    send("score", dict(group=group, arm=ident, sha=b.sha(src.read_bytes()), executed=executed,
                         passed=passed, total=len(cases), correct=ok, commands=sum(map(len, cases)),
                         errors=totals, seconds=round(time.monotonic()-start, 3)))


def main():
    b.start()
    mode, = sys.argv[1:]
    b.check(mode in ("development", "final"), "unknown mode")
    final = mode == "final"
    cases, cases_sha = read_cases(final)
    # Bound each Docker client's output files. Containers never see the other
    # participants, case definitions, COBOL binary or expected output.
    resource.setrlimit(resource.RLIMIT_FSIZE, (LIMIT, LIMIT))
    checks()
    baseline = "baseline" if (b.ROOT / "baseline").exists() else "first"
    groups = ["first"] if not final else list(dict.fromkeys(["first", baseline, "change"]))
    with tempfile.TemporaryDirectory() as tmp:
        old = Path(tmp) / "old"
        b.compile_original(old)
        expected = [b.original(old, c) for c in cases]
        refs = {"first": expected, "baseline": expected}
        if final:
            new = Path(tmp) / "new"
            b.compile_original(new, changed=True)
            refs["change"] = [b.original(new, c) for c in cases]
            pairs = list(zip(expected, refs["change"], strict=True))
            differences = sum(a != c for a, c in pairs)
            changed_rows = sum(x != y for a, c in pairs for x, y in zip(a, c, strict=True))
            b.check(differences > 0, "change has no coverage")
            b.emit("impact", dict(sessions=differences, commands=changed_rows))
        for group in groups:
            reference = refs[group]
            b.emit("reference", dict(group=group, inputs=cases_sha,
                                     sha=b.sha(b"".join(b"".join(r) for r in reference))))
            with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
                jobs = [pool.submit(assess, group, arm, f"{group}/{arm}/Candidate.java", cases, reference)
                        for arm in "ABC"]
                for job in jobs:
                    job.result()
    b.emit("complete", dict(head=os.environ["GITHUB_SHA"], groups=groups, comparisons=len(groups)*3))


if __name__ == "__main__":
    main()
