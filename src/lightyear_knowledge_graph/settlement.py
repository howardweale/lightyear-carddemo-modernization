"""Explain a settlement slice from a reviewed inventory of source occurrences."""
from collections import defaultdict
from hashlib import sha256

from .model import KnowledgeGraph, evidence


def trace(rows, target):
    """One occurrence per invocation. 'at' orders transactions, not source lines."""
    by_id = {r["id"]: r for r in rows}
    if len(rows) != len(by_id) or target not in by_id:
        raise ValueError("Ambiguous occurrence")
    graph = KnowledgeGraph(target, [], {"calls": "calls", "reads-from": "possible earlier writer"})
    writers, bindings = defaultdict(list), defaultdict(list)
    reasons, uncertain, active = {}, set(), set()
    for name, row in by_id.items():
        anchor = evidence(name, row["source"], row["line"])
        graph.add_node(name, "occurrence", name, properties=row.copy(), evidence_items=[anchor])
        for field in row["writes"]:
            writers[field].append(name)
        if (type(row["at"]) is not int or type(row["line"]) is not int or row["line"] < 1
                or row["entry"] not in {"online", "dispute", "sweep"}):
            raise ValueError("Invalid occurrence")
        if any(not row[k] for k in ("key", "product", "route", "source")):
            uncertain.add(name)
        elif not row["first"] <= row["day"] <= row["last"]:
            reasons[name] = "outside effective dates"
        elif row["condition"] is False:
            reasons[name] = "route condition false"
        elif row["condition"] is not True:
            uncertain.add(name)
        else:
            active.add(name)
            if row.get("binding"):
                bindings[row["at"], row["product"], row["key"], row["binding"]].append(name)
        if set(row["observed"]) - set(row["reads"] + row["writes"] + row["conditional"] + row["dispatch"]):
            uncertain.add(name)
    for group in bindings.values():
        if len(group) > 1:
            uncertain.update(group)
    active -= uncertain
    selected, missing, pending = {}, set(), [(target, "requested entry")]
    while pending:
        name, why = pending.pop()
        if name in selected:
            continue
        if name not in active:
            missing.add(name)
            continue
        selected[name] = why
        row = by_id[name]
        for child in row["calls"]:
            if child in by_id:
                graph.add_edge(name, "calls", child)
            if child not in by_id or any(by_id[child][k] != row[k] for k in ("at", "key", "product", "entry")):
                missing.add(child)
            else:
                pending.append((child, "called by " + name))
        # Bound arguments are not necessarily consumed. Dispatch and conditional
        # reads count even when one particular trace never took that branch.
        for field in sorted(set(row["reads"] + row["conditional"] + row["dispatch"])):
            supplied = field in row.get("initial", {})
            for candidate in writers[field]:
                w = by_id[candidate]
                if candidate not in active:
                    continue
                if w["product"] != row["product"] or w["key"] != row["key"]:
                    reasons[candidate] = "different product or record key"
                elif w["at"] >= row["at"]:
                    reasons[candidate] = "no earlier transaction"
                elif w["committed"] is False:
                    reasons[candidate] = "rolled back"
                elif w["committed"] is not True:
                    uncertain.add(candidate)
                else:
                    supplied |= field in w.get("definite", w["writes"])
                    graph.add_edge(name, "reads-from", candidate, properties={"field": field})
                    pending.append((candidate, f"{field} consumed by {name}"))
            if not supplied:
                missing.add(f"{name}/{field}")
    for name, row in by_id.items():
        if name in missing or name in uncertain:
            state, why = "unresolved", "missing or conflicting binding"
        elif name in selected:
            state, why = "included", selected[name]
        else:
            state, why = "excluded", reasons.get(name, "no call or shared read path")
        graph.nodes[name]["properties"].update(
            disposition=state, reason=why,
            unused=sorted(set(row["declared"]) - set(row["reads"] + row["conditional"]
                                                       + row["dispatch"] + row["writes"])))
    return {"graph": graph.to_dict(), "missing": sorted(missing | uncertain)}


def coverage(result, observations, required, links, sources, implementation, risks, anchors):
    """required maps independent obligation IDs to admissible source or observation IDs.

    sources holds retrieved file bytes. Implementation anchors are one-based.
    A risk is visible but never upgrades missing evidence to a pass.
    """
    nodes = {n["id"]: n["properties"] for n in result["graph"]["nodes"]}
    expected = {key: set(refs) for key, refs in required.items()}
    for name, node in nodes.items():
        if node["disposition"] == "included":
            expected.setdefault("call/" + name, {name}).intersection_update({name})
            for kind in ("reads", "conditional", "dispatch", "calls"):
                for field in node[kind]:
                    expected.setdefault(f"{kind}/{name}/{field}", {name}).intersection_update({name})
            for field in node["writes"]:
                expected.setdefault(f"writer/{name}/{field}", {name}).intersection_update({name})
    for obs in observations:
        expected.setdefault("observation/" + obs, {obs}).intersection_update({obs})
    for name in result["missing"]:
        expected["binding/" + name] = set()
    for name in (set(links) | set(anchors) | set(risks)) - set(expected):
        expected[name] = set()
    if (not all(any(k.startswith(prefix) for k in required) for prefix in ("rule/", "writer/", "call/"))
            or not observations):
        expected["inventory/incomplete"] = set()
    lines = implementation.splitlines()
    gaps, used = [], set()
    for obligation, link in links.items():
        if not obligation.startswith("call/"):
            continue
        if type(link.get("line")) is int and 1 <= link["line"] <= len(lines):
            used.add(lines[link["line"] - 1].strip())
    for key, allowed in sorted(expected.items()):
        link = links.get(key, {})
        ref, line = link.get("ref"), link.get("line")
        valid = (ref in allowed and type(line) is int and 1 <= line <= len(lines)
                 and (not key.startswith("call/") or len(used) == sum(k.startswith("call/") for k in links))
                 and len(lines[line - 1].strip()) >= 6
                 and not lines[line - 1].lstrip().startswith((b"#", b"//", b"/*", b"*"))
                 and anchors.get(key) == sha256(lines[line - 1]).hexdigest())
        if key.startswith("observation/"):
            valid = valid and ref in observations
        elif ref in nodes:
            node = nodes[ref]
            raw = sources.get(node["source"], b"")
            kind = key.split("/")[0]
            kind = "writes" if kind == "writer" else kind
            locations = node.get("anchors", {}).get(kind + "/" + key.split("/")[-1], [])
            if kind in {"call", "rule"}:
                locations = [node["line"]] if kind == "call" else [
                    n for k, positions in node.get("anchors", {}).items()
                    if not k.startswith("declared/") for n in positions]
            valid = (valid and link.get("source_line") in locations
                     and node["disposition"] == "included"
                     and sha256(raw).hexdigest() == node["sha256"]
                     and node["line"] <= len(raw.splitlines()))
        elif ref not in observations or not key.startswith("rule/"):
            valid = False
        if not valid or key in risks:
            risk = risks.get(key, {})
            recorded = risk.get("owner") in {"Review", "Operations", "Engineering"} and (
                risk.get("consequence") in {"Wrong payment", "Duplicate", "Missing evidence"})
            gaps.append({"id": key, "risk": {k: risk[k] for k in ("owner", "consequence")}
                         if recorded else None})
    return {"obligations": len(expected), "gaps": gaps, "complete": not gaps}
