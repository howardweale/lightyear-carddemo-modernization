"""Source-only graph of any legacy system, without CardDemo assumptions.

Builds the legacy extraction alone: no modern code, workload manifests, business rules or
tests, and an ontology trimmed to the relations and node kinds the graph actually contains.
Optionally adds job steps from a step manifest (ORDER STEP PROGRAM SQL READS WRITES ...).
"""
from __future__ import annotations

import re
from pathlib import Path
from typing import Any

from . import extractors
from .model import KnowledgeGraph, evidence
from .ontology import DEFAULT_ONTOLOGY_PATH, load_ontology

STEP_RELATIONS = {
    "RUNS_PROGRAM": ("batch_step", "cobol_program", "runs", "A job step runs a main program."),
    "STEP_READS": ("batch_step", "jcl_dd_name", "step reads", "A job step reads the file bound to a DD name."),
    "STEP_WRITES": ("batch_step", "jcl_dd_name", "step writes", "A job step writes the file bound to a DD name."),
    "STEP_READS_TABLE": ("batch_step", "db2_table", "step reads table", "A job step reads a SQL table."),
    "STEP_WRITES_TABLE": ("batch_step", "db2_table", "step writes table", "A job step writes a SQL table."),
    "NEXT_STEP": ("batch_step", "batch_step", "next step", "The step that follows in the job's order."),
}


def build_legacy_graph(
    root: Path,
    *,
    graph_id: str,
    source_id: str,
    source_label: str,
    subdir: str = "",
    default_schema: str = "",
    ddl_extensions: tuple[str, ...] = (".ddl", ".sql"),
    step_manifest: str | None = None,
    include_decisions: bool = False,
) -> dict[str, Any]:
    root = root.resolve()
    previous = (
        extractors.LEGACY_SOURCE_ID,
        extractors.LEGACY_SUBDIR,
        extractors.DEFAULT_SCHEMA,
        extractors.DDL_EXTENSIONS,
        extractors.LEGACY_EXTENSIONS,
    )
    try:
        extractors.configure_legacy(
            source_id=source_id, subdir=subdir, default_schema=default_schema, ddl_extensions=ddl_extensions
        )
        graph = KnowledgeGraph(graph_id, [{"id": source_id, "kind": "source_tree", "label": source_label}], {})
        extractors.extract_legacy(graph, root, include_decisions=include_decisions)
        if step_manifest:
            _add_step_manifest(graph, root, step_manifest, source_id)
        graph.relationship_ontology = _trimmed_ontology(graph)
        return graph.to_dict()
    finally:
        (
            extractors.LEGACY_SOURCE_ID,
            extractors.LEGACY_SUBDIR,
            extractors.DEFAULT_SCHEMA,
            extractors.DDL_EXTENSIONS,
            extractors.LEGACY_EXTENSIONS,
        ) = previous


def _add_step_manifest(graph: KnowledgeGraph, root: Path, relative: str, source_id: str) -> None:
    path = extractors._legacy_base(root) / relative
    path_label = extractors._relative(path, root)
    file_id = f"legacy:file:{path_label}"
    if file_id not in graph.nodes:
        raise SystemExit(f"step manifest {path_label} is not among the extracted files")
    steps = []
    for number, raw in enumerate(path.read_text(encoding="ascii").splitlines(), 1):
        parts = raw.split()
        if len(parts) < 6 or not parts[0].isdigit():
            continue
        order, step, program, sql, reads, writes = parts[:6]
        ev = [evidence(source_id, path_label, number)]
        step_id = f"legacy:batch-step:{step}"
        graph.add_node(step_id, "batch_step", step,
                       properties={"order": int(order), "program": program, "uses_sql": sql == "Y"},
                       evidence_items=ev)
        graph.add_edge(file_id, "DECLARES", step_id, evidence_items=ev)
        program_id = f"legacy:cobol-program:{program}"
        if program_id not in graph.nodes:
            raise SystemExit(f"step {step} runs {program}, which was not extracted")
        graph.add_edge(step_id, "RUNS_PROGRAM", program_id, evidence_items=ev)
        for direction, items in (("READS", reads), ("WRITES", writes)):
            for item in items.split(","):
                match = re.match(r"([A-Za-z0-9_]+)(?:\((\w+)\))?$", item)
                if not match:
                    raise SystemExit(f"cannot read {item!r} on line {number} of {path_label}")
                name, mode = match.group(1), match.group(2)
                properties = {"access": mode} if mode else {}
                table_id = extractors._db2_table_id(extractors.DEFAULT_SCHEMA or "", name)
                if table_id in graph.nodes:
                    graph.add_edge(step_id, f"STEP_{direction}_TABLE", table_id, properties=properties, evidence_items=ev)
                else:
                    dd_id = f"legacy:dd-name:{name.upper()}"
                    graph.add_node(dd_id, "jcl_dd_name", name.upper())
                    graph.add_edge(step_id, f"STEP_{direction}", dd_id, properties=properties, evidence_items=ev)
        steps.append((int(order), step_id, number))
    steps.sort()
    for (_, before, _), (_, after, number) in zip(steps, steps[1:]):
        graph.add_edge(before, "NEXT_STEP", after, evidence_items=[evidence(source_id, path_label, number)])


def _trimmed_ontology(graph: KnowledgeGraph) -> dict[str, Any]:
    """Only the relations and node-kind pairs present, so no unrelated vocabulary ships."""
    full = load_ontology(DEFAULT_ONTOLOGY_PATH)
    relations = full.get("relations", {})
    kinds = {node["kind"] for node in graph.nodes.values()}
    used = {edge["relation"] for edge in graph.edges.values()}
    trimmed: dict[str, Any] = {}
    for name in sorted(used):
        if name in STEP_RELATIONS:
            source, target, label, purpose = STEP_RELATIONS[name]
            trimmed[name] = {"allowed_pairs": [[source, target]], "category": "job-flow",
                             "direction": f"{source} to {target}", "evidence_policy": "edge",
                             "label": label, "purpose": purpose}
            continue
        entry = dict(relations.get(name, {}))
        if "allowed_pairs" in entry:
            entry["allowed_pairs"] = [pair for pair in entry["allowed_pairs"] if all(kind in kinds for kind in pair)]
            if name == "DECLARES" and "batch_step" in kinds:
                entry["allowed_pairs"].append(["source_file", "batch_step"])
        trimmed[name] = entry
    return {"ontology_id": "lightyear:legacy-relationships", "relations": trimmed}
