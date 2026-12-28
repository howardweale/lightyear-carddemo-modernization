"""Fail when a change makes a Python file worse.

Each changed file is checked before and after the change with the same Ruff rules.
A file may keep the findings it had, but may not gain one. A new file starts clean,
except for findings that moved out of other files in the same change. Comments that
silence Ruff are ignored, so they cannot hide a new finding. Some rules only warn.
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
import tempfile
from collections import Counter
from collections.abc import Callable, Iterable
from dataclasses import dataclass, field
from pathlib import Path


RUFF_VERSION = "0.17.8"
RULES = (
    "B",        # likely bugs
    "C901",     # more than 10 paths through one function
    "E401",     # several imports on one line
    "E7",       # several statements on one line, unclear comparisons and names
    "E9",       # files that cannot be read or parsed
    "F",        # unused or undefined names
    "PLR0915",  # more than 50 statements in one function
)
# These warn and do not fail. They need judgement or a larger change to fix.
WARN_ONLY = {"B023", "B905", "C901", "PLR0915"}
# Stored attempts of the blind translation pilot. They are evidence and never edited.
EXCLUDED = ("factory/big-iron-inn/candidates",)
# Planted in every run. If Ruff misses it, the check has not worked.
CONTROL = "planted_control.py"
CONTROL_SOURCE = "import os; value = 1  # noqa\n"
CONTROL_RULES = {"E702", "F401"}


@dataclass
class Findings:
    """Findings of one file: how many of each rule, and on which lines."""

    counts: Counter[str] = field(default_factory=Counter)
    lines: dict[str, list[int]] = field(default_factory=dict)


Lint = Callable[[str, Iterable[str]], dict[str, Findings]]


def git(*arguments: str) -> bytes:
    return subprocess.run(["git", *arguments], check=True, stdout=subprocess.PIPE).stdout


def changed_files(base: str, head: str) -> list[tuple[str | None, str | None]]:
    """Return (path before, path after). A new file has no before, a deleted one no after."""
    parts = git("diff", "--name-status", "-z", "-M", base, head, "--", "*.py").decode("utf-8").split("\0")
    pairs: list[tuple[str | None, str | None]] = []
    fields = iter(parts[:-1])
    for status in fields:
        before = next(fields)
        if status[0] == "R":
            pairs.append((before, next(fields)))
        elif status[0] == "A":
            pairs.append((None, before))
        elif status[0] == "D":
            pairs.append((before, None))
        else:
            pairs.append((before, before))
    return [pair for pair in pairs if not any(path and path.startswith(EXCLUDED) for path in pair)]


def ruff(revision: str, paths: Iterable[str]) -> dict[str, Findings]:
    """Check the committed bytes of the named files. Nothing from the change is run."""
    found = {path: Findings() for path in paths}
    with tempfile.TemporaryDirectory() as folder:
        root = Path(folder).resolve()
        for path in found:
            target = root / path
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(git("show", f"{revision}:{path}"))
        (root / CONTROL).write_text(CONTROL_SOURCE, encoding="utf-8")
        result = subprocess.run(
            [
                sys.executable, "-m", "ruff", "check", "--isolated", "--no-cache", "--ignore-noqa",
                "--no-respect-gitignore", "--config", "exclude=[]", "--target-version", "py311",
                "--select", ",".join(RULES), "--output-format", "json", "--exit-zero", ".",
            ],
            cwd=root, check=True, stdout=subprocess.PIPE,
        )
        control = set()
        for item in json.loads(result.stdout):
            path = Path(item["filename"]).resolve().relative_to(root).as_posix()
            rule = item["code"] or "syntax"
            if path == CONTROL:
                control.add(rule)
                continue
            found[path].counts[rule] += 1
            found[path].lines.setdefault(rule, []).append(item["location"]["row"])
    if control != CONTROL_RULES:
        raise RuntimeError("Ruff did not report the planted control exactly")
    return found


def problems(base: str, head: str, lint: Lint = ruff) -> list[tuple[str, str, int, int, list[int]]]:
    """List (path, rule, allowed, found, lines) for every count that went up."""
    pairs = changed_files(base, head)
    old = lint(base, [before for before, _ in pairs if before])
    new = lint(head, [after for _, after in pairs if after])
    moved: Counter[str] = Counter()
    worse = []
    # Files that already existed come first, so that their removed findings are known.
    for before, after in sorted(pairs, key=lambda pair: (pair[0] is None, pair[1] or "")):
        earlier = old[before].counts if before else Counter()
        later = new[after] if after else Findings()
        for rule in sorted({*earlier, *later.counts}):
            allowed, count = earlier[rule], later.counts[rule]
            if before is None:
                allowed = min(count, moved[rule])
                moved[rule] -= allowed
            elif count < allowed:
                moved[rule] += allowed - count
            if count > allowed:
                worse.append((after or "", rule, allowed, count, later.lines[rule]))
    return worse


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", required=True)
    parser.add_argument("--head", required=True)
    options = parser.parse_args()
    version = subprocess.run([sys.executable, "-m", "ruff", "--version"], check=True, capture_output=True, text=True)
    if version.stdout.split() != ["ruff", RUFF_VERSION]:
        raise RuntimeError(f"Ruff {RUFF_VERSION} is required")
    worse = problems(options.base, options.head)
    for path, rule, allowed, count, lines in worse:
        where = ", ".join(map(str, lines[:20])) + (" and more" if len(lines) > 20 else "")
        level = "warning" if rule in WARN_ONLY else "error"
        print(f"::{level} file={path},line={lines[0]}::{rule}: {count} found, {allowed} allowed. Lines {where}")
    if worse:
        print("Explain a rule with: ruff rule <name>")
    failed = any(rule not in WARN_ONLY for _, rule, *_ in worse)
    print("A changed Python file got worse." if failed else "No changed Python file failed the check.")
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
