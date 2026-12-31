from __future__ import annotations

import argparse
import json
from pathlib import Path

from .builder import build_graph, write_receipt
from .capability import analyze_capabilities, validate_capability_analysis, write_capability_analysis
from .cloudbank_reference import (
    build_cloudbank_reference_fragment,
    validate_cloudbank_reference_fragment,
    write_cloudbank_reference_fragment,
    write_cloudbank_reference_receipt,
)
from .composite import (
    build_composite_estate,
    load_json as load_composite_input,
    validate_composite_estate,
    write_composite_estate,
    write_composite_receipt,
)
from .developer import demo as developer_demo, doctor as developer_doctor
from .evidence_pack import (
    build_evidence_pack,
    load_evidence_pack,
    validate_evidence_pack,
    write_evidence_pack,
    write_evidence_receipt,
)
from .explorer import serve
from .model import load_graph
from .neo4j_export import export_neo4j
from .ontology import DEFAULT_ONTOLOGY_PATH
from .oracle_reference import (
    build_oracle_reference_fragment,
    validate_oracle_reference_fragment,
    write_oracle_reference_fragment,
    write_oracle_reference_receipt,
)
from .query import neighborhood, shortest_trace
from .validation import rule_gaps, validate_graph


DEFAULT_LEGACY_COMMIT = "59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e"


def _add_build_commands(subparsers) -> None:
    """Add the commands that build a graph."""
    build = subparsers.add_parser("build", help="Build a deterministic graph snapshot")
    build.add_argument("--legacy-root", type=Path, required=True)
    build.add_argument("--modern-root", type=Path, default=Path("."))
    build.add_argument(
        "--manifest",
        type=Path,
        action="append",
        help="Curated workload manifest; repeat to compose multiple vertical slices",
    )
    build.add_argument(
        "--semantic-inputs",
        type=Path,
        help="Versioned manifest declaring files allowed to influence semantic graph identity",
    )
    build.add_argument("--output", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    build.add_argument("--receipt", type=Path, default=Path("knowledge/graph.receipt.json"))
    build.add_argument("--legacy-commit", default=DEFAULT_LEGACY_COMMIT)
    build.add_argument("--modern-commit", default="working-tree")
    build.add_argument("--ontology", type=Path, default=DEFAULT_ONTOLOGY_PATH)
    build.add_argument(
        "--evidence-pack", type=Path, default=Path("knowledge/evidence/source.pack.json.gz")
    )
    build.add_argument(
        "--evidence-receipt", type=Path, default=Path("knowledge/evidence/source.receipt.json")
    )

    legacy = subparsers.add_parser(
        "build-legacy", help="Build a source-only graph of any legacy system (no CardDemo assumptions)"
    )
    legacy.add_argument("--legacy-root", type=Path, required=True)
    legacy.add_argument("--output", type=Path, required=True)
    legacy.add_argument("--graph-id", required=True)
    legacy.add_argument("--source-id", required=True, help="evidence label, e.g. source:my-system")
    legacy.add_argument("--source-label", default="", help="free text naming the source, e.g. a tar file")
    legacy.add_argument("--subdir", default="", help="folder under the root holding the source ('' = root)")
    legacy.add_argument("--default-schema", default="", help="schema for tables named without one ('' = none)")
    legacy.add_argument("--ddl-ext", action="append", default=None, help="suffix parsed as DDL; repeatable")
    legacy.add_argument("--step-manifest", default=None, help="step manifest path relative to the source folder")
    legacy.add_argument("--include-decisions", action="store_true")

    composite = subparsers.add_parser(
        "build-composite", help="Build a read-only base-plus-extension estate projection"
    )
    composite.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    composite.add_argument(
        "--fragment", type=Path, action="append", required=True,
        help="Validated extension fragment; repeat to compose multiple fragments",
    )
    composite.add_argument(
        "--capabilities",
        type=Path,
        default=Path("knowledge/capabilities/mainframe-readiness.json"),
    )
    composite.add_argument(
        "--output", type=Path, default=Path("knowledge/composite/estate.snapshot.json.gz")
    )
    composite.add_argument(
        "--receipt", type=Path, default=Path("knowledge/composite/estate.receipt.json")
    )
    composite.add_argument(
        "--legacy-root", type=Path, help="Legacy source root for the composite evidence pack"
    )
    composite.add_argument("--modern-root", type=Path, default=Path("."))
    composite.add_argument(
        "--evidence-pack",
        type=Path,
        default=Path("knowledge/composite/source.pack.json.gz"),
    )
    composite.add_argument(
        "--evidence-receipt",
        type=Path,
        default=Path("knowledge/composite/source.receipt.json"),
    )


def _add_oracle_reference_commands(subparsers) -> None:
    """Add the commands for the iDempiere reference fragment."""
    oracle_reference = subparsers.add_parser(
        "build-oracle-reference",
        help="Build the pinned iDempiere static reference projection for Oracle compatibility analysis",
    )
    oracle_reference.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    oracle_reference.add_argument(
        "--slices", type=Path, default=Path("reference-estates/idempiere/business-slices.json")
    )
    oracle_reference.add_argument(
        "--inventory", type=Path, default=Path("reference-estates/idempiere/inventory.json")
    )
    oracle_reference.add_argument(
        "--source-pin", type=Path, default=Path("reference-estates/idempiere/source-pin.json")
    )
    oracle_reference.add_argument(
        "--output", type=Path,
        default=Path("reference-estates/idempiere/oracle-customer-large.fragment.json"),
    )
    oracle_reference.add_argument(
        "--receipt", type=Path,
        default=Path("reference-estates/idempiere/oracle-customer-large.receipt.json"),
    )

    validate_oracle_reference = subparsers.add_parser(
        "validate-oracle-reference",
        help="Validate the pinned iDempiere static reference projection",
    )
    validate_oracle_reference.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    validate_oracle_reference.add_argument(
        "--slices", type=Path, default=Path("reference-estates/idempiere/business-slices.json")
    )
    validate_oracle_reference.add_argument(
        "--inventory", type=Path, default=Path("reference-estates/idempiere/inventory.json")
    )
    validate_oracle_reference.add_argument(
        "--source-pin", type=Path, default=Path("reference-estates/idempiere/source-pin.json")
    )
    validate_oracle_reference.add_argument(
        "--fragment", type=Path,
        default=Path("reference-estates/idempiere/oracle-customer-large.fragment.json"),
    )


def _add_cloudbank_reference_commands(subparsers) -> None:
    """Add the commands for the CloudBank reference fragment."""
    cloudbank_reference = subparsers.add_parser(
        "build-cloudbank-reference",
        help="Build the pinned CloudBank modern-Oracle static reference projection",
    )
    cloudbank_reference.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    cloudbank_reference.add_argument(
        "--workloads", type=Path,
        default=Path("reference-estates/cloudbank/workloads.json"),
    )
    cloudbank_reference.add_argument(
        "--inventory", type=Path,
        default=Path("reference-estates/cloudbank/inventory.json"),
    )
    cloudbank_reference.add_argument(
        "--source-pin", type=Path,
        default=Path("reference-estates/cloudbank/source-pin.json"),
    )
    cloudbank_reference.add_argument(
        "--output", type=Path,
        default=Path("reference-estates/cloudbank/cloudbank-reference.fragment.json"),
    )
    cloudbank_reference.add_argument(
        "--receipt", type=Path,
        default=Path("reference-estates/cloudbank/cloudbank-reference.receipt.json"),
    )

    validate_cloudbank_reference = subparsers.add_parser(
        "validate-cloudbank-reference",
        help="Validate the CloudBank modern-Oracle static reference projection",
    )
    validate_cloudbank_reference.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    validate_cloudbank_reference.add_argument(
        "--workloads", type=Path,
        default=Path("reference-estates/cloudbank/workloads.json"),
    )
    validate_cloudbank_reference.add_argument(
        "--inventory", type=Path,
        default=Path("reference-estates/cloudbank/inventory.json"),
    )
    validate_cloudbank_reference.add_argument(
        "--source-pin", type=Path,
        default=Path("reference-estates/cloudbank/source-pin.json"),
    )
    validate_cloudbank_reference.add_argument(
        "--fragment", type=Path,
        default=Path("reference-estates/cloudbank/cloudbank-reference.fragment.json"),
    )


def _add_workspace_commands(subparsers) -> None:
    """Add the composite check and the two developer commands."""
    validate_composite = subparsers.add_parser(
        "validate-composite", help="Validate a composite estate against its bound evidence"
    )
    validate_composite.add_argument(
        "--graph", type=Path, default=Path("knowledge/composite/estate.snapshot.json.gz")
    )
    validate_composite.add_argument(
        "--base-graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    validate_composite.add_argument("--fragment", type=Path, action="append", required=True)
    validate_composite.add_argument(
        "--capabilities",
        type=Path,
        default=Path("knowledge/capabilities/mainframe-readiness.json"),
    )
    validate_composite.add_argument(
        "--evidence-pack", type=Path, default=Path("knowledge/composite/source.pack.json.gz")
    )

    doctor = subparsers.add_parser(
        "doctor", help="Diagnose required and optional developer prerequisites"
    )
    doctor.add_argument("--project-root", type=Path, default=Path("."))

    demo = subparsers.add_parser(
        "demo", help="Verify and summarize the bounded mixed-language composite lineage"
    )
    demo.add_argument("--project-root", type=Path, default=Path("."))


def _add_graph_check_commands(subparsers) -> None:
    """Add the commands that check or summarize one graph."""
    validate = subparsers.add_parser("validate", help="Validate graph integrity and rule coverage")
    validate.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))

    validate_evidence = subparsers.add_parser(
        "validate-evidence", help="Validate source evidence capsules against the canonical graph"
    )
    validate_evidence.add_argument(
        "--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz")
    )
    validate_evidence.add_argument(
        "--evidence-pack", type=Path, default=Path("knowledge/evidence/source.pack.json.gz")
    )

    stats = subparsers.add_parser("stats", help="Print graph statistics")
    stats.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))

    gaps = subparsers.add_parser("gaps", help="List business rules missing evidence, code, or tests")
    gaps.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))


def _add_capabilities_commands(subparsers) -> None:
    """Add the readiness command and its receipts."""
    capabilities = subparsers.add_parser(
        "capabilities", help="Project runtime, language, and data readiness against gates 1-8"
    )
    capabilities.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    capabilities.add_argument(
        "--cics-vsam-receipt",
        type=Path,
        default=Path("readiness/cics-vsam/readiness-receipt.json"),
    )
    capabilities.add_argument(
        "--output", type=Path, default=Path("knowledge/capabilities/mainframe-readiness.json")
    )
    capabilities.add_argument(
        "--asm-receipt", type=Path, default=Path("readiness/asm-date/readiness-receipt.json")
    )
    capabilities.add_argument(
        "--ims-receipt", type=Path, default=Path("readiness/ims-expiry/readiness-receipt.json")
    )
    capabilities.add_argument(
        "--pli-fragment", type=Path, default=Path("extensions/pli/pli.fragment.json")
    )
    capabilities.add_argument(
        "--extension-catalog", type=Path, default=Path("extensions/catalog.json")
    )
    capabilities.add_argument(
        "--pli-coverage-receipt",
        type=Path,
        default=Path("extensions/pli/conformance/coverage.receipt.json"),
    )
    capabilities.add_argument(
        "--pli-development-receipt",
        type=Path,
        default=Path("extensions/pli/modernization/development.receipt.json"),
    )
    capabilities.add_argument(
        "--pli-build-receipt",
        type=Path,
        default=Path("extensions/pli/attestation/build.receipt.json"),
    )
    capabilities.add_argument(
        "--pli-build-attestation",
        type=Path,
        default=Path("extensions/pli/attestation/build.attestation.json"),
    )
    capabilities.add_argument(
        "--postgres-data-receipt",
        type=Path,
        default=Path("data-modernization/receipts/authfrds.offline.receipt.json"),
    )
    capabilities.add_argument(
        "--oracle-data-receipt",
        type=Path,
        default=Path("data-modernization/receipts/authfrds.oracle-offline.receipt.json"),
    )
    capabilities.add_argument(
        "--data-rehearsal-receipt",
        type=Path,
        default=Path("data-modernization/rehearsal/receipt.json"),
    )
    capabilities.add_argument(
        "--campaign-receipt",
        type=Path,
        default=Path("extensions/adapters/campaign/campaign.receipt.json"),
    )
    capabilities.add_argument(
        "--enterprise-appliance-receipt",
        type=Path,
        default=Path("extensions/adapters/appliance/appliance.receipt.json"),
    )
    capabilities.add_argument("--validate-only", action="store_true")


def _add_query_commands(subparsers) -> None:
    """Add the commands that look up nodes."""
    context = subparsers.add_parser("context", help="Build an audience-filtered context package")
    context.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    context.add_argument("--node", required=True)
    context.add_argument("--depth", type=int, default=2)
    context.add_argument("--audience", choices=["shared", "implementer", "verifier"], default="implementer")

    impact = subparsers.add_parser("impact", help="Find the components potentially affected by a node")
    impact.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    impact.add_argument("--node", required=True)
    impact.add_argument("--depth", type=int, default=2)

    trace = subparsers.add_parser("trace", help="Find the shortest evidence path between two nodes")
    trace.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    trace.add_argument("--from", dest="source", required=True)
    trace.add_argument("--to", dest="target", required=True)


def _add_comparison_commands(subparsers) -> None:
    """Add the commands that compare two files."""
    compare = subparsers.add_parser(
        "compare-snapshots",
        help="Compare canonical graph content while ignoring compression metadata",
    )
    compare.add_argument("--expected", type=Path, required=True)
    compare.add_argument("--actual", type=Path, required=True)

    compare_evidence = subparsers.add_parser(
        "compare-evidence-packs", help="Compare canonical source evidence pack identities"
    )
    compare_evidence.add_argument("--expected", type=Path, required=True)
    compare_evidence.add_argument("--actual", type=Path, required=True)


def _add_serve_commands(subparsers) -> None:
    """Add the graph explorer command."""
    explorer = subparsers.add_parser("serve", help="Run the local LIGHTYEAR Graph Explorer")
    explorer.add_argument(
        "--graph", type=Path, default=Path("knowledge/composite/estate.snapshot.json.gz")
    )
    explorer.add_argument("--viewer-root", type=Path, default=Path("knowledge/viewer"))
    explorer.add_argument("--ontology", type=Path, default=DEFAULT_ONTOLOGY_PATH)
    explorer.add_argument(
        "--evidence-pack", type=Path, default=Path("knowledge/composite/source.pack.json.gz")
    )
    explorer.add_argument("--host", default="127.0.0.1")
    explorer.add_argument(
        "--i-understand-this-is-unauthenticated",
        action="store_true",
        help="Explicitly allow a non-loopback bind; customer deployments still require SSO/OIDC",
    )
    explorer.add_argument("--prompt-verifier-token", action="store_true",
                          help="Read a separate session verifier token without echo from a private terminal")
    explorer.add_argument("--decision-config", type=Path, help="Individual operator authority for the local decision service")
    explorer.add_argument("--port", type=int, default=8765)
    explorer.add_argument("--no-browser", action="store_true")
    explorer.add_argument("--factory-runs", type=Path, default=Path("work"))
    explorer.add_argument(
        "--runtime-snapshot",
        type=Path,
        default=Path("knowledge/runtime/runtime.snapshot.json.gz"),
    )
    explorer.add_argument(
        "--audit-snapshot",
        type=Path,
        default=Path("audit/audit.snapshot.json.gz"),
    )


def _add_export_commands(subparsers) -> None:
    """Add the Neo4j export command."""
    neo4j = subparsers.add_parser(
        "export-neo4j",
        help="Export a deterministic Neo4j CSV projection",
    )
    neo4j.add_argument("--graph", type=Path, default=Path("knowledge/graph.snapshot.json.gz"))
    neo4j.add_argument("--output-dir", type=Path, default=Path("work/neo4j-export"))


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="LIGHTYEAR evidence-aware modernization knowledge graph")
    subparsers = parser.add_subparsers(dest="command", required=True)
    _add_build_commands(subparsers)
    _add_oracle_reference_commands(subparsers)
    _add_cloudbank_reference_commands(subparsers)
    _add_workspace_commands(subparsers)
    _add_graph_check_commands(subparsers)
    _add_capabilities_commands(subparsers)
    _add_query_commands(subparsers)
    _add_comparison_commands(subparsers)
    _add_serve_commands(subparsers)
    _add_export_commands(subparsers)
    return parser


def _run_build(args: argparse.Namespace) -> int:
    """Build the graph and its evidence pack from both source trees."""
    graph = build_graph(
        args.legacy_root,
        args.modern_root,
        args.manifest or [Path("knowledge/mappings/carddemo-intcalc.json")],
        args.legacy_commit,
        args.modern_commit,
        args.ontology,
        args.semantic_inputs,
    )
    payload = graph.write(args.output)
    write_receipt(payload, args.receipt)
    evidence_payload = build_evidence_pack(
        payload,
        {
            "source:aws-carddemo": args.legacy_root,
            "source:lightyear-carddemo": args.modern_root,
        },
    )
    write_evidence_pack(evidence_payload, args.evidence_pack)
    write_evidence_receipt(evidence_payload, args.evidence_receipt)
    print(
        json.dumps(
            {
                "content_sha256": payload["content_sha256"],
                "evidence_pack": str(args.evidence_pack),
                "evidence_pack_content_sha256": evidence_payload["content_sha256"],
                "evidence_statistics": evidence_payload["statistics"],
                "output": str(args.output),
                **payload["statistics"],
            },
            indent=2,
            sort_keys=True,
        )
    )
    return 0


def _run_build_legacy(args: argparse.Namespace) -> int:
    """Build a source-only graph of any legacy system."""
    from .legacy_build import build_legacy_graph
    payload = build_legacy_graph(
        args.legacy_root, graph_id=args.graph_id, source_id=args.source_id,
        source_label=args.source_label, subdir=args.subdir, default_schema=args.default_schema,
        ddl_extensions=tuple(args.ddl_ext or (".ddl", ".sql")), step_manifest=args.step_manifest,
        include_decisions=args.include_decisions,
    )
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(payload, indent=1, sort_keys=True) + "\n", encoding="utf-8")
    print(json.dumps(payload["statistics"], sort_keys=True))
    return 0


def _run_build_composite(args: argparse.Namespace) -> int:
    """Join the base graph and its extension fragments into one estate."""
    base_graph = load_graph(args.base_graph)
    fragments = [load_composite_input(path) for path in args.fragment]
    capabilities = load_composite_input(args.capabilities)
    payload = build_composite_estate(base_graph, fragments, capabilities)
    write_composite_estate(payload, args.output)
    write_composite_receipt(payload, args.receipt)
    evidence_payload = None
    if args.legacy_root is not None:
        evidence_payload = build_evidence_pack(
            payload,
            {
                "source:aws-carddemo": args.legacy_root,
                "source:lightyear-carddemo": args.modern_root,
            },
        )
        write_evidence_pack(evidence_payload, args.evidence_pack)
        write_evidence_receipt(evidence_payload, args.evidence_receipt)
    print(
        json.dumps(
            {
                "base_graph_content_sha256": payload["base_graph"]["content_sha256"],
                "content_sha256": payload["content_sha256"],
                "evidence_pack_content_sha256": (
                    evidence_payload["content_sha256"] if evidence_payload else None
                ),
                "fragments": payload["fragments"],
                "output": str(args.output),
                **payload["statistics"],
            },
            indent=2,
            sort_keys=True,
        )
    )
    return 0


def _run_oracle_reference(args: argparse.Namespace) -> int:
    """Build or check the iDempiere reference fragment."""
    base_graph = load_graph(args.base_graph)
    slices = json.loads(args.slices.read_text(encoding="utf-8"))
    inventory = json.loads(args.inventory.read_text(encoding="utf-8"))
    source_pin = json.loads(args.source_pin.read_text(encoding="utf-8"))
    if args.command == "build-oracle-reference":
        payload = build_oracle_reference_fragment(
            base_graph, slices, inventory, source_pin
        )
        write_oracle_reference_fragment(payload, args.output)
        write_oracle_reference_receipt(payload, args.receipt)
        errors = validate_oracle_reference_fragment(
            payload, base_graph, slices, inventory, source_pin
        )
        print(json.dumps({
            "content_sha256": payload["content_sha256"],
            "errors": errors,
            "output": str(args.output),
            "status": "passed" if not errors else "failed",
            **payload["statistics"],
        }, indent=2, sort_keys=True))
        return 0 if not errors else 1
    fragment = load_composite_input(args.fragment)
    errors = validate_oracle_reference_fragment(
        fragment, base_graph, slices, inventory, source_pin
    )
    print(json.dumps(
        {"errors": errors, "status": "passed" if not errors else "failed"},
        indent=2,
        sort_keys=True,
    ))
    return 0 if not errors else 1


def _run_cloudbank_reference(args: argparse.Namespace) -> int:
    """Build or check the CloudBank reference fragment."""
    base_graph = load_graph(args.base_graph)
    workloads = json.loads(args.workloads.read_text(encoding="utf-8"))
    inventory = json.loads(args.inventory.read_text(encoding="utf-8"))
    source_pin = json.loads(args.source_pin.read_text(encoding="utf-8"))
    if args.command == "build-cloudbank-reference":
        payload = build_cloudbank_reference_fragment(
            base_graph, workloads, inventory, source_pin
        )
        write_cloudbank_reference_fragment(payload, args.output)
        write_cloudbank_reference_receipt(payload, args.receipt)
        errors = validate_cloudbank_reference_fragment(
            payload, base_graph, workloads, inventory, source_pin
        )
        print(json.dumps({
            "content_sha256": payload["content_sha256"],
            "errors": errors,
            "output": str(args.output),
            "status": "passed" if not errors else "failed",
            **payload["statistics"],
        }, indent=2, sort_keys=True))
        return 0 if not errors else 1
    fragment = json.loads(args.fragment.read_text(encoding="utf-8"))
    errors = validate_cloudbank_reference_fragment(
        fragment, base_graph, workloads, inventory, source_pin
    )
    print(json.dumps(
        {"errors": errors, "status": "passed" if not errors else "failed"},
        indent=2,
        sort_keys=True,
    ))
    return 0 if not errors else 1


def _run_validate_composite(args: argparse.Namespace) -> int:
    """Check a composite estate against its inputs and evidence."""
    payload = load_graph(args.graph)
    base_graph = load_graph(args.base_graph)
    fragments = [load_composite_input(path) for path in args.fragment]
    capabilities = load_composite_input(args.capabilities)
    errors = validate_composite_estate(payload, base_graph, fragments, capabilities)
    if args.evidence_pack.is_file():
        errors.extend(validate_evidence_pack(payload, load_evidence_pack(args.evidence_pack)))
    errors = sorted(set(errors))
    print(
        json.dumps(
            {"errors": errors, "status": "passed" if not errors else "failed"},
            indent=2,
            sort_keys=True,
        )
    )
    return 0 if not errors else 1


def _run_doctor(args: argparse.Namespace) -> int:
    """Check that the developer tools are in place."""
    result = developer_doctor(args.project_root)
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0 if result["status"] == "passed" else 1


def _run_demo(args: argparse.Namespace) -> int:
    """Check and summarize the mixed-language lineage."""
    try:
        result = developer_demo(args.project_root)
    except (OSError, ValueError, KeyError) as exc:
        print(json.dumps({"status": "failed", "error": str(exc)}, indent=2, sort_keys=True))
        return 1
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0


def _run_compare_snapshots(args: argparse.Namespace) -> int:
    """Compare the content of two graph snapshots."""
    expected = load_graph(args.expected)
    actual = load_graph(args.actual)
    matches = expected.get("content_sha256") == actual.get("content_sha256")
    print(
        json.dumps(
            {
                "status": "passed" if matches else "failed",
                "expected_content_sha256": expected.get("content_sha256"),
                "actual_content_sha256": actual.get("content_sha256"),
            },
            indent=2,
            sort_keys=True,
        )
    )
    return 0 if matches else 1


def _run_compare_evidence_packs(args: argparse.Namespace) -> int:
    """Compare the content of two evidence packs."""
    expected = load_evidence_pack(args.expected)
    actual = load_evidence_pack(args.actual)
    matches = expected.get("content_sha256") == actual.get("content_sha256")
    print(
        json.dumps(
            {
                "actual_content_sha256": actual.get("content_sha256"),
                "expected_content_sha256": expected.get("content_sha256"),
                "status": "passed" if matches else "failed",
            },
            indent=2,
            sort_keys=True,
        )
    )
    return 0 if matches else 1


def _run_serve(args: argparse.Namespace) -> int:
    """Run the local graph explorer."""
    try:
        token = None
        if args.prompt_verifier_token:
            import getpass
            import warnings
            with warnings.catch_warnings():
                warnings.simplefilter("error", getpass.GetPassWarning)
                token = getpass.getpass("Private verifier credential ")
            if not token.isascii() or len(token) < 32 or not token.isalnum():
                raise ValueError("Use 32 or more random ASCII letters and digits")
        serve(
            args.graph,
            args.viewer_root,
            args.host,
            args.port,
            not args.no_browser,
            args.ontology,
            args.evidence_pack,
            args.factory_runs,
            args.runtime_snapshot,
            args.audit_snapshot,
            args.i_understand_this_is_unauthenticated,
            token,
            args.decision_config,
        )
        return 0
    except ValueError as exc:
        print(f"Control Tower refused to start: {exc}")
        return 2


def _run_export_neo4j(args: argparse.Namespace, payload: dict) -> int:
    """Export the graph as Neo4j CSV files."""
    receipt = export_neo4j(payload, args.output_dir)
    print(json.dumps({"output": str(args.output_dir), **receipt}, indent=2, sort_keys=True))
    return 0


def _run_validate(args: argparse.Namespace, payload: dict) -> int:
    """Check graph integrity and rule coverage."""
    errors = validate_graph(payload)
    print(json.dumps({"status": "passed" if not errors else "failed", "errors": errors}, indent=2, sort_keys=True))
    return 0 if not errors else 1


def _run_validate_evidence(args: argparse.Namespace, payload: dict) -> int:
    """Check the evidence pack against the graph."""
    evidence_payload = load_evidence_pack(args.evidence_pack)
    errors = validate_evidence_pack(payload, evidence_payload)
    print(
        json.dumps(
            {"errors": errors, "status": "passed" if not errors else "failed"},
            indent=2,
            sort_keys=True,
        )
    )
    return 0 if not errors else 1


def _run_stats(args: argparse.Namespace, payload: dict) -> int:
    """Print graph statistics."""
    print(json.dumps(payload["statistics"], indent=2, sort_keys=True))
    return 0


def _run_gaps(args: argparse.Namespace, payload: dict) -> int:
    """List rules that miss evidence, code or tests."""
    gaps = rule_gaps(payload)
    print(json.dumps({"status": "passed" if not gaps else "failed", "gaps": gaps}, indent=2, sort_keys=True))
    return 0 if not gaps else 1


def _run_capabilities(args: argparse.Namespace, payload: dict) -> int:
    """Work out what each language and runtime is ready for."""
    def load_optional(path: Path) -> dict | None:
        return json.loads(path.read_text(encoding="utf-8")) if path.exists() else None

    receipt = load_optional(args.cics_vsam_receipt)
    asm_receipt = load_optional(args.asm_receipt)
    ims_receipt = load_optional(args.ims_receipt)
    pli_fragment = load_optional(args.pli_fragment)
    extension_catalog = load_optional(args.extension_catalog)
    pli_coverage_receipt = load_optional(args.pli_coverage_receipt)
    pli_development_receipt = load_optional(args.pli_development_receipt)
    pli_build_receipt = load_optional(args.pli_build_receipt)
    pli_build_attestation = load_optional(args.pli_build_attestation)
    postgres_data_receipt = load_optional(args.postgres_data_receipt)
    oracle_data_receipt = load_optional(args.oracle_data_receipt)
    data_rehearsal_receipt = load_optional(args.data_rehearsal_receipt)
    campaign_receipt = load_optional(args.campaign_receipt)
    enterprise_appliance_receipt = load_optional(args.enterprise_appliance_receipt)
    expected = analyze_capabilities(
        payload,
        cics_vsam_receipt=receipt,
        asm_receipt=asm_receipt,
        ims_receipt=ims_receipt,
        pli_fragment=pli_fragment,
        extension_catalog=extension_catalog,
        pli_coverage_receipt=pli_coverage_receipt,
        pli_development_receipt=pli_development_receipt,
        pli_build_receipt=pli_build_receipt,
        pli_build_attestation=pli_build_attestation,
        postgres_data_receipt=postgres_data_receipt,
        oracle_data_receipt=oracle_data_receipt,
        data_rehearsal_receipt=data_rehearsal_receipt,
        campaign_receipt=campaign_receipt,
        enterprise_appliance_receipt=enterprise_appliance_receipt,
    )
    if args.validate_only:
        analysis = json.loads(args.output.read_text(encoding="utf-8"))
    else:
        analysis = expected
        write_capability_analysis(analysis, args.output)
    errors = validate_capability_analysis(analysis, payload, expected)
    print(
        json.dumps(
            {
                "capabilities": analysis.get("capabilities", []),
                "collection_mechanisms": analysis.get("collection_mechanisms", []),
                "content_sha256": analysis.get("content_sha256"),
                "evidence_bindings": analysis.get("evidence_bindings", {}),
                "errors": errors,
                "output": str(args.output),
                "status": "passed" if not errors else "failed",
            },
            indent=2,
            sort_keys=True,
        )
    )
    return 0 if not errors else 1


def _run_context(args: argparse.Namespace, payload: dict) -> int:
    """Print the neighborhood of one node for one audience."""
    print(json.dumps(neighborhood(payload, args.node, args.depth, args.audience), indent=2, sort_keys=True))
    return 0


def _run_impact(args: argparse.Namespace, payload: dict) -> int:
    """Print what a change to one node could affect."""
    print(json.dumps(neighborhood(payload, args.node, args.depth, "shared"), indent=2, sort_keys=True))
    return 0


def _run_trace(args: argparse.Namespace, payload: dict) -> int:
    """Print the shortest evidence path between two nodes."""
    result = shortest_trace(payload, args.source, args.target)
    print(json.dumps({"status": "found" if result else "not_found", "trace": result}, indent=2, sort_keys=True))
    return 0 if result else 1


# Each command and the function that runs it.
COMMANDS = {
    "build": _run_build,
    "build-legacy": _run_build_legacy,
    "build-composite": _run_build_composite,
    "build-oracle-reference": _run_oracle_reference,
    "validate-oracle-reference": _run_oracle_reference,
    "build-cloudbank-reference": _run_cloudbank_reference,
    "validate-cloudbank-reference": _run_cloudbank_reference,
    "validate-composite": _run_validate_composite,
    "doctor": _run_doctor,
    "demo": _run_demo,
    "compare-snapshots": _run_compare_snapshots,
    "compare-evidence-packs": _run_compare_evidence_packs,
    "serve": _run_serve,
}

# These also need the graph named by --graph, which main() loads for them.
GRAPH_COMMANDS = {
    "export-neo4j": _run_export_neo4j,
    "validate": _run_validate,
    "validate-evidence": _run_validate_evidence,
    "stats": _run_stats,
    "gaps": _run_gaps,
    "capabilities": _run_capabilities,
    "context": _run_context,
    "impact": _run_impact,
    "trace": _run_trace,
}


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    if args.command in COMMANDS:
        return COMMANDS[args.command](args)
    return GRAPH_COMMANDS[args.command](args, load_graph(args.graph))


if __name__ == "__main__":
    raise SystemExit(main())
