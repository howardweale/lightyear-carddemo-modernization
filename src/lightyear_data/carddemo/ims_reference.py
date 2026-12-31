"""Reference answers for the bounded IMS cases, worked out without a database.

The typed replay and the IMS qualification compare against these. They do not emulate IMS.
"""
from __future__ import annotations

from typing import Any, Mapping


IMS_STATUS = {
    "SUCCESS": "  ",
    "SEGMENT_NOT_FOUND": "GE",
    "END_DATABASE": "GB",
    "DUPLICATE_SEGMENT": "II",
    "INVALID_SSA": "AJ",
    "SEQUENCE_ERROR": "DJ",
}


def _result(
    response: str,
    *,
    result_count: int = 0,
    mutation_count: int = 0,
    held: bool = False,
    trace: list[str] | None = None,
    diagnostics: list[str] | None = None,
    status: str = "passed",
) -> dict[str, Any]:
    return {
        "status": status,
        "response": response,
        "ims_status": IMS_STATUS[response],
        "result_count": result_count,
        "mutation_count": mutation_count,
        "held": held,
        "trace": trace or [],
        "diagnostics": diagnostics or [],
    }


def _reference_hierarchy() -> dict[str, list[str]]:
    # Existing synthetic logical-model hierarchy; independent of SQL adapter rows.
    return {"R001": ["D001", "D002"], "R002": ["D003"]}


def execute_hierarchical_navigation(request: Mapping[str, Any]) -> dict[str, Any]:
    """Reference full-hierarchy GN/GHN without changing historical root-only vectors."""
    operation = str(request.get("operation", "")).upper()
    if operation not in {"GN", "GHN"}:
        raise ValueError("hierarchical navigation requires GN or GHN")
    position = int(request.get("position", 0))
    if position < 0:
        raise ValueError("hierarchical navigation requires a nonnegative position")
    hierarchy = _reference_hierarchy()
    remaining = position
    for root, children in hierarchy.items():
        for child in (None, *children):
            if remaining == 0:
                segment = "PAUTSUM0" if child is None else "PAUTDTL1"
                result = _result("SUCCESS", result_count=1, held=operation == "GHN",
                                 trace=[f"{operation} {segment} {child or root}"])
                return dict(result, segment_root=root, segment_child=child,
                            scope="logical-two-level-hierarchy")
            remaining -= 1
    return dict(_result("END_DATABASE", trace=[f"{operation} END {position}"]),
                segment_root=None, segment_child=None, scope="logical-two-level-hierarchy")


def execute_conformance_case(case: Mapping[str, Any]) -> dict[str, Any]:
    """Execute a bounded hierarchical vector without emulating an IMS subsystem."""
    request = case.get("request", {})
    operation = str(request.get("operation", "")).upper()
    root = str(request.get("root", "R001"))
    child = str(request.get("child", "D001"))
    roots = _reference_hierarchy()
    index = {"000001": "R001", "000002": "R002"}

    if operation in {"GU", "GHU"}:
        found = root in roots
        return _result(
            "SUCCESS" if found else "SEGMENT_NOT_FOUND",
            result_count=int(found), held=found and operation == "GHU", trace=[f"{operation} PAUTSUM0 {root}"],
        )
    if operation in {"GN", "GHN"}:
        position = int(request.get("position", 0))
        found = 0 <= position < len(roots)
        return _result(
            "SUCCESS" if found else "END_DATABASE",
            result_count=int(found), held=found and operation == "GHN", trace=[f"{operation} PAUTSUM0 {position}"],
        )
    if operation in {"GNP", "GHNP"}:
        if not request.get("parent_established", True):
            return _result("SEQUENCE_ERROR", trace=[f"{operation} PAUTDTL1"], diagnostics=["parent-position-required"])
        found = root in roots and child in roots[root]
        return _result(
            "SUCCESS" if found else "SEGMENT_NOT_FOUND",
            result_count=int(found), held=found and operation == "GHNP", trace=[f"{operation} PAUTDTL1 {child}"],
        )
    if operation == "SSA":
        syntax = str(request.get("syntax", "QUALIFIED")).upper()
        if syntax == "INVALID":
            return _result("INVALID_SSA", trace=["SSA PARSE"], diagnostics=["invalid-ssa-syntax"])
        found = root in roots and (not request.get("child") or child in roots[root])
        qualifier = "UNQUALIFIED" if syntax == "UNQUALIFIED" else "QUALIFIED"
        return _result(
            "SUCCESS" if found else "SEGMENT_NOT_FOUND", result_count=int(found),
            trace=[f"SSA {qualifier} PAUTSUM0", *(["SSA QUALIFIED PAUTDTL1"] if request.get("child") else [])],
        )
    if operation == "INDEX_LOOKUP":
        key = str(request.get("key", ""))
        found = key in index
        return _result("SUCCESS" if found else "SEGMENT_NOT_FOUND", result_count=int(found), trace=[f"GU PAUTINDX {key}"])
    if operation == "GSAM_READ":
        position = int(request.get("position", 0))
        found = position in (0, 1)
        return _result("SUCCESS" if found else "END_DATABASE", result_count=int(found), trace=[f"GN GSAM {position}"])

    if operation in {"ISRT_ROOT", "ISRT_CHILD"}:
        if str(request.get("procopt", "AP")).upper() not in {"A", "AP"}:
            return _result("SEQUENCE_ERROR", trace=[operation], diagnostics=["procopt-denies-update"])
        if operation == "ISRT_ROOT":
            if root in roots:
                return _result("DUPLICATE_SEGMENT", trace=[f"ISRT PAUTSUM0 {root}"])
            return _result("SUCCESS", result_count=1, mutation_count=1, trace=[f"ISRT PAUTSUM0 {root}"])
        if root not in roots:
            return _result("SEGMENT_NOT_FOUND", trace=[f"ISRT PAUTDTL1 {child}"], diagnostics=["parent-not-found"])
        return _result("SUCCESS", result_count=1, mutation_count=1, trace=[f"ISRT PAUTDTL1 {child}"])

    if operation in {"REPL", "DLET"}:
        if not request.get("hold"):
            return _result("SEQUENCE_ERROR", trace=[operation], diagnostics=["successful-get-hold-required"])
        target = str(request.get("target", "ROOT")).upper()
        found = root in roots and (target == "ROOT" or child in roots[root])
        return _result(
            "SUCCESS" if found else "SEGMENT_NOT_FOUND",
            result_count=int(found), mutation_count=int(found), held=found, trace=[f"GH{'U' if target == 'ROOT' else 'NP'} {target}", operation],
        )

    if operation == "PROCOPT":
        option = str(request.get("procopt", "")).upper()
        allowed = option in {"A", "AP"}
        return _result(
            "SUCCESS" if allowed else "SEQUENCE_ERROR", result_count=int(allowed), trace=[f"PROCOPT {option}"],
            diagnostics=[] if allowed else ["procopt-denies-update"],
        )
    if operation == "SENSEG":
        segment = str(request.get("segment", ""))
        found = segment in {"PAUTSUM0", "PAUTDTL1"}
        return _result("SUCCESS" if found else "SEGMENT_NOT_FOUND", result_count=int(found), trace=[f"SENSEG {segment}"])
    if operation == "PCB_ACCESS":
        valid = request.get("pcb") == "PAUTBPCB" and int(request.get("pcb_number", 0)) == 2
        return _result(
            "SUCCESS" if valid else "INVALID_SSA", result_count=int(valid), trace=["PCB SELECT"],
            diagnostics=[] if valid else ["pcb-binding-mismatch"],
        )
    if operation == "CHKP":
        checkpoint = str(request.get("checkpoint", ""))
        valid = bool(checkpoint) and len(checkpoint) <= 8
        return _result(
            "SUCCESS" if valid else "SEQUENCE_ERROR", result_count=int(valid),
            mutation_count=int(request.get("pending_mutations", 0)) if valid else 0, trace=[f"CHKP {checkpoint}"],
        )
    if operation == "XRST":
        checkpoint = str(request.get("checkpoint", ""))
        found = checkpoint == "CP000001"
        return _result("SUCCESS" if found else "SEGMENT_NOT_FOUND", result_count=int(found), trace=[f"XRST {checkpoint}"])
    if operation == "ROLB":
        pending = int(request.get("pending_mutations", 0))
        return _result("SUCCESS", result_count=pending, mutation_count=0, trace=["ROLB"], diagnostics=["pending-mutations-discarded"])
    if operation == "ROUTE":
        mode = str(request.get("mode", "")).upper()
        valid = mode in {"BMP", "DLI_BATCH"}
        return _result("SUCCESS" if valid else "SEQUENCE_ERROR", result_count=int(valid), trace=[f"ROUTE {mode}"])

    unsupported = {
        "DEDB_ACCESS": "fast-path-dedb-unsupported",
        "MSDB_ACCESS": "msdb-unsupported",
        "SHARED_QUEUES_ACCESS": "ims-tm-shared-queues-unsupported",
        "DBRC_RECOVERY": "dbrc-log-and-recovery-unsupported",
    }
    if operation in unsupported:
        return _result("SEQUENCE_ERROR", status="blocked", diagnostics=[unsupported[operation]], trace=[operation])
    return _result("SEQUENCE_ERROR", status="blocked", diagnostics=["unsupported-operation"], trace=[operation or "MISSING"])
