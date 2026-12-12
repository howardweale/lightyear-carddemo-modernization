"""Source-layout callers for COBOL linkage contracts, without system names."""
import re
from hashlib import sha256

from .model import ModelError, declaration
from .probes import encode_number


def parameters(program):
    roots = [program["fields"][key] for key in program["records"] if program["fields"][key]["section"] == "LINKAGE"]
    offsets, fields, size = {}, [], 0
    for root in roots:
        if root["size_min"] != root["size_max"]:
            raise ModelError("variable-linkage-contract-not-qualified")
        offsets[root["id"]] = size
        size += root["size_max"]
        pending = list(root["children"]) or [root["id"]]
        while pending:
            field = program["fields"][pending.pop(0)]
            pending.extend(field["children"])
            if not field["children"] and field["name"] != "FILLER":
                fields.append({**field, "parameter_offset": offsets[root["id"]] + field["offset_max"]})
    if not roots:
        raise ModelError("missing-linkage-contract")
    return roots, fields, size


def initial_parameters(program):
    roots, fields, size = parameters(program)
    raw = bytearray(b" " * size)
    function = None
    for field in fields:
        offset, width = field["parameter_offset"], field["size_max"]
        if field["occurs"]["max"] != 1:
            raise ModelError("linkage-occurs-not-qualified")
        if field.get("digits"):
            raw[offset:offset + width] = encode_number(field, 0)
        if field["conditions"] and "X" in field.get("picture", "") and function is None:
            function = field
    if function:
        choices = []
        for condition in function["conditions"]:
            match = re.search(r'["\']([^"\']*)["\']', condition["values"])
            if match:
                choices.append((condition["name"], match[1]))
        preferred = [x for x in choices if re.search(r"RESET|CLOSE|CLEAR", x[0])]
        selected = (preferred or choices)[0][1]
        offset = function["parameter_offset"]
        raw[offset:offset + function["size_max"]] = selected.encode("ascii").ljust(function["size_max"], b" ")
    else:
        choices = []
    return bytes(raw), fields, function, choices


def module_probes(program, targets, seed):
    baseline, fields, function, choices = initial_parameters(program)
    name = program["program"]
    aims = sorted(t["target_id"] for t in targets if t["program"] == name)

    def spec(raw, kind, change=None):
        inputs = {"DD_GENPARAMIN": {"hex": raw.hex(), "bytes": len(raw)}}
        bindings = {"DD_GENPARAMIN": "/run/parameters.in", "DD_GENPARAMOUT": "/run/parameters.out"}
        for selected in program["files"]:
            dd = "DD_" + selected["dd"]
            inputs[dd] = {"hex": "", "bytes": 0, "sha256": sha256(b"").hexdigest(),
                          "representation": "flat-indexed-records" if "INDEXED" in selected["text"] else "file-bytes"}
            bindings[dd] = "/run/source-records/" + selected["dd"]
        return {"program": "SPECTRUM-CALL-" + name, "programs": [name], "seed": seed,
                "kind": kind,
                "bindings": bindings, "inputs": inputs,
                "mutation": None, "parameter_change": change, "expected_seed_exit": 0,
                "output_layout": {"dd": "DD_GENPARAMOUT", "program": name, "record_bytes": len(baseline)}, "aims": aims}

    result = [spec(baseline, "module-baseline")]
    if function:
        valid_values = {value for _, value in choices}
        invalid_value = next(chr(number) for number in range(33, 127) if chr(number) not in valid_values)
        invalid = bytearray(baseline)
        offset = function["parameter_offset"]
        invalid[offset:offset + function["size_max"]] = invalid_value.encode().ljust(function["size_max"], b" ")
        result.append(spec(bytes(invalid), "module-invalid-function", {"function": "outside-level-88-values", "value": invalid_value}))
    functions = choices or [(None, None)]
    texts = [t["detail"].get("expression", "") for t in targets if t["program"] == name]
    for paragraph in program["paragraphs"]:
        texts.extend(re.findall(r"\b(?:IF|WHEN|COMPUTE)\b.*?(?=\b(?:IF|WHEN|MOVE|PERFORM|GO|END-IF|END-EVALUATE|GOBACK)\b|$)", paragraph["text"]))
    initialized = {f["name"]: int(f["value"].replace(" ", "")) for f in program["fields"]
                   if re.fullmatch(r"[+-]?\s*\d+", f.get("value", ""))}
    for condition, value in functions:
        base = bytearray(baseline)
        if function:
            offset = function["parameter_offset"]
            base[offset:offset + function["size_max"]] = value.encode("ascii").ljust(function["size_max"], b" ")
            result.append(spec(bytes(base), "module-function", {"function": condition}))
        for field in fields:
            if not field.get("digits"):
                continue
            relevant = [text for text in texts if re.search(r"(?<![\w-])" + re.escape(field["name"]) + r"(?![\w-])", text)]
            if not relevant:
                continue
            limits = {int(n) for text in relevant for n in re.findall(r"(?<![\w-])\d+(?![\w-])", text)}
            for text in relevant:
                limits.update(number for key, number in initialized.items() if key in text)
                if "ROUNDED" in text:
                    limits.update(number // 2 for key, number in initialized.items() if key in text)
            maximum = 10 ** field["digits"] - 1
            values = {0, 1, maximum}
            minimum = -maximum if field["signed"] else 0
            if field["signed"]:
                values.update((-1, -maximum))
            values.update(n + d for n in limits for d in (-1, 0, 1) if minimum <= n + d <= maximum)
            if "DATE" in field["name"] and field["digits"] == 8:
                values.update((19000228, 19000229, 20000228, 20000229, 20000301, 21000228, 21000229))
            for number in sorted(values):
                try:
                    encoded = encode_number(field, number)
                except (ModelError, OverflowError):
                    continue
                raw = bytearray(base)
                offset = field["parameter_offset"]
                raw[offset:offset + len(encoded)] = encoded
                result.append(spec(bytes(raw), "module-boundary", {"function": condition, "field": field["name"], "value": number}))
    identity = next((f for f in fields if f.get("digits") and not f["signed"] and f["digits"] >= 4), None)
    capacities = [f for f in program["fields"] if "depending_on" in f["occurs"]]
    if identity:
        for table in capacities:
            limit = table["occurs"]["max"]
            if limit + 1 >= 10 ** identity["digits"]:
                continue
            for condition, value in functions:
                for count in sorted({max(0, limit - 1), limit, limit + 1}):
                    records = [baseline]
                    for number in range(1, count + 1):
                        raw = bytearray(baseline)
                        if function:
                            offset = function["parameter_offset"]
                            raw[offset:offset + function["size_max"]] = value.encode("ascii").ljust(function["size_max"], b" ")
                        offset = identity["parameter_offset"]
                        encoded = encode_number(identity, number)
                        raw[offset:offset + len(encoded)] = encoded
                        records.append(bytes(raw))
                    result.append(spec(b"".join(records), "module-capacity",
                                       {"function": condition, "occurs": table["name"], "count": count,
                                        "bound": limit, "identity_field": identity["name"], "reset_before_sequence": True}))
    return result


def caller(program):
    roots, fields, size = parameters(program)
    wanted = {root["id"] for root in roots}
    entries = []
    for field in program["fields"]:
        root = field
        while root["parent"] is not None:
            root = program["fields"][root["parent"]]
        if root["id"] in wanted:
            entries.append(declaration(field))
    name = "SPECTRUM-CALL-" + program["program"]
    lines = ["identification division.", "program-id. " + name + ".", "environment division.",
             "input-output section.", "file-control.",
             "select param-input assign to GENPARAMIN organization sequential file status is fs.",
             "select param-output assign to GENPARAMOUT organization sequential.", "data division.",
             "file section.", "fd param-input.", f"01 input-bytes pic x({size}).", "fd param-output.",
             f"01 output-bytes pic x({size}).", "working-storage section.", "01 fs pic xx.", *entries,
             "procedure division.", "open input param-input", "open output param-output", "read param-input",
             'if fs not = "00" move 16 to return-code goback end-if', 'perform until fs = "10"',
             'if fs not = "00" move 16 to return-code goback end-if']
    offset = 1
    for root in roots:
        lines.append(f"move input-bytes({offset}:{root['size_max']}) to {root['name']}")
        offset += root["size_max"]
    lines.append("call '" + program["program"] + "' using " + " ".join(r["name"] for r in roots))
    lines.append('display "SPECTRUM-RETURN|" RETURN-CODE')
    offset = 1
    for root in roots:
        lines.append(f"move {root['name']} to output-bytes({offset}:{root['size_max']})")
        offset += root["size_max"]
    lines += ["write output-bytes", "read param-input", "end-perform", "close param-input param-output", "move 0 to return-code", "goback."]
    return name, "\n".join(lines) + "\n"
