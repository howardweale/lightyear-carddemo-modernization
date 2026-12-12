"""Canonical deliverable assembly; physical runtime audit stays in work/."""
from hashlib import sha256
from pathlib import Path

from .claims import build_claims, verify_pair
from .coverage import catalog_coverage, confirmed_c3, trace_coverage
from .model import ModelError, canonical, write_json


def qualified_runs(runs, workspace):
    qualified, refused = [], list(runs.get("refused", []))
    for pair in runs["runs"]:
        try:
            verify_pair(pair, workspace)
            qualified.append(pair)
        except ModelError as error:
            refused.append({"probe_id": pair["probe_id"], "reason": str(error)})
        except OSError:
            refused.append({"probe_id": pair["probe_id"], "reason": "missing-run-capture"})
    return {"schema": "spectrum-gen/runs/1", "runs": qualified,
            "refused": sorted(refused, key=lambda r: (r["probe_id"], r["reason"]))}


def gap_reason(target, trace, aimed):
    kind, detail = target["kind"], target["detail"]
    reached = target["target_id"] in trace["reached"]
    prefix = f"{aimed} probes aimed at this target; supporting paragraph {'reached' if reached else 'not reached'} in qualified traces. "
    if kind == "look-alike-copybook":
        return "Static layout alias: " + detail["copybook"] + "; peers: " + ", ".join(detail["peers"]) + ". No separate runtime behavior is asserted for a copybook."
    explanations = {
        "numeric-arithmetic": "No returned parameter or table-field observation binds this exact arithmetic statement; internal working-storage and formatted-report values remain unconfirmed.",
        "numeric-truncation": "The narrowed destination value has no admitted join to its corresponding input value across this MOVE.",
        "occurs-capacity": "No admitted capacity-crossing return value is joined to this table's DEPENDING count or bound.",
        "date-edge": "No admitted date-specific branch contrast matches this expression; paragraph reach alone does not establish a calendar rule.",
        "checked-limit": "No admitted branch contrast or returned value demonstrates this particular checked bound.",
        "restart-rerun": "Recorded stateful seeds exercise this path, but no admitted contrast isolates this restart predicate.",
        "dd-layout-transfer": "Cross-program or cross-generation DD payload identity is not joined to both layouts in an admitted claim.",
        "page-line-overflow": "No admitted page/line counter or formatted-record observation demonstrates this overflow boundary.",
        "rounded": "No admitted rounded destination value is bound to the executed arithmetic expression.",
        "dynamic-call": "The callee identifier's data paths remain conservative; no independently matched call-target observation is available.",
        "unreferenced-program": "The supplied job steps and static calls do not reference this program; dynamic reachability remains unresolved.",
        "unused-copybook": "The copybook is outside the supplied programs' COPY closure; its obsolescence is not inferred.",
        "look-alike-program": "Source similarity was detected, but no admitted behavioral equivalence or distinction is available.",
        "observable-paragraph": "No qualified output, return, table change, or sort-release observation is attributed to this paragraph.",
    }
    return prefix + explanations.get(kind, "No exact fixed-template observation establishes this source obligation.")


def assemble(out, files, model, targets, probes, runs, workspace):
    out, workspace = Path(out), Path(workspace)
    trace = trace_coverage(model, targets, probes, runs)
    claims = build_claims(files, model, targets, probes, runs, workspace)
    gaps = {}
    pairs = {(r["program"], r["entry"]) for r in claims["claims"]}
    for target in targets["targets"]:
        covered = ((target["program"], target["entry"]) in pairs if target["category"] == "C2" else confirmed_c3(target, claims["claims"], model))
        if not covered:
            aimed = sum(target["target_id"] in p["aims"] for p in probes["probes"])
            gaps[target["target_id"]] = gap_reason(target, trace, aimed)
    catalog = {"schema": "spectrum-syn2/1", "source_inventory_sha256": sha256(canonical(model["source_files"])).hexdigest(),
               "claims": claims["claims"], "gaps": gaps}
    coverage = catalog_coverage(files, catalog)
    admitted_runs = qualified_runs(runs, workspace)
    qualified = admitted_runs["runs"]
    artifacts = {"model.json": model, "targets.json": targets, "probes.json": probes,
                 "runs.json": admitted_runs,
                 "claims.json": claims, "catalog.json": catalog, "coverage.json": coverage,
                 "trace-coverage.json": trace}
    for name, value in artifacts.items():
        write_json(out / name, value)
    for pair in qualified:
        for mode in ("reference", "trace"):
            root = workspace / "runs" / pair["probe_id"] / mode
            destination = out / "receipts" / pair["probe_id"] / mode
            write_json(destination / "receipt.json", pair[mode])
            for name in pair[mode]["outputs"]:
                source = root / name if name in ("stdout", "stderr") else root / "captures" / name
                target = destination / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(source.read_bytes())
            if mode == "trace":
                (destination / "trace.txt").write_bytes((root / "trace.txt").read_bytes())
    files_hashed = {p.relative_to(out).as_posix(): sha256(p.read_bytes()).hexdigest()
                    for p in sorted(out.rglob("*")) if p.is_file() and p.name != "FILE-HASHES.json"}
    write_json(out / "FILE-HASHES.json", files_hashed)
    return {"trace_accepted": trace["accepted"], "catalog_accepted": coverage["accepted"],
            "claims": len(claims["claims"]), "hashes": files_hashed}
