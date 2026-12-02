"""Reconstruct the expected fixture without importing scheduler or fake endpoint code."""
import argparse
import hashlib
import json
import sqlite3
from collections import Counter
from contextlib import closing
from pathlib import Path


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def sha(value):
    return hashlib.sha256(value.encode("ascii")).hexdigest()


def database(root, name):
    db = sqlite3.connect((root / (name + ".sqlite")).as_uri() + "?mode=ro", uri=True)
    if db.execute("PRAGMA integrity_check").fetchall() != [("ok",)]:
        db.close()
        raise ValueError("SQLite integrity")
    return db


def review(root, seed, negative):
    jobs = range(1000)
    order = sorted(jobs, key=lambda j: sha(f"order/{seed}/{j}"))
    ids = {j: sha(f"synthetic-v1/{seed}/{j}/add-2-3") for j in jobs}
    phases = ("reserved", "intent", "effect", "ack", "settled")
    cuts = {order[50 * w + n]: phase for w, phase in enumerate(phases) for n in range(10)}
    unknown = order[100] if negative else None
    replay = [j for j in order if j != unknown][:100]
    schedule = json.loads((root / "schedule.json").read_bytes())
    require(schedule == {"seed": seed, "cuts": {str(j): c for j, c in cuts.items()},
                         "unknown": unknown}, "schedule")
    obs = json.loads((root / "observations.json").read_bytes())
    require(obs["scheduler_exit"] == -9 and obs["workers"] == 50, "scheduler crash or lanes")
    identities = set()
    seen = []
    for j, cut, gen, status, old_pid, new_pid in obs["kills"]:
        require(cuts.get(j) == cut and gen == 1 and status == -9, "worker crash")
        require(old_pid > 0 and new_pid > 0 and old_pid != new_pid, "replacement PID")
        seen.append(j)
        identities.add((j, old_pid, new_pid))
    require(Counter(seen) == Counter(cuts.keys()) and len(identities) == 50, "kill coverage")
    require(0 <= obs["drain_seconds"] <= 600, "drain")
    with closing(database(root, "control")) as ctl, closing(database(root, "endpoint")) as ep:
        require(ctl.execute("SELECT * FROM meta").fetchall() == [(seed,)], "seed")
        expected_jobs = {(j, sha(f"order/{seed}/{j}"), ids[j],
                          "quarantine" if j == unknown else "done", 1 + int(j in cuts))
                         for j in jobs}
        require(set(ctl.execute("SELECT j,priority,sid,state,gen FROM jobs")) == expected_jobs,
                "job accounting")
        expected_results = {(j, 1 + int(j in cuts), ids[j], sha(f"fixture-result/{ids[j]}/5"))
                            for j in jobs if j != unknown}
        require(set(ctl.execute("SELECT * FROM results")) == expected_results, "accepted results")
        require(set(ep.execute("SELECT j FROM unavailable")) ==
                ({(unknown,)} if negative else set()), "endpoint capability")
        require(not ep.execute("SELECT 1 FROM excess_charges LIMIT 1").fetchone(),
                "non-idempotent duplicate charge")
        require(set(ep.execute("SELECT j,sid,payload FROM effects")) ==
                {(j, ids[j], "add-2-3=5") for j in jobs}, "effects")
        invoices = dict((j, (sid, amount)) for j, sid, amount in
                        ep.execute("SELECT j,sid,units FROM invoices"))
        require(invoices == {j: (ids[j], 60) for j in jobs}, "independent invoice identity/amount")
        calls = Counter(ep.execute("SELECT j,sid,payload FROM calls"))
        require(calls == Counter((j, ids[j], "add-2-3=5") for j in [*jobs, *replay]),
                "delivery count or unsafe resend")
        audit = Counter(ctl.execute("SELECT j,gen,kind FROM audit"))
        expected_audit = [(j, 1, "fenced") for j, phase in cuts.items() if phase == "effect"]
        expected_audit.extend((j, 1 + int(j in cuts), "duplicate-invoice") for j in replay)
        require(audit == Counter(expected_audit), "replay/fence")

        # Group ownership is derived independently from the fixture layout.
        groups = {j: [(f"job/{j}", 100), (f"arm/{j//125}", 12500),
                      (f"program/{j//250}", 25000), (f"tenant/{j//500}", 50000)]
                  for j in jobs}
        limits = dict(pair for group in groups.values() for pair in group)
        totals = {key: (0, 0) for key in limits}
        snapshots = {(seq, key): (held, paid) for seq, key, held, paid in
                     ctl.execute("SELECT seq,scope,held,paid FROM snapshots")}
        states = {}
        for seq, j, event, sid, held, paid in ctl.execute("SELECT * FROM money ORDER BY seq"):
            require(j in ids and sid == ids[j], "journal job")
            if event == "reserve":
                require(j not in states and (held, paid) == (100, 0), "duplicate reservation")
            else:
                require(event == "settle" and j != unknown and states.get(j) == "reserve"
                        and (held, paid) == (-100, invoices[j][1]), "unbacked settlement")
            states[j] = event
            for key, cap in groups[j]:
                h, p = totals[key]
                h, p = h + held, p + paid
                require(h >= 0 and p >= 0 and h + p <= cap, "prefix cap")
                require(snapshots.pop((seq, key), None) == (h, p), "prefix hierarchy")
                totals[key] = (h, p)
        require(not snapshots, "extra budget snapshot")
        require(states == {j: "reserve" if j == unknown else "settle" for j in jobs},
                "missing accounting event")
        actual = set(ctl.execute("SELECT scope,cap,held,paid FROM balances"))
        require(actual == {(key, cap, *totals[key]) for key, cap in limits.items()}, "balances")
        # Each tier is a partition. Compare each scope to its own invoices, not only a grand total.
        expected_totals = {key: [0, 0] for key in limits}
        for j, (_, charge) in invoices.items():
            for key, _ in groups[j]:
                if j == unknown:
                    expected_totals[key][0] += 100
                else:
                    expected_totals[key][1] += charge
        require(all(totals[key] == tuple(v) for key, v in expected_totals.items()),
                "independent group reconciliation")
    return {"schema": "synthetic-kill-review/1", "seed": seed, "jobs": 1000,
            "done": 1000 - int(negative), "quarantined": int(negative),
            "fake_invoiced": sum(amount for _, amount in invoices.values()),
            "settled": sum(totals[f"tenant/{t}"][1] for t in range(2)),
            "held": sum(totals[f"tenant/{t}"][0] for t in range(2)),
            "duplicate_charges": 0, "worker_kills": len(seen),
            "rejected_late_results": sum(n for (_, _, kind), n in audit.items() if kind == "fenced"),
            "crashes_by_cut": dict(Counter(cuts[j] for j in seen)),
            "duplicate_deliveries": sum(calls.values()) - len(invoices),
            "duplicate_invoices_rejected": sum(n for (_, _, kind), n in audit.items()
                                               if kind == "duplicate-invoice"),
            "drain_seconds": obs["drain_seconds"]}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("--seed", default="public-ci-1")
    parser.add_argument("--ambiguous", action="store_true")
    args = parser.parse_args()
    print(json.dumps(review(args.output.resolve(), args.seed, args.ambiguous), sort_keys=True))
