"""Score first submissions on one hosted attempt without emitting raw answers."""
import base64
from contextlib import closing, ExitStack
import json
import os
from pathlib import Path
import sys
import tempfile
from time import monotonic_ns
import zlib

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from acquire import acquire, verify


def emit(kind, **data):
    print("CC_" + kind, json.dumps(data, sort_keys=True, separators=(",", ":")), flush=True)


def grade(root, node, coverage, groups, public, plans, dataset, expected):
    from recovery import journey
    from sandbox import Box
    from grading import evaluate

    start = monotonic_ns()
    source = HERE / node / "Candidate.java"
    with ExitStack() as stack:
        def fresh():
            stack.close()
            new = stack.enter_context(Box(source))
            if not new.compile():
                raise RuntimeError("inconsistent compilation")
            return new

        box = stack.enter_context(Box(source))
        compiled = box.compile()
        blob, status = box.batch([x[2] for x in dataset]) if compiled else (b"", "compile")
        batch, flags = evaluate(blob, status, dataset, expected, groups)
        recovery = {}
        discard = status == "timeout"
        fault = None
        if compiled:
            if discard:
                box = fresh()
            response, state = box.batch([public[0]["input"]], fault=True)
            fault = state == "ok" and response == b"OK\n"
            discard = not fault
        for p in plans:
            if not compiled:
                result = dict(error="uncompiled", started=0, verified=0, unrun=len(p["rows"]))
            else:
                if discard:
                    # Remove stranded processes before a different plan. Never rerun a case.
                    box = fresh()
                result = journey(root, box, p)
                discard = result["error"] is not None
            recovery[p["name"]] = result

    behavior = bool(batch["ok"] and fault and all(r["error"] is None for r in recovery.values()))
    accepted = behavior and coverage["clear"]
    duration = monotonic_ns() - start
    if any(flags):
        # Only row classifications, never raw input, actual or expected bytes.
        codes = base64.b64encode(zlib.compress(flags, 9)).decode("ascii")
        for i in range(0, len(codes), 2200):
            emit("LOCATIONS", id=node, part=i//2200, data=codes[i:i+2200])
    emit("BUILD", id=node, compiled=compiled, coverage=coverage, batch=batch, port_failures_pass=fault,
         recovery=recovery, behavior=behavior, accepted=accepted, duration_ns=duration)
    return accepted


def main():
    started = monotonic_ns()
    pins = verify()
    sys.path.insert(0, str(HERE))
    from collections import Counter
    import agreement
    import coverage_gate
    import grading
    import legacy
    from packets import digest, encode

    results = {}
    with tempfile.TemporaryDirectory() as folder, legacy.cluster() as (root, pg):
        with closing(legacy.connect(root)) as db:
            broker, prep, binaries, _, _, meta, durations = acquire(folder, db)
            groups, public, plans, private, answers = agreement.references(broker, prep, binaries, meta)
        emit("REFERENCE", head=os.environ["GITHUB_SHA"], pins=pins, postgres=pg,
             evidence=digest(encode(meta)), durations_ns=durations, private=len(private),
             families=Counter(x[1] for x in private), statuses=Counter(x[:4] for x in answers),
             writers=Counter(x[4] for x in answers), public=len(public),
             recovery=sum(len(p["rows"]) for p in plans), binaries=len(binaries))
        records, controls = coverage_gate.cohort(broker, public)
        controls.update(grading.controls(groups, public, root, plans[0]))
        emit("CONTROLS", negatives=controls, positive_twins=True, plans=len(plans), receipts=len(records))
        dataset = private + [(v["id"], "public", v["input"]) for v in public]
        expected = answers + [v["reply"] for v in public]
        for node, coverage in sorted(records.items()):
            results[node] = grade(root, node, coverage, groups, public, plans, dataset, expected)
    assert len(results) == 12
    emit("SCORED", head=os.environ["GITHUB_SHA"], pins=pins, results=results,
         accepted=sum(results.values()), wall_ns=monotonic_ns()-started)


if __name__ == "__main__":
    main()
