from __future__ import annotations

import argparse
import json
import platform
import sys
import tempfile
from pathlib import Path
from typing import NamedTuple

from lightyear_common.io import write_json, write_text
from lightyear_knowledge_graph.model import load_graph

from .analysis import (
    build_source_analysis,
    validate_source_analysis,
    write_analysis_graph,
)

from .pilot import (
    PilotError,
    build_dossier,
    build_intake_manifest,
    build_preflight,
    load_json,
    render_dossier_markdown,
    validate_compatibility_policy,
    validate_dossier,
    validate_intake_manifest,
    validate_preflight,
)
from .planner import (
    build_estate_assessment,
    load_assessment_policy,
    render_assessment_markdown,
    validate_estate_assessment,
)
from .work_package import (
    build_pilot_selection,
    build_work_package,
    load_work_package_policy,
    render_work_package_markdown,
    validate_pilot_selection,
    validate_work_package,
)


def _paths(project_root: Path) -> dict[str, Path]:
    pilot = project_root / "pilot"
    return {
        "profile": pilot / "pilot.profile.json",
        "compatibility": pilot / "compatibility.policy.json",
        "assessment_policy": pilot / "assessment-policy.json",
        "work_package_policy": pilot / "work-package-policy.json",
        "selection_request": pilot / "reference-selection.request.json",
        "runtime": pilot / "runtime-manifest.json",
        "source": pilot / "reference-intake",
        "canonical": pilot / "reference-output",
    }


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="LIGHTYEAR governed source-only pilot release")
    parser.add_argument("--project-root", type=Path, default=Path("."))
    subparsers = parser.add_subparsers(dest="command", required=True)

    subparsers.add_parser("doctor", help="Check pilot runtime and committed evidence prerequisites")

    intake = subparsers.add_parser("intake", help="Inventory an approved source-only intake")
    intake.add_argument("--source-root", type=Path, required=True)
    intake.add_argument("--approval-id", required=True)
    intake.add_argument("--source-label", required=True)
    intake.add_argument("--output", type=Path, required=True)

    preflight = subparsers.add_parser("preflight", help="Generate the gates 6-8 onboarding checklist")
    preflight.add_argument("--intake", type=Path, required=True)
    preflight.add_argument("--output", type=Path, required=True)

    analyze = subparsers.add_parser("analyze", help="Build a customer-specific typed source estate")
    analyze.add_argument("--source-root", type=Path, required=True)
    analyze.add_argument("--intake", type=Path, required=True)
    analyze.add_argument("--output-graph", type=Path, required=True)
    analyze.add_argument("--output-receipt", type=Path, required=True)

    assess = subparsers.add_parser("assess", help="Partition the typed estate and build an advisory modernization plan")
    assess.add_argument("--intake", type=Path, required=True)
    assess.add_argument("--analysis", type=Path, required=True)
    assess.add_argument("--analysis-graph", type=Path, required=True)
    assess.add_argument("--output-json", type=Path, required=True)
    assess.add_argument("--output-md", type=Path, required=True)

    dossier = subparsers.add_parser("dossier", help="Build the evidence-bound offline pilot dossier")
    dossier.add_argument("--intake", type=Path, required=True)
    dossier.add_argument("--preflight", type=Path, required=True)
    dossier.add_argument("--analysis", type=Path, required=True)
    dossier.add_argument("--analysis-graph", type=Path, required=True)
    dossier.add_argument("--assessment", type=Path, required=True)
    dossier.add_argument("--output-json", type=Path, required=True)
    dossier.add_argument("--output-md", type=Path, required=True)

    select = subparsers.add_parser("select", help="Record one human-governed pilot selection")
    select.add_argument("--assessment", type=Path, required=True)
    select.add_argument("--dossier", type=Path, required=True)
    select.add_argument("--request", type=Path, required=True)
    select.add_argument("--output", type=Path, required=True)

    package = subparsers.add_parser("package", help="Compile one selected slice into a bounded development work package")
    package.add_argument("--selection", type=Path, required=True)
    package.add_argument("--assessment", type=Path, required=True)
    package.add_argument("--analysis-graph", type=Path, required=True)
    package.add_argument("--dossier", type=Path, required=True)
    package.add_argument("--output-json", type=Path, required=True)
    package.add_argument("--output-md", type=Path, required=True)

    rehearse = subparsers.add_parser("rehearse", help="Run the complete reference intake-to-dossier flow")
    rehearse.add_argument("--source-root", type=Path)
    rehearse.add_argument("--output-root", type=Path, required=True)
    rehearse.add_argument("--approval-id", default="repository-reference-fixture")
    rehearse.add_argument("--source-label", default="CardDemo bounded reference intake")

    subparsers.add_parser("verify", help="Rebuild, validate, and byte-compare the committed pilot evidence")
    subparsers.add_parser("compatibility", help="Validate the pilot-line schema compatibility policy")
    return parser


def _load_contracts(project_root: Path) -> tuple[dict, dict]:
    paths = _paths(project_root)
    return load_json(paths["profile"]), load_json(paths["compatibility"])


def _rehearse(project_root: Path, source_root: Path, output_root: Path, approval_id: str, source_label: str) -> dict:
    profile, compatibility = _load_contracts(project_root)
    intake = build_intake_manifest(source_root, profile, approval_id=approval_id, source_label=source_label)
    errors = validate_intake_manifest(intake, profile, source_root)
    if errors:
        raise PilotError(errors[0])
    analysis_graph, analysis = build_source_analysis(
        source_root,
        intake,
        profile,
        project_root / "pilot/analysis-relationships.json",
    )
    errors = validate_source_analysis(
        analysis_graph,
        analysis,
        intake,
        profile,
        project_root / "pilot/analysis-relationships.json",
    )
    if errors:
        raise PilotError(errors[0])
    assessment_policy = load_assessment_policy(project_root / "pilot/assessment-policy.json")
    assessment = build_estate_assessment(analysis_graph, analysis, intake, assessment_policy)
    errors = validate_estate_assessment(assessment, analysis_graph, analysis, intake, assessment_policy)
    if errors:
        raise PilotError(errors[0])
    preflight = build_preflight(project_root, intake, profile)
    errors = validate_preflight(preflight, intake)
    if errors:
        raise PilotError(errors[0])
    dossier = build_dossier(
        project_root,
        intake,
        preflight,
        analysis,
        analysis_graph,
        assessment,
        assessment_policy,
        profile,
        compatibility,
    )
    errors = validate_dossier(
        dossier,
        intake,
        preflight,
        analysis,
        analysis_graph,
        assessment,
        project_root,
        profile,
    )
    if errors:
        raise PilotError(errors[0])
    selection_request = load_json(project_root / "pilot/reference-selection.request.json")
    selection = build_pilot_selection(selection_request, assessment, dossier)
    errors = validate_pilot_selection(
        selection, selection_request, assessment, dossier
    )
    if errors:
        raise PilotError(errors[0])
    work_package_policy = load_work_package_policy(
        project_root / "pilot/work-package-policy.json"
    )
    work_package = build_work_package(
        selection, assessment, analysis_graph, dossier, work_package_policy
    )
    errors = validate_work_package(
        work_package,
        selection,
        assessment,
        analysis_graph,
        dossier,
        work_package_policy,
    )
    if errors:
        raise PilotError(errors[0])
    output_root.mkdir(parents=True, exist_ok=True)
    write_json(output_root / "intake.manifest.json", intake)
    write_analysis_graph(analysis_graph, output_root / "source-estate.snapshot.json.gz")
    write_json(output_root / "source-analysis.receipt.json", analysis)
    write_json(output_root / "estate-assessment.json", assessment)
    write_text(output_root / "estate-assessment.md", render_assessment_markdown(assessment))
    write_json(output_root / "mainframe.preflight.json", preflight)
    write_json(output_root / "pilot.dossier.json", dossier)
    write_text(output_root / "pilot.dossier.md", render_dossier_markdown(dossier))
    write_json(output_root / "pilot-selection.json", selection)
    write_json(output_root / "pilot-work-package.json", work_package)
    write_text(
        output_root / "pilot-work-package.md",
        render_work_package_markdown(work_package),
    )
    return dossier


def _doctor(project_root: Path) -> int:
    paths = _paths(project_root)
    required = [
        paths["profile"], paths["compatibility"], paths["assessment_policy"], paths["work_package_policy"], paths["selection_request"], paths["runtime"], project_root / "knowledge/composite/estate.receipt.json",
        project_root / "knowledge/capabilities/mainframe-readiness.json",
        project_root / "extensions/adapters/appliance/appliance.receipt.json",
    ]
    checks = {
        "python_3_11_or_newer": sys.version_info >= (3, 11),
        "supported_platform": platform.system() in {"Linux", "Darwin", "Windows"},
        "pilot_profile_present": paths["profile"].is_file(),
        "compatibility_policy_present": paths["compatibility"].is_file(),
        "assessment_policy_present": paths["assessment_policy"].is_file(),
        "work_package_policy_present": paths["work_package_policy"].is_file(),
        "selection_request_present": paths["selection_request"].is_file(),
        "runtime_manifest_present": paths["runtime"].is_file(),
        "reference_intake_present": paths["source"].is_dir(),
        "bound_evidence_present": all(path.exists() for path in required),
    }
    print(json.dumps({"status": "passed" if all(checks.values()) else "failed", "checks": checks}, indent=2, sort_keys=True))
    return 0 if all(checks.values()) else 1


class PilotInputs(NamedTuple):
    """What main() loads once and every command except doctor can use."""
    project_root: Path
    paths: dict[str, Path]
    profile: dict
    compatibility: dict


def _run_intake(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """List the approved source files and save the manifest."""
    payload = build_intake_manifest(args.source_root.resolve(), inputs.profile, approval_id=args.approval_id, source_label=args.source_label)
    errors = validate_intake_manifest(payload, inputs.profile, args.source_root.resolve())
    if errors:
        raise PilotError(errors[0])
    write_json(args.output, payload)
    print(payload["content_sha256"])


def _run_preflight(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Save the onboarding checklist for gates 6 to 8."""
    intake = load_json(args.intake)
    errors = validate_intake_manifest(intake, inputs.profile)
    if errors:
        raise PilotError(errors[0])
    payload = build_preflight(inputs.project_root, intake, inputs.profile)
    write_json(args.output, payload)
    print(payload["content_sha256"])


def _run_analyze(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Build the typed source estate and its receipt."""
    intake = load_json(args.intake)
    errors = validate_intake_manifest(intake, inputs.profile, args.source_root.resolve())
    if errors:
        raise PilotError(errors[0])
    graph, payload = build_source_analysis(
        args.source_root.resolve(),
        intake,
        inputs.profile,
        inputs.project_root / "pilot/analysis-relationships.json",
    )
    errors = validate_source_analysis(
        graph,
        payload,
        intake,
        inputs.profile,
        inputs.project_root / "pilot/analysis-relationships.json",
    )
    if errors:
        raise PilotError(errors[0])
    write_analysis_graph(graph, args.output_graph)
    write_json(args.output_receipt, payload)
    print(payload["content_sha256"])


def _run_assess(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Split the estate into slices and save the advisory plan."""
    intake = load_json(args.intake)
    analysis = load_json(args.analysis)
    analysis_graph = load_graph(args.analysis_graph)
    policy = load_assessment_policy(inputs.paths["assessment_policy"])
    payload = build_estate_assessment(analysis_graph, analysis, intake, policy)
    errors = validate_estate_assessment(payload, analysis_graph, analysis, intake, policy)
    if errors:
        raise PilotError(errors[0])
    write_json(args.output_json, payload)
    write_text(args.output_md, render_assessment_markdown(payload))
    print(payload["content_sha256"])


def _run_dossier(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Build the offline pilot dossier."""
    intake = load_json(args.intake)
    preflight = load_json(args.preflight)
    analysis = load_json(args.analysis)
    analysis_graph = load_graph(args.analysis_graph)
    assessment = load_json(args.assessment)
    assessment_policy = load_assessment_policy(inputs.paths["assessment_policy"])
    payload = build_dossier(
        inputs.project_root,
        intake,
        preflight,
        analysis,
        analysis_graph,
        assessment,
        assessment_policy,
        inputs.profile,
        inputs.compatibility,
    )
    errors = validate_dossier(
        payload,
        intake,
        preflight,
        analysis,
        analysis_graph,
        assessment,
        inputs.project_root,
        inputs.profile,
    )
    if errors:
        raise PilotError(errors[0])
    write_json(args.output_json, payload)
    write_text(args.output_md, render_dossier_markdown(payload))
    print(payload["content_sha256"])


def _run_select(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Record which slice a person chose."""
    assessment = load_json(args.assessment)
    dossier = load_json(args.dossier)
    request = load_json(args.request)
    payload = build_pilot_selection(request, assessment, dossier)
    errors = validate_pilot_selection(payload, request, assessment, dossier)
    if errors:
        raise PilotError(errors[0])
    write_json(args.output, payload)
    print(payload["content_sha256"])


def _run_package(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Turn the chosen slice into a work package."""
    selection = load_json(args.selection)
    assessment = load_json(args.assessment)
    analysis_graph = load_graph(args.analysis_graph)
    dossier = load_json(args.dossier)
    policy = load_work_package_policy(inputs.paths["work_package_policy"])
    payload = build_work_package(
        selection, assessment, analysis_graph, dossier, policy
    )
    errors = validate_work_package(
        payload, selection, assessment, analysis_graph, dossier, policy
    )
    if errors:
        raise PilotError(errors[0])
    write_json(args.output_json, payload)
    write_text(args.output_md, render_work_package_markdown(payload))
    print(payload["content_sha256"])


def _run_rehearse(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Run the whole reference flow, from intake to dossier."""
    source = args.source_root.resolve() if args.source_root else inputs.paths["source"]
    payload = _rehearse(inputs.project_root, source, args.output_root, args.approval_id, args.source_label)
    print(json.dumps({"pilot_ready": payload["pilot_ready"], "dossier_sha256": payload["content_sha256"]}, sort_keys=True))


def _run_verify(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Rebuild the committed pilot evidence and compare every byte."""
    with tempfile.TemporaryDirectory() as directory:
        output = Path(directory)
        payload = _rehearse(inputs.project_root, inputs.paths["source"], output, "repository-reference-fixture", "CardDemo bounded reference intake")
        for name in (
            "intake.manifest.json",
            "source-estate.snapshot.json.gz",
            "source-analysis.receipt.json",
            "estate-assessment.json",
            "estate-assessment.md",
            "mainframe.preflight.json",
            "pilot.dossier.json",
            "pilot.dossier.md",
            "pilot-selection.json",
            "pilot-work-package.json",
            "pilot-work-package.md",
        ):
            if (output / name).read_bytes() != (inputs.paths["canonical"] / name).read_bytes():
                raise PilotError(f"committed-pilot-evidence-drift:{name}")
    print(json.dumps({"status": "passed", "pilot_ready": payload["pilot_ready"], "mainframe_equivalent": False, "production_ready": False}, sort_keys=True))


def _run_compatibility(args: argparse.Namespace, inputs: PilotInputs) -> None:
    """Check the schema compatibility policy."""
    errors = validate_compatibility_policy(inputs.compatibility)
    if errors:
        raise PilotError(errors[0])
    print(json.dumps({"status": "passed", "pilot_line": inputs.compatibility["pilot_line"]}, sort_keys=True))


# Each command and the function that runs it.
# main() runs doctor itself, because doctor must work when the contracts do not load.
COMMANDS = {
    "intake": _run_intake,
    "preflight": _run_preflight,
    "analyze": _run_analyze,
    "assess": _run_assess,
    "dossier": _run_dossier,
    "select": _run_select,
    "package": _run_package,
    "rehearse": _run_rehearse,
    "verify": _run_verify,
    "compatibility": _run_compatibility,
}


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    project_root = args.project_root.resolve()
    paths = _paths(project_root)
    try:
        if args.command == "doctor":
            return _doctor(project_root)
        profile, compatibility = _load_contracts(project_root)
        COMMANDS[args.command](args, PilotInputs(project_root, paths, profile, compatibility))
        return 0
    except (OSError, ValueError, PilotError) as error:
        print(f"pilot-error:{error}", file=sys.stderr)
        return 1
