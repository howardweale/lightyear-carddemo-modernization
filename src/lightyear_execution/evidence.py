"""Execution receipts, checked by the evidence contract and refused as execution errors."""
from __future__ import annotations

from typing import Any

from lightyear_evidence import execution_receipts

from .contracts import ExecutionContractError


def normalize_execution_evidence(receipt: dict[str, Any]) -> dict[str, Any]:
    """Validate an execution receipt and derive its actual assurance class.

    A live container probe proves the runtime boundary only. Hardened factory
    readiness additionally requires a passed, signed work order with scoped
    agent authorization and one or more enforced acceptance gates.
    """
    try:
        return execution_receipts.normalize_execution_evidence(receipt)
    except execution_receipts.ExecutionEvidenceError as error:
        raise ExecutionContractError(str(error)) from error
