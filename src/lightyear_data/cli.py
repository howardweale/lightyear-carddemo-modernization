from __future__ import annotations

import argparse
import json
import os
from pathlib import Path

from lightyear_common.io import write_json, write_text

from .builder import build_assets, load_assets
from .ase import build_ase_artifacts, validate_ase_qualification
from .contracts import seal, sign
from .db2 import Db2SourceAdapter, build_db2_source_ledger, db2_source_conformance_receipt
from .equivalence import offline_equivalence
from .live import DockerOracleRunner, DockerPostgresExactRunner, aggregate_receipts
from .oracle import OracleAdapter
from .oracle_dialect import (
    OUTPUT_ROOT as ORACLE_DIALECT_OUTPUT_ROOT,
    build_oracle_dialect_artifacts,
    validate_oracle_dialect_artifacts,
)
from .oracle_coverage import (
    OUTPUT_ROOT as ORACLE_COVERAGE_OUTPUT_ROOT,
    build_oracle_coverage_artifacts,
    validate_oracle_coverage_artifacts,
)
from .oracle_core_sql import (
    OUTPUT_ROOT as ORACLE_CORE_SQL_OUTPUT_ROOT,
    build_oracle_core_sql_artifacts,
    validate_oracle_core_sql_artifacts,
)
from .oracle_plsql import (
    OUTPUT_ROOT as ORACLE_PLSQL_OUTPUT_ROOT,
    build_oracle_plsql_artifacts,
    validate_oracle_plsql_artifacts,
)
from .oracle_transaction_cdc import (
    OUTPUT_ROOT as ORACLE_TRANSACTION_CDC_OUTPUT_ROOT,
    build_oracle_transaction_cdc_artifacts,
    validate_oracle_transaction_cdc_artifacts,
)
from .oracle_schema_structured import (
    OUTPUT_ROOT as ORACLE_SCHEMA_STRUCTURED_OUTPUT_ROOT,
    build_oracle_schema_structured_artifacts,
    validate_oracle_schema_structured_artifacts,
)
from .oracle_native_gate import (
    OUTPUT_ROOT as ORACLE_NATIVE_GATE_OUTPUT_ROOT,
    build_oracle_native_gate_artifacts,
    validate_native_execution_receipt,
    validate_oracle_native_gate_artifacts,
)
from .oracle_postgres_proof import (
    build_oracle_postgresql_proof,
    validate_oracle_postgresql_proof,
)
from .oracle_procedures import validate_procedure_artifacts
from .oracle_source import (
    build_oracle_source_artifacts,
    validate_oracle_postgresql_source_qualification,
)
from .postgres import PostgreSQLAdapter
from .rehearsal import build_rehearsal_evidence, validate_rehearsal_evidence
from .validation import validate_assets
from .semantic_core import validate_compatibility_ledger
from .semantic_core import build_profile_contract
from .stored_logic import (
    build_stored_logic_qualification,
    validate_stored_logic_qualification,
)


def parser() -> argparse.ArgumentParser:
    root = argparse.ArgumentParser(description="FactoryDark Db2-to-PostgreSQL and Oracle data modernization proof cell")
    commands = root.add_subparsers(dest="command", required=True)
    build = commands.add_parser("build")
    build.add_argument("--legacy-root", type=Path, required=True)
    build.add_argument("--output-root", type=Path, default=Path("."))
    validate = commands.add_parser("validate")
    validate.add_argument("--project-root", type=Path, default=Path("."))
    offline = commands.add_parser("verify-offline")
    offline.add_argument("--project-root", type=Path, default=Path("."))
    live = commands.add_parser("verify-docker")
    live.add_argument("--project-root", type=Path, default=Path("."))
    live.add_argument("--target", choices=("postgresql", "oracle", "all"), default="postgresql")
    live.add_argument("--image")
    live.add_argument("--postgres-image", default=PostgreSQLAdapter.default_image)
    live.add_argument("--oracle-image", default=OracleAdapter.default_image)
    live.add_argument("--output", type=Path)
    sign_command = commands.add_parser("sign")
    sign_command.add_argument("--receipt", type=Path, required=True)
    sign_command.add_argument("--output", type=Path, required=True)
    sign_command.add_argument("--signer", default="customer-data-equivalence-authority")
    rehearsal = commands.add_parser("rehearse-offline")
    rehearsal.add_argument("--project-root", type=Path, default=Path("."))
    rehearsal.add_argument("--output-root", type=Path)
    validate_rehearsal = commands.add_parser("validate-rehearsal")
    validate_rehearsal.add_argument("--project-root", type=Path, default=Path("."))
    semantic = commands.add_parser("verify-semantic-core")
    semantic.add_argument("--project-root", type=Path, default=Path("."))
    proof = commands.add_parser("build-oracle-postgresql-proof")
    proof.add_argument("--project-root", type=Path, default=Path("."))
    proof.add_argument("--output", type=Path)
    verify_proof = commands.add_parser("verify-oracle-postgresql-proof")
    verify_proof.add_argument("--project-root", type=Path, default=Path("."))
    stored = commands.add_parser("build-stored-logic-qualification")
    stored.add_argument("--project-root", type=Path, default=Path("."))
    stored.add_argument("--output", type=Path)
    verify_stored = commands.add_parser("verify-stored-logic-qualification")
    verify_stored.add_argument("--project-root", type=Path, default=Path("."))
    db2 = commands.add_parser("build-db2-semantic-adapter")
    db2.add_argument("--project-root", type=Path, default=Path("."))
    verify_db2 = commands.add_parser("verify-db2-semantic-adapter")
    verify_db2.add_argument("--project-root", type=Path, default=Path("."))
    oracle_source = commands.add_parser("build-oracle-source-qualification")
    oracle_source.add_argument("--project-root", type=Path, default=Path("."))
    oracle_source.add_argument("--output-root", type=Path)
    verify_oracle_source = commands.add_parser("verify-oracle-source-qualification")
    verify_oracle_source.add_argument("--project-root", type=Path, default=Path("."))
    oracle_dialect = commands.add_parser("build-oracle-dialect-corpus")
    oracle_dialect.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_dialect = commands.add_parser("verify-oracle-dialect-corpus")
    verify_oracle_dialect.add_argument("--project-root", type=Path, default=Path("."))
    oracle_coverage = commands.add_parser("build-oracle-semantic-coverage")
    oracle_coverage.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_coverage = commands.add_parser("verify-oracle-semantic-coverage")
    verify_oracle_coverage.add_argument("--project-root", type=Path, default=Path("."))
    oracle_core_sql = commands.add_parser("build-oracle-core-sql-coverage")
    oracle_core_sql.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_core_sql = commands.add_parser("verify-oracle-core-sql-coverage")
    verify_oracle_core_sql.add_argument("--project-root", type=Path, default=Path("."))
    oracle_plsql = commands.add_parser("build-oracle-plsql-coverage")
    oracle_plsql.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_plsql = commands.add_parser("verify-oracle-plsql-coverage")
    verify_oracle_plsql.add_argument("--project-root", type=Path, default=Path("."))
    oracle_transaction_cdc = commands.add_parser("build-oracle-transaction-cdc-coverage")
    oracle_transaction_cdc.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_transaction_cdc = commands.add_parser("verify-oracle-transaction-cdc-coverage")
    verify_oracle_transaction_cdc.add_argument("--project-root", type=Path, default=Path("."))
    oracle_schema_structured = commands.add_parser("build-oracle-schema-structured-coverage")
    oracle_schema_structured.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_schema_structured = commands.add_parser("verify-oracle-schema-structured-coverage")
    verify_oracle_schema_structured.add_argument("--project-root", type=Path, default=Path("."))
    oracle_native_gate = commands.add_parser("build-oracle-native-execution-gate")
    oracle_native_gate.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_native_gate = commands.add_parser("verify-oracle-native-execution-gate")
    verify_oracle_native_gate.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_native_receipt = commands.add_parser("verify-oracle-native-receipt")
    verify_oracle_native_receipt.add_argument("--project-root", type=Path, default=Path("."))
    verify_oracle_native_receipt.add_argument("--receipt", type=Path, required=True)
    verify_oracle_native_receipt.add_argument(
        "--key-env", default="LIGHTYEAR_ORACLE_NATIVE_EVIDENCE_KEY"
    )
    ase_source = commands.add_parser("build-sap-ase-source-adapter")
    ase_source.add_argument("--project-root", type=Path, default=Path("."))
    ase_source.add_argument("--output-root", type=Path)
    verify_ase_source = commands.add_parser("verify-sap-ase-source-adapter")
    verify_ase_source.add_argument("--project-root", type=Path, default=Path("."))
    return root


def _run_build_assets(args: argparse.Namespace) -> dict:
    """Build the data model, mappings and fixtures from the legacy source."""
    result = build_assets(args.legacy_root.resolve(), args.output_root.resolve())
    return result


def _run_validate_assets(args: argparse.Namespace) -> dict:
    """Check the committed data model, mappings and fixtures."""
    result = validate_assets(args.project_root.resolve())
    return result


def _run_verify_offline(args: argparse.Namespace) -> dict:
    """Compare source and target rows without a database."""
    model, mapping, fixtures = load_assets(args.project_root.resolve())
    result = offline_equivalence(model, mapping, fixtures)
    return result


def _run_verify_docker(args: argparse.Namespace) -> dict:
    """Run the comparison in PostgreSQL, Oracle or both, and save the receipts."""
    model, _, fixtures = load_assets(args.project_root.resolve())
    output_root = args.project_root.resolve() / "work/data-modernization"
    if args.target == "postgresql":
        result = DockerPostgresExactRunner().verify(model, fixtures, args.image or args.postgres_image)
        output = args.output or output_root / "live-postgresql.receipt.json"
    elif args.target == "oracle":
        result = DockerOracleRunner().verify(model, fixtures, args.image or args.oracle_image)
        output = args.output or output_root / "live-oracle.receipt.json"
    else:
        postgres = DockerPostgresExactRunner().verify(model, fixtures, args.postgres_image)
        oracle = DockerOracleRunner().verify(model, fixtures, args.oracle_image)
        write_json(output_root / "live-postgresql.receipt.json", postgres)
        write_json(output_root / "live-oracle.receipt.json", oracle)
        result = aggregate_receipts([postgres, oracle])
        output = args.output or output_root / "live-multi-target.receipt.json"
    write_json(output, result)
    result = dict(result)
    result["output"] = str(output)
    return result


def _run_rehearse_offline(args: argparse.Namespace) -> dict:
    """Build the migration rehearsal evidence without a database."""
    project_root = args.project_root.resolve()
    result = build_rehearsal_evidence(
        project_root, (args.output_root or project_root).resolve()
    )
    return result


def _run_validate_rehearsal(args: argparse.Namespace) -> dict:
    """Check the committed migration rehearsal evidence."""
    errors = validate_rehearsal_evidence(args.project_root.resolve())
    result = {
        "status": "passed" if not errors else "failed",
        "errors": errors,
    }
    return result


def _run_semantic_core(args: argparse.Namespace) -> dict:
    """Check the compatibility ledger against the model and both mappings."""
    project_root = args.project_root.resolve()
    model, postgres_mapping, _ = load_assets(project_root)
    _, oracle_mapping, _ = load_assets(project_root, "oracle")
    ledger = json.loads(
        (project_root / "data-modernization/semantic-core/authfrds.compatibility-ledger.json").read_text(encoding="utf-8")
    )
    errors = validate_compatibility_ledger(
        ledger, model, (postgres_mapping, oracle_mapping)
    )
    result = {
        "status": "passed" if not errors else "failed",
        "errors": errors,
        "semantic_core_version": "1.0",
        "compatibility_ledger_sha256": ledger.get("content_sha256"),
        "production_ready": False,
    }
    return result


def _run_build_oracle_postgresql_proof(args: argparse.Namespace) -> dict:
    """Build the Oracle to PostgreSQL proof and save it."""
    project_root = args.project_root.resolve()
    payload = build_oracle_postgresql_proof(project_root)
    output = args.output or project_root / "data-modernization/oracle-postgresql-proof/authfrds.proof.json"
    write_json(output, payload)
    result = {
        "status": "passed",
        "output": str(output),
        "content_sha256": payload["content_sha256"],
        "database_migration_complete": False,
        "production_ready": False,
    }
    return result


def _run_verify_oracle_postgresql_proof(args: argparse.Namespace) -> dict:
    """Check the committed Oracle to PostgreSQL proof."""
    project_root = args.project_root.resolve()
    errors = validate_oracle_postgresql_proof(project_root)
    result = {
        "status": "passed" if not errors else "failed",
        "errors": errors,
        "database_migration_complete": False,
        "production_ready": False,
    }
    return result


def _run_build_stored_logic(args: argparse.Namespace) -> dict:
    """Build the stored logic qualification and save it."""
    project_root = args.project_root.resolve()
    payload = build_stored_logic_qualification(project_root)
    output = args.output or project_root / "data-modernization/stored-logic/authfrds.qualification.json"
    write_json(output, payload)
    result = {
        "status": "passed",
        "output": str(output),
        "content_sha256": payload["content_sha256"],
        "stored_logic_complete": False,
        "production_ready": False,
    }
    return result


def _run_verify_stored_logic(args: argparse.Namespace) -> dict:
    """Check the committed stored logic qualification."""
    project_root = args.project_root.resolve()
    errors = validate_stored_logic_qualification(project_root)
    result = {
        "status": "passed" if not errors else "failed",
        "errors": errors,
        "stored_logic_complete": False,
        "production_ready": False,
    }
    return result


def _run_db2_semantic_adapter(args: argparse.Namespace) -> dict:
    """Build the Db2 source adapter evidence, or check that the committed copy still matches."""
    project_root = args.project_root.resolve()
    model, _, fixtures = load_assets(project_root)
    adapter = Db2SourceAdapter(model, fixtures["rows"])
    profile_contract = build_profile_contract(model)
    ledger = build_db2_source_ledger(model)
    discovery = adapter.discover_schema()
    profile = adapter.profile_data(profile_contract)
    receipt = db2_source_conformance_receipt(adapter, model, profile_contract, ledger)
    output_root = project_root / "data-modernization/db2-semantic-adapter"
    expected = {
        "authfrds.discovery.json": discovery,
        "authfrds.profile.json": profile,
        "authfrds.compatibility-ledger.json": ledger,
        "authfrds.conformance.receipt.json": receipt,
    }
    errors = []
    if args.command == "build-db2-semantic-adapter":
        for name, payload in expected.items():
            write_json(output_root / name, payload)
    else:
        for name, payload in expected.items():
            path = output_root / name
            if not path.is_file() or json.loads(path.read_text(encoding="utf-8")) != payload:
                errors.append(f"db2-semantic-adapter-drift:{name}")
    result = {
        "status": "passed" if not errors and receipt["status"] == "passed" else "failed",
        "errors": errors,
        "ledger_sha256": ledger["content_sha256"],
        "conformance_sha256": receipt["content_sha256"],
        "catalog_observed": False,
        "cdc_observed": False,
        "mainframe_equivalent": False,
        "production_ready": False,
    }
    return result


def _run_oracle_source_qualification(args: argparse.Namespace) -> dict:
    """Build the Oracle source qualification, or check that the committed copy still matches."""
    project_root = args.project_root.resolve()
    expected = build_oracle_source_artifacts(project_root)
    output_root = (
        args.output_root.resolve()
        if args.command == "build-oracle-source-qualification" and args.output_root
        else project_root / "data-modernization/oracle-source-qualification"
    )
    errors = []
    if args.command == "build-oracle-source-qualification":
        for name, payload in expected.items():
            write_json(output_root / name, payload)
    else:
        for name, payload in expected.items():
            path = output_root / name
            if not path.is_file() or json.loads(path.read_text(encoding="utf-8")) != payload:
                errors.append(f"oracle-source-qualification-drift:{name}")
        errors.extend(validate_procedure_artifacts(project_root, expected["procedure-qualification.json"]))
        errors.extend(validate_oracle_postgresql_source_qualification(project_root, expected["qualification.json"]))
    qualification = expected["qualification.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "qualification_sha256": qualification["content_sha256"],
        "development_ready": qualification["development_ready"],
        "supported_procedure_subset_qualified": qualification["supported_procedure_subset_qualified"],
        "database_migration_complete": False,
        "stored_logic_complete": False,
        "production_ready": False,
    }
    return result


def _run_oracle_dialect_corpus(args: argparse.Namespace) -> dict:
    """Build or check the Oracle dialect fixtures."""
    project_root = args.project_root.resolve()
    catalog, receipt, sql = build_oracle_dialect_artifacts(project_root)
    output_root = project_root / ORACLE_DIALECT_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-dialect-corpus":
        write_json(output_root / "fixture-catalog.json", catalog)
        write_json(output_root / "model-conformance.receipt.json", receipt)
        write_text(output_root / "native-oracle-fixtures.sql", sql)
    else:
        errors.extend(validate_oracle_dialect_artifacts(project_root))
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "fixture_count": receipt["fixture_count"],
        "case_count": receipt["case_count"],
        "bounded_model_execution_observed": True,
        "native_oracle_execution_observed": False,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_semantic_coverage(args: argparse.Namespace) -> dict:
    """Build or check the Oracle behavior coverage."""
    project_root = args.project_root.resolve()
    expected = build_oracle_coverage_artifacts(project_root)
    output_root = project_root / ORACLE_COVERAGE_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-semantic-coverage":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_coverage_artifacts(project_root))
    receipt = expected["coverage.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "coverage_statement": receipt["coverage_statement"],
        "catalogued_behavior_count": receipt["catalogued_behavior_count"],
        "behavior_contract_count": receipt["behavior_contract_count"],
        "case_specification_count": receipt["case_specification_count"],
        "bounded_model_verified_behavior_count": receipt["bounded_model_verified_behavior_count"],
        "native_oracle_verified_behavior_count": 0,
        "case_implementation_complete": False,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_core_sql_coverage(args: argparse.Namespace) -> dict:
    """Build or check the Oracle core SQL coverage."""
    project_root = args.project_root.resolve()
    expected = build_oracle_core_sql_artifacts(project_root)
    output_root = project_root / ORACLE_CORE_SQL_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-core-sql-coverage":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_core_sql_artifacts(project_root))
    receipt = expected["core-sql.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "coverage_statement": receipt["coverage_statement"],
        "catalogued_behavior_count": receipt["catalogued_behavior_count"],
        "core_behavior_verified_count": receipt["core_behavior_verified_count"],
        "catalog_case_verified_count": receipt["catalog_case_verified_count"],
        "bounded_model_verified_behavior_count": receipt["bounded_model_verified_behavior_count"],
        "remaining_catalog_case_count": receipt["remaining_catalog_case_count"],
        "native_oracle_verified_behavior_count": 0,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_plsql_coverage(args: argparse.Namespace) -> dict:
    """Build or check the Oracle PL/SQL coverage."""
    project_root = args.project_root.resolve()
    expected = build_oracle_plsql_artifacts(project_root)
    output_root = project_root / ORACLE_PLSQL_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-plsql-coverage":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_plsql_artifacts(project_root))
    receipt = expected["plsql.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "coverage_statement": receipt["coverage_statement"],
        "catalogued_behavior_count": receipt["catalogued_behavior_count"],
        "plsql_behavior_verified_count": receipt["plsql_behavior_verified_count"],
        "plsql_case_verified_count": receipt["plsql_case_verified_count"],
        "catalog_case_verified_count": receipt["catalog_case_verified_count"],
        "bounded_model_verified_behavior_count": receipt["bounded_model_verified_behavior_count"],
        "remaining_catalog_case_count": receipt["remaining_catalog_case_count"],
        "native_oracle_verified_behavior_count": 0,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_transaction_cdc_coverage(args: argparse.Namespace) -> dict:
    """Build or check the Oracle transaction and change capture coverage."""
    project_root = args.project_root.resolve()
    expected = build_oracle_transaction_cdc_artifacts(project_root)
    output_root = project_root / ORACLE_TRANSACTION_CDC_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-transaction-cdc-coverage":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_transaction_cdc_artifacts(project_root))
    receipt = expected["transaction-cdc.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "coverage_statement": receipt["coverage_statement"],
        "catalogued_behavior_count": receipt["catalogued_behavior_count"],
        "transaction_cdc_behavior_verified_count": receipt[
            "transaction_cdc_behavior_verified_count"
        ],
        "transaction_cdc_case_verified_count": receipt["transaction_cdc_case_verified_count"],
        "catalog_case_verified_count": receipt["catalog_case_verified_count"],
        "bounded_model_verified_behavior_count": receipt[
            "bounded_model_verified_behavior_count"
        ],
        "remaining_catalog_case_count": receipt["remaining_catalog_case_count"],
        "native_oracle_verified_behavior_count": 0,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_schema_structured_coverage(args: argparse.Namespace) -> dict:
    """Build or check the Oracle schema and structured data coverage."""
    project_root = args.project_root.resolve()
    expected = build_oracle_schema_structured_artifacts(project_root)
    output_root = project_root / ORACLE_SCHEMA_STRUCTURED_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-schema-structured-coverage":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_schema_structured_artifacts(project_root))
    receipt = expected["schema-structured.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "coverage_statement": receipt["coverage_statement"],
        "catalogued_behavior_count": receipt["catalogued_behavior_count"],
        "schema_structured_behavior_verified_count": receipt[
            "schema_structured_behavior_verified_count"
        ],
        "schema_structured_case_verified_count": receipt[
            "schema_structured_case_verified_count"
        ],
        "catalog_behavior_verified_count": receipt["catalog_behavior_verified_count"],
        "catalog_case_verified_count": receipt["catalog_case_verified_count"],
        "bounded_model_verified_behavior_count": receipt[
            "bounded_model_verified_behavior_count"
        ],
        "remaining_catalog_case_count": receipt["remaining_catalog_case_count"],
        "bounded_catalog_execution_complete": receipt["bounded_catalog_execution_complete"],
        "native_oracle_verified_behavior_count": 0,
        "native_oracle_conformance": False,
        "production_ready": False,
    }
    return result


def _run_oracle_native_execution_gate(args: argparse.Namespace) -> dict:
    """Build or check the gate for running the cases in a real Oracle database."""
    project_root = args.project_root.resolve()
    expected = build_oracle_native_gate_artifacts(project_root)
    output_root = project_root / ORACLE_NATIVE_GATE_OUTPUT_ROOT
    errors = []
    if args.command == "build-oracle-native-execution-gate":
        for name, payload in expected.items():
            if name.endswith(".json"):
                write_json(output_root / name, payload)
            else:
                write_text(output_root / name, payload)
    else:
        errors.extend(validate_oracle_native_gate_artifacts(project_root))
    receipt = expected["readiness.receipt.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "catalog_behavior_count": receipt["catalog_behavior_count"],
        "catalog_case_count": receipt["catalog_case_count"],
        "required_native_case_execution_count": receipt[
            "required_native_case_execution_count"
        ],
        "materialized_harness_count": receipt["materialized_harness_count"],
        "native_executed_case_count": receipt["native_executed_case_count"],
        "native_verified_behavior_count": receipt["native_verified_behavior_count"],
        "gate_status": receipt["gate_status"],
        "native_oracle_conformance": False,
        "target_equivalence_observed": False,
        "production_ready": False,
    }
    return result


def _run_verify_oracle_native_receipt(args: argparse.Namespace) -> dict:
    """Check a signed receipt from a run in a real Oracle database."""
    project_root = args.project_root.resolve()
    payload = json.loads(args.receipt.read_text(encoding="utf-8"))
    errors = validate_native_execution_receipt(
        project_root,
        payload,
        os.environ.get(args.key_env, ""),
    )
    result = {
        "status": "passed" if not errors else "failed",
        "errors": errors,
        "receipt": str(args.receipt),
        "native_executed_case_count": payload.get("native_executed_case_count", 0),
        "native_passed_case_count": payload.get("native_passed_case_count", 0),
        "native_verified_behavior_count": payload.get(
            "native_verified_behavior_count", 0
        ),
        "native_oracle_conformance": payload.get(
            "native_oracle_conformance", False
        ),
        "target_equivalence_observed": False,
        "production_ready": False,
    }
    return result


def _run_sap_ase_source_adapter(args: argparse.Namespace) -> dict:
    """Build the SAP ASE source adapter evidence, or check that the committed copy still matches."""
    project_root = args.project_root.resolve()
    expected = build_ase_artifacts()
    output_root = (
        args.output_root.resolve()
        if args.command == "build-sap-ase-source-adapter" and args.output_root
        else project_root / "data-modernization/sap-ase-source-adapter"
    )
    errors = []
    if args.command == "build-sap-ase-source-adapter":
        for name, payload in expected.items():
            write_json(output_root / name, payload)
    else:
        for name, payload in expected.items():
            path = output_root / name
            if not path.is_file() or json.loads(path.read_text(encoding="utf-8")) != payload:
                errors.append(f"sap-ase-source-adapter-drift:{name}")
        errors.extend(validate_ase_qualification(expected["qualification.json"]))
    qualification = expected["qualification.json"]
    result = {
        "status": "passed" if not errors else "failed",
        "errors": sorted(set(errors)),
        "output_root": str(output_root),
        "qualification_sha256": qualification["content_sha256"],
        "source_adapter_qualified": qualification["source_adapter_qualified"],
        "conformance_cases": expected["conformance-corpus.json"]["case_count"],
        "target_selected": False,
        "target_migration_qualified": False,
        "live_ase_observed": False,
        "stored_logic_complete": False,
        "database_migration_complete": False,
        "production_ready": False,
    }
    return result


def _run_sign_receipt(args: argparse.Namespace) -> dict:
    """Sign a comparison receipt with the key from the environment."""
    key = os.environ.get("FACTORYDARK_DATA_EQUIVALENCE_KEY", "")
    payload = json.loads(args.receipt.read_text(encoding="utf-8"))
    result = sign(payload, key, args.signer)
    write_json(args.output, result)
    result = {"status": "passed", "output": str(args.output), "content_sha256": result["content_sha256"]}
    return result


# Each command and the function that runs it.
COMMANDS = {
    "build": _run_build_assets,
    "validate": _run_validate_assets,
    "verify-offline": _run_verify_offline,
    "verify-docker": _run_verify_docker,
    "rehearse-offline": _run_rehearse_offline,
    "validate-rehearsal": _run_validate_rehearsal,
    "verify-semantic-core": _run_semantic_core,
    "build-oracle-postgresql-proof": _run_build_oracle_postgresql_proof,
    "verify-oracle-postgresql-proof": _run_verify_oracle_postgresql_proof,
    "build-stored-logic-qualification": _run_build_stored_logic,
    "verify-stored-logic-qualification": _run_verify_stored_logic,
    "build-db2-semantic-adapter": _run_db2_semantic_adapter,
    "verify-db2-semantic-adapter": _run_db2_semantic_adapter,
    "build-oracle-source-qualification": _run_oracle_source_qualification,
    "verify-oracle-source-qualification": _run_oracle_source_qualification,
    "build-oracle-dialect-corpus": _run_oracle_dialect_corpus,
    "verify-oracle-dialect-corpus": _run_oracle_dialect_corpus,
    "build-oracle-semantic-coverage": _run_oracle_semantic_coverage,
    "verify-oracle-semantic-coverage": _run_oracle_semantic_coverage,
    "build-oracle-core-sql-coverage": _run_oracle_core_sql_coverage,
    "verify-oracle-core-sql-coverage": _run_oracle_core_sql_coverage,
    "build-oracle-plsql-coverage": _run_oracle_plsql_coverage,
    "verify-oracle-plsql-coverage": _run_oracle_plsql_coverage,
    "build-oracle-transaction-cdc-coverage": _run_oracle_transaction_cdc_coverage,
    "verify-oracle-transaction-cdc-coverage": _run_oracle_transaction_cdc_coverage,
    "build-oracle-schema-structured-coverage": _run_oracle_schema_structured_coverage,
    "verify-oracle-schema-structured-coverage": _run_oracle_schema_structured_coverage,
    "build-oracle-native-execution-gate": _run_oracle_native_execution_gate,
    "verify-oracle-native-execution-gate": _run_oracle_native_execution_gate,
    "verify-oracle-native-receipt": _run_verify_oracle_native_receipt,
    "build-sap-ase-source-adapter": _run_sap_ase_source_adapter,
    "verify-sap-ase-source-adapter": _run_sap_ase_source_adapter,
    "sign": _run_sign_receipt,
}


def main(argv: list[str] | None = None) -> int:
    args = parser().parse_args(argv)
    result = COMMANDS[args.command](args)
    print(json.dumps(result, indent=2, sort_keys=True))
    return 0 if result.get("status") == "passed" else 1
