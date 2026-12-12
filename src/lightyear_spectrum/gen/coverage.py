"""Recompute denominators from source, never from a catalog's coverage totals."""
from hashlib import sha256
import re

from lightyear_spectrum.core import digest, encode

from .model import ModelError, build_model, canonical
from .targets import build_targets


def confirmed_c3(target, claims, model):
    rows = [r for r in claims if r["program"] == target["program"] and (target["entry"] is None or r["entry"] == target["entry"])]
    kind, detail = target["kind"], target["detail"]
    if kind == "table-multiple-writers":
        observed = {r["program"] for r in claims if r["observation"].get("channel") == "table"
                    and r["observation"].get("table", "").upper() == detail["table"].upper()}
        return set(detail["writers"]) <= observed
    for row in rows:
        condition, observation = row["condition"], row["observation"]
        branch = condition.get("source_branch", {})
        operation = condition.get("source_operation", {})
        expression = detail.get("expression", "")
        guards = " AND ".join(branch.get("guards", []) + operation.get("guards", []))
        if kind in ("date-edge", "checked-limit", "restart-rerun") and expression and expression in guards:
            return True
        if kind == "numeric-arithmetic" and operation.get("line") == target["source"]["start"] and observation.get("field") in expression.split():
            return True
        if kind == "rounded" and observation.get("field") and re.search(r"\bCOMPUTE " + re.escape(observation["field"]) + r" ROUNDED\b", expression):
            return True
        if kind == "occurs-capacity":
            change = condition.get("change", {})
            if change.get("occurs") == detail["field"] and change.get("count") == detail["max"] + 1:
                bound = detail.get("depending_on", "")
                if bound and bound in guards and observation.get("after") not in (None, 0, "0"):
                    return True
    return False


def target_paragraphs(target, model):
    if target["entry"] is not None:
        return {(target["program"], target["entry"])}
    program = next((p for p in model["programs"] if p["program"] == target["program"]), None)
    if program is None:
        return set()
    names = set()
    if target["kind"] == "occurs-capacity":
        field = next(f for f in program["fields"] if f["name"] == target["detail"]["field"])
        pending = [field["id"]]
        while pending:
            current = program["fields"][pending.pop()]
            names.add(current["name"])
            pending.extend(current["children"])
        if "depending_on" in field["occurs"]:
            names.add(field["occurs"]["depending_on"])
    elif target["kind"] == "dd-layout-transfer":
        record = next(f for f in program["fields"] if f["name"] == target["detail"]["record"])
        names.update((record["name"], record["fd"]))
    return {(program["program"], q["name"]) for q in program["paragraphs"] if
            any(re.search(r"(?<![\w-])" + re.escape(name) + r"(?![\w-])", q["text"]) for name in names)}


def trace_coverage(model, targets, probes, runs):
    reached = set()
    qualified, failed = {}, list(runs.get("refused", []))
    for pair in runs["runs"]:
        reference, trace = pair["reference"], pair["trace"]
        matching = (reference.get("executed") and trace.get("executed") and reference["exit"] == trace["exit"]
                    and reference["inputs"] == trace["inputs"] and reference["outputs"] == trace["outputs"]
                    and reference.get("database_before") == trace.get("database_before")
                    and reference.get("database_after") == trace.get("database_after"))
        if matching:
            qualified[pair["probe_id"]] = reference
            reached.update(tuple(p) for p in trace["reached"])
        else:
            failed.append({"probe_id": pair["probe_id"], "reason": "reference-attribution-mismatch"})
    hit, missed = [], []
    for target in targets["targets"]:
        supporting = target_paragraphs(target, model)
        if supporting & reached:
            hit.append(target["target_id"])
        else:
            missed.append({"target_id": target["target_id"], "kind": target["kind"], "source": target["source"],
                           "reason": "No qualified trace reaches a supporting paragraph." if supporting else "Static source obligation has no runtime paragraph."})
    baseline = {name: {"probe_id": key, "passed": key in qualified and qualified[key]["exit"] == 0}
                for name, key in sorted(probes["baselines"].items())}
    total = len(targets["targets"])
    return {"schema": "spectrum-gen/trace-coverage/1", "granularity": "paragraph and source-referenced table; not branch-outcome coverage",
            "baseline_programs": baseline, "qualified_probes": len(qualified), "failed_probes": failed,
            "target_count": total, "reached_count": len(hit), "fraction": len(hit) / total if total else 1,
            "reached": sorted(hit), "uncovered": missed,
            "accepted": len(baseline) == len(model["programs"]) and all(x["passed"] for x in baseline.values())
                        and len(hit) * 100 >= total * 90}


def catalog_coverage(files, catalog):
    model = build_model(files)
    targets = build_targets(model)
    programs = {p["program"]: p for p in model["programs"]}
    confirmed, invalid = [], []
    ids = set()
    for row in catalog.get("claims", []):
        key = row.get("claim_id")
        if key in ids:
            raise ModelError("duplicate-claim-id")
        ids.add(key)
        if row.get("state") != "confirmed":
            continue
        program = programs.get(row.get("program"))
        source = row.get("source", {})
        paragraph = next((q for q in program["paragraphs"] if q["name"] == row.get("entry")), None) if program else None
        excerpt = b"\n".join(files[program["file"]].splitlines()[source.get("start", 0) - 1:source.get("end", 0)]) if program else b""
        valid = (program is not None and paragraph is not None
                 and source.get("file") == program["file"] and source.get("source_sha256") == program["sha256"]
                 and source.get("start") == paragraph["source"]["start"] and source.get("end") == paragraph["source"]["end"]
                 and source.get("excerpt_sha256") == sha256(excerpt).hexdigest()
                 and row.get("content_hash") == digest(encode({k: v for k, v in row.items() if k != "content_hash"})))
        if valid:
            confirmed.append(row)
        else:
            invalid.append(key)
    pairs = {(r["program"], r["entry"]) for r in confirmed}
    named = {r["program"] for r in confirmed}
    c2 = [t for t in targets["targets"] if t["category"] == "C2"]
    c3 = [t for t in targets["targets"] if t["category"] == "C3"]
    c2_hit = [t["target_id"] for t in c2 if (t["program"], t["entry"]) in pairs]
    c3_hit = [t["target_id"] for t in c3 if confirmed_c3(t, confirmed, model)]
    gaps = catalog.get("gaps", {})
    uncovered = [{"target_id": t["target_id"], "program": t["program"], "entry": t["entry"],
                  "category": t["category"], "kind": t["kind"], "source": t["source"],
                  "reason": gaps.get(t["target_id"], "No admitted claim confirms this target.")}
                 for t in targets["targets"] if (t["category"] == "C2" and t["target_id"] not in c2_hit)
                 or (t["category"] == "C3" and t["target_id"] not in c3_hit)]
    lines = sum(item["lines"] for item in model["source_files"] if item["file"].lower().endswith((".cbl", ".cob", ".cobol", ".cpy")))
    density = len(confirmed) * 1000 / lines if lines else 0
    c1 = {"covered": len(named), "total": len(programs), "missing": sorted(programs.keys() - named), "passed": named == programs.keys()}
    c2_result = {"covered": len(c2_hit), "total": len(c2), "passed": len(c2_hit) * 100 >= len(c2) * 90}
    c3_result = {"covered": len(c3_hit), "total": len(c3), "every_gap_explained": all(gaps.get(t["target_id"]) for t in c3 if t["target_id"] not in c3_hit)}
    return {"schema": "spectrum-gen/coverage/1", "source_model_sha256": sha256(canonical(model)).hexdigest(),
            "C1": c1, "C2": c2_result, "C3": c3_result,
            "C4": {"confirmed_claims": len(confirmed), "physical_cobol_and_copybook_lines": lines,
                   "claims_per_1000_lines": density, "passed": len(confirmed) * 10000 >= lines * 157},
            "invalid_confirmed_claims": invalid, "uncovered": uncovered,
            "accepted": c1["passed"] and c2_result["passed"] and c3_result["every_gap_explained"] and density >= 15.7 and not invalid}
