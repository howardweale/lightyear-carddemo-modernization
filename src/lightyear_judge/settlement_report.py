"""Prepare a value-free operator projection after independent offline replay."""
from hashlib import sha256

from lightyear_common.settlement import check, digest
from lightyear_common.settlement_proof import separate
from lightyear_knowledge_graph.settlement import trace, coverage
from lightyear_knowledge_graph.settlement_source import discover
from lightyear_spectrum.settlement import explain, retrieve
from .settlement import replay


def inventory_id(review):
    return digest({k: review[k] for k in ("context", "schedule", "target", "required")})


def project(bundle, bindings, public_key, witness_key, reviewer_key, review):
    """Return the unsigned proposal. An independent reviewer checks and countersigns it."""
    separate(public_key, witness_key, reviewer_key)
    replay(bundle, bindings, public_key, witness_key)
    context = {k: bindings[k] for k in ("scope", "source", "configuration")}
    check(review["context"] == context and
          sha256(review["implementation"]).hexdigest() == bindings["candidate"])
    plan = bundle["record"]["plan"]
    rows = discover(review["schedule"], review["sources"], plan["initial"])
    routes = trace(rows, review["target"])
    inventory = inventory_id(review)
    observations, releases, pairs, latest = {}, set(), [], 0
    check(not review.get("packages"))
    for pair in review["pairs"]:
        verified = explain(context, pair, reviewer_key, witness_key)
        check(digest(verified) == digest(pair) and pair["registration"]["inventory"] == inventory)
        branches = []
        for branch, proof in zip(pair["branches"], pair["proofs"]):
            check(branch["plan"]["initial"]["merchant"] != plan["initial"]["merchant"])
            final = branch["observations"][-1]
            prefix = retrieve(branch, context, final["input"]["entry"], final["id"], review["released"])
            check({r["input"]["entry"] for r in prefix} == {"online", "dispute", "sweep"})
            observations.update((r["id"], r) for r in prefix)
            branches.append([r["id"] for r in prefix])
            releases.add(final["id"])
            check(proof["executable"] == bindings["legacy_binary"] and proof["decoder"] == bindings["legacy_decoder"])
            latest = max(latest, proof["completed"])
        pairs.append(dict(measure=pair["measure"], winner=pair["winner"], branches=branches,
                          prediction=pair["prediction"], registration=pair["registration"]["content_sha256"]))
    check(set(review["released"]) == releases)
    gate = coverage(routes, observations, review["required"], review["links"],
                    review["sources"], review["implementation"], review["risks"], review["anchors"])
    if not pairs or not all(p["winner"] for p in pairs):
        gate["complete"] = False
        gate["obligations"] += 1
        gate["gaps"].append({"id": "spectrum/inconclusive", "risk": None})
    paths = []
    for node in routes["graph"]["nodes"]:
        p = node["properties"]
        paths.append(dict(id=node["id"], disposition=p["disposition"], reason=p["reason"],
                          entry=p["entry"], line=p["line"], unused=p["unused"],
                          reads=sorted(set(p["reads"] + p["conditional"] + p["dispatch"])),
                          writes=p["writes"], observed=p["observed"]))
    steps = [dict(id=r["id"], predecessor=r["predecessor"], entry=r["input"]["entry"],
                  commit=r["commit"], ack=r["ack"], changes=r["changes"])
             for r in observations.values()]
    if bundle["receipt"]["verdict"] != "indeterminate":
        latest = max(latest, *(p["completed"] for p in bundle["record"]["proofs"].values()))
    return dict(schema="settlement-review/2", bindings=bindings, inventory=inventory, captured=latest,
                receipt=bundle["receipt"], steps=steps, paths=paths, pairs=pairs,
                gate=gate, graph_sha256=routes["graph"]["content_sha256"],
                evidence_sha256=digest([review[k] for k in ("required", "links", "anchors", "risks",
                                                            "released", "pairs")]))
