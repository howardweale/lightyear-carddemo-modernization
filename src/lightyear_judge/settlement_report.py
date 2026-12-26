"""Prepare a value-free operator projection after independent offline replay."""
from hashlib import sha256

from lightyear_common.settlement import check, digest
from lightyear_knowledge_graph.settlement import trace, coverage
from lightyear_spectrum.settlement import explain, retrieve
from .settlement import replay


def project(bundle, bindings, public_key, review):
    replay(bundle, bindings, public_key)
    context = {k: bindings[k] for k in ("scope", "source", "configuration")}
    check(review["context"] == context and
          sha256(review["implementation"]).hexdigest() == bindings["candidate"])
    routes = trace(review["inventory"], review["target"])
    observations = {}
    pairs, packages = [], list(review["packages"])
    for pair in review["pairs"]:
        verified = explain(context, **{k: pair[k] for k in
                           ("branches", "index", "field", "measure", "rivals", "prediction")})
        check(digest(verified) == digest(pair))
        packages.extend(pair["branches"])
        pairs.append({k: verified[k] for k in ("measure", "winner", "prediction")})
    for package in packages:
        check(package["plan"]["initial"]["merchant"] != bundle["record"]["plan"]["initial"]["merchant"])
        final = package["observations"][-1]
        for row in retrieve(package, context, final["input"]["entry"], final["id"], review["released"]):
            observations[row["id"]] = row
    check(set(observations).issuperset(review["released"]))
    gate = coverage(routes, observations, review["required"], review["links"],
                    review["sources"], review["implementation"], review["risks"])
    if not pairs or {r["input"]["entry"] for r in observations.values()} != {"online", "dispute", "sweep"}:
        gate["complete"] = False
        gate["obligations"] += 1
        gate["gaps"].append({"id": "spectrum/entries-or-contrast", "risk": None})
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
    return dict(schema="settlement-review/1", bindings=bindings,
                receipt=bundle["receipt"], steps=steps, paths=paths, pairs=pairs,
                gate=gate, graph_sha256=routes["graph"]["content_sha256"],
                evidence_sha256=digest([review["required"], review["links"], review["risks"]]))
