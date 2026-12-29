"""Pure rule checking and existing judge-key receipts; no authority.

Replay may also run an earlier version of this code, never a candidate or a model.
"""
from collections import Counter
from dataclasses import dataclass
from hashlib import sha256
from io import BytesIO
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from types import MappingProxyType
from zipfile import ZipFile
from lightyear_control_tower.decisions import canonical, digest, verify_envelope
from . import EVALUATOR_VERSION
from .language import RuleError, require, check_form, pic_type

KINDS = {"calculation", "decision", "validation", "data-contract", "control-flow", "side-effect"}


def rules_from_mappings(manifests):
    rows = []
    for manifest in manifests:
        for workload in manifest["workloads"]:
            for original in workload["rules"]:
                row = dict(original)
                for name, value in dict(schema="lightyear-business-rule/1", workload=workload["id"], kind="decision", inputs=[], outputs=[], executable=None,
                        provenance="source-observed" if row.get("confidence") == "observed" else "asserted", legacy_behaviour=None, decision_ref=None).items():
                    row.setdefault(name, value)
                rows.append(row)
    rows.sort(key=lambda r: r["id"])
    validate_rules(rows)
    return rows


def validate_rules(rules, node_ids=None):
    require(isinstance(rules, list) and 0 < len(rules) <= 10000, "rule-set-bound")
    require(all(isinstance(r, dict) and isinstance(r.get("id"), str) for r in rules), "rule-shape")
    require(len({r["id"] for r in rules}) == len(rules), "duplicate-rule-id")
    for rule in rules:
        require(rule.get("schema") == "lightyear-business-rule/1" and rule["id"].startswith("rule:"), "rule-schema")
        require(isinstance(rule.get("workload"), str) and rule["workload"].startswith("workload:"), "rule-workload")
        require(isinstance(rule.get("statement"), str) and 0 < len(rule["statement"]) < 300, "rule-statement")
        require(rule.get("kind") in KINDS and rule.get("provenance") in {"source-observed", "asserted", "model-proposed"}, "rule-kind-or-provenance")
        require(rule.get("legacy_behaviour") in {None, "faithful", "defect-candidate"}, "legacy-behaviour")
        for name in ("inputs", "outputs"):
            require(isinstance(rule.get(name), list) and all(isinstance(n, str) for n in rule[name]), "rule-node-list")
            if node_ids is not None:
                require(set(rule[name]) <= set(node_ids), "rule-node-unresolved")
        for anchor in rule.get("derived_from", []):
            require(type(anchor["line_start"]) is int and type(anchor.get("line_end", anchor["line_start"])) is int and 0 < anchor["line_start"] <= anchor.get("line_end", anchor["line_start"]), "source-lines")
        require(isinstance(rule.get("bindings", {}), dict), "rule-bindings")
        for binding in rule.get("bindings", {}).values():
            require(isinstance(binding, dict) and isinstance(binding.get("node"), str), "binding-shape")
            require(binding["node"] in rule["inputs"] + rule["outputs"], "unbound-field")
            if "pic" in binding.get("type", {}):
                pic_type(binding["type"]["pic"])
                if isinstance(node_ids, dict):
                    node = node_ids[binding["node"]]
                    require(pic_type(node["properties"].get("picture", "")) == pic_type(binding["type"]["pic"]), "binding-pic-mismatch")
        require(rule.get("executable") is None or isinstance(rule["executable"], dict), "executable-shape")


def check(rules, records, *, visibility="private"):
    validate_rules(rules)
    require(visibility in {"public-development", "private"}, "records-visibility")
    require(isinstance(records, list) and len(records) <= 100000, "record-set-bound")
    require(all(isinstance(r, dict) and set(r) <= {"key", "input", "output", "meta"} and "key" in r and isinstance(r["key"], str) and len(r["key"]) <= 256 for r in records), "record-shape")
    require(len({r["key"] for r in records}) == len(records), "duplicate-record-key")
    require(len(canonical(records)) <= 128*1024*1024, "records-byte-bound")
    results = []
    for rule in sorted(rules, key=lambda r: r["id"]):
        row = dict(id=rule["id"], status="untested", applicable_count=0, agree_count=0,
                   disagree_count=0, indeterminate_count=0, first_disagreement=None, reasons=[])
        if rule["executable"] is None:
            row["reasons"] = ["no executable form"]
        else:
            for i, record in enumerate(records):
                context = {**record, "previous": records[i-1] if i else {}, "next": records[i+1] if i+1 < len(records) else {},
                           "position": {"first": i == 0, "last": i+1 == len(records), "index": i}}
                try:
                    result = check_form(rule["executable"], context, rule.get("bindings", {}))
                except (RuleError, KeyError, TypeError, ZeroDivisionError) as exc:
                    row["indeterminate_count"] += 1
                    row["reasons"].append(str(exc) if isinstance(exc, RuleError) else "malformed-or-missing-input")
                    continue
                if result is None:
                    continue
                row["applicable_count"] += 1
                row["agree_count" if result else "disagree_count"] += 1
                if result is False and row["first_disagreement"] is None:
                    detail = dict(record_key=record["key"], fields=rule["outputs"])
                    row["first_disagreement"] = detail if visibility == "public-development" else {"sha256": digest(detail)}
            row["status"] = ("contradicted" if row["disagree_count"] else "indeterminate" if row["indeterminate_count"]
                             else "verified" if row["applicable_count"] else "untested")
        row["reasons"] = sorted(set(row["reasons"]))
        from .strength import diversity, assess
        counts, error = diversity(rule, records)
        strength, reason = assess(row["status"], counts, error=error)
        row.update(output_diversity=counts, evidence_strength=strength, evidence_strength_reason=reason)
        results.append(row)
    return dict(schema="lightyear-rule-verdict/2", evaluator_version=EVALUATOR_VERSION, rule_set_sha256=digest(rules), records_sha256=digest(records),
                visibility=visibility, record_count=len(records), rules=results, status_counts=dict(sorted(Counter(r["status"] for r in results).items())),
                model_calls=0, limitation="Statuses describe only these captured records; no mainframe equivalence claim.")


ROOT = Path(__file__).resolve().parents[2]
PACKAGE = Path("src/lightyear_business_rules")
MAIN = "refs/remotes/origin/main"
GIT_SECONDS = 120
RUN_SECONDS = 600

# A receipt stores a fingerprint of its evaluator but no commit. RECORDED maps each
# fingerprint used by a stored receipt to a commit on main, so the evaluator can be
# edited without keeping another copy of the old code beside it.
FIRST_FILES = ("__init__.py", "engine.py", "language.py")
FILES = (*FIRST_FILES, "strength.py")
FIRST = "eabd0343505d3a150d3ebe8de729084e2b1f787799816c0f5df44f44e84b00fb"
SECOND = "b06ad93c8f5abbacbd0f2068b6bd9d5810936210de29f0dbd03bf31f7ad652ea"
THIRD = "5898d37cfce225f822ba0ff30ea13c906975db9ecec013c73bc95855853f28eb"


@dataclass(frozen=True)
class Evaluator:
    """Where to find the code behind a fingerprint.

    ``superseded`` means today's evaluator is meant to answer differently. When it
    is false, today's evaluator must still give the same answers.
    """

    commit: str
    files: tuple[str, ...]
    superseded: bool


RECORDED = MappingProxyType({
    FIRST: Evaluator("46b94ba15c3e9e4cea7186e63b69aa924f4528aa", FIRST_FILES, superseded=True),
    SECOND: Evaluator("dcec1b1d5427cdacd62dc01e4f0b1b258f17226b", FILES, superseded=True),
    THIRD: Evaluator("c56b17488663e97a0f229083d65db221718cc9e9", FILES, superseded=False),
})

# Runs in a separate process, with only the recorded commit's own source to import.
RUNNER = """
import json, sys
from pathlib import Path
source = Path(sys.argv[1]).resolve()
sys.path.insert(0, str(source))
from lightyear_business_rules import engine
asked = json.load(sys.stdin)
signed, key = asked["signed"], asked["public_key"].encode("ascii")
if "original_receipt" in signed:
    answers = engine.assessment_body(signed["original_receipt"], signed["mutation_assessment"], key)
else:
    answers = {**engine.check(asked["rules"], asked["records"], visibility=signed["visibility"]),
               "evaluator_sha256": engine.implementation_hash()}
for name, module in list(sys.modules.items()):
    if name.startswith(("lightyear_", "carddemo_")) and not Path(module.__file__).resolve().is_relative_to(source):
        raise SystemExit("code from outside the recorded commit was loaded")
json.dump(answers, sys.stdout)
"""

# Only for a download without Git history: the older evaluators kept in this folder.
KEPT_COPIES = MappingProxyType({
    FIRST: {"engine.py": "engine_v1.py"},
    SECOND: {"engine.py": "engine_v2.py", "strength.py": "strength_v2.py"},
})


def code_fingerprint(folder, files=FILES, copies=MappingProxyType({})):
    """Hash the evaluator files in a folder; ``copies`` names a kept copy to read instead."""
    # Git may write CRLF on Windows; line endings do not alter Python semantics.
    return digest({name: sha256((folder / copies.get(name, name)).read_bytes().replace(b"\r\n", b"\n")).hexdigest()
                   for name in files})


def implementation_hash():
    """Fingerprint the evaluator code that is running now."""
    return code_fingerprint(Path(__file__).parent)


def issue(rules, records, signer, *, visibility="private"):
    return signer.sign({**check(rules, records, visibility=visibility), "evaluator_sha256": implementation_hash()})


def replay(receipt, rules, records, public_key):
    """Check a signed receipt by working out its answers again.

    The code that issued the receipt must give exactly the signed answers. If that
    code has since been edited, it is read from Git history, and today's evaluator
    must agree too unless the older one is marked as superseded.
    """
    require(verify_envelope(receipt, public_key), "invalid-rule-signature")
    assessed = "original_receipt" in receipt
    if assessed:
        require("original_receipt" not in receipt["original_receipt"], "nested-assessment")
        replay(receipt["original_receipt"], rules, records, public_key)
    signed = {k:v for k,v in receipt.items() if k not in {"signature", "content_sha256"}}
    mismatch = "assessment-replay-mismatch" if assessed else "rule-replay-mismatch"
    question = (signed, rules, records, public_key)
    fingerprint = signed.get("evaluator_sha256")
    if fingerprint == implementation_hash():
        source = "current"
        require(signed == current_answers(*question), mismatch)
    elif has_history():
        evaluator = recorded_evaluator(fingerprint)
        source = evaluator.commit
        require(signed == recorded_answers(*question), mismatch)
        if not evaluator.superseded:
            today = {**current_answers(*question), "evaluator_sha256": fingerprint}
            require(signed == today, "evaluator-answers-changed")
    else:
        source = "kept-copy"
        require(signed == kept_copy_answers(*question), mismatch)
    return dict(status="passed", receipt_sha256=receipt["content_sha256"], rules=len(rules), model_calls=0, evaluator=source)


def current_answers(signed, rules, records, public_key):
    """Work out with today's evaluator what a receipt with this content should say."""
    if "original_receipt" in signed:
        return assessment_body(signed["original_receipt"], signed["mutation_assessment"], public_key)
    return {**check(rules, records, visibility=signed["visibility"]), "evaluator_sha256": implementation_hash()}


def recorded_evaluator(fingerprint):
    """Return the recorded evaluator for a fingerprint, or refuse an unknown one."""
    require(fingerprint in RECORDED, "evaluator-not-recorded")
    return RECORDED[fingerprint]


def has_history():
    """Say whether this source is a Git checkout, as opposed to a plain download."""
    return (ROOT / ".git").exists()


def recorded_answers(signed, rules, records, public_key):
    """Return what the recorded commit's own code answers for a receipt's content.

    Missing history is a failure. So is a commit that is not on ``main`` or whose
    code does not have the fingerprint in the receipt.
    """
    fingerprint = signed.get("evaluator_sha256")
    evaluator = recorded_evaluator(fingerprint)
    on_main = _git("merge-base", "--is-ancestor", evaluator.commit, MAIN)
    require(on_main.returncode in {0, 1}, "evaluator-history-missing")
    require(on_main.returncode == 0, "evaluator-commit-not-on-main")
    archive = _git("archive", "-0", "--format=zip", evaluator.commit, "src")
    require(archive.returncode == 0, "evaluator-history-missing")
    with tempfile.TemporaryDirectory() as folder:
        with ZipFile(BytesIO(archive.stdout)) as source:
            source.extractall(folder)
        require(code_fingerprint(Path(folder) / PACKAGE, evaluator.files) == fingerprint, "evaluator-code-mismatch")
        return _run(Path(folder), dict(signed=signed, rules=rules, records=records,
                                       public_key=public_key.decode("ascii")))


def _git(*arguments):
    """Run one Git command on this checkout, ignoring any Git settings in the environment."""
    environment = {name: value for name, value in os.environ.items() if not name.startswith("GIT_")}
    try:
        return subprocess.run(["git", "--no-replace-objects", "-C", str(ROOT), *arguments], env=environment,
                              stdin=subprocess.DEVNULL, capture_output=True, timeout=GIT_SECONDS, check=False)
    except (OSError, subprocess.TimeoutExpired) as error:
        raise RuleError("evaluator-history-missing") from error


def _run(folder, asked):
    """Ask the extracted code for its answers. Its error text may hold record values, so it is not shown."""
    environment = {name: value for name, value in os.environ.items() if not name.startswith("PYTHON")}
    try:
        finished = subprocess.run([sys.executable, "-P", "-B", "-c", RUNNER, str(folder / "src")], env=environment,
                                  cwd=folder, input=json.dumps(asked).encode("ascii"), capture_output=True,
                                  timeout=RUN_SECONDS, check=False)
    except subprocess.TimeoutExpired:
        raise RuleError("evaluator-run-timed-out") from None
    require(finished.returncode == 0, "evaluator-run-failed")
    return json.loads(finished.stdout)


def kept_copy_answers(signed, rules, records, public_key):
    """Work out the answers with a copy kept in this folder, if it still matches the receipt."""
    fingerprint = signed.get("evaluator_sha256")
    require(fingerprint in KEPT_COPIES, "evaluator-history-missing")
    files = recorded_evaluator(fingerprint).files
    kept = code_fingerprint(Path(__file__).parent, files, KEPT_COPIES[fingerprint])
    require(kept == fingerprint, "evaluator-history-missing")
    if "original_receipt" in signed:
        return assessment_body(signed["original_receipt"], signed["mutation_assessment"], public_key)
    if fingerprint == FIRST:
        from .engine_v1 import check as kept_check
    else:
        from .engine_v2 import check as kept_check
    return {**kept_check(rules, records, visibility=signed["visibility"]), "evaluator_sha256": fingerprint}


def assessment_body(original, report, public_key):
    from .strength import assess
    if original.get("evaluator_sha256") == SECOND:
        from .strength_v2 import assess
    require(verify_envelope(original, public_key) and verify_envelope(report, public_key), "assessment-signature")
    require(report.get("schema") == "lightyear-rule-mutations/2" and report["receipt_sha256"] == original["content_sha256"]
            and report["rule_set_sha256"] == original["rule_set_sha256"], "assessment-binding")
    by_id = {r["id"]: r for r in report["rules"]}
    require(len(by_id) == len(report["rules"]) and set(by_id) == {r["id"] for r in original["rules"]}, "assessment-rule-set")
    rows = []
    for row in original["rules"]:
        strength, reason = assess(row["status"], row.get("output_diversity", {}), by_id[row["id"]])
        rows.append({**row, "evidence_strength": strength, "evidence_strength_reason": reason})
    return {**{k:v for k,v in original.items() if k not in {"signature", "content_sha256"}},
            "rules": rows, "original_receipt": original, "mutation_assessment": report}


def issue_assessment(original, report, signer):
    return signer.sign(assessment_body(original, report, signer.public))
