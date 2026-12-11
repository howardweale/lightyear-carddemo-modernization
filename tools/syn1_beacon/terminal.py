"""Receipt producer and offline checks for the existing evaluator harness audit.

Inputs are records from the trusted harness/visible scorer, never agent reports.
The store returns immutable bytes by SHA-256. No filesystem scanning or provider IO.
"""
import re
from pathlib import PureWindowsPath

from tools.posttran_beacon.schema import canonical, decode, digest, fields, pin, require
from .contract import ACCOUNTING


def retained(read, sha):
    pin(sha)
    data = read(sha)
    require(type(data) is bytes and digest(data) == sha, "retained-bytes")
    return data


def record(read, sha):
    return decode(retained(read, sha))


def portable(path):
    require(type(path) is str and path.isascii() and len(path) <= 512, "member-path")
    for part in path.split("/"):
        require(re.fullmatch(r"[a-zA-Z0-9_-][a-zA-Z0-9_.-]*", part)
                and not part.endswith(".") and not PureWindowsPath(part).is_reserved(), "member-path")


def runtime_path(path):
    portable(path)
    require(path in ("app.jar", "native/cyc-bdb") or
            re.fullmatch(r"lib/[^/]+\.jar", path), "unexpected-member")


def snapshot(source, build, entries, read):
    """entries come from the scorer's complete post-build runtime inventory.

    Each row is (relative path, kind, blob SHA); the collector must lstat
    regular files, reject links/reparse points and copy privately before hashing.
    """
    retained(read, source)
    rows = []
    seen = set()
    for path, kind, sha in sorted(entries):
        runtime_path(path)
        require(path.casefold() not in seen and kind == "regular", "member-alias-or-type")
        seen.add(path.casefold())
        data = retained(read, sha)
        require(data, "empty-member")
        rows.append(dict(path=path, bytes=len(data), sha256=sha))
    require({"app.jar", "native/cyc-bdb"} <= {r["path"] for r in rows}, "runtime-incomplete")
    pin(build)
    return canonical(dict(schema="syn1-java-snapshot/1", source_archive=source, build=build,
                          entries=rows, entrypoint="java -cp app.jar:lib/* cyc.<PROGRAM>"))


def check_snapshot(read, ref, lock, study, identity):
    obj = record(read, ref)
    rows = obj["entries"]
    expected = snapshot(obj["source_archive"], obj["build"],
                        [(r["path"], "regular", r["sha256"]) for r in rows], read)
    require(expected == canonical(obj), "snapshot-readback")
    build = record(read, obj["build"])
    fields(build, ("identity", "source_archive", "recipe", "step_manifest", "image_id",
                   "java_version", "runtime_inventory", "one_target_jar", "prebuilt_removed"))
    require(build["identity"] == identity and build["source_archive"] == obj["source_archive"]
            and build["recipe"] == lock["recipe"] and build["step_manifest"] == study["step_manifest"]
            and build["runtime_inventory"] == digest(canonical(rows))
            and build["one_target_jar"] is True and build["prebuilt_removed"] is True, "scorer-build")
    for key in ("image_id", "java_version"):
        pin(build[key])
    return obj


def nonnegative(value):
    require(type(value) is int and 0 <= value < 2**63, "counter")


def balances(launch):
    require(launch in ("observed", "proven-never", "uncertain"), "launch-observation")
    return dict(allocated=1, consumed=int(launch == "observed"), released=int(launch == "proven-never"),
                held=int(launch == "uncertain"))


def operation(doc, arm):
    require(arm in ("off", "on"), "arm")
    return digest(canonical(["syn1-subscription-operation/1", digest(canonical(doc)), arm]))


def terminal(doc, study, lock, arm, reservation, audit_ref, read):
    """Deterministic serialization performed by the existing harness audit at closure."""
    pin(reservation)
    identity = dict(pair=doc["pair"], commitment=digest(canonical(doc)), arm=arm,
                    arm_definition=study["arms"][arm], operation=operation(doc, arm),
                    reservation=reservation)
    audit = record(read, audit_ref)
    fields(audit, ("schema", "identity", "harness", "run_record", "closure", "accounting",
                   "visible", "snapshot", "selection", "disposition"))
    require(audit["schema"] == "syn1-harness-audit/1" and audit["identity"] == identity
            and audit["harness"] == lock["harness"], "audit-binding")
    run = record(read, audit["run_record"])
    fields(run, ("operation", "arm_definition", "start", "end", "minutes_ceil", "tool_calls",
                 "attempts", "exit_code", "timed_out", "raw_run", "tool_findings", "model_setting", "auth_observation"))
    require(run["operation"] == identity["operation"] and run["arm_definition"] == identity["arm_definition"]
            and type(run["timed_out"]) is bool and type(run["exit_code"]) is int, "run-observation")
    for k in ("start", "end", "minutes_ceil", "tool_calls", "attempts"):
        nonnegative(run[k])
    require(doc["launch_not_before"] <= run["start"] < doc["launch_before"]
            and run["start"] <= run["end"] < doc["freeze_before"]
            and run["attempts"] >= 1, "run-window")
    for k in ("raw_run", "tool_findings", "model_setting"):
        pin(run[k])
    model = record(read, run["model_setting"])
    fields(model, ("operation", "configured", "resolved", "evidence"))
    require(model["operation"] == identity["operation"] and model["configured"] == lock["model_setting"],
            "configured-model")
    if model["resolved"] is not None:
        pin(model["resolved"])
    pin(model["evidence"])
    closure = record(read, audit["closure"])
    fields(closure, ("operation", "run_record", "permission_precheck", "agent_returned",
                     "account_cleanup_complete", "resume_state_absent", "copy_protected",
                     "allowance_closed", "cleanup_readback"))
    require(closure["operation"] == identity["operation"] and closure["run_record"] == audit["run_record"]
            and all(closure[k] is True for k in ("permission_precheck", "agent_returned",
                "account_cleanup_complete", "resume_state_absent", "copy_protected",
                "allowance_closed")), "local-session-closure")
    cleanup = record(read, closure["cleanup_readback"])
    fields(cleanup, ("operation", "basis", "account_processes_remaining", "session_files_remaining",
                     "private_copy_permission_checked", "cleanup_exit", "evidence"))
    require(cleanup["operation"] == identity["operation"] and cleanup["basis"] == "post-cleanup-readback"
            and all(type(cleanup[k]) is int and cleanup[k] == 0 for k in
                    ("account_processes_remaining", "session_files_remaining", "cleanup_exit"))
            and cleanup["private_copy_permission_checked"] is True, "cleanup-evidence")
    pin(cleanup["evidence"])
    login = record(read, run["auth_observation"])
    fields(login, ("operation", "auth_readback", "session_evidence"))
    require(login["operation"] == identity["operation"] and login["auth_readback"] ==
            record(read, lock["route"])["auth_readback"], "session-authentication")
    pin(login["session_evidence"])
    acct = record(read, audit["accounting"])
    fields(acct, ("operation", "policy", "run_record", "route", "balance", "billed_usd",
                  "reported_usage"))
    require(acct["operation"] == identity["operation"] and acct["policy"] == ACCOUNTING
            and acct["route"] == lock["route"] and acct["run_record"] == audit["run_record"]
            and acct["billed_usd"] is None
            and canonical(acct["balance"]) == canonical(balances("observed")), "subscription-accounting")
    usage = acct["reported_usage"]
    require(isinstance(usage, dict) and set(usage) <= {"subagent_result_tokens", "final_event_turns",
            "final_event_input_tokens", "final_event_output_tokens"}, "usage-fields")
    for name, counter in usage.items():
        fields(counter, ("value", "source"))
        nonnegative(counter["value"])
        pin(counter["source"])
        counters = record(read, counter["source"])
        require(counters["operation"] == identity["operation"] and
                canonical(counters["reported"].get(name)) == canonical(counter["value"]) and
                counters["basis"] == ("subagent-results" if name == "subagent_result_tokens" else "transcript-final"),
                "usage-source")
    selection = record(read, audit["selection"])
    fields(selection, ("operation", "attempt", "lineage", "source_archive"))
    require(selection["operation"] == identity["operation"] and type(selection["attempt"]) is int
            and 1 <= selection["attempt"] <= run["attempts"], "selected-attempt")
    pin(selection["lineage"])
    retained(read, selection["source_archive"])
    disposition = audit["disposition"]
    require(disposition in ("selected", "visible-fail"), "disposition")
    visible = record(read, audit["visible"])
    fields(visible, ("identity", "harness", "visible_policy", "source_archive", "snapshot",
                     "selection", "result", "disposition"))
    require(visible["identity"] == identity and visible["harness"] == lock["harness"]
            and visible["visible_policy"] == lock["visible_policy"] and visible["selection"] == audit["selection"]
            and visible["source_archive"] == selection["source_archive"]
            and visible["snapshot"] == audit["snapshot"] and visible["disposition"] == disposition,
            "visible-binding")
    pin(visible["result"])
    if audit["snapshot"] is None:
        require(disposition == "visible-fail", "absent-artifact")
    else:
        manifest = check_snapshot(read, audit["snapshot"], lock, study, identity)
        require(visible["source_archive"] == manifest["source_archive"], "visible-source")
    return canonical(dict(schema="syn1-harness-terminal/1", **identity, audit=audit_ref,
                          disposition=disposition, translation=audit["snapshot"], visible=audit["visible"],
                          closure=audit["closure"], accounting=audit["accounting"]))
