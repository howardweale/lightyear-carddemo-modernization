"""Exact, finite-input observations admitted through the unchanged r1 engine.

Templates describe measured values. A paragraph trace establishes execution,
not causality or a universal rule. No broader rule is inferred from proximity.
"""
from hashlib import sha256
from collections import Counter
import json
from pathlib import Path
import re

from lightyear_spectrum.core import Evidence, Refused, admit

from .model import ModelError, canonical
from .modules import parameters
from .guards import executed_statements, parameter_assignment, return_assignments


def decode_field(field, raw):
    usage, picture = field["effective_usage"], field.get("picture", "")
    if not field.get("digits"):
        if "X" not in picture and "A" not in picture:
            raise ModelError("unsupported-field-decoding")
        return raw.decode("ascii").rstrip() if all(32 <= b <= 126 for b in raw) else "hex:" + raw.hex()
    if usage in ("COMP-3", "COMPUTATIONAL-3", "PACKED-DECIMAL"):
        value = raw.hex()
        if value[-1] not in "cdf" or not value[:-1].isdigit():
            raise ModelError("invalid-packed-observation")
        number = int(value[:-1]) * (-1 if value[-1] == "d" else 1)
    elif usage in ("COMP", "COMP-4", "COMP-5", "BINARY", "COMPUTATIONAL"):
        number = int.from_bytes(raw, field.get("binary_byte_order", "little"), signed=field["signed"])
    elif usage == "DISPLAY" and not re.search(r"[^S0-9()V]", picture):
        text = raw.decode("ascii")
        if field["separate_sign"]:
            if text[0] in "+-":
                sign, text = (-1 if text[0] == "-" else 1), text[1:]
            elif text[-1] in "+-":
                sign, text = (-1 if text[-1] == "-" else 1), text[:-1]
            else:
                raise ModelError("missing-display-sign")
        elif field["signed"]:
            raise ModelError("embedded-display-sign-not-qualified")
        else:
            sign = 1
        if not text.isdigit():
            raise ModelError("nonnumeric-display-observation")
        number = int(text) * sign
    else:
        raise ModelError("unsupported-field-decoding")
    scale = field.get("scale", 0)
    if scale:
        text = str(abs(number)).zfill(scale + 1)
        return ("-" if number < 0 else "") + text[:-scale] + "." + text[-scale:]
    return number


def verify_pair(pair, workspace):
    for mode in ("reference", "trace"):
        receipt = pair[mode]
        root = Path(workspace) / "runs" / pair["probe_id"] / mode
        if (root / "receipt.json").read_bytes() != canonical(receipt) or not receipt.get("executed"):
            raise ModelError("unverified-run-receipt")
        for name, capture in receipt["outputs"].items():
            if "sha256" not in capture:
                raise ModelError("unqualified-output-normalization")
            if name not in ("stdout", "stderr") and not re.fullmatch(r"DD_[A-Z0-9_]+", name):
                raise ModelError("noncanonical-capture")
            path = root / name if name in ("stdout", "stderr") else root / "captures" / name
            raw = path.read_bytes()
            if sha256(raw).hexdigest() != capture["sha256"] or len(raw) != capture["bytes"]:
                raise ModelError("stale-capture")
    reference, trace = pair["reference"], pair["trace"]
    for field in ("inputs", "outputs", "exit", "database_before", "database_after", "profile_sha256", "image"):
        if reference.get(field) != trace.get(field):
            raise ModelError("reference-attribution-mismatch")


def _leaf_fields(program, root):
    pending = list(root["children"]) or [root["id"]]
    result = []
    while pending:
        field = program["fields"][pending.pop(0)]
        pending.extend(field["children"])
        if not field["children"] and field["name"] != "FILLER" and field["occurs"]["max"] == 1:
            result.append({**field, "parameter_offset": field["offset_max"]})
    return result


def build_claims(files, model, targets, probes, runs, workspace):
    programs = {p["program"]: p for p in model["programs"]}
    specs = {p["probe_id"]: p for p in probes["probes"]}
    pairs, refused = {}, list(runs.get("refused", []))
    for pair in runs["runs"]:
        try:
            verify_pair(pair, workspace)
            pairs[pair["probe_id"]] = pair
        except (ModelError, OSError) as error:
            refused.append({"probe_id": pair["probe_id"], "reason": str(error)})
    rows, seen = [], set()

    def capture(key, channel):
        root = Path(workspace) / "runs" / key / "reference"
        return (root / channel if channel in ("stdout", "stderr") else root / "captures" / channel).read_bytes()

    def emit(program, entry, baseline, variant, observation, sentence, target_ids=(), source_branch=None, deduplicate=None, source_operation=None):
        key = (program["program"], entry["name"], canonical(observation if deduplicate is None else deduplicate))
        if key in seen:
            return
        seen.add(key)
        source = entry["source"]
        raw = files[program["file"]]
        if sha256(raw).hexdigest() != program["sha256"]:
            raise ModelError("stale-model-source")
        excerpt = b"\n".join(raw.splitlines()[source["start"] - 1:source["end"]])
        before, after = pairs[baseline]["reference"], pairs[variant]["reference"]
        condition = {"baseline": {"probe_id": baseline, "inputs": before["inputs"]},
                     "variant": {"probe_id": variant, "inputs": after["inputs"]},
                     "change": specs[variant].get("mutation") or specs[variant].get("parameter_change") or
                               {"kit_case": specs[variant].get("kit_receipt")}}
        if "database_before" in before:
            condition["baseline"]["database_sha256"] = sha256(canonical(before["database_before"])).hexdigest()
        if "database_before" in after:
            condition["variant"]["database_sha256"] = sha256(canonical(after["database_before"])).hexdigest()
        if source_branch:
            condition["source_branch"] = source_branch
        if source_operation:
            condition["source_operation"] = source_operation
        proposition = {"program": program["program"], "entry": entry["name"], "case": variant,
                       "condition": condition, "claim": sentence,
                       "scope": "Only the two recorded finite inputs in the pinned synthetic runtime; no universal or causal rule is asserted.",
                       "source": {"file": program["file"], "start": source["start"], "end": source["end"],
                                  "source_sha256": program["sha256"], "excerpt_sha256": sha256(excerpt).hexdigest()},
                       "observation": observation, "representation": {"method": "exact-template-assertion/1", "integer_byte_order": model["representation"]["binary_byte_order"],
                                                                          "display_text": "ASCII with right padding removed, otherwise hexadecimal"},
                       "applicability": {"toolchain_image": after["image"], "profile_sha256": after["profile_sha256"]},
                       "target_ids": sorted(target_ids)}
        proposition["claim_id"] = sha256(canonical(proposition)).hexdigest()[:32]
        references = [{"probe_id": key, "build": "reference", "sha256": sha256(canonical(pairs[key]["reference"])).hexdigest(),
                       "trace_sha256": sha256(canonical(pairs[key]["trace"])).hexdigest()} for key in sorted({baseline, variant})]
        # Exact templates, live capture digests, matching reference/trace runs,
        # and original source anchors jointly establish this finite statement.
        evidence = Evidence(anchor=True, witness=True, reviewed=True,
                            observations=[observation], receipts=references)
        try:
            row = admit(proposition, evidence)
            if row["state"] != "confirmed":
                raise Refused(row["state"])
            rows.append(row)
        except Refused as error:
            refused.append({"claim_id": proposition["claim_id"], "reason": str(error)})

    for variant in sorted(pairs):
        spec, pair = specs[variant], pairs[variant]
        if spec["kind"] in ("kit-caller", "module-baseline"):
            continue
        names = spec.get("programs", [spec["program"]])
        for name in names:
            if name not in programs:
                continue
            program = programs[name]
            baseline = probes["baselines"].get(name)
            if baseline not in pairs or baseline == variant:
                continue
            before, after = pairs[baseline]["reference"], pair["reference"]
            executed = {entry for p, entry in pair["trace"]["reached"] if p == name}
            entries = [q for q in program["paragraphs"] if q["name"] in executed]
            c2_names = {t["entry"] for t in targets["targets"] if t["program"] == name and t["category"] == "C2"}
            statements = executed_statements(program, files, workspace, variant)
            move_lines = {line for verb, line in statements if verb == "MOVE"}
            terminals = [q for q in entries if any(t["text"] == "GOBACK" and ("GOBACK", t["line"]) in statements for t in q["tokens"])]
            if "output_layout" in spec:
                old_codes = re.findall(rb"SPECTRUM-RETURN\|([+-]?\d+)", capture(baseline, "stdout"))
                new_codes = re.findall(rb"SPECTRUM-RETURN\|([+-]?\d+)", capture(variant, "stdout"))
                if old_codes and new_codes and terminals:
                    a, b = int(old_codes[-1]), int(new_codes[-1])
                    emit(program, terminals[-1], baseline, variant,
                         {"channel": "call-return-code", "before": a, "after": b},
                         f"For these inputs, {name} returns {b} to its caller; the baseline returns {a}.")
            elif terminals:
                emit(program, terminals[-1], baseline, variant,
                     {"channel": "process-return-code", "before": before["exit"], "after": after["exit"]},
                     f"For these inputs, {name} exits with code {after['exit']}; the baseline exits with code {before['exit']}.")
            for entry in entries:
                if any(code["source"]["start"] in move_lines for code in entry["return_codes"]):
                    emit(program, entry, baseline, variant,
                         {"channel": "process-return-code", "before": before["exit"], "after": after["exit"]},
                         f"For these inputs, {name} assigns its process return code in {entry['name']} and exits with {after['exit']}; the baseline exits with {before['exit']}.")
            if before["exit"] != after["exit"]:
                for assignment in return_assignments(program):
                    if assignment["line"] in move_lines and assignment["code"] == after["exit"]:
                        entry = next(q for q in entries if q["name"] == assignment["entry"])
                        branch = " AND ".join(assignment["guards"]) or assignment["text"]
                        emit(program, entry, baseline, variant,
                             {"channel": "exit", "before": before["exit"], "after": after["exit"], "branch": branch},
                             f"For these inputs, {name} executes the branch {branch!r} in {entry['name']} and exits with code {after['exit']}; the baseline exits with code {before['exit']}.",
                             source_branch=assignment)
            layouts = {}
            if spec.get("output_layout", {}).get("program") == name:
                _, fields, width = parameters(program)
                layouts[spec["output_layout"]["dd"]] = (width, fields, entries)
            else:
                dd_by_fd = {f["file"]: "DD_" + f["dd"] for f in program["files"]}
                selects = {f["file"]: f for f in program["files"]}
                for record_id in program["records"]:
                    record = program["fields"][record_id]
                    if record["fd"] not in dd_by_fd:
                        continue
                    writers = [q for q in entries if any(io["verb"] in ("WRITE", "REWRITE") and io["operand"] == record["name"]
                               and (io["verb"], io["source"]["start"]) in statements for io in q["io"])]
                    if writers:
                        fixed = record["size_min"] == record["size_max"] and "LINE SEQUENTIAL" not in selects[record["fd"]]["text"]
                        layouts[dd_by_fd[record["fd"]]] = (record["size_max"] if fixed else 0,
                                                          _leaf_fields(program, record) if fixed else [], writers)
            for channel, (width, fields, writers) in sorted(layouts.items()):
                if channel not in after["outputs"]:
                    continue
                new = capture(variant, channel)
                old = capture(baseline, channel) if channel in before["outputs"] else b""
                first_difference = None
                if width and len(new) >= width and len(old) >= width and len(new) % width == 0 and len(old) % width == 0:
                    last = spec["kind"] == "module-capacity"
                    old_record, new_record = (old[-width:], new[-width:]) if last else (old[:width], new[:width])
                    if last:
                        fields = sorted(fields, key=lambda f: (not f["name"].endswith("-RC"), f["parameter_offset"]))
                    for field in fields:
                        offset, length = field["parameter_offset"], field["unit_max"]
                        a, b = old_record[offset:offset + length], new_record[offset:offset + length]
                        if a == b or len(a) != length or len(b) != length:
                            continue
                        if "output_layout" in spec:
                            base_input = bytes.fromhex(specs[baseline]["inputs"]["DD_GENPARAMIN"]["hex"])
                            var_input = bytes.fromhex(spec["inputs"]["DD_GENPARAMIN"]["hex"])
                            if last:
                                base_input, var_input = base_input[-width:], var_input[-width:]
                            if a == base_input[offset:offset + length] and b == var_input[offset:offset + length]:
                                continue
                        try:
                            first_difference = field["name"], decode_field(field, a), decode_field(field, b)
                        except (ModelError, UnicodeError):
                            continue
                        break
                for entry in writers:
                    if first_difference:
                        field, a, b = first_difference
                        operation = parameter_assignment(program, field, statements) if "output_layout" in spec else None
                        if "output_layout" in spec and (not operation or operation["entry"] != entry["name"]):
                            continue
                        position = "last" if spec["kind"] == "module-capacity" else "first"
                        observation = {"channel": channel, "record": position, "field": field, "before": a, "after": b}
                        emit(program, entry, baseline, variant, observation,
                             f"For this input case, {name} reaches {entry['name']} and returns {field}={b!r} in the {position} {channel} record; the baseline has {a!r}.", source_operation=operation)
                    elif "output_layout" not in spec and (entry["name"] in c2_names or len(old) != len(new)):
                        observation = {"channel": channel, "before_bytes": len(old), "after_bytes": len(new),
                                       "before_sha256": sha256(old).hexdigest(), "after_sha256": sha256(new).hexdigest()}
                        emit(program, entry, baseline, variant, observation,
                             f"For this input case, {name} reaches {entry['name']} and produces {len(new)} bytes on {channel}; the baseline produces {len(old)} bytes.",
                             deduplicate={"channel": channel, "before_bytes": len(old), "after_bytes": len(new)})
            for entry in entries:
                for sql in entry["sql"]:
                    if not any(verb == "CALL" and sql["source"]["start"] <= line <= sql["source"]["end"] for verb, line in statements):
                        continue
                    for table in re.findall(r"\b(?:INSERT INTO|UPDATE|DELETE FROM)\s+([\w-]+)", sql["text"]):
                        key = next((t for t in after.get("database_after", {}) if t.upper() == table), None)
                        if key is None:
                            continue
                        if after.get("database_before", {}).get(key, []) == after["database_after"][key]:
                            continue
                        a, b = before.get("database_after", {}).get(key, []), after["database_after"][key]
                        prior = after["database_before"].get(key, [])
                        prior_counts, current_counts = Counter(canonical(r) for r in prior), Counter(canonical(r) for r in b)
                        added, removed = current_counts - prior_counts, prior_counts - current_counts
                        observation = {"channel": "table", "table": key, "before_rows": len(a), "after_rows": len(b),
                                       "added_values": sum(added.values()), "removed_values": sum(removed.values()),
                                       "before_sha256": sha256(canonical(a)).hexdigest(), "after_sha256": sha256(canonical(b)).hexdigest()}
                        if sum(added.values()) == sum(removed.values()) == 1:
                            old_row, new_row = json.loads(next(iter(removed))), json.loads(next(iter(added)))
                            changed = [column for column in old_row if old_row[column] != new_row[column]]
                            if len(changed) == 1:
                                column = changed[0]
                                observation.update(field=column, old_value=old_row[column], new_value=new_row[column])
                                emit(program, entry, baseline, variant, observation,
                                     f"For these inputs, {name} reaches {entry['name']} and changes {key}.{column} from {old_row[column]!r} to {new_row[column]!r}.",
                                     deduplicate={"channel": "table", "table": key, "field": column,
                                                  "old_value": old_row[column], "new_value": new_row[column]})
                                continue
                        emit(program, entry, baseline, variant, observation,
                             f"For this input case, {name} reaches {entry['name']} and leaves {key} with {len(b)} rows; the baseline leaves {len(a)} rows.",
                             deduplicate={k: v for k, v in observation.items() if not k.endswith("sha256")})
    return {"schema": "spectrum-gen/claims/1", "claims": sorted(rows, key=lambda r: (r["program"], r["entry"], r["claim_id"])),
            "refused": sorted(refused, key=lambda r: canonical(r))}
