"""Positive provenance at three ingress boundaries, plus exact-content exclusion.

Nodes come only from the supervisor-owned receipt store. No path, display label
or candidate-supplied provenance is an input to an admission decision.
"""
from tools.posttran_pair.protocol import HEX, require, sha

CONTEXT = "a2261a6b076e33360ef6350c1d91172be4f4f6df61de98c215af57dcb4dd9d37"
PROJECTION = "0936b95b3c0f082a68409fc2f46684c0c735797ff82caecb2bd354ee396ce182"


def admit_static(channel, raw, denied):
    expected = {"model-context": CONTEXT, "graph-retrieval": PROJECTION}
    digest = sha(raw)
    require(channel in expected and expected[channel] == digest and digest not in denied, "static-ingress")
    return digest


def admit_lineage(tip, arm, operation, nodes, trusted_events, denied):
    """Walk hash-bound receipts transitively. Only internally witnessed events can produce candidates."""
    from tools.posttran_pair.protocol import canonical
    require(arm in ("graph-on","graph-off") and HEX.fullmatch(operation), "lineage-scope")
    active, visited = set(), set()
    def visit(event):
        require(event in trusted_events and event in nodes and event not in denied, "untrusted-event")
        if event in visited:
            return
        require(event not in active and len(active) < 64 and len(visited) < 256, "lineage-depth")
        row = nodes[event]
        require(sha(canonical(row)) == event and set(row) == {"arm","operation","kind","content","parents"} and
                row["arm"] == arm and row["operation"] == operation and HEX.fullmatch(row["content"]) and
                row["content"] not in denied and type(row["parents"]) is list, "lineage-join")
        require(row["kind"] in ("provider-source","provider-plan","provider-analysis","score-history","worker-build","public-evaluation") and
                (row["kind"] in ("provider-source","provider-plan","provider-analysis","score-history") or len(row["parents"]) == 1), "lineage-producer")
        active.add(event)
        for parent in row["parents"]:
            visit(parent)
        active.remove(event)
        visited.add(event)
    visit(tip)
    return nodes[tip]["content"]
