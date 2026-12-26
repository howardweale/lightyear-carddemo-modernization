"""Deterministic, supplier-neutral settlement verification in the judge account."""
from copy import deepcopy
from hashlib import sha256
import re

from lightyear_common.settlement import capture, check, digest, label, validate
from lightyear_common.settlement_proof import separate, signed, witness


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
                # The receipt must reproduce after canonical storage reorders object keys.
                for field in sorted(left[section]):
                    if left[section][field] != right[section][field]:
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
    invalid = deepcopy(good)
    invalid[1]["commit"] = False
    invalid[1]["state"] = dict(written, paid=1)
    outcomes["rollback"] = compare(plan, invalid, invalid)["verdict"]
    check(outcomes["rollback"] == "indeterminate")
    return digest(outcomes)


def decision(bindings, record, witness_key):
    check(set(bindings) == {"scope", "source", "configuration", "candidate", "challenge",
                            "legacy_binary", "legacy_decoder", "replacement_decoder"}
          and label(bindings["scope"]) and re.fullmatch("[a-f0-9]{40}", bindings["source"])
          and all(re.fullmatch("[a-f0-9]{64}", bindings[k])
                  for k in ("configuration", "candidate", "challenge", "legacy_binary",
                            "legacy_decoder", "replacement_decoder")))
    check(set(record) == {"plan", "legacy", "replacement", "proofs"}
          and bindings["challenge"] == digest(record["plan"]))
    plan = record["plan"]
    result = compare(plan, record["legacy"], record["replacement"])
    try:
        context = {k: bindings[k] for k in ("scope", "source", "configuration")}
        check(set(record["proofs"]) == {"legacy", "replacement"})
        left, right = [witness(record["proofs"][side], witness_key, context, bindings[artifact],
                               plan, record[side]) for side, artifact in
                       (("legacy", "legacy_binary"), ("replacement", "candidate"))]
        check(all(left[k] != right[k] for k in ("decoder", "run", "store"))
              and left["decoder"] == bindings["legacy_decoder"]
              and right["decoder"] == bindings["replacement_decoder"])
        check({c["entry"] for c in plan["steps"]} == {"online", "dispute", "sweep"})
        for index, command in enumerate(plan["steps"]):
            if command["cut"] != "none":
                check(index + 1 < len(plan["steps"])
                      and dict(command, cut="none") == plan["steps"][index + 1])
    except (KeyError, TypeError, ValueError, AttributeError, OverflowError):
        result = dict(verdict="indeterminate", differences=[], steps=0)
    return {"schema": "prism-settlement/3", "bindings": bindings, "controls": qualify(),
            "witness_key_sha256": sha256(witness_key).hexdigest(), "record_sha256": digest(record), **result}


def verify(bindings, plan, legacy_host, replacement_host, signer, witness_key):
    """Hosts are operator-controlled isolated adapters, never candidate callbacks."""
    qualify()
    check(legacy_host is not replacement_host and bindings["challenge"] == digest(plan)
          and legacy_host.revision == bindings["source"]
          and replacement_host.revision == bindings["candidate"]
          and legacy_host.configuration == replacement_host.configuration == bindings["configuration"])
    separate(signer.public_key, witness_key)
    record = {"plan": deepcopy(plan), "proofs": {}}
    for side, host in (("legacy", legacy_host), ("replacement", replacement_host)):
        try:
            record[side] = capture(deepcopy(plan), host)
            record["proofs"][side] = deepcopy(host.attestation())
        except (LookupError, OSError, TypeError, ValueError, RuntimeError, AttributeError):
            record[side] = None
    return {"record": record, "receipt": signer.sign(decision(bindings, record, witness_key))}


def replay(bundle, bindings, public_key, witness_key):
    """Audit from the retained record and independently pinned identity and inputs."""
    separate(public_key, witness_key)
    check(set(bundle) == {"record", "receipt"})
    expected = decision(bindings, bundle["record"], witness_key)
    body = signed(bundle["receipt"], public_key, expected)
    check(digest(body) == digest(expected))
    return body


def main(*, require_pin=False):
    """Replay only. Exit zero means the signed result was reproduced, including a divergence."""
    import argparse
    import json
    from pathlib import Path
    from cryptography.exceptions import UnsupportedAlgorithm
    from lightyear_common.io import read_bounded, strict_json

    parser = argparse.ArgumentParser(description="Offline Prism settlement replay")
    for name in ("bundle", "bindings", "trusted_public_key", "witness_key"):
        parser.add_argument(name, type=Path)
    parser.add_argument("--receipt-sha256", action="append", required=require_pin, default=[],
                        help="Expected receipt content digest from the independent review")
    args = parser.parse_args()
    if len(args.receipt_sha256) > 1:
        parser.exit(2, "Replay refused. Supply only one receipt digest.\n")
    pin = args.receipt_sha256[0] if args.receipt_sha256 else None
    if pin is not None and not re.fullmatch("[a-f0-9]{64}", pin):
        parser.exit(2, "Replay refused. Expected a lowercase SHA-256 receipt digest.\n")
    try:
        bundle = strict_json(read_bounded(args.bundle))
        body = replay(bundle, strict_json(read_bounded(args.bindings)),
                      read_bounded(args.trusted_public_key), read_bounded(args.witness_key))
        if pin is not None:
            check(digest(body) == pin)
    except (OSError, KeyError, TypeError, ValueError, IndexError, AttributeError,
            RecursionError, OverflowError, UnsupportedAlgorithm):
        parser.exit(2, "Replay refused. Check the evidence and independent trust inputs.\n")
    print(json.dumps(body, sort_keys=True, allow_nan=False))


if __name__ == "__main__":
    main()
