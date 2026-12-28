"""Offline reports for the settlement matrix. No imports from builders or Control Tower."""
import argparse
from html import escape
import json
from pathlib import Path
import re
import sys

from lightyear_common.settlement import check, digest
from .settlement_io import read_bounded, strict_json
from .settlement_matrix import audit, preview
from .settlement_scenarios import ERRORS, freeze


def _detail(cell):
    findings = [f"Step {d['step']} {d['entry']} ({d['phase']}) — {d['field']}"
                for d in cell["differences"]]
    findings.extend(f'Against frozen original at step {d["step"]} in {d["field"]}'
                    for d in cell["reference_differences"])
    if cell["gaps"] and cell["receipt_verdict"]:
        findings.insert(0, f'Receipt alone was {cell["receipt_verdict"]}')
    if cell["diagnostic_steps"]:
        findings.append(f'Unverified observations for {cell["diagnostic_steps"]} steps')
        findings.extend(f'Unverified difference at step {d["step"]} in {d["field"]}'
                        for d in cell["unverified_differences"])
    return ". ".join(cell["gaps"] + findings) or "All recorded fields match"


def render(report):
    """Render the projection from audit, never the supplied evidence or labels."""
    parts = ["""<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'">
<title>Prism settlement comparison</title>
<style>
body{font:16px/1.5 system-ui;color:#183849;margin:3vw auto;padding:1em;max-width:68em}
h1{font-family:Georgia,serif}header{border-top:5px solid #087460}table{width:100%;border-collapse:collapse}
td,th{border-bottom:1px solid #b5c6cd;text-align:left;padding:.55em;vertical-align:top}
thead{color:white;background:#183849}code,td{overflow-wrap:anywhere}section{overflow:auto}
b{color:#7d3109}.ok{color:#05604d}p{max-width:75ch}
@media print{tr,h2{break-inside:avoid}h2{break-after:avoid}thead{color:black;background:white}}
</style><body><header><h1>Prism settlement comparison</h1>
<p>Scope · Synthetic settlement. The comparison covers replies, commit and acknowledgment
indicators and observed ledger images in serial journeys. Concurrent traffic, external transfers,
actual host termination and native deployment are outside this profile.</p>
<p>Replay checks the retained records without rerunning either program. This diagnostic
cannot authorize release.</p></header>"""]
    for item in report["builders"]:
        status = item["verdict"]
        headline = {"equivalent": "All recorded fields match", "divergent": "Differences found",
                    "indeterminate": "Evidence incomplete"}[status]
        color = "ok" if status == "equivalent" else "warn"
        parts.append(f'<section><h2>Replacement {item["builder"]} · <b class="{color}">{headline}</b></h2>')
        parts.append(f'<p>Of {item["expected_cases"]} cases, {item["matched_cases"]} match, '
                     f'{item["divergent_cases"]} differ and {item["cases_with_gaps"]} have gaps. '
                     f'{item["checked_steps"]} of {item["expected_steps"]} steps replayed. '
                     f'{item["differences"]} replayed field differences, including repeated effects. '
                     f'{item["reference_differences"]} differences against the frozen original in cases with legacy drift. '
                     f'{item["incomplete_with_unverified_differences"]} incomplete cases '
                     'have additional unverified differences.</p>')
        parts.append(f'<p>Artifact <code>{escape(item["candidate_sha256"])}</code></p>')
        parts.append("<table><thead><tr><th>Case</th><th>Assessment</th><th>Evidence and differences</th>"
                     "</tr></thead><tbody>")
        for cell in item["cases"]:
            parts.append(f'<tr><td>{escape(cell["case"])}</td><td>{escape(cell["verdict"])}</td>'
                         f'<td>{escape(_detail(cell))}</td></tr>')
        parts.append("</tbody></table></section>")
    parts.append("<p>Before and after indicate the interruption relative to commit. "
                 "Retry repeats the interrupted command. A case can replay successfully and still "
                 "lack an independent control. Check all gaps before drawing conclusions.</p>")
    for field in ("profile", "legacy_sha256", "configuration_sha256",
                  "contract_sha256", "reference_sha256", "inventory_sha256"):
        parts.append(f'<p>{field}<br><code>{escape(report[field])}</code></p>')
    return "\n".join(parts) + "</body></html>"


def _load(path):
    raw = read_bounded(path).decode("utf-8")
    depth = 0
    quoted = escaped = False
    for char in raw:
        if escaped:
            escaped = False
        elif quoted and char == "\\":
            escaped = True
        elif char == '"':
            quoted = not quoted
        elif not quoted and char in "[{":
            depth += 1
            check(depth <= 16)
        elif not quoted and char in "]}":
            depth -= 1
            check(depth >= 0)
    document = strict_json(raw)
    _scalar_limits(document)
    return document


def _scalar_limits(value):
    if isinstance(value, dict):
        for key, val in value.items():
            _scalar_limits(key)
            _scalar_limits(val)
    elif isinstance(value, list):
        for val in value:
            _scalar_limits(val)
    elif isinstance(value, str):
        check(len(value.encode("utf-8")) <= 1024)
    elif type(value) is int:
        check(-(2**63) <= value < 2**63)
    else:
        check(value is None or type(value) is bool)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    commands = parser.add_subparsers(dest="mode", required=True)
    prepare = commands.add_parser("freeze", allow_abbrev=False, help="Expand seed into a fixed schedule")
    prepare.add_argument("seed", type=Path)
    develop = commands.add_parser("preview", allow_abbrev=False, help="Unsigned, one-case development comparison")
    develop.add_argument("records", type=Path)
    review = commands.add_parser("audit", allow_abbrev=False, help="Reproduce individually signed receipts")
    for arg in ("contract", "reference", "inventory", "evidence", "judge_public", "observer_public"):
        review.add_argument(arg, type=Path)
    review.add_argument("contract_sha256", help="Independent pre-capture contract digest")
    review.add_argument("reference_sha256", help="Legacy reference digest held before comparison")
    review.add_argument("inventory_sha256", help="Independent post-capture inventory digest")
    review.add_argument("--html", action="store_true")
    args = parser.parse_args(argv)
    try:
        if args.mode == "freeze":
            seed = _load(args.seed)
            check(set(seed) == {"common", "builders", "seed"})
            result = freeze(**seed)
            print("Contract SHA-256 " + digest(result), file=sys.stderr)
            code = 0
        elif args.mode == "preview":
            data = _load(args.records)
            check(set(data) == {"plan", "legacy", "replacement"})
            result = preview(**data)
            code = {"equivalent": 0, "divergent": 1, "indeterminate": 2}[result["verdict"]]
        else:
            from cryptography.exceptions import UnsupportedAlgorithm
            check(re.fullmatch("[0-9a-f]{64}", args.contract_sha256))
            check(re.fullmatch("[0-9a-f]{64}", args.reference_sha256))
            check(re.fullmatch("[0-9a-f]{64}", args.inventory_sha256))
            inventory = _load(args.inventory)
            check(digest(inventory) == args.inventory_sha256)
            try:
                result = audit(_load(args.contract), args.contract_sha256, inventory, args.inventory_sha256,
                               _load(args.evidence), read_bounded(args.judge_public, 65536),
                               read_bounded(args.observer_public, 65536),
                               reference=_load(args.reference), reference_pin=args.reference_sha256)
            except UnsupportedAlgorithm:
                raise ValueError("Unsupported trust input") from None
            code = max({"equivalent": 0, "divergent": 1, "indeterminate": 2}[item["verdict"]]
                       for item in result["builders"])
        text = (render(result) if args.mode == "audit" and args.html
                else json.dumps(result, sort_keys=True, allow_nan=False))
    except (OSError, *ERRORS):
        print("Comparison refused. Check the contract, evidence and trust inputs.", file=sys.stderr)
        return 2
    sys.stdout.buffer.write((text + "\n").encode("utf-8"))
    return code


if __name__ == "__main__":
    raise SystemExit(main())
