"""Source-derived obligations; reachability is never inferred from naming."""
from collections import defaultdict
from hashlib import sha256
import re

from .model import canonical


def build_targets(model):
    result, identities = [], set()

    def add(program, entry, category, kind, source, detail):
        target = {"program": program, "entry": entry, "category": category,
                  "kind": kind, "source": source, "detail": detail}
        identity = sha256(canonical(target)).hexdigest()
        if identity not in identities:
            identities.add(identity)
            result.append({"target_id": identity[:24], **target})

    writers, channels = defaultdict(list), defaultdict(list)
    called = {c["target"].upper() for p in model["programs"] for q in p["paragraphs"]
              for c in q["calls"] if not c["dynamic"]}
    manifest_text = " ".join(s["text"] for s in model["job_steps"])
    for program in model["programs"]:
        name = program["program"]
        fields = {f["name"]: f for f in program["fields"]}
        date_fields = set()
        for field in program["fields"]:
            lineage, parent = [field["name"]], field["parent"]
            while parent is not None:
                ancestor = program["fields"][parent]
                lineage.append(ancestor["name"])
                parent = ancestor["parent"]
            if re.search(r"(?:^|-)(?:DATE|CCYY|YYYY|YYMM\w*|LEAP|MONTH|YEAR|MM|DD)(?:$|-)", "-".join(lineage)):
                date_fields.add(field["name"])
        dd_by_fd = {f["file"]: f["dd"] for f in program["files"]}
        for record_id in program["records"]:
            record = program["fields"][record_id]
            if record["fd"] in dd_by_fd:
                channels[dd_by_fd[record["fd"]]].append((program, record))
        for field in program["fields"]:
            if field["occurs"]["max"] != 1 or "depending_on" in field["occurs"]:
                pending, names = [field["id"]], set()
                while pending:
                    item = program["fields"][pending.pop()]
                    names.add(item["name"])
                    pending.extend(item["children"])
                procedure = " ".join(q["text"] for q in program["paragraphs"])
                if "depending_on" not in field["occurs"] and not any(re.search(r"(?<![\w-])" + re.escape(n) + r"(?![\w-])", procedure) for n in names):
                    continue
                add(name, None, "C3", "occurs-capacity", field["source"],
                    {"field": field["name"], **field["occurs"]})
        for paragraph in program["paragraphs"]:
            entry, text = paragraph["name"], paragraph["text"]
            effects = [x for x in paragraph["io"] if x["verb"] in ("WRITE", "REWRITE", "DELETE", "RELEASE")]
            sql_changes = [s for s in paragraph["sql"] if re.search(r"\b(INSERT|UPDATE|DELETE|MERGE)\b", s["text"])]
            if effects or sql_changes or paragraph["return_codes"]:
                add(name, entry, "C2", "observable-paragraph", paragraph["source"],
                    {"io": effects, "sql": sql_changes, "return_codes": paragraph["return_codes"]})
            # Keep the actual predicates, not a guessed natural-language rule.
            tokens = paragraph["tokens"]
            for i, token in enumerate(tokens):
                if token["text"] not in ("IF", "WHEN", "UNTIL", "COMPUTE", "ADD", "SUBTRACT", "MOVE", "WRITE"):
                    continue
                stop = next((j for j in range(i + 1, len(tokens)) if tokens[j]["text"] in
                             (".", "END-IF", "END-EVALUATE", "IF", "WHEN", "MOVE", "PERFORM", "GO", "END-PERFORM",
                              "CALL", "EXEC", "READ", "WRITE", "DISPLAY", "COMPUTE", "ADD", "SUBTRACT", "SET")), len(tokens))
                expression = " ".join(t["text"] for t in tokens[i:stop])
                source = {"file": token["file"], "start": token["line"],
                          "end": max(t["line"] for t in tokens[i:stop] if t["file"] == token["file"])}
                expression_fields = set(re.findall(r"[A-Z][A-Z0-9-]*", expression))
                if expression_fields & date_fields or re.search(r"(?:^|[\s-])(?:DATE|CCYY|YYYY|YYMM\w*|LEAP|MONTH|DAY-OF|INTEGER-OF)(?:$|[\s(-])", expression):
                    add(name, entry, "C3", "date-edge", source, {"expression": expression})
                if re.search(r"PAGE|LINE-(?:CNT|COUNT|LIMIT|MAX|NO)|LINAGE|ADVANCING|LINES", expression):
                    add(name, entry, "C3", "page-line-overflow", source, {"expression": expression})
                if re.search(r"RESTART|RERUN|REPLAY|CHECKPOINT|PREFIX|POSTED|PUBLISH|ALREADY", expression):
                    add(name, entry, "C3", "restart-rerun", source, {"expression": expression})
                if token["text"] in ("IF", "WHEN", "UNTIL") and re.search(r"[<>=]|\b(?:GREATER|LESS|EQUAL)\b", expression):
                    refs = [f for key, f in fields.items() if re.search(r"(?<![\w-])" + re.escape(key) + r"(?![\w-])", expression)]
                    if any(re.search(r"MAX|LIMIT|CAPACITY|ROOM|COUNT|CNT", f["name"]) for f in refs):
                        add(name, entry, "C3", "checked-limit", source,
                            {"expression": expression, "fields": [f["name"] for f in refs],
                             "initial_values": {f["name"]: f["value"] for f in refs if "value" in f}})
                if token["text"] == "MOVE":
                    match = re.match(r"MOVE ([\w-]+) TO ([\w-]+)", expression)
                    if match and all(x in fields for x in match.groups()):
                        a, b = (fields[x] for x in match.groups())
                        if a.get("digits") and b.get("digits") and (a["digits"] > b["digits"] or a.get("scale", 0) > b.get("scale", 0)):
                            add(name, entry, "C3", "numeric-truncation", source,
                                {"expression": expression, "from": a["name"], "to": b["name"]})
                if token["text"] in ("COMPUTE", "ADD", "SUBTRACT"):
                    add(name, entry, "C3", "numeric-arithmetic", source, {"expression": expression})
            if "ROUNDED" in text:
                add(name, entry, "C3", "rounded", paragraph["source"], {"expression": text})
            for call in paragraph["calls"]:
                if call["dynamic"]:
                    add(name, entry, "C3", "dynamic-call", call["source"], call)
            for statement in paragraph["sql"]:
                for table in re.findall(r"\b(?:INSERT INTO|UPDATE|DELETE FROM|MERGE INTO)\s+([\w-]+)", statement["text"]):
                    writers[table].append((name, entry, statement["source"]))
        if model["job_steps"] and name not in called and not re.search(r"\b" + re.escape(name) + r"\b", manifest_text):
            add(name, None, "C3", "unreferenced-program", {"file": program["file"], "start": 1, "end": program["lines"]},
                {"reason": "Absent from static calls and supplied job steps; dynamic callers remain unresolved."})
    for table, items in sorted(writers.items()):
        if len({p for p, _, _ in items}) > 1:
            for program, entry, source in items:
                add(program, entry, "C3", "table-multiple-writers", source,
                    {"table": table, "writers": sorted({p for p, _, _ in items})})
    for dd, bindings in sorted(channels.items()):
        if len({p["program"] for p, _ in bindings}) < 2:
            continue
        def signature(program, record):
            pending, fields = list(record["children"]), []
            while pending:
                field = program["fields"][pending.pop(0)]
                fields.append({k: field.get(k) for k in ("name", "level", "picture", "effective_usage", "offset_min", "offset_max", "size_min", "size_max", "occurs")})
                pending.extend(field["children"])
            return canonical({"size": [record["size_min"], record["size_max"]], "fields": fields})
        signatures = {signature(p, r) for p, r in bindings}
        if len(signatures) > 1:
            for program, record in bindings:
                add(program["program"], None, "C3", "dd-layout-transfer", record["source"],
                    {"dd": dd, "record": record["name"], "peers": sorted({p["program"] for p, _ in bindings})})
    for name in model["unused_copybooks"]:
        inventory = next(x for x in model["source_files"] if x["file"] == name)
        add(None, None, "C3", "unused-copybook", {"file": name, "start": 1, "end": inventory["lines"]},
            {"reason": "Not reachable from the supplied programs' COPY closure."})
    shapes = defaultdict(list)
    for copybook in model.get("copybooks", []):
        shapes[copybook["shape_sha256"]].append(copybook)
    for peers in shapes.values():
        if len(peers) > 1:
            for copybook in peers:
                add(None, None, "C3", "look-alike-copybook", copybook["source"],
                    {"copybook": copybook["file"], "peers": sorted(p["file"] for p in peers if p != copybook)})
    programs = model["programs"]
    for i, first in enumerate(programs):
        for second in programs[i + 1:]:
            a = " ".join(q["text"] for q in first["paragraphs"]).split()
            b = " ".join(q["text"] for q in second["paragraphs"]).split()
            aa = {tuple(a[j:j + 5]) for j in range(max(0, len(a) - 4))}
            bb = {tuple(b[j:j + 5]) for j in range(max(0, len(b) - 4))}
            if aa and bb and len(aa & bb) / len(aa | bb) >= 0.85:
                add(first["program"], None, "C3", "look-alike-program", {"file": first["file"], "start": 1, "end": first["lines"]},
                    {"peer": second["program"]})
    return {"schema": "spectrum-gen/targets/1", "model_sha256": sha256(canonical(model)).hexdigest(),
            "targets": sorted(result, key=lambda t: (t["program"] or "", t["source"]["file"],
                                                       t["source"]["start"], t["kind"], t["target_id"]))}
