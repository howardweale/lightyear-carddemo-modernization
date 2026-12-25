"""Public-only structural and behavioral views for Meridian."""
import re
import sys


# Reviewed source locations for the public snapshots, in probe order.
# Omitting a binding or changing the branch requires another review.
LOCATIONS = (
    ("post.cob", "BOOKD", 49), ("post.cob", "DUPLX", 16),
    ("creditfx.sql", "SENDO", 36), ("resume.cob", "DONED", 38),
    ("resume.cob", "MARKK", 19), ("resume.cob", "SAMEX", 13),
    ("post.cob", "IMSEX", 23), ("post.cob", "RETRX", 38),
    ("brpack.asm", "PACKX", 36), ("creditfx.sql", "TIMEX", 21),
    ("guard.cob", "BORDX", 41), ("guard.cob", "ORPHX", 61),
    ("resume.cob", "RETRX", 28), ("resume.cob", "BUSYX", 14),
    ("guard.cob", "CKPTX", 78),
)


def branch_matches(n, inp, anchor):
    state = inp[51:]
    if n == 12:
        return (anchor == 61 and state[31] == "W" and state[72] == "S"
                and state[73:79] != state[32:38])
    if n == 15:
        return (anchor == 78 and state[31] == state[95] == "S"
                and state[96:102] == state[32:38] and state[102:106] != state[67:71])
    return True


def acquire(source, repo, examples, emit):
    sys.path.insert(0, str(repo / "src"))
    from lightyear_knowledge_graph.model import KnowledgeGraph, evidence
    from lightyear_knowledge_graph.query import neighborhood
    from lightyear_spectrum.core import Evidence, Refused, admit, digest, encode, provenance_closure, settle_dependencies
    from lightyear_spectrum.retrieval import Index

    files = sorted(p for p in source.iterdir() if p.suffix != ".md")
    text = {p.name: p.read_text("ascii").splitlines() for p in files}
    sources = [dict(id=p.name, path=p.name, sha256=digest(p.read_bytes())) for p in files]
    g = KnowledgeGraph("meridian", sources, {
        "CALLS": "static call at source line", "USES": "display field reference",
        "COPIES": "copybook", "BINDS": "explicit integration mapping, not execution evidence"})
    for name, lines in text.items():
        g.add_node(name, "source", name, properties={"visibility": "public"},
                   evidence_items=[evidence(name, name, 1, len(lines))])
    fields = set()
    for book in ("record.cpy", "reply.cpy"):
        for n, line in enumerate(text[book], 1):
            match = re.match(r"\s*\d+ (br-[\w-]+)\s+pic ", line)
            if match:
                k = match[1]
                fields.add(k)
                g.add_node(k, "field", k, properties={"visibility": "public"},
                           evidence_items=[evidence(book, book, n)])
    bindings = {"GUARDREC": "guard.cob", "POSTWIRE": "post.cob", "RESUMEP": "resume.cob",
                "BRPACK": "brpack.asm", "BRTARIF": "brtarif.pli", "CREDITFX": "creditfx.sql"}
    seen = set()
    for name, lines in text.items():
        if not name.endswith(".cob"):
            continue
        for n, line in enumerate(lines, 1):
            cite = [evidence(name, name, n)]
            for symbol in re.findall(r'call static "(\w+)"', line):
                seen.add(symbol)
                g.add_edge(name, "CALLS", bindings[symbol], evidence_items=cite)
            for copy in re.findall(r'copy "([\w.]+)"', line):
                g.add_edge(name, "COPIES", copy, evidence_items=cite)
            for k in sorted(fields.intersection(re.findall(r"br-[\w-]+", line))):
                g.add_edge(name, "USES", k, evidence_items=cite)
    if seen != set(bindings) or len(fields) != 35:
        raise ValueError("source inventory")
    for name, pattern, target in [
        ("restart.jcl", "EXEC PGM=MERIDIAN", "main.cob"),
        ("restart.jcl", "BRKSDS", "checkpt.vsam"),
        ("post.cob", "br-parent", "readprof.cpy"),
        ("readprof.cpy", "profile-child", "mandate.dbd"),
        ("post.cob", "BOOKD", "ledger.db2"),
        ("resume.cob", "DONED", "ledger.db2"),
        ("resume.cob", "MARKK", "checkpt.vsam"),
    ]:
        line = next(n for n, x in enumerate(text[name], 1) if pattern in x)
        g.add_edge(name, "BINDS", target, evidence_items=[
            evidence(name, name, line, method="declared-adapter", confidence="declared")])
    graph = g.to_dict()
    for name in sorted(text):
        view = neighborhood(graph, name, depth=1, audience="implementer")
        links = sorted([e["source"], e["relation"], e["target"],
                        sorted({v["line_start"] for v in e["evidence"]})] for e in view["edges"])
        if not links:
            raise ValueError("isolated asset " + name)
        emit("view", dict(name=name, links=links, digest=digest(encode(links))))

    if len(examples) != len(LOCATIONS):
        raise ValueError("incomplete source bindings")
    if branch_matches(12, examples[11][0], 54) or branch_matches(15, examples[14][0], 72):
        raise ValueError("absent branch accepted for a populated record")
    claims, keys = [], []
    for n, (inp, out, name) in enumerate(examples, 1):
        file, result, anchor = LOCATIONS[n-1]
        if (file != name or result != out[:5] or not branch_matches(n, inp, anchor)
                or not re.search(r"""["']""" + result[:4] + r"""[DOK]?["']""", text[file][anchor-1])):
            raise ValueError("unreviewed source location " + str(n))
        if name not in provenance_closure(graph, [name]):
            raise ValueError("missing source")
        key = f"probe-{n:02d}"
        prop = dict(program="Meridian", entry="MERIDIAN", case=key, claim_id=key,
                    chain_id="payment" if n <= 6 else key, condition=inp, claim=out,
                    source=dict(file=name, lines=[anchor, anchor], node=name,
                                projection_sha256=graph["content_sha256"]),
                    scope="exact public portable reply",
                    observation=dict(channel="stdout", ordinal=n), representation="ASCII",
                    applicability="one supplied restored snapshot on the portable host only",
                    depends_on=[keys[-1]] if 2 <= n <= 6 else [])
        proof = Evidence(anchor=True, witness=True, reviewed=True,
                         observations=[out], receipts=[digest(encode([inp, out]))])
        claims.append(admit(prop, proof))
        keys.append(key)
    settled = settle_dependencies(claims)
    index = Index(settled, {"Meridian": dict(confirmed_ids=keys)})
    missing = admit(prop, Evidence(anchor=True, witness=True, observations=[out]))
    conflict = admit(prop, Evidence(anchor=True, witness=True, reviewed=True, observations=[out, "different"]))
    orphan = settle_dependencies(claims[1:])
    if (missing["state"] != "unconfirmed" or conflict["state"] != "disputed/stale"
            or any((row["state"] == "confirmed") == (row["chain_id"] == "payment") for row in orphan)
            or len(index.rows) != len(examples)):
        raise ValueError("admission controls")
    # This study compares fixed public evidence packets. The current live API
    # permits STEP15 only. Prove scope enforcement without aliasing MERIDIAN.
    try:
        index.retrieve(role="builder", query={"program": "Meridian", "entry": "MERIDIAN"},
                       feedback=None, history=[], framing={})
    except Refused as exc:
        if str(exc) != "query-scope":
            raise
    else:
        raise ValueError("unexpected change in live retrieval scope")
    packet = {row["claim_id"]: row for row in index.rows}
    if len(packet) != len(keys):
        raise ValueError("duplicate public claims")
    for key, (inp, out, name), binding in zip(keys, examples, LOCATIONS, strict=True):
        row = packet[key]
        if (row["program"], row["entry"], row["condition"], row["claim"]) != (
                "Meridian", "MERIDIAN", inp, out):
            raise ValueError("wrong public example")
        emit("observation", dict(id=key, condition=inp, claim=out,
                                 applicability=row["applicability"], source=[name, binding[2]]))
    return dict(graph=graph["content_sha256"], stats=graph["statistics"], views=len(text),
                index=index.snapshot, confirmed=len(index.rows), controls=3, wrong_branches_rejected=2,
                spectrum_mode="fixed-public-packet", live_query="query-scope")
