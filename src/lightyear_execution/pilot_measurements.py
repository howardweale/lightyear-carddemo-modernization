"""Read-only pilot analyses. No access, assignment, execution or release capabilities.

The evaluator supplies independently authenticated results after masked review. These
functions check comparability and arithmetic. They cannot establish the origin of a record.
"""
from collections import Counter
from fractions import Fraction
import re

from lightyear_common.settlement import check, digest, label


def _hash(value):
    return isinstance(value, str) and re.fullmatch("[0-9a-f]{64}", value)


def intcalc_progress(baseline, baseline_pin, current):
    """Original fault identifiers and independently verified detection receipt digests."""
    check(digest(baseline) == baseline_pin and set(baseline) == set(current) == {"contract", "faults"}
          and _hash(baseline["contract"]) and baseline["contract"] == current["contract"])
    original, trial = baseline["faults"], current["faults"]
    check(isinstance(original, dict) and isinstance(trial, dict) and set(original) == set(trial)
          and len(original) == 424 and all(_hash(k) for k in original))
    for table in (original, trial):
        check(all(v is None or _hash(v) for v in table.values()))
    before, after = ({k for k, receipt in table.items() if receipt} for table in (original, trial))
    check(len(before) == 311)
    # Keep the full denominator even if a survivor has an equivalence argument.
    return dict(total=424, detections=len(after), newly_detected=len(after - before),
                lost_detections=len(before - after), shortfall=max(0, 382 - len(after)),
                floor_met=len(after) >= 382, release_authorized=False)


def workflow_gaps(schedule, sources, initial, target, required):
    """Local discovery map for an owner-provided inventory. Omit source bytes and record values."""
    from lightyear_knowledge_graph.settlement import trace
    from lightyear_knowledge_graph.settlement_source import discover

    rows = discover(schedule, sources, initial)
    result = trace(rows, target)
    nodes = {node["id"]: node["properties"] for node in result["graph"]["nodes"]}
    check(required and all(label(name) and isinstance(fields, (list, tuple)) and fields and all(map(label, fields))
                           for name, fields in required.items()))
    missing = set(result["missing"])
    for name, fields in required.items():
        node = nodes.get(name)
        if not node or node["disposition"] != "included":
            missing.add(name)
            continue
        consumed = set(node["reads"] + node["writes"] + node["dispatch"] + node["conditional"])
        missing.update(name + "/" + f for f in set(fields) - consumed)
    included = [node for node in nodes.values() if node["disposition"] == "included"]
    return dict(gaps=sorted(missing), entries=sorted({n["entry"] for n in included}),
                unobserved=sorted(n["id"] + "/" + f for n in included for f in
                                  set(n["writes"] + n["reads"] + n["dispatch"] + n["conditional"])
                                  - set(n["observed"])), release_authorized=False)


ARMS = ("neither", "discovery", "spectrum", "both", "retrieval")


def paired_summary(design, pin, rows):
    """Descriptive comparisons after unmasking. No causal or significance claims."""
    check(digest(design) == pin and set(design) == {"conditions", "critical", "waves"}
          and _hash(design["conditions"]) and type(design["waves"]) is int and design["waves"] > 0)
    critical = design["critical"]
    check(isinstance(critical, list) and critical and len(set(critical)) == len(critical)
          and all(map(label, critical)))
    check(len(rows) == len(ARMS) * design["waves"])
    counts, seen, trials = {name: Counter() for name in ARMS}, set(), set()
    for row in rows:
        check(set(row) == {"trial", "conditions", "wave", "arm", "assessed", "missed", "declared",
                           "wrong_writes", "recovery_failures", "first_pass", "acceptable",
                           "bytes", "review_seconds", "cost_cents"})
        key = row["wave"], row["arm"]
        check(type(key[0]) is int and 1 <= key[0] <= design["waves"] and key[1] in ARMS
              and key not in seen and row["conditions"] == design["conditions"]
              and _hash(row["trial"]) and row["trial"] not in trials)
        seen.add(key)
        trials.add(row["trial"])
        for k in ("assessed", "missed", "declared"):
            check(isinstance(row[k], list) and len(set(row[k])) == len(row[k])
                  and set(row[k]) <= set(critical))
        check(set(row["assessed"]) == set(critical))
        c = counts[key[1]]
        for k in ("wrong_writes", "recovery_failures", "bytes", "review_seconds", "cost_cents"):
            check(type(row[k]) is int and row[k] >= 0)
            c[k] += row[k]
        check(type(row["first_pass"]) is bool and type(row["acceptable"]) is bool)
        check(not row["first_pass"] or row["acceptable"])
        check(not row["acceptable"] or not (row["missed"] or row["wrong_writes"] or row["recovery_failures"]))
        c.update(misses=len(row["missed"]), silent=len(set(row["missed"]) - set(row["declared"])),
                 first_pass=int(row["first_pass"]), acceptable=int(row["acceptable"]))
    for c in counts.values():
        c["cost_per_acceptable_cents"] = (str(Fraction(c["cost_cents"], c["acceptable"]))
                                          if c["acceptable"] else None)
    return dict(waves=design["waves"], arms={k: dict(c) for k, c in counts.items()},
                release_authorized=False)
