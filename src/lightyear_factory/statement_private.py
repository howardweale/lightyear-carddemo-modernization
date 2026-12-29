from __future__ import annotations

import sys

from .candidate_probe import isolated_candidate, workspace_candidate


def policy_checks(candidate: object) -> tuple[bool, ...]:
    return (
        candidate.STATEMENT_JOB == "CREASTMT",
        candidate.STATEMENT_PROGRAM == "CBSTM03A",
        candidate.STATEMENT_RECORD_LENGTH == 80,
        candidate.ACCOUNT_ID_WIDTH == 11,
        candidate.TRANSACTION_ID_WIDTH == 16,
        candidate.HTML_OUTPUT_ENABLED is True,
        candidate.SORT_BEFORE_RENDER is True,
        candidate.statement_key("123", "2026-08") == "00000000123:2026-08",
        candidate.should_render(True, True) is True,
        candidate.should_render(True, False) is False,
    )


def main() -> int:
    path = workspace_candidate("factory/benchmarks/statement_candidate.py", "Statement")
    with isolated_candidate(path) as candidate:
        checks = policy_checks(candidate)
    if all(checks):
        print("CREASTMT private policy gate passed")
        return 0
    print("CREASTMT private policy gate failed", file=sys.stderr)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
