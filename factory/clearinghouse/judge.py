"""Hosted-only scoring of isolated Java sessions against repeated COBOL execution."""
from collections import Counter
import concurrent.futures
import json
import os
from pathlib import Path
import re
import resource
import subprocess
import sys
import tempfile
import threading
import time
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parent))
import base as b

JAVA = "eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630"
MODE = "development"
GENERATOR = "ddcfffa93394708648e0d9706dcaf7e3bbf8d23dc4c8f1ae98b42124b9297329"
SIZE, LOWER, UPPER, SERIAL = 10, 80, 120, (101, 300)
COMPARISONS = [["first","A1"],["first","B1"],["first","C1"],["first","D1"],["first","A2"],["first","B2"],["first","C2"],["first","D2"],["first","A3"],["first","B3"],["first","C3"],["first","D3"]]
OUTPUT_LOCK = threading.Lock()
LIMIT = 2 ** 20


def emit(kind, obj):
    with OUTPUT_LOCK:
        b.emit(kind, obj)


class Sandbox:
    """One disposable, network-disabled container per candidate. Each segment starts a JVM."""

    def __init__(self, source):
        self.tag = "clearing-" + uuid.uuid4().hex
        self.source = source

    def __enter__(self):
        args = ["docker", "run", "--detach", "--init", "--rm", "--pull=never", "--name", self.tag,
                "--user", "10001:10001", "--network", "none", "--read-only", "--log-driver", "none",
                "--tmpfs", "/tmp:rw,nosuid,nodev,noexec,size=64m,mode=1777", "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--cpus", "1", "--memory", "1g", "--memory-swap", "1g",
                "--pids-limit", "128", "--workdir", "/tmp",
                "--mount", f"type=bind,src={self.source},dst=/src/Candidate.java,readonly",
                JAVA, "sleep", "2100"]
        subprocess.run(args, stdin=subprocess.DEVNULL, capture_output=True, check=True, timeout=30)
        return self

    def __exit__(self, *_):
        subprocess.run(["docker", "rm", "-f", self.tag], check=True, capture_output=True, timeout=20)

    def compile(self):
        result = subprocess.run(["docker", "exec", self.tag, "javac", "-proc:none", "--release", "21",
                                 "-encoding", "US-ASCII", "-d", "/tmp", "/src/Candidate.java"],
                                stdin=subprocess.DEVNULL, capture_output=True, timeout=45)
        b.check(result.returncode in (0, 1), "compiler infrastructure")
        return result.returncode == 0

    def invoke(self, commands, save, state):
        data = b.payload(commands, save, state)
        args = ["docker", "exec", "-i", self.tag, "java", "-XX:TieredStopAtLevel=1",
                "-Xmx256m", "-cp", "/tmp", "Candidate"]
        with tempfile.TemporaryFile() as out, tempfile.TemporaryFile() as err:
            with subprocess.Popen(args, stdin=subprocess.PIPE, stdout=out, stderr=err) as proc:
                try:
                    proc.communicate(input=data, timeout=8)
                except subprocess.TimeoutExpired:
                    proc.kill()
                    proc.wait()
                    return "timeout", [], None
                b.check(proc.returncode >= 0 and proc.returncode not in (125, 126, 127),
                        "container infrastructure failure")
                if max(out.tell(), err.tell()) >= LIMIT:
                    return "overflow", [], None
                out.seek(0)
                lines = out.read().splitlines(keepends=True)
                status = "runtime" if proc.returncode else "stderr" if err.tell() else "ok"
                if status == "ok" and not lines:
                    status = "empty"
                token = None
                if save:
                    if len(lines) != len(commands) + 1:
                        return "checkpoint-count" if status == "ok" else status, lines, None
                    tail = lines.pop()
                    if not re.fullmatch(rb"[ -~]{1,16384}\n", tail):
                        return "checkpoint-format" if status == "ok" else status, lines, None
                    token = tail[:-1]
                if len(lines) > len(commands) and status == "ok":
                    status = "extra"
                return status, lines, token


def differences(expected, actual, status):
    if status != "ok":
        return [status]
    if actual is None:
        return ["missing"]
    if not b.LINE.fullmatch(actual):
        return ["format"]
    left, right = expected[:-1].split(b"|"), actual[:-1].split(b"|")
    if len(right) != 41 or [len(x) for x in right] != b.WIDTHS:
        return ["format"]
    return [i for i, (a, c) in enumerate(zip(left, right, strict=True), 1) if a != c]


def controls():
    parts = [b"0" * w for w in b.WIDTHS]
    row = b"|".join(parts) + b"\n"
    b.check(not differences(row, row, "ok"), "exact")
    for n in (1, 11, 39, 40, 41):
        variant = parts[:]
        variant[n-1] = b"1" * b.WIDTHS[n-1]
        b.check(differences(row, b"|".join(variant) + b"\n", "ok") == [n], "field")
    b.check(differences(row, None, "ok") == ["missing"], "missing")
    b.check(differences(row, row[:-1], "ok") == ["format"], "line ending")
    b.check(differences(row, row.replace(b"|", b"-"), "ok") == ["format"], "layout")
    b.check(differences(row, row, "extra") == ["extra"], "extra")
    b.check(differences(row, row, "stderr") == ["stderr"], "diagnostic")
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "Candidate.java"
        path.write_text('public class Candidate {public static void main(String[] a) throws Exception {'
                        'var r=new java.io.BufferedReader(new java.io.InputStreamReader(System.in));'
                        'String s; while((s=r.readLine())!=null){if(s.equals("."))return;'
                        'if(s.equals("!")){System.out.println("TOKEN");return;}'
                        'if(s.startsWith("@")){if(!s.equals("@TOKEN"))throw new Exception();continue;}'
                        'System.out.println("'+row[:-1].decode("ascii")+'");}}}', encoding="ascii")
        path.chmod(0o444)
        with Sandbox(path) as box:
            b.check(box.compile(), "Java toolchain")
            first = box.invoke(["test"], True, None)
            b.check(first == ("ok", [row], b"TOKEN"), "Java checkpoint")
            b.check(box.invoke(["test"], False, first[2]) == ("ok", [row], None), "Java restore")
    emit("controls", dict(count=14, image=JAVA))


def archive(key, payload):
    """Machine-readable evidence split into individually bounded log records."""
    import base64
    import zlib
    raw = json.dumps(payload, ensure_ascii=True, separators=(",", ":")).encode("ascii")
    data = base64.b64encode(zlib.compress(raw, 9)).decode("ascii")
    chunks = [data[n:n+3500] for n in range(0, len(data), 3500)]
    for i, text in enumerate(chunks):
        emit("chunk", dict(key=key, n=i, data=text))
    emit("archive", dict(key=key, count=len(chunks), bytes=len(raw), sha=b.sha(raw)))


def labels(commands):
    """Setup is the initial CF and consecutive OA/OM rows only."""
    setup = True
    result = []
    for j, line in enumerate(commands):
        op = line[:2]
        if j and op not in ("OA", "OM"):
            setup = False
        result.append("setup" if setup else next(k for k, v in b.FAMILIES.items() if op in v))
    return result


def category(label, command):
    if label in ("setup", "inquiry"):
        return label
    return "batch" if command[:2] in b.BATCH else "online"


def check_counts(rows, references):
    b.check(len(rows) == len(references), "case count")
    for x, ref in zip(rows, references, strict=True):
        b.check(len(x["bad"]) == len(ref), "response count")


def assess(group, arm, cases, reference):
    path = b.ROOT / group / arm / "Candidate.java"
    b.check(path.resolve() == path and path.is_file() and path.stat().st_size <= 180000 and
            path.read_bytes().isascii(), "submission format")
    started = time.monotonic()
    sessions = []
    passed = complete = executed = received = clean = 0
    totals = {}
    faults = Counter()

    def mark(key, ok):
        pair = totals.setdefault(key, [0, 0])
        pair[0] += int(ok)
        pair[1] += 1

    with Sandbox(path) as box:
        built = box.compile()
        abort = None if built else "build"
        for case, expect in zip(cases, reference, strict=True):
            commands, cuts = case["commands"], case["cuts"]
            state, segments, bad = None, [], []
            skipped = False
            for part, save in b.segments(commands, cuts):
                if abort or skipped:
                    status, actual = abort or "skipped", []
                else:
                    status, actual, state = box.invoke(part, save, state)
                    executed += 1
                    received += len(actual)
                    if status in ("overflow", "timeout"):
                        abort = "aborted"
                    skipped = status != "ok" or (save and state is None)
                segments.append([status, len(part), len(actual)])
                if status != "ok":
                    faults[status] += 1
                for i in range(len(part)):
                    diff = differences(expect[len(bad)], actual[i] if i < len(actual) else None, status)
                    bad.append(diff)
            b.check(len(commands) == len(bad), "response mapping")
            success = not any(bad)
            passed += int(success)
            complete += int(all(status == "ok" and n == size for status, size, n in segments))
            clean += next((i for i, item in enumerate(bad) if item), len(bad))
            for i, (cmd, label, diff) in enumerate(zip(commands, labels(commands), bad, strict=True)):
                ok = not diff
                kind = category(label, cmd)
                mark(kind, ok)
                if label == "setup":
                    continue
                mark("scored", ok)
                mark("domain-" + label, ok)
                mark("business", all(x in (39, 41) for x in diff))
                mark("outcome", all(type(x) is int and x not in (1, 4) for x in diff))
                mark("books", all(type(x) is int and not 8 <= x <= 34 for x in diff))
                if i in cuts:
                    mark("restart", ok)
            sessions.append(dict(segments=segments, bad=bad))
    check_counts(sessions, reference)
    archive(group + "-" + arm, sessions)
    emit("score", dict(group=group, arm=arm, sha=b.sha(path.read_bytes()), built=built, passed=passed,
                       complete=complete, executed=executed, received=received, clean=clean, faults=dict(faults),
                       totals=totals, seconds=round(time.monotonic()-started, 3)))


def inputs():
    script = b.ROOT / (MODE + ".py")
    b.check(b.sha(script.read_bytes()) == GENERATOR, "changed input definition")
    with tempfile.TemporaryDirectory() as tmp:
        def generate():
            run = subprocess.run([sys.executable, "-I", "-B", str(script)], stdin=subprocess.DEVNULL,
                                 cwd=tmp, env={"LC_ALL": "C", "PATH": "/usr/bin:/bin"},
                                 check=True, timeout=20, capture_output=True)
            b.check(len(run.stdout) < LIMIT and not run.stderr, "generator bounds")
            return run.stdout
        raw = generate()
        b.check(raw == generate(), "unstable generator")
    cases = json.loads(raw)
    b.check(type(cases) is list and len(cases) == SIZE, "cohort size")
    trajectories = set()
    for scenario in cases:
        b.check(set(scenario) == {"commands", "cuts"}, "case fields")
        commands, cuts = scenario["commands"], scenario["cuts"]
        b.validate(commands, cuts, *SERIAL)
        b.check(len(cuts) == 2 and LOWER <= len(commands) <= UPPER, "segment count or length")
        serials = [int(x[22:]) for x in commands]
        b.check(serials == sorted(set(serials)), "serial order")
        trajectories.add(tuple(x[:22] for x in commands))
        ops = {x[:2] for x in commands}
        b.check({"QA", "QM", "QT"} <= ops and
                all(ops & b.FAMILIES[k] for k in ("wallet", "authorization", "settlement", "aftercare")),
                "missing family")
    b.check(len(trajectories) == len(cases), "duplicate trajectory")
    return cases, b.sha(raw)


def main():
    b.start()
    b.check(sys.argv[1:] == [MODE], "scope")
    cases, digest = inputs()
    with tempfile.TemporaryDirectory() as tmp:
        original = Path(tmp) / "desk"
        b.compile_original(original)
        ref = [b.reference(original, x["commands"], x["cuts"]) for x in cases]
    totals = Counter(row.split(b"|")[3].decode("ascii") for rows in ref for row in rows)
    emit("reference", dict(generator=GENERATOR, inputs=digest, scenarios=len(cases), commands=sum(map(len, ref)),
                           sha=b.sha(b"".join(b"".join(lines) for lines in ref)), repeats=2, outcomes=dict(totals)))
    archive("cases", cases)
    if MODE == "development":
        archive("observations", [[x.decode("ascii")[:-1] for x in rows] for rows in ref])
    resource.setrlimit(resource.RLIMIT_FSIZE, (LIMIT, LIMIT))
    controls()
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        jobs = [pool.submit(assess, g, a, cases, ref) for g, a in COMPARISONS]
        for job in jobs:
            job.result()
    emit("complete", dict(head=os.environ["GITHUB_SHA"], comparisons=COMPARISONS, mode=MODE))


if __name__ == "__main__":
    main()
