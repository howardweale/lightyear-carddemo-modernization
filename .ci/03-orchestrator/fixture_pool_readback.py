"""Review a #615 synthetic scheduler snapshot. This module never opens a connection."""
import hashlib
import json

from synthetic_worker_pool import RESULT

# One SQLite statement gives a single snapshot even while workers change state.
SNAPSHOT = """
    SELECT p.capacity, p.cap, j.id, j.cap, j.quote, a.generation, a.state,
           a.held, a.spent, a.result
    FROM plan AS p CROSS JOIN jobs AS j
    LEFT JOIN attempts AS a ON j.id = a.job
    ORDER BY j.id, a.generation
"""
ACTIVE = frozenset(("reserved", "attested", "dispatching", "running", "stopping"))


def readback(connection):
    rows = connection.execute(SNAPSHOT).fetchall()
    if not rows:
        raise ValueError("empty-fixture-plan")
    capacity, run_cap = rows[0][:2]
    if type(capacity) is not int or capacity < 1 or type(run_cap) is not int or run_cap < 0:
        raise ValueError("invalid-plan-limits")
    jobs = {}
    live = 0
    held_total = 0
    spent_total = 0
    for cap, budget, job, job_cap, quote, generation, state, held, spent, result in rows:
        if (cap, budget) != (capacity, run_cap):
            raise ValueError("inconsistent-plan")
        if any(type(value) is not int or value < 0 for value in (job, job_cap, quote)):
            raise ValueError("invalid-job-limits")
        summary = jobs.setdefault(job, {"job": job, "attempts": 0, "held": 0,
                                        "settled": 0, "latest": "waiting"})
        if generation is None:
            continue
        if generation != summary["attempts"] + 1 or (
                summary["attempts"] and summary["latest"] != "fenced"):
            raise ValueError("invalid-generation")
        if state in ACTIVE:
            if (held, spent, result) != (quote, 0, None):
                raise ValueError("active-accounting")
            live += 1
        elif state == "finished":
            if (held, spent, result) != (0, quote, RESULT):
                raise ValueError("fixture-result-or-settlement")
        elif state == "fenced":
            if held != 0 or spent not in (0, quote) or result is not None:
                raise ValueError("fence-accounting")
        else:
            raise ValueError("unknown-attempt-state")
        summary.update(attempts=generation, latest=state)
        summary["held"] += held
        summary["settled"] += spent
        if summary["held"] + summary["settled"] > job_cap:
            raise ValueError("job-cap")
        held_total += held
        spent_total += spent
    if live > capacity or held_total + spent_total > run_cap:
        raise ValueError("run-limit")
    body = {"schema": "synthetic-pool-readback/1", "jobs": list(jobs.values()),
            "occupied_slots": live, "capacity": capacity, "held": held_total,
            "settled": spent_total, "run_cap": run_cap, "units": "simulated-microdollars"}
    wire = json.dumps(body, sort_keys=True, separators=(",", ":")).encode("ascii") + b"\n"
    return wire, hashlib.sha256(wire).hexdigest()
