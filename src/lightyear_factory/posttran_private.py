from __future__ import annotations

import sys
from decimal import Decimal

from .candidate_probe import isolated_candidate, workspace_candidate


def policy_checks(candidate: object) -> tuple[bool, ...]:
    return (
        candidate.POSTTRAN_JOB == "POSTTRAN",
        candidate.POSTTRAN_PROGRAM == "CBTRN02C",
        candidate.ACCOUNT_ID_WIDTH == 11,
        candidate.TRANSACTION_ID_WIDTH == 16,
        candidate.TRANSACTION_RECORD_LENGTH == 350,
        candidate.CATEGORY_BALANCE_LENGTH == 50,
        candidate.REJECT_RECORD_LENGTH == 80,
        candidate.APPROVED_STATUS == "00",
        candidate.apply_amount("100.00", "25.00", "01") == Decimal("125.00"),
        candidate.apply_amount("100.00", "25.00", "02") == Decimal("75.00"),
        candidate.should_reject(True, True, "25.00") is False,
        candidate.should_reject(False, True, "25.00") is True,
        candidate.should_reject(True, True, "0.00") is True,
    )


def main() -> int:
    path = workspace_candidate("factory/benchmarks/posttran_candidate.py", "POSTTRAN")
    with isolated_candidate(path) as candidate:
        checks = policy_checks(candidate)
    if all(checks):
        print("POSTTRAN private policy gate passed")
        return 0
    print("POSTTRAN private policy gate failed", file=sys.stderr)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
