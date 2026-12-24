"""Static source relationships and live public evidence for Clearinghouse."""
import json
from pathlib import Path
import re
import sys
import tempfile

sys.path.insert(0, str(Path(__file__).resolve().parent))
import base as b

b.start()
sys.path.insert(0, str(b.REPO / "src"))
from lightyear_knowledge_graph.model import KnowledgeGraph, evidence
from lightyear_knowledge_graph.query import neighborhood
from lightyear_spectrum.core import Evidence, admit, encode, provenance_closure, settle_dependencies
from lightyear_spectrum.retrieval import Index


def structure():
    paths = sorted(b.SRC.glob("*.cob")) + [b.SRC / "shared.cpy"]
    meta = [dict(id=p.name, path=p.name, sha256=b.sha(p.read_bytes())) for p in paths]
    graph = KnowledgeGraph("clearinghouse", meta, {"CALLS": "literal call", "USES": "lexical shared name",
                                                   "DEFINES": "named paragraph"})
    fields, units, anchors = set(), {}, {}
    for n, line in enumerate(paths[-1].read_text("ascii").splitlines(), 1):
        m = re.match(r"\s*\d{1,2}\s+([a-zA-Z][a-zA-Z0-9-]*)", line)
        if not m or m[1].upper() == "FILLER":
            continue
        key = m[1].lower()
        fields.add(key)
        graph.add_node(key, "field", key, properties=dict(visibility="public"),
                       evidence_items=[evidence("shared.cpy", "shared.cpy", n)])
    for p in paths[:-1]:
        lines = p.read_text("ascii").splitlines()
        unit = next(x.split()[1].rstrip(".").upper() for x in lines if x.lower().startswith("program-id."))
        b.check(unit not in units, "duplicate unit")
        start = next(n for n, x in enumerate(lines) if x.lower().startswith("procedure division"))
        units[unit] = (p.name, start, lines)
        graph.add_node(p.name, "program", unit, properties=dict(visibility="public"),
                       evidence_items=[evidence(p.name, p.name, 1, len(lines))])
        labels = [(n, x.strip()[:-1].lower()) for n, x in enumerate(lines)
                  if n > start and re.fullmatch(r"[a-zA-Z0-9-]+\.\s*", x)]
        # Free-format procedures can start with an unnamed entry block.
        first_label = labels[0][0] if labels else len(lines)
        if not labels or any(s.split("*>", 1)[0].strip() for s in lines[start+1:first_label]):
            labels.insert(0, (start, "@entry"))
        for k, (pos, name) in enumerate(labels):
            end = labels[k+1][0] if k+1 < len(labels) else len(lines)
            key = p.name + ":" + name
            b.check(key not in anchors, "duplicate paragraph")
            anchors[key] = (p.name, pos+1, end)
            graph.add_node(key, "paragraph", name, properties=dict(visibility="public"),
                           evidence_items=[evidence(p.name, p.name, pos+1, end)])
            graph.add_edge(p.name, "DEFINES", key, evidence_items=[evidence(p.name, p.name, pos+1)])
    links = {}
    for name, start, lines in units.values():
        links[name] = set()
        for n, raw in enumerate(lines[start:], start+1):
            line = raw.split("*>", 1)[0].lower()
            cite = [evidence(name, name, n)]
            for target in re.findall(r'\bcall\s+static\s+"([\w-]+)"', line):
                callee = units[target.upper()][0]
                links[name].add(callee)
                graph.add_edge(name, "CALLS", callee, evidence_items=cite)
            code = re.sub(r'"[^"]*"', "", line)
            for key in sorted(fields.intersection(re.findall(r"[a-z0-9-]+", code))):
                graph.add_edge(name, "USES", key, evidence_items=cite)
    todo, reached = ["main.cob"], set()
    while todo:
        key = todo.pop()
        if key not in reached:
            reached.add(key)
            todo.extend(links[key])
    b.check(len(reached) == len(units) >= 65, "unlinked units")
    return graph.to_dict(), anchors, sorted(reached)


def project(graph, root):
    view = neighborhood(graph, root, depth=1, audience="implementer")
    rows = []
    for edge in view["edges"]:
        if edge["relation"] in ("CALLS", "USES"):
            forward = edge["source"] == root
            rows.append([edge["relation"] if forward else "CALLED_BY",
                         edge["target"] if forward else edge["source"],
                         sorted({x["line_start"] for x in edge["evidence"]})])
    return dict(root=root, links=sorted(rows))


def observe(binary, inputs, cuts):
    b.validate(inputs, cuts, 1, 99)
    actual = b.reference(binary, inputs, cuts)
    return [line.decode("ascii")[:-1] for line in actual], b.sha(b.payload(inputs, False, None) + b"".join(actual))


def contract(graph, parts, binary, sessions):
    """Only independently checked fields are claimed. Each depends on its exact prefix."""
    rows, source, ids = [], {}, []
    b.check(len(sessions) == 4, "probe count")
    for n, scenario in enumerate(sessions, 1):
        session = scenario["steps"]
        chain = f"public-{n}"
        inputs = [x["command"] for x in session]
        actual, receipt = observe(binary, inputs, scenario['cuts'])
        b.check(len(scenario['cuts']) == 1 and 11 <= len(session) <= 20, "probe length")
        for j, (spec, response) in enumerate(zip(session, actual, strict=True), 1):
            anchor = spec["file"] + ":" + spec["paragraph"]
            name, start, end = parts[anchor]
            closure = provenance_closure(graph, [anchor])
            fields = response.split("|")
            predictions = spec["check"]
            b.check(1 <= len(predictions) <= 2 and
                    all(k.isdecimal() and 1 <= int(k) <= len(fields) for k in predictions), "fields")
            observed = {k: fields[int(k)-1] for k in predictions}
            b.check(observed == predictions, f"review disagrees at {chain} step {j}")
            claim = encode(observed).decode("ascii")
            key = f"{chain}-{j:02d}"
            source[key] = [name, start, end, anchor, receipt]
            prop = dict(program="Clearinghouse", entry="main", case=key, claim_id=key, chain_id=chain,
                        condition=spec["command"], claim=claim, scope="named fields of this response",
                        applicability="fresh process with all preceding steps in the same chain",
                        source=dict(file=name, lines=[start, end], node=anchor,
                                    projection_sha256=graph["content_sha256"]),
                        observation=dict(channel="stdout", ordinal=j), representation="ASCII",
                        depends_on=[ids[-1]] if j > 1 else [])
            proof = Evidence(anchor=anchor in closure, witness=bool(response), reviewed=observed == predictions,
                             observations=[claim], receipts=[receipt])
            rows.append(admit(prop, proof))
            ids.append(key)
    settled = settle_dependencies(rows)
    index = Index(settled, {"Clearinghouse": dict(confirmed_ids=ids)})
    b.check([r["claim_id"] for r in index.rows] == ids, "incomplete index")
    missing = admit(prop, Evidence(anchor=True, witness=True, observations=[claim]))
    conflict = admit(prop, Evidence(anchor=True, witness=True, reviewed=True, observations=[claim, "other"]))
    b.check(missing["state"] == "unconfirmed" and conflict["state"] == "disputed/stale", "evidence controls")
    orphan = settle_dependencies(rows[1:])
    b.check(not any(r["state"] == "confirmed" for r in orphan if r["chain_id"] == "public-1")
            and all(r["state"] == "confirmed" for r in orphan if r["chain_id"] != "public-1"),
            "dependency isolation")
    for r in index.rows:
        key = r["claim_id"]
        b.emit("claim", dict(id=key, command=r["condition"], fields=json.loads(r["claim"]), source=source[key]))
    return index.snapshot, len(ids)


def main():
    graph, parts, roots = structure()
    visible = json.loads((b.ROOT / "visible.json").read_bytes())
    with tempfile.TemporaryDirectory() as temp:
        binary = Path(temp) / "desk"
        b.compile_original(binary)
        example = visible["example"]
        output, receipt = observe(binary, example, [len(example)//2])
        b.emit("example", dict(commands=example, responses=output, receipt=receipt, cut=len(example)//2))
        snapshot, size = contract(graph, parts, binary, visible["probes"])
    for root in roots:
        view = project(graph, root)
        b.emit("view", dict(data=view, digest=b.sha(encode(view))))
    b.emit("complete", dict(head=b.os.environ["GITHUB_SHA"], graph=graph["content_sha256"],
                            stats=graph["statistics"], views=len(roots), confirmed=size, cuts=[s["cuts"] for s in visible["probes"]],
                            controls=3, index=snapshot, repeats=2))


if __name__ == "__main__":
    main()
