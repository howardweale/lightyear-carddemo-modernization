"""Public, explicitly released settlement journeys. The STEP15 index is separate."""
from copy import deepcopy
import re

from lightyear_common.settlement import capture, check, digest, label, validate
from lightyear_common.settlement_proof import separate, signed, witness


def observe(context, plan, host):
    check(host.revision == context["source"] and host.configuration == context["configuration"])
    records = capture(plan, host)
    return chain(context, plan, records)


def chain(context, plan, records):
    validate(plan, records)
    check(set(context) == {"scope", "source", "configuration"} and label(context["scope"])
          and re.fullmatch("[a-f0-9]{40}", context["source"])
          and re.fullmatch("[a-f0-9]{64}", context["configuration"]))
    parent = digest([context, plan["initial"]])
    observations = []
    for row in records:
        changes = sorted(k for k in row["before"] if row["before"][k] != row["state"][k])
        check(row["commit"] or not changes)
        body = dict(predecessor=parent, context=context, changes=changes, **row)
        parent = digest(body)
        observations.append(dict(id=parent, **body))
    return deepcopy({"plan": plan, "observations": observations})


def retrieve(package, context, entry, observation_id, released):
    """A release authorizes a whole prefix. Do not disclose subsequent steps."""
    original = package["observations"]
    rebuilt = chain(context, package["plan"], [
        {k: row[k] for k in ("input", "before", "commit", "ack", "reply", "state")}
        for row in original])
    check(digest(rebuilt) == digest(package))
    for i, row in enumerate(original):
        if row["id"] == observation_id and row["input"]["entry"] == entry:
            check(released.get(observation_id) == digest(original[:i + 1]))
            return deepcopy(original[:i + 1])
    raise ValueError("Observation outside release")


def prediction(context, plan, index, field, alternative, measure, rivals):
    check(field in {"amount", "cut"} and type(index) is int and 0 <= index < len(plan["steps"])
          and len(rivals) == 2 and all(label(k) and isinstance(v, list) and len(v) == 2
                                      for k, v in rivals.items()))
    section, key = measure.split(".")
    check(section in {"state", "reply"} and label(key)
          and len({digest(v) for v in rivals.values()}) == 2)
    other = deepcopy(plan)
    check(other["steps"][index][field] != alternative)
    other["steps"][index][field] = alternative
    return other, digest([context, plan, other, index, field, measure, rivals])


def preregistered(registration, registrar_key, forecast):
    entry = signed(registration, registrar_key, ("schema", "prediction", "issued_at", "inventory"))
    check(entry["schema"] == "spectrum-registration/1" and entry["prediction"] == forecast
          and type(entry["issued_at"]) is int and entry["issued_at"] > 0)
    return registration["content_sha256"]


def contrast(context, plan, host, registration, registrar_key, witness_key, **test):
    """The external observer must acknowledge the registration before each restore."""
    separate(registrar_key, witness_key)
    other, forecast = prediction(context, plan, **test)
    ref = preregistered(registration, registrar_key, forecast)
    pair = dict(test, registration=deepcopy(registration), branches=[], proofs=[])
    for variant in (plan, other):
        host.bind(ref)
        pair["branches"].append(observe(context, variant, host))
        pair["proofs"].append(deepcopy(host.attestation()))
    return explain(context, pair, registrar_key, witness_key)


def explain(context, pair, registrar_key, witness_key):
    separate(registrar_key, witness_key)
    left, right = pair["branches"]
    test = {k: pair[k] for k in ("index", "field", "alternative", "measure", "rivals")}
    other, forecast = prediction(context, left["plan"], **test)
    registration = pair["registration"]
    ref = preregistered(registration, registrar_key, forecast)
    check(digest(right["plan"]) == digest(other) and len(pair["proofs"]) == 2)
    runs = set()
    for branch, proof in zip(pair["branches"], pair["proofs"]):
        rows = [{k: row[k] for k in ("input", "before", "commit", "ack", "reply", "state")}
                for row in branch["observations"]]
        check(digest(branch) == digest(chain(context, branch["plan"], rows)))
        manifest = witness(proof, witness_key, context, proof["executable"], branch["plan"], rows,
                           registration=ref)
        check(manifest["started"] > registration["issued_at"] and manifest["run"] not in runs)
        runs.add(manifest["run"])
    section, key = test["measure"].split(".")
    actual = [(b["observations"][-1][section] or {}).get(key) for b in (left, right)]
    matches = [name for name, values in test["rivals"].items() if digest(values) == digest(actual)]
    winner = matches[0] if len(matches) == 1 and None not in actual else None
    return dict(test, registration=registration, branches=pair["branches"], proofs=pair["proofs"],
                prediction=forecast, winner=winner)
