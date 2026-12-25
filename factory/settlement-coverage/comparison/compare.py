"""Hosted only. Recompute each packet before checking the preserved first submission."""
from collections import Counter
from contextlib import ExitStack
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import sys
import tempfile

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE.parent)]
from acquire import acquire, execute, prove, verify

FAMILIES = {"clean": 9031, "exception": 9289, "corrupt": 4864}
FRAME = re.compile(rb"[A-Z]{4}[XDOK][A-Z0-9]{84}")
PROJECTION = "864b559b420dc8ff20f35075f1162897bc66cac5eefd8423bef1b34e5157eb31"
INDEX = "1a4484d0ad81823f8d3a7b3e9b7125d6f393ccd1d169998dd4b60435e0b9772b"


def emit(kind, **fields):
    print("BW_" + kind, json.dumps(fields, separators=(",", ":"), sort_keys=True), flush=True)


def original(builds):
    from cases import cases
    from oracle import CODES, decide
    pairs = list(cases())
    families = [family for family, _ in pairs]
    inputs = [record for _, record in pairs]
    assert Counter(families) == FAMILIES and len(inputs) == len(set(inputs)) == 23184
    assert all(len(r) == 108 and r.isascii() and r.isalnum() and
               not 100001 <= int(r[1:7]) <= 100016 for r in inputs)
    expected = [decide(r) for r in inputs]
    assert set(x[:4] for x in expected) == set(CODES) and len(set(CODES)) == 36
    for exe in builds:
        rows = execute(exe, inputs)
        wrong = [i+1 for i, (a, b) in enumerate(zip(rows, expected, strict=True)) if a != b]
        if wrong:
            emit("REFERENCE_CONFLICT", count=len(wrong), positions=wrong[:8])
            raise RuntimeError("reference disagreement, stop before scoring")
    for line, reply in zip(inputs, expected, strict=True):
        assert FRAME.fullmatch(reply.encode("ascii"))
        before, after = line[24:], reply[5:]
        start, end = {"X": (0, 0), "D": (0, 61), "O": (61, 77), "K": (77, 84)}[reply[4]]
        assert before[:start] == after[:start] and before[end:] == after[end:]
        assert (before == after) == (reply[4] == "X")
    public = json.loads((HERE.parent / "visible.json").read_bytes())
    assert len(public) == 16 and all(decide(p["input"]) == p["expect"] for p in public)
    emit("REFERENCE", inputs=len(inputs), distinct=len(set(inputs)), families=Counter(families),
         original_builds=len(builds), status_counts=Counter(x[:4] for x in expected),
         writer_counts=Counter(x[4] for x in expected), confirmed=len(public))
    answers = [r.encode("ascii") for r in expected + [p["expect"] for p in public]]
    return families + ["public"] * len(public), inputs + [p["input"] for p in public], answers


def evaluate(blob, status, groups, expected):
    """Record every row in the counts. Never echo a row or a raw exception."""
    raw = blob.split(b"\n")
    partial = bool(raw[-1])
    if not partial:
        raw.pop()
    grades = {name: Counter() for name in set(groups)}
    first = []
    changed = Counter()
    for i, (group, want) in enumerate(zip(groups, expected, strict=True)):
        if i >= len(raw):
            grade = "unrun" if status == "compile" else "absent"
        elif partial and i == len(raw)-1:
            grade = "malformed"
        elif raw[i] == b"!ERROR":
            grade = "exception"
        elif not FRAME.fullmatch(raw[i]):
            grade = "malformed"
        elif raw[i] != want:
            grade = "mismatch"
            for name, lo, hi in (("status", 0, 4), ("writer", 4, 5), ("debit", 5, 66),
                                 ("receipt", 66, 82), ("checkpoint", 82, 89)):
                if raw[i][lo:hi] != want[lo:hi]:
                    changed[name] += 1
        else:
            grade = "exact"
        if grade != "exact" and len(first) < 6:
            first.append([i+1, group, grade])
        grades[group][grade] += 1
    extra = max(0, len(raw)-len(expected))
    good = not first and not extra and not partial and status == "ok"
    return dict(ok=good, status=status, results=grades, received=min(len(raw), len(expected)),
                extra=extra, first=first, changed=changed)


def grading_controls():
    target = b"TESTX" + b"0"*84
    def check(data, status="ok"):
        return evaluate(data, status, ["test"], [target])
    valid = target + b"\n"
    assert check(valid)["ok"]
    for wire, code in ((b"", "absent"), (target, "malformed"), (b"\n", "malformed"),
                       (b"!ERROR\n", "exception"), (b"FAIL" + valid[4:], "mismatch"),
                       (b"TESTD" + valid[5:], "mismatch"), (valid[:-2] + b"1\n", "mismatch")):
        result = check(wire)
        assert not result["ok"] and result["results"]["test"][code] == 1
    assert check(b"", "compile")["results"]["test"]["unrun"] == 1
    assert not check(valid * 2)["ok"] and not check(valid, "exit")["ok"]
    return 11


def evidence(catalog, row):
    from trace import review
    folder = HERE / row["id"]
    values = []
    for fn, key, limit in (("Candidate.java", "java", 65536), ("evidence.json", "report", 16384),
                           ("delivery.json", "receipt", 32768)):
        raw = (folder / fn).read_bytes()
        assert sha256(raw).hexdigest() == row[key]
        assert 0 < len(raw) <= limit and raw.endswith(b"\n") and re.fullmatch(rb"[ -~\n]+", raw)
        values.append(raw.decode("ascii"))
    java, report, receipt = values
    history = json.loads(receipt)
    payload = catalog.verify_attempts(row["arm"], history)
    cost = sum(map(len, payload.values()))
    assert cost == row["expected_bytes"]
    result = review(catalog, payload, java, json.loads(report))
    assert result["java_digest"] == row["java"]
    return dict(id=row["id"], wave=row["wave"], arm=row["arm"], requests=len(history),
                bytes=cost, required=result["required"], retrieved=result["verified_source"],
                spectrum_links=len(result["spectrum"]), static_clear=row["review_clear"] is True,
                structural_clear=result["structural_clear"], risks=result["risks"])


def compare():
    assert os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("GITHUB_RUN_ATTEMPT") == "1"
    assert os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted"
    pins = verify()
    sys.path.insert(0, str(HERE))
    from sandbox import Box
    from recovery import cluster, test_plan, journey
    cohort = json.loads((HERE / "cohort.json").read_bytes())
    assert sorted(r["id"] for r in cohort) == [f"K{i:02d}" for i in range(1, 13)]
    assert len({r["java"] for r in cohort}) == 12
    assert {(r["arm"], r["wave"]) for r in cohort} == {(a, w) for a in "ABCD" for w in (1, 2, 3)}
    with tempfile.TemporaryDirectory() as folder:
        catalog, graph, rules, builds = acquire(folder)
        checks = prove(catalog, graph, rules)
        assert catalog.snapshot == INDEX and catalog.pkg.graph_digest == PROJECTION
        emit("CONTROLS", pins=len(pins), graph=PROJECTION, index=INDEX, grading=grading_controls(),
             negative=len(checks["negatives"]), structural=checks["structural_controls"])
        groups, inputs, expected = original(builds)
        plans = {k: test_plan(k == "reversal", builds) for k in ("settlement", "reversal")}
        receipts = [evidence(catalog, r) for r in cohort]
        decisions = {}
        with cluster() as (root, version):
            emit("POSTGRES", version=version, plans={k: len(v) for k, v in plans.items()})
            for item in receipts:
                label = item["id"]
                source = HERE / label / "Candidate.java"
                with ExitStack() as containers:
                    box = containers.enter_context(Box(source))
                    compiled = box.compile()
                    blob, status = box.batch(inputs) if compiled else (b"", "compile")
                    batch = evaluate(blob, status, groups, expected)
                    recover = {}
                    discard = status == "timeout"
                    for key, plan in plans.items():
                        if not compiled:
                            recover[key] = dict(error="uncompiled", started=0, verified=0, untested=len(plan))
                            continue
                        if discard:
                            # Killing docker exec may leave a JVM alive. Remove the whole
                            # container before the next distinct plan. Never retry a test.
                            containers.close()
                            box = containers.enter_context(Box(source))
                            if not box.compile():
                                raise RuntimeError("inconsistent compilation in fresh container")
                        recover[key] = journey(root, box, plan)
                        discard = recover[key]["error"] is not None
                behavior = batch["ok"] and all(x["error"] is None for x in recover.values())
                clear = item["structural_clear"] and item["static_clear"]
                decisions[label] = behavior and clear
                emit("BUILD", **item, compiled=compiled, batch=batch, recovery=recover,
                     behavior=behavior, accepted=decisions[label])
        assert len(decisions) == 12
        emit("SCORED", results=decisions, count=len(decisions), head=os.environ["GITHUB_SHA"])


if __name__ == "__main__":
    compare()
