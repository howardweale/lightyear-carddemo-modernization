"""Adapters for the two frozen public catalogs. No answer files are read."""
from copy import deepcopy
import json
import re

from .core import (Evidence, Refused, Stale, admit, digest, encode,
                   provenance_closure, settle_dependencies)

PREFIX = "work/inputs/"
CATALOG = PREFIX + "catalog/claims.json"
PC_RECEIPT = PREFIX + "receipts/INTCALC-PUBLIC-EVIDENCE.json"
W_RECEIPT = PREFIX + "receipts/POSTTRAN-public-32.json"
W_INPUTS = PREFIX + "receipts/POSTTRAN-input-receipt.json"


def _source_path(name):
    if name.startswith("spec/mainframe/"):
        return PREFIX + name
    return PREFIX + "spec/mainframe/public-source/" + name


def anchor(inputs, row):
    source = row["source"]
    raw = inputs.read(_source_path(source["file"]))
    if digest(raw) != source["source_sha256"]:
        raise Stale("source-digest")
    lines = raw.decode("utf8").splitlines()
    start, end = source.get("lines", [source.get("line"), source.get("line")])
    if type(start) is not int or type(end) is not int or not 1 <= start <= end <= len(lines):
        raise Refused("source-span")
    graph_path = PREFIX + "graph/" + row["program"] + ".json"
    graph_raw = inputs.read(graph_path)
    if digest(graph_raw) != source["projection_sha256"]:
        raise Stale("graph-digest")
    graph = inputs.json(graph_path)
    if row["program"] == "POSTTRAN":
        matches = [edge for edge in graph if digest(encode(edge)) == source["edge_sha256"]]
        if len(matches) != 1:
            raise Refused("missing-map-anchor")
        edge = matches[0]
        if (edge["source_sha256"] != source["source_sha256"] or edge["line"] != start
                or edge["file"] != source["file"] or edge["subject"] != source["node"]
                or edge["excerpt"].strip() != lines[start - 1].strip()):
            raise Stale("map-source-join")
        # This source-only projection does not anchor the runtime stderr emitter.
        matches_scope = not row["claim"].startswith("The recorded stderr")
        roots = [source["edge_sha256"]]
        provenance_closure({"nodes": [{"id": roots[0], "properties": {
            "provenance": "public-source", "visibility": "public"},
            "source": [{"path": _source_path(source["file"])[len(PREFIX):]}]}]}, roots)
    else:
        nodes = [n for n in graph["nodes"] if n["id"] == source["node"] or
                 n.get("name") == source["node"]]
        if len(nodes) != 1:
            raise Refused("missing-map-anchor")
        roots = [nodes[0]["id"]]
        if not any(s["path"] == source["file"] and
                   s["line_start"] <= end and s["line_end"] >= start
                   for s in nodes[0].get("source", [])):
            raise Refused("source-span-map-join")
        if "edge" in source:
            edges = [e for e in graph["edges"] if e["id"] == "edge:" + source["edge"]]
            if len(edges) != 1:
                raise Refused("missing-map-edge")
            roots.extend([edges[0]["source"], edges[0]["target"]])
        if "layout_node" in source:
            roots.append(source["layout_node"])
            layout = inputs.read(PREFIX + "spec/mainframe/copybooks/CVACT01Y.cpy")
            if digest(layout) != source["layout_source_sha256"]:
                raise Stale("layout-digest")
        provenance_closure(graph, roots)
        matches_scope = True
    return matches_scope, {"kind": "map-source", "path": graph_path,
                            "sha256": digest(graph_raw), "roots": roots,
                            "lines": [start, end]}


def pc_witness(inputs, row):
    raw = inputs.read(PC_RECEIPT)
    receipt = inputs.json(PC_RECEIPT)
    obs = row["observation"]
    if (digest(raw) != obs["public_evidence_sha256"] or
            receipt["public_reference_run"] != obs["reference_run"] or
            receipt["attempt"] != obs["attempt"] or
            receipt["graph_projection_sha256"] != row["source"]["projection_sha256"]):
        raise Stale("reference-applicability")
    case = receipt["cases"].get(row["case"])
    if not case:
        raise Refused("missing-witness")
    expected_inputs = {k: v["sha256"] for k, v in case["public_inputs"].items()}
    channel = case["outputs"].get(obs["channel"])
    if (expected_inputs != obs["input_digests"] or not channel or
            channel["sha256"] != obs["channel_sha256"] or
            case["expected_json_sha256"] != obs["expected_json_sha256"]):
        raise Stale("witness-digest")
    claim = row["claim"]
    if claim.startswith("stdout ends"):
        data = ("\n".join(case["stdout_ascii_lines"]) + "\n").encode("ascii")
        ok = (digest(data) == channel["sha256"] and len(data) == channel["bytes"] and
              data.endswith(b"FILE STATUS IS: NNNN0023\nABENDING PROGRAM\n"))
    elif claim == "The pinned runtime returned 12 with zero stderr bytes.":
        ok = case["exit"] == 12 and channel["bytes"] == 0 and channel["sha256"] == digest(b"")
    elif claim.startswith("The output retained both keys."):
        ok = (case["balance_cents_before"] == {"00000000011": 150000, "00000000022": 250000}
              and case["balance_cents_after"] == {"00000000011": 152652, "00000000022": 250000})
    elif claim == "Whether the physical VSAM write sequence matches z/OS.":
        ok = False
    else:
        raise Refused("unsupported-public-assertion")
    proof = {"kind": "visible-run-receipt", "path": PC_RECEIPT, "sha256": digest(raw),
             "run": obs["reference_run"], "attempt": obs["attempt"],
             "input_digests": expected_inputs, "channel": obs["channel"],
             "output_sha256": channel["sha256"], "bytes": channel["bytes"],
             "limit": "Reviewed public receipt; raw output archive not acquired"}
    return ok, [channel["sha256"]], [proof]


def w_witness(inputs, row):
    summary = inputs.json(W_RECEIPT)
    input_raw = inputs.read(W_INPUTS)
    if digest(input_raw) != summary["catalog_sha256"]:
        raise Stale("run-input-manifest-join")
    case_inputs = inputs.json(W_INPUTS)["cases"][row["case"]]
    expected_inputs = {k: v["sha256"] for k, v in case_inputs["dds"].items()}
    obs = row["observation"]
    if (expected_inputs != obs["inputs"] or case_inputs["absent_dds"] != obs["absent_inputs"]):
        raise Stale("input-digest")
    proof, data = [], []
    for member in (obs["capture_member"], obs["repeat_member"]):
        key = PREFIX + "receipts/POSTTRAN/" + member
        origin = inputs.items.get(key, {}).get("source", {})
        if (origin.get("run") != obs["reference_run"] or origin.get("attempt") != obs["attempt"]
                or origin.get("review_archive_sha256") != obs["archive_sha256"]):
            raise Stale("reference-applicability")
        raw = inputs.read(key)
        data.append(raw)
        proof.append({"kind": "visible-run-capture", "path": key, "sha256": digest(raw),
                      "run": origin["run"], "attempt": origin["attempt"],
                      "input_digests": expected_inputs, "absent_inputs": obs["absent_inputs"],
                      "bytes": len(raw)})
    if len(data[0]) != obs["bytes"] or digest(data[0]) != obs["member_sha256"]:
        raise Stale("output-digest", observations=[digest(x) for x in data], receipts=proof)
    claim = row["claim"]
    if claim.startswith("The 430-byte reject record contains ASCII "):
        value = re.fullmatch(r"The 430-byte reject record contains ASCII (\d{4}) at bytes \[350,354\)\.", claim)
        ok = bool(value) and all(len(x) == 430 and x[350:354] == value[1].encode() for x in data)
    elif claim.startswith("stdout contains the complete LF-terminated line "):
        line = claim.removeprefix("stdout contains the complete LF-terminated line ").removesuffix(".").encode()
        ok = all(line + b"\n" in x.splitlines(keepends=True) for x in data)
    elif claim == "The pinned runtime returned process exit 12.":
        ok = all(json.loads(x)["returncode"] == 12 for x in data)
    elif claim == "The exported TRANFILE after-image contains one 350-byte record.":
        ok = all(len(x) == 350 for x in data)
    elif claim.startswith("The recorded stderr starts with "):
        ok = all(x.startswith(b"TWIN-CEE3ABD=+0000000999\n") for x in data)
    elif claim == "Behavior after an externally induced account-REWRITE invalid key.":
        ok = False
    else:
        raise Refused("unsupported-public-assertion")
    return ok, [digest(x) for x in data], proof


def build_public(inputs):
    """Reproduce the exact reviewed propositions, recomputing their evidence states."""
    catalog = inputs.json(CATALOG)
    result = []
    for original in catalog:
        original = deepcopy(original)
        reviewed_id = original.pop("claim_id")
        if digest(encode(original)) != reviewed_id:
            raise Refused("reviewed-claim-content-hash")
        # The admitted proposition and exact review remain narrow, public and pinned.
        original.pop("state")
        obs = original["observation"]
        representation = {"scope": original["scope"]}
        if "430-byte reject" in original["claim"]:
            representation.update(encoding="ASCII", record_bytes=430, byte_range=[350, 354],
                                  signed=False, scale=0, width=4)
        elif original["claim"].startswith("The output retained"):
            representation.update(encoding="ASCII DISPLAY", record_bytes=300, byte_range=[12, 24],
                                  signed=True, scale=2, picture="S9(10)V99", width=12)
        elif "stdout" in original["claim"] or "stderr" in original["claim"]:
            representation.update(encoding="ASCII", stream=obs.get("channel",
                                  "stderr" if "stderr.bin" in obs.get("capture_member", "") else "stdout"),
                                  line_ending="LF", order="As stated in the complete proposition")
        elif "350-byte record" in original["claim"]:
            representation.update(encoding="ASCII", record_bytes=350, records=1)
        else:
            representation.update(encoding="recorded process status", scale=0)
        proposition = dict(original, claim_id=reviewed_id,
                           chain_id=original["program"] + ":" + original["case"],
                           depends_on=[], representation=representation,
                           applicability={"public_case": original["case"],
                               "input_set_sha256": digest(encode(obs.get("inputs", obs.get("input_digests")))),
                               "runtime_scope": original["scope"], "reference_attempt": obs["attempt"]})
        evidence = Evidence(reviewed=True)
        try:
            evidence.anchor, proof = anchor(inputs, original)
            evidence.receipts.append(proof)
        except Stale as error:
            evidence.stale = True
            evidence.observations.extend(error.observations)
            evidence.receipts.extend(error.receipts)
            evidence.missing.append(str(error))
        except Refused as error:
            evidence.forbidden = "provenance" in str(error) or "forbidden" in str(error)
            evidence.missing.append(str(error))
        try:
            witness = pc_witness if original["program"] == "INTCALC" else w_witness
            evidence.witness, evidence.observations, proofs = witness(inputs, original)
            evidence.receipts.extend(proofs)
        except Stale as error:
            evidence.stale = True
            evidence.observations.extend(error.observations)
            evidence.receipts.extend(error.receipts)
            evidence.missing.append(str(error))
        except Refused as error:
            evidence.forbidden |= "provenance" in str(error) or "forbidden" in str(error)
            evidence.missing.append(str(error))
        if not evidence.anchor:
            evidence.missing.append("Matching graph anchor for the exact proposition")
        if not evidence.witness:
            evidence.missing.append("Discriminating observation for this exact proposition")
        result.append(admit(proposition, evidence))
    return settle_dependencies(result)
