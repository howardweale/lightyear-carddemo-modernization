"""Bounded retrieval over the public graph and confirmed Spectrum r1 rows only."""
import re
from lightyear_spectrum.core import (Evidence, Refused, admit, digest, encode,
                                     provenance_closure, settle_dependencies)
from lightyear_spectrum.retrieval import Index
from prism import Package, insist

TOPICS = {
    "validation": ["EMPTX", "BORDX", "RCPTX", "MARKX"],
    "posting": ["BOOKD", "CAPXX", "RISKX", "FUNDX"],
    "settlement": ["PAIDO", "DECLO", "DONED", "BACKD"],
    "recovery": ["RACEX", "BUSYX", "SAVEK", "SAMEX"],
}
QUESTION = ("Give me everything required to implement settlement, including validation, "
            "account updates, reconciliation, error handling and recovery.")
CAP = 17000
LIMIT = 5


def confirm(files, graph, probes, observations):
    """Two independent executions and the reviewed exact expectation must agree."""
    labels = [(topic, code) for topic, codes in TOPICS.items() for code in codes]
    insist(len(probes) == len(labels) == 16, "probe-count")
    rows = []
    used = set()
    for i, (probe, (topic, label)) in enumerate(zip(probes, labels, strict=True)):
        pid = probe["id"]
        line, file, inp, out = (probe[k] for k in ("line", "unit", "input", "expect"))
        insist(pid == f"V{i+1:02d}" and probe["topic"] == topic and out[:5] == label, "scope")
        insist(len(inp) == 108 and len(out) == 89 and inp[1:7] not in used and
               100001 <= int(inp[1:7]) <= 100016 and inp.isalnum() and out.isalnum(), "shape")
        used.add(inp[1:7])
        anchor = files[file].decode("ascii").splitlines()
        insist(type(line) is int and 1 <= line <= len(anchor) and
               anchor[line-1].strip().rstrip(".") == f'move "{out[:4]}" to bw-status',
               "source-anchor")
        insist(file in provenance_closure(graph, [file]), "provenance")
        observed = [run[i] for run in observations]
        insist(observed == [out, out], "public-observation")
        prop = dict(program="Breakwater", entry="SETTLE", case=pid, claim_id=pid,
                    chain_id=topic, condition=inp, claim=out, scope="reviewed public one-step input",
                    source=dict(file=file, node=file, line=line, projection_sha256=graph["content_sha256"]),
                    observation={"channel": "stdout"}, representation="ASCII", depends_on=[],
                    applicability="Only this supplied restored input and portable runtime")
        proof = Evidence(anchor=True, witness=True, reviewed=True, observations=observed,
                         receipts=[digest(encode([pid, inp, out, file, line, digest(files[file])]))])
        rows.append(admit(prop, proof))
    return settle_dependencies(rows)


class Catalog:
    """Use the actual r1 admission and materialization. No changes to the STEP15 API."""
    def __init__(self, files, graph, rows):
        self.pkg = Package(graph)
        self.files = files
        self.index = Index(rows, {"Breakwater": {"confirmed_ids": [r["claim_id"] for r in rows]}})
        self.anchors = {r["claim_id"]: [r["source"]["file"], r["source"]["line"]] for r in rows}
        insist(len(self.index.rows) == len(self.anchors) == 16, "incomplete-index")
        self.snapshot = self.index.snapshot
        self.core = self.pkg.closure("settle.cob")
        self.units = set(files) - {"bw.cpy"}
        self.cards = {}
        for topic in TOPICS:
            self.cards[topic] = self.spectrum(topic)

    def spectrum(self, topic):
        insist(topic in TOPICS, "unknown-topic")
        idx = self.index
        insist(digest(encode(dict(rows=idx.rows, cores=idx.cores))) == self.snapshot, "stale-index")
        result = {}
        for row in idx.rows:
            if row["chain_id"] == topic:
                insist(row["program"] == "Breakwater" and row["entry"] == "SETTLE", "wrong-entry")
                key = row["claim_id"]
                result[key] = dict(input=row["condition"], reply=row["claim"],
                                   source=self.anchors[key], applies=row["applicability"])
        insist(len(result) == 4, "missing-topic")
        return encode(result)

    def materialize(self, arm, query):
        """Filename requests in A and D. Functional and writer queries in B and C."""
        insist(arm in ("A", "B", "C", "D") and isinstance(query, str)
               and 0 < len(query) <= 512 and re.fullmatch(r"[A-Za-z0-9 ._,-]+", query), "request")
        q = query.strip().lower()
        files, aids = set(), {}
        if q == "all" and arm in ("C", "D"):
            files = self.units.copy()
            if arm == "C":
                aids["paths.json"] = encode(self.pkg.request(QUESTION))
        elif arm == "A":
            files = set(q.split())
            insist(files and files <= self.units, "unknown-source")
        elif arm in ("B", "C"):
            if q.startswith("contracts "):
                insist(arm == "C", "contract-rights")
                topics = list(TOPICS) if q == "contracts all" else q[10:].split()
                insist(topics and len(set(topics)) == len(topics), "contract-query")
                for topic in topics:
                    aids["claims-" + topic + ".json"] = self.spectrum(topic)
            else:
                data = self.pkg.request(q)
                files = set(data) - {"bw.cpy"}
                aids["links-" + digest(encode(data))[:12] + ".json"] = encode(data)
        else:
            raise Refused("request-outside-arm")
        result = dict(aids)
        for name in sorted(files):
            payload = self.files[name]
            insist(digest(payload) == self.pkg.files[name], "changed-source")
            result[name] = payload
        return result

    def exchange(self, arm, requests):
        """Recompute from the ordered request history. A refusal never releases partial bytes."""
        insist(type(requests) is list and 1 <= len(requests) <= LIMIT, "query-count")
        packets, log = {}, []
        for query in requests:
            batch = self.materialize(arm, query)
            new = {k: v for k, v in batch.items() if k not in packets}
            insist(new, "duplicate-request")
            packets.update(new)
            total = sum(map(len, packets.values()))
            if arm in ("A", "B"):
                insist(total <= CAP, "byte-cap")
            log.append(dict(request=query, added={k: digest(v) for k, v in sorted(new.items())},
                            cumulative_bytes=total))
        return packets, log

    def verify_delivery(self, arm, requests, log):
        packets, actual = self.exchange(arm, requests)
        insist(encode(actual) == encode(log), "delivery-mismatch")
        if arm in ("C", "D"):
            insist(self.units <= packets.keys(), "full-source-required")
        if arm == "C":
            insist(all("claims-" + k + ".json" in packets for k in TOPICS), "missing-contracts")
        return packets

    def verify_attempts(self, arm, attempts):
        """Count refusals against the same five slots. No delivered bytes on refusal."""
        insist(type(attempts) is list and 1 <= len(attempts) <= LIMIT, "attempt-count")
        queries, log = [], []
        for entry in attempts:
            insist(type(entry) is dict and type(entry.get("request")) is str, "attempt")
            query = entry["request"]
            try:
                _, actual = self.exchange(arm, queries + [query])
            except Refused as error:
                insist(entry == dict(request=query, refused=str(error)), "invented-refusal")
            else:
                insist(encode(entry) == encode(actual[-1]), "changed-attempt")
                queries.append(query)
                log.append(entry)
        return self.verify_delivery(arm, queries, log)
