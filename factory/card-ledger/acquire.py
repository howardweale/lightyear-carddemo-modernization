"""Build source views and a finite, field-specific Spectrum contract for Harbor."""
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
    """Lexical links for these free-format units. No dynamic dispatch or control-flow inference."""
    data = {p.name: p.read_bytes() for p in sorted(b.SRC.iterdir()) if p.suffix in (".cob", ".cpy")}
    meta = [dict(id=n, path=n, sha256=b.sha(raw)) for n, raw in data.items()]
    graph = KnowledgeGraph("harbor", meta, {"CALLS": "static target", "PERFORMS": "named paragraph",
                                          "USES": "mentions shared field", "INCLUDES": "copies layout",
                                          "CONTAINS": "declares paragraph", "DECLARES": "declares field"})
    parts, programs, fields, copies = {}, {}, {}, {}

    def node(key, kind, name, lo, hi, **props):
        graph.add_node(key, kind, key, properties=dict(visibility="public", **props),
                       evidence_items=[evidence(name, name, lo, hi)])

    def link(src, rel, dst, name, line):
        b.check(src in graph.nodes and dst in graph.nodes, "unresolved source edge")
        graph.add_edge(src, rel, dst, evidence_items=[evidence(name, name, line)])

    for name, raw in data.items():
        lines = raw.decode("ascii").splitlines()
        for no, line in enumerate(lines, 1):
            copy = re.match(r'\s*copy\s+"([^"]+)"', line, re.I)
            if copy:
                copies.setdefault(name, []).append((copy[1], no))
        if name.endswith(".cpy"):
            node(name, "layout", name, 1, len(lines))
            for n, line in enumerate(lines, 1):
                decl = re.match(r"\s*\d{1,2}\s+([A-Za-z][A-Za-z0-9-]*)", line)
                if decl and decl[1].upper() != "FILLER":
                    symbol = decl[1].upper()
                    key = f"{name}:{symbol}"
                    fields.setdefault(symbol, set()).add(key)
                    node(key, "field", name, n, n, declaration=line.strip())
                    link(name, "DECLARES", key, name, n)
            continue
        program = next(re.match(r"program-id\.\s+([\w-]+)", x, re.I)[1].upper()
                       for x in lines if x.lower().startswith("program-id."))
        b.check(program not in programs, "duplicate program")
        programs[program] = name
        node(name, "program", name, 1, len(lines), program=program)
        first = next(i for i, x in enumerate(lines) if x.lower().startswith("procedure division"))
        labels = [(i, s.strip()[:-1].lower()) for i, s in enumerate(lines) if i > first
                  and re.fullmatch(r"[A-Za-z0-9-]+\.\s*", s)]
        b.check(labels, "missing paragraphs")
        for k, (pos, label) in enumerate(labels):
            end = labels[k+1][0] if k+1 < len(labels) else len(lines)
            key = f"{name}:{label}"
            b.check(key not in parts, "duplicate paragraph")
            parts[key] = (name, pos+1, end, lines[pos+1:end])
            node(key, "paragraph", name, pos+1, end, program=program)
            link(name, "CONTAINS", key, name, pos+1)

    for name, includes in copies.items():
        for target, no in includes:
            link(name, "INCLUDES", target, name, no)

    def includes_for(name, ancestors=()):
        b.check(name not in ancestors, "recursive layout")
        result = set()
        for target, _ in copies.get(name, ()):
            result.add(target)
            result.update(includes_for(target, (*ancestors, name)))
        return result

    for key, (name, start, end, body) in parts.items():
        layouts = includes_for(name)
        for no, raw in enumerate(body, start+1):
            line = raw.split("*>", 1)[0].upper()
            for target in re.findall(r'\bCALL\s+(?:STATIC\s+)?"([\w-]+)"', line):
                link(key, "CALLS", programs[target], name, no)
            code = re.sub(r'"[^"]*"', "", line)
            for target in re.findall(r"\bPERFORM\s+([A-Z0-9-]+)", code):
                dst = name + ":" + target.lower()
                if dst in parts:
                    link(key, "PERFORMS", dst, name, no)
            for token in re.findall(r"[A-Z0-9-]+", code):
                for target in sorted(fields.get(token, ())):
                    if target.partition(":")[0] in layouts:
                        link(key, "USES", target, name, no)
    result = graph.to_dict()
    counts = result["statistics"]["edges_by_relation"]
    b.check(all(counts.get(k) for k in ("CALLS", "CONTAINS", "USES", "INCLUDES", "PERFORMS", "DECLARES")),
            "missing relation")
    b.check(len(programs) == 13 and len(parts) == 29 and counts["INCLUDES"] == 15, "source inventory")
    return result, parts


def project(graph, root):
    view = neighborhood(graph, root, depth=1, audience="implementer")
    nodes = []
    for node in view["nodes"]:
        src = node["evidence"][0]
        nodes.append([node["id"], src["path"], src["line_start"], src["line_end"],
                      node["properties"].get("declaration", "")])
    edges = [[e["source"], e["relation"], e["target"], [v["line_start"] for v in e["evidence"]]]
             for e in view["edges"]]
    return dict(root=root, nodes=nodes, edges=edges)


def observe(binary, inputs):
    b.check(all(int(x[i:i+2]) < 20 for x in inputs for i in (1, 3, 5)), "public IDs")
    actual = b.reference(binary, inputs)
    return [line.decode("ascii")[:-1] for line in actual], b.sha(b.payload(inputs) + b"".join(actual))


def contract(graph, parts, binary, sessions):
    """Only independently checked fields are claimed. Each depends on its exact prefix."""
    rows, source, ids = [], {}, []
    b.check(len(sessions) == 4, "probe count")
    for n, session in enumerate(sessions, 1):
        chain = f"public-{n}"
        inputs = [x["command"] for x in session]
        actual, receipt = observe(binary, inputs)
        b.check(7 <= len(session) <= 14, "probe length")
        for j, (spec, response) in enumerate(zip(session, actual, strict=True), 1):
            anchor = spec["file"] + ":" + spec["paragraph"]
            name, start, end, _ = parts[anchor]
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
            prop = dict(program="Harbor", entry="main", case=key, claim_id=key, chain_id=chain,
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
    index = Index(settled, {"Harbor": dict(confirmed_ids=ids)})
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
    graph, parts = structure()
    visible = json.loads((b.ROOT / "visible.json").read_bytes())
    with tempfile.TemporaryDirectory() as temp:
        binary = Path(temp) / "desk"
        b.compile_original(binary)
        example = visible["example"]
        output, receipt = observe(binary, example)
        b.emit("example", dict(commands=example, responses=output, receipt=receipt))
        snapshot, size = contract(graph, parts, binary, visible["probes"])
    roots = sorted(set(parts) | {p.name for p in b.SRC.glob("*.cob")})
    for root in roots:
        view = project(graph, root)
        b.emit("view", dict(data=view, digest=b.sha(encode(view))))
    b.emit("complete", dict(head=b.os.environ["GITHUB_SHA"], graph=graph["content_sha256"],
                            stats=graph["statistics"], views=len(roots), confirmed=size,
                            controls=3, index=snapshot, repeats=2))


if __name__ == "__main__":
    main()
