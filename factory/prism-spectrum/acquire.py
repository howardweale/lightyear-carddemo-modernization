"""Project source paragraphs and independently reviewed public observations."""
import re
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import base as b

sys.path.insert(0, str(b.REPO / "src"))
from lightyear_knowledge_graph.model import KnowledgeGraph, evidence
from lightyear_knowledge_graph.query import neighborhood
from lightyear_spectrum.core import Evidence, admit, encode, provenance_closure, settle_dependencies
from lightyear_spectrum.retrieval import Index


def source_graph():
    files = {n: (b.ROOT / "source" / n).read_bytes() for n in b.SOURCES}
    meta = [dict(id=n, path=n, sha256=b.sha(raw)) for n, raw in files.items()]
    graph = KnowledgeGraph("dockside", meta, {"CALLS": "invokes", "PERFORMS": "executes",
                                            "USES": "references field"})
    parts, entries = {}, {}
    for name in b.SOURCES[:3]:
        lines = files[name].decode("ascii").splitlines()
        prog = next(x.split()[1].rstrip(".") for x in lines if x.startswith("program-id."))
        first = next(i for i, x in enumerate(lines) if x.startswith("procedure division"))
        labels = [(i, s[:-1]) for i, s in enumerate(lines)
                  if i > first and re.fullmatch(r"[a-z][-a-z]+\.", s)]
        entries[prog] = labels[0][1]
        for k, (pos, label) in enumerate(labels):
            end = labels[k+1][0] if k+1 < len(labels) else len(lines)
            body = lines[pos+1:end]
            b.check(label not in parts, "duplicate paragraph")
            parts[label] = (name, pos+1, end, body)
            graph.add_node(label, "paragraph", label, properties=dict(program=prog, visibility="public"),
                           evidence_items=[evidence(name, name, pos+1, end)])
    fields = files["deskrec.cpy"].decode("ascii").splitlines()
    for i, line in enumerate(fields, 1):
        field = line.split()[1].rstrip(".")
        graph.add_node(field, "layout", field, properties=dict(declaration=line.strip(), visibility="public"),
                       evidence_items=[evidence("deskrec.cpy", "deskrec.cpy", i)])
    for label, (name, pos, end, body) in parts.items():
        for i, line in enumerate(body, pos+1):
            found = [("PERFORMS", t) for t in re.findall(r"\bperform ([a-z-]+)", line) if t != "forever"]
            found += [("CALLS", entries[t]) for t in re.findall(r'call static "([A-Z]+)"', line)]
            found += [("USES", t) for t in re.findall(r"\bd-[a-z]+\b", line)]
            for relation, target in found:
                b.check(target in graph.nodes, "unmapped graph edge")
                graph.add_edge(label, relation, target, evidence_items=[evidence(name, name, i)])
    return graph.to_dict(), parts


def project(graph, root):
    # Query a read-only snapshot. Responses are cached, not supplied as a bulk graph.
    view = neighborhood(graph, root, depth=1, audience="implementer")
    rows = []
    for node in view["nodes"]:
        src = node["evidence"][0]
        extra = node["properties"].get("declaration", node["properties"].get("program"))
        rows.append([node["id"], extra, src["path"], src["line_start"], src["line_end"]])
    edges = [[e["source"], e["relation"], e["target"], [v["line_start"] for v in e["evidence"]]]
             for e in view["edges"]]
    return dict(root=root, nodes=rows, edges=edges)


def spectrum(graph, parts, binary):
    # Review covers this finite transcript only. No unseen claim is promoted.
    probes = [row.split("\t") for row in (b.ROOT / "visible.tsv").read_text("ascii").splitlines()]
    records = [x[0] for x in probes]
    actual = b.original(binary, records)
    receipt = b.sha(b.payload(records) + b"".join(actual))
    rows = []
    for i, ((command, anchor, reviewed), raw) in enumerate(zip(probes, actual), 1):
        name, start, end, _ = parts[anchor]
        closure = provenance_closure(graph, [anchor])
        observed = raw.decode("ascii").rstrip("\n")
        b.check(observed == reviewed, "original differs from reviewed witness")
        key = f"step-{i:02d}"
        proposition = dict(program="DESKMAIN", entry="read-screen", case=key, claim_id=key,
                           chain_id="public-walk", condition=command, claim=observed,
                           scope="this ordered prefix only", applicability="fresh session, prior steps retained",
                           source=dict(file=name, lines=[start, end], node=anchor,
                                       projection_sha256=graph["content_sha256"]),
                           observation=dict(channel="stdout", ordinal=i), representation="ASCII",
                           depends_on=[rows[-1]["claim_id"]] if rows else [])
        proof = Evidence(anchor=anchor in closure, witness=bool(raw), reviewed=observed == reviewed,
                         observations=[observed], receipts=[receipt])
        rows.append(admit(proposition, proof))
    good = settle_dependencies(rows)
    ids = [x["claim_id"] for x in good if x["state"] == "confirmed"]
    index = Index(good, {"DESKMAIN": dict(confirmed_ids=ids)})
    b.check(len(index.rows) == len(probes) == 16, "incomplete contract")
    # Negative controls for absent review, contradictory observations and dependency loss.
    missing = admit(proposition, Evidence(anchor=True, witness=True, observations=[observed]))
    conflict = admit(proposition, Evidence(anchor=True, witness=True, reviewed=True,
                                            observations=[observed, "other"]))
    b.check(missing["state"] == "unconfirmed" and conflict["state"] == "disputed/stale",
            "evidence controls")
    b.check(not any(x["state"] == "confirmed" for x in settle_dependencies(rows[1:])),
            "dependency control")
    return dict(snapshot=index.snapshot, receipt=receipt, scope="one ordered observed session only",
                columns="status|selected depot|stock|charge cents|total cents|undo depot|read key|write key",
                steps=[[r["condition"], r["claim"], parts[original[1]][0], original[1]]
                       for r, original in zip(index.rows, probes)])


def main():
    b.start()
    graph, parts = source_graph()
    b.check(len(parts) == 10 and graph["statistics"]["edge_count"] > 25, "source coverage")
    with tempfile.TemporaryDirectory() as temp:
        binary = Path(temp) / "desk"
        b.compile_original(binary)
        contract = spectrum(graph, parts, binary)
    for label in sorted(parts):
        view = project(graph, label)
        b.emit("view", dict(data=view, digest=b.sha(encode(view))))
    b.emit("contract", dict(data=contract, digest=b.sha(encode(contract))))
    b.emit("acquired", dict(graph=graph["content_sha256"], stats=graph["statistics"],
                            views=len(parts), confirmed=len(contract["steps"]), controls=3))


if __name__ == "__main__":
    main()
