"""Deterministic, supplier-neutral settlement verification in the judge account."""
from copy import deepcopy
import re

from lightyear_common.settlement import capture, check, digest, label, validate
from lightyear_control_tower.decisions import verify_envelope


def compare(plan, legacy, replacement):
    """No normalization. An invalid capture cannot earn a verdict of equivalence."""
    try:
        validate(plan, legacy)
        validate(plan, replacement)
    except (KeyError, TypeError, ValueError, AttributeError, OverflowError):
        return {"verdict": "indeterminate", "differences": [], "steps": 0}
    differences = []
    for i, (left, right) in enumerate(zip(legacy, replacement)):
        for section in ("input", "before", "state", "reply", "ack", "commit"):
            if isinstance(left[section], dict):
                for field, value in left[section].items():
                    if value != right[section][field]:
                        differences.append([i, section, field])
            elif left[section] != right[section]:
                differences.append([i, section])
    return {"verdict": "divergent" if differences else "equivalent",
            "differences": differences, "steps": len(legacy)}


def qualify():
    """Known-answer calibration. A lost acknowledgement never supplies a reply."""
    initial = dict(merchant="cal", balance=0, frozen=0, paid=0, fee=0,
                   revision=0, checkpoint=0, receipt="empty")
    written = dict(initial, balance=100, revision=1, receipt="p")
    post = dict(entry="online", id="p", amount=100, cut="after")
    retry = dict(post, cut="none")
    plan = dict(initial=initial, steps=[post, retry])
    good = [dict(input=post, before=initial, commit=True, ack=False, reply=None, state=written),
            dict(input=retry, before=written, commit=True, ack=True,
                 reply=dict(status="replay", writer="none", fee=0, sent=0), state=written)]
    outcomes = {}
    for name, section, key, wrong in (("clean", "", "", 0), ("writer", "reply", "writer", "post"),
                                      ("cent", "reply", "fee", 1), ("duplicate", "state", "balance", 200),
                                      ("missing", "", "", 0)):
        trial = deepcopy(good)
        if section:
            trial[-1][section] = dict(trial[-1][section], **{key: wrong})
        if name == "missing":
            del trial[-1]["state"]
        result = compare(plan, good, trial)
        expected = {"clean": "equivalent", "missing": "indeterminate"}.get(name, "divergent")
        check(result["verdict"] == expected and
              result["differences"] == ([[1, section, key]] if section else []))
        outcomes[name] = expected
    return digest(outcomes)


def decision(bindings, record):
    check(set(bindings) == {"scope", "source", "configuration", "candidate", "challenge"}
          and label(bindings["scope"]) and re.fullmatch("[a-f0-9]{40}", bindings["source"])
          and all(re.fullmatch("[a-f0-9]{64}", bindings[k])
                  for k in ("configuration", "candidate", "challenge")))
    check(set(record) == {"plan", "legacy", "replacement"}
          and bindings["challenge"] == digest(record["plan"]))
    result = compare(**record)
    return {"schema": "prism-settlement/1", "bindings": bindings, "controls": qualify(),
            "record_sha256": digest(record), **result}


def verify(bindings, plan, legacy_host, replacement_host, signer):
    """Hosts are operator-controlled isolated adapters, never candidate callbacks."""
    qualify()
    check(legacy_host is not replacement_host and bindings["challenge"] == digest(plan)
          and legacy_host.revision == bindings["source"]
          and replacement_host.revision == bindings["candidate"]
          and legacy_host.configuration == replacement_host.configuration == bindings["configuration"])
    record = {"plan": deepcopy(plan)}
    for side, host in (("legacy", legacy_host), ("replacement", replacement_host)):
        try:
            record[side] = capture(deepcopy(plan), host)
        except (LookupError, OSError, TypeError, ValueError, RuntimeError):
            record[side] = None
    return {"record": record, "receipt": signer.sign(decision(bindings, record))}


def replay(bundle, bindings, public_key):
    """Audit from the retained record and independently pinned identity and inputs."""
    check(set(bundle) == {"record", "receipt"} and verify_envelope(bundle["receipt"], public_key))
    receipt = bundle["receipt"]
    body = {k: v for k, v in receipt.items() if k not in ("content_sha256", "signature")}
    check(digest(body) == digest(decision(bindings, bundle["record"])))
    return body


if __name__ == "__main__":
    import argparse
    import json
    from pathlib import Path
    from lightyear_control_tower.requests import read_json

    parser = argparse.ArgumentParser(description="Offline Prism settlement replay")
    for name in ("bundle", "bindings", "trusted_public_key"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(replay(read_json(args.bundle), read_json(args.bindings),
                            args.trusted_public_key.read_bytes()), sort_keys=True))
