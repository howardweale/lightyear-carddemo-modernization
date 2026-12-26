"""Public, explicitly released settlement journeys. The STEP15 index is separate."""
from copy import deepcopy
import re

from lightyear_common.settlement import capture, check, digest, label, validate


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
            check(observation_id in released)
            return deepcopy(original[:i + 1])
    raise ValueError("Observation outside release")


def contrast(context, plan, host, *, index, field, alternative, measure, rivals):
    """Change one requested factor. Freeze both predictions before either execution."""
    check(field in {"amount", "cut"} and 0 <= index < len(plan["steps"])
          and len(rivals) == 2 and all(label(k) and len(v) == 2 for k, v in rivals.items()))
    section, key = measure.split(".")
    check(section in {"state", "reply"} and len({digest(v) for v in rivals.values()}) == 2)
    other = deepcopy(plan)
    check(other["steps"][index][field] != alternative)
    other["steps"][index][field] = alternative
    prediction = digest([context, plan, other, measure, rivals])
    branches = [observe(context, p, host) for p in (plan, other)]
    return explain(context, branches, index, field, measure, rivals, prediction)


def explain(context, branches, index, field, measure, rivals, prediction):
    plan, other = [b["plan"] for b in branches]
    check(field in {"amount", "cut"} and 0 <= index < len(plan["steps"])
          and len(rivals) == 2 and all(label(k) and len(v) == 2 for k, v in rivals.items()))
    section, key = measure.split(".")
    check(section in {"state", "reply"} and len({digest(v) for v in rivals.values()}) == 2)
    altered = deepcopy(plan)
    altered["steps"][index][field] = other["steps"][index][field]
    check(altered != plan and digest(altered) == digest(other)
          and prediction == digest([context, plan, other, measure, rivals]))
    actual = [b["observations"][-1][section][key] for b in branches]
    matches = [name for name, pair in rivals.items() if digest(pair) == digest(actual)]
    check(len(matches) == 1)
    return {"prediction": prediction, "branches": branches, "winner": matches[0],
            "rivals": deepcopy(rivals), "measure": measure, "index": index, "field": field}
