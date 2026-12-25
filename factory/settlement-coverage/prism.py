"""Source adapter for the Breakwater free-format subset, plus transitive package selection."""
import re
from collections import defaultdict, deque
from lightyear_knowledge_graph.model import KnowledgeGraph, evidence
from lightyear_spectrum.core import digest, encode, Refused


def insist(ok, reason):
    if not ok:
        raise Refused(reason)


def parse_unit(text):
    """Refuse unsupported data mutations. No guessed edges for dynamic calls."""
    for n, raw in enumerate(text.splitlines(), 1):
        line = raw.split("*>", 1)[0].strip().lower().rstrip(".")
        if not line:
            continue
        if re.search(r"\bcall\b", re.sub(r'"[^"]*"', " ", line)):
            call = re.fullmatch(r'call static "(\w+)" using bw-block', line)
            insist(call, "unresolved-call")
            yield n, "CALLS", call[1] + ".cob"
            continue
        if line.startswith("copy "):
            insist(line == 'copy "bw.cpy"', "unknown-layout")
            yield n, "COPIES", "bw.cpy"
            continue
        if line.startswith("procedure division"):
            continue
        expr = re.sub(r'"[^"]*"', " ", line)
        if "bw-" not in expr:
            continue
        target = re.match(r"compute\s+((?:bw|a)-[a-z0-9-]+)\s*=", expr)
        if not target:
            target = re.fullmatch(r"(?:move|add|subtract)\s+(?:[\w-]+\s+)?"
                                  r"(?:to|from)\s+((?:bw|a)-[a-z0-9-]+)", expr)
        if target:
            if target[1].startswith("bw-"):
                yield n, "WRITES", target[1]
                if expr.startswith(("add ", "subtract ")):
                    yield n, "READS", target[1]
            expr = expr[:target.start(1)] + expr[target.end(1):]
        else:
            insist(not re.search(r"\b(move|add|subtract|compute|multiply|divide|initialize|"
                                  r"set|accept|string|unstring|inspect|read|write|into|giving)\b",
                                  expr), "unclassified-write:" + str(n))
        for field in sorted(set(re.findall(r"\bbw-[a-z0-9-]+", expr))):
            yield n, "READS", field


def extract(files):
    """Files must be a digest-checked public map of basenames to bytes."""
    inputs = [dict(id=k, path=k, sha256=digest(v)) for k, v in sorted(files.items())]
    graph = KnowledgeGraph("breakwater", inputs, {
        "CALLS": "static target", "COPIES": "shared layout",
        "READS": "direct read", "WRITES": "direct assignment"})
    for name in sorted(files):
        graph.add_node(name, "source", name, properties={"visibility": "public"},
                       evidence_items=[evidence(name, name, 1, len(files[name].splitlines()))])
    for n, line in enumerate(files["bw.cpy"].decode("ascii").splitlines(), 1):
        match = re.fullmatch(r"\s*0[24] (bw-[\w-]+) pic [x9()0-9]+\.", line)
        if match:
            graph.add_node(match[1], "field", match[1], properties={"visibility": "public"},
                           evidence_items=[evidence("bw.cpy", "bw.cpy", n)])
    rules = {}
    for name, contents in sorted(files.items()):
        if name == "bw.cpy":
            continue
        text = contents.decode("ascii")
        symbol = name[:-4].upper()
        insist(name == symbol.lower() + ".cob" and
               re.search(r"(?im)^\s*program-id\.\s+" + symbol + r"\.\s*$", text), "wrong-unit")
        rule = re.findall(r"(?m)^\s*\*> RULE ([A-Z0-9]+) (.+)$", text)
        insist(len(rule) == 1 and rule[0][0] == symbol, "missing-rule:" + name)
        rules[symbol] = {"unit": name, "title": rule[0][1]}
        for lineno, relation, target in parse_unit(text):
            insist(target in graph.nodes, "unresolved-reference:" + name + ":" + target)
            graph.add_edge(name, relation, target, evidence_items=[evidence(name, name, lineno)])
    return graph.to_dict(), rules


class Package:
    """Read the actual graph. Recover writers of read fields even outside the call tree."""
    def __init__(self, graph):
        self.graph_digest = graph["content_sha256"]
        self.files = {s["id"]: s["sha256"] for s in graph["sources"]}
        self.edges = defaultdict(set)
        self.writers = {}
        self.locators = {}
        for edge in graph["edges"]:
            a, rel, b = (edge[k] for k in ("source", "relation", "target"))
            self.edges[a].add((rel, b))
            if rel == "WRITES":
                self.writers.setdefault(b, set()).add(a)
            self.locators[a, rel, b] = sorted({v["line_start"] for v in edge["evidence"]})

    def closure(self, root, *, writers=True):
        insist(root in self.files, "unknown-package")
        why = {root: ["root"]}
        todo = deque([root])
        while todo:
            unit = todo.popleft()
            for rel, value in sorted(self.edges[unit]):
                if rel in ("CALLS", "COPIES"):
                    targets = [value]
                elif writers and rel == "READS":
                    targets = sorted(self.writers.get(value, ()))
                else:
                    continue
                for target in targets:
                    if target not in why:
                        why[target] = [unit, rel, value, self.locators[unit, rel, value]]
                        if rel == "READS":
                            why[target].append(self.locators[target, "WRITES", value])
                        todo.append(target)
        return why

    def request(self, query):
        """Allow a business request or an explicit program or writer query."""
        insist(isinstance(query, str) and 0 < len(query) <= 200, "query-length")
        q = query.strip().lower()
        if re.fullmatch(r"writers bw-[a-z0-9-]+", q):
            field = q.split()[1]
            writers = self.writers.get(field)
            insist(writers, "no-known-writer")
            return {name: ["WRITES", field, self.locators[name, "WRITES", field]]
                    for name in sorted(writers)}
        business = ("give me everything required to implement settlement, including "
                    "validation, account updates, reconciliation, error handling and recovery.")
        root = "settle.cob" if q in ("settlement", business) else q
        insist(root.endswith(".cob"), "unsupported-request")
        return self.closure(root)

    def manifest(self, query):
        reasons = self.request(query)
        return {"projection": self.graph_digest, "paths": reasons,
                "pins": {k: self.files[k] for k in reasons},
                "digest": digest(encode(reasons))}
