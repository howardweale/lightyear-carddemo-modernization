"""Deterministic probe acquisition and record-boundary mutations.

The supplied run kit's own visible witness inputs are reusable seeds, never
claims or benchmark answers. Every mutation is derived from a source layout.
"""
from hashlib import sha256
from pathlib import Path, PurePosixPath
import re

from .model import ModelError, canonical


def member(files, path):
    if (not isinstance(path, str) or PurePosixPath(path).is_absolute()
            or any(x in ("", ".", "..") for x in path.split("/")) or "\\" in path or ":" in path):
        raise ModelError("noncanonical-kit-member")
    if path not in files:
        raise ModelError("missing-kit-member:" + path)
    return files[path]


def encode_number(field, value):
    """Encode an integer in the pinned little-endian GnuCOBOL representation."""
    digits, width = field.get("digits", 0), field["size_max"]
    if not digits or abs(value) >= 10 ** digits or value < 0 and not field["signed"]:
        raise ModelError("numeric-value-out-of-picture")
    usage = field["effective_usage"]
    if usage in ("COMP-3", "COMPUTATIONAL-3", "PACKED-DECIMAL"):
        suffix = "d" if value < 0 else "c" if field["signed"] else "f"
        return bytes.fromhex((str(abs(value)).zfill(width * 2 - 1) + suffix))
    if usage in ("COMP", "COMP-4", "COMP-5", "BINARY", "COMPUTATIONAL"):
        return value.to_bytes(width, field.get("binary_byte_order", "little"), signed=field["signed"])
    if usage != "DISPLAY" or field.get("scale") or re.search(r"[^S0-9()V]", field.get("picture", "")):
        raise ModelError("unsupported-numeric-encoding")
    number = str(abs(value)).zfill(digits).encode("ascii")
    if field["separate_sign"]:
        sign = b"-" if value < 0 else b"+"
        return number + sign if "TRAILING" in field["declaration"] else sign + number
    if field["signed"]:
        # Embedded-sign encodings depend on the runtime's sign convention.
        # Refuse them until an independent compiler witness is available.
        raise ModelError("embedded-display-sign-not-qualified")
    return number


def input_records(program):
    """FD layouts only; aliases keep their qualified record and DD identity."""
    dds = {f["file"]: f for f in program["files"]}
    result = []
    for root in program["records"]:
        record = program["fields"][root]
        if record["fd"] not in dds:
            continue
        selected = dds[record["fd"]]
        if "INDEXED" in selected["text"]:
            continue  # Physical index pages are never treated as flat records.
        pending = list(record["children"])
        leaves = []
        while pending:
            field = program["fields"][pending.pop(0)]
            pending.extend(field["children"])
            if field.get("digits") and field["size_min"] == field["size_max"] and field["occurs"]["max"] == 1:
                leaves.append(field)
        result.append(("DD_" + selected["dd"], record, leaves))
    return result


def build_probes(model, targets, kit, seed=0):
    import json
    programs = {p["program"]: p for p in model["programs"]}
    probes, unavailable = [], []
    seen = set()

    def add(probe):
        identity = sha256(canonical(probe)).hexdigest()
        if identity not in seen:
            seen.add(identity)
            probes.append({"probe_id": identity[:24], **probe})
        return identity[:24]

    for path in sorted(kit):
        if not path.startswith("witnesses/") or not path.endswith("/receipt.json"):
            continue
        receipt = json.loads(kit[path])
        name = receipt.get("program")
        if "programs" in receipt and set(receipt["programs"]) <= programs.keys():
            for helper, raw in sorted(kit.items()):
                if helper.startswith("probes/") and Path(helper).suffix.lower() in (".cob", ".cbl"):
                    if sha256(raw).hexdigest() != receipt.get("caller_sha256"):
                        continue
                    match = re.search(rb"PROGRAM-ID\.\s*([\w-]+)", raw, re.I)
                    if not match:
                        raise ModelError("missing-caller-program-id")
                    add({"program": match[1].decode().upper(), "programs": sorted(receipt["programs"]),
                         "seed": seed, "kind": "kit-caller", "kit_receipt": path,
                         "inputs": {}, "bindings": {}, "expected_seed_exit": receipt["exit"], "mutation": None,
                         "aims": sorted(t["target_id"] for t in targets["targets"] if t["program"] in receipt["programs"])})
        if name not in programs:
            continue
        root = path.rsplit("/", 1)[0]
        bindings = dict(line.split("\t", 1) for line in member(kit, root + "/bindings.tsv").decode().splitlines())
        inputs = {}
        for dd, item in sorted(receipt["inputs"].items()):
            raw = member(kit, item["path"])
            if sha256(raw).hexdigest() != item["sha256"]:
                raise ModelError("stale-seed-input")
            if dd == "database":
                continue
            inputs[dd] = {"member": item["path"], "sha256": item["sha256"], "bytes": len(raw)}
        aim = sorted(t["target_id"] for t in targets["targets"] if t["program"] == name)
        value = {"program": name, "seed": seed, "kind": "kit-example", "kit_receipt": path,
                 "inputs": inputs, "bindings": bindings, "aims": aim,
                 "expected_seed_exit": receipt["exit"], "mutation": None}
        database = root + "/database.before.json"
        if database in kit:
            value["database_before"] = json.loads(kit[database])
        add(value)
    from .modules import module_probes
    for name, program in sorted(programs.items()):
        if " USING " in program["procedure_header"]:
            generated = module_probes(program, targets["targets"], seed)
            base_id = add(generated[0])
            for probe in generated[1:]:
                add({**probe, "baseline": base_id})
        elif not any(p["program"] == name and p["expected_seed_exit"] == 0 for p in probes):
            inputs, bindings = {}, {}
            for selected in program["files"]:
                dd = "DD_" + selected["dd"]
                bindings[dd] = "/run/source-records/" + selected["dd"]
                inputs[dd] = {"hex": "", "bytes": 0, "sha256": sha256(b"").hexdigest(),
                              "representation": "flat-indexed-records" if "INDEXED" in selected["text"] else "file-bytes"}
            add({"program": name, "seed": seed, "kind": "source-baseline", "inputs": inputs, "bindings": bindings,
                 "mutation": None, "expected_seed_exit": 0,
                 "aims": sorted(t["target_id"] for t in targets["targets"] if t["program"] == name)})
    baseline = {}
    for name in sorted(programs):
        candidates = [p for p in probes if (p["program"] == name or name in p.get("programs", [])) and p["expected_seed_exit"] == 0]
        if candidates:
            chosen = sorted(candidates, key=lambda p: (p["kind"] != "module-baseline", -sum(i["bytes"] for i in p["inputs"].values()), p["probe_id"]))[0]
            baseline[name] = chosen["probe_id"]
        else:
            unavailable.append({"program": name, "reason": "No independently recorded successful main-program seed in the supplied kit."})
    seeds = list(probes)
    for name, base_id in sorted(baseline.items()):
        base = next(p for p in seeds if p["probe_id"] == base_id)
        if base["kind"] == "kit-caller" or base["kind"].startswith("module-"):
            continue
        target_rows = [t for t in targets["targets"] if t["program"] == name]
        for dd, record, fields in input_records(programs[name]):
            if dd not in base["inputs"] or not record["size_max"]:
                continue
            item = base["inputs"][dd]
            raw = bytes.fromhex(item["hex"]) if "hex" in item else member(kit, item["member"])
            if len(raw) % record["size_max"] or not raw:
                continue
            for kind in ("empty-input", "missing-input", "duplicate-record"):
                mutation = {"dd": dd, "operation": kind, "record_bytes": record["size_max"]}
                value = {k: v for k, v in base.items() if k != "probe_id"}
                value.update(kind=kind, baseline=base_id, mutation=mutation)
                add(value)
            for field in fields:
                if field["name"] == "FILLER" or field["offset_max"] + field["size_max"] > record["size_max"]:
                    continue
                maximum = 10 ** field["digits"] - 1
                values = {0, 1, maximum - 1, maximum}
                if field["signed"]:
                    values.update((-1, -maximum, 1 - maximum))
                if "DATE" in field["name"] and field["digits"] == 8:
                    values.update((19000228, 19000229, 19000301, 20000228, 20000229, 20000301, 21000228, 21000229, 21000301))
                # Avoid irrelevant cross products: include a threshold only if
                # the source predicate mentions this field or its record.
                relevant = [t for t in target_rows if field["name"] in canonical(t["detail"]).decode()]
                limits = {int(n) for t in relevant for n in re.findall(r"(?<![\w-])\d+(?![\w-])", t["detail"].get("expression", ""))
                          if 0 < int(n) < 1_000_000}
                minimum = -maximum if field["signed"] else 0
                values.update(n + d for n in limits for d in (-1, 0, 1) if minimum <= n + d <= maximum)
                if not relevant:
                    values = {0, 1, maximum} | ({-1, -maximum} if field["signed"] else set())
                for number in sorted(values):
                    try:
                        encoded = encode_number(field, number)
                    except (ModelError, OverflowError):
                        continue
                    mutation = {"dd": dd, "operation": "field-value", "record_bytes": record["size_max"],
                                "field": field["name"], "offset": field["offset_max"], "hex": encoded.hex(), "value": number,
                                "source": field["source"]}
                    value = {k: v for k, v in base.items() if k != "probe_id"}
                    value.update(kind="field-boundary", baseline=base_id, mutation=mutation,
                                 aims=sorted(t["target_id"] for t in relevant) or base["aims"])
                    add(value)
    return {"schema": "spectrum-gen/probes/1", "seed": seed,
            "model_sha256": sha256(canonical(model)).hexdigest(),
            "targets_sha256": sha256(canonical(targets)).hexdigest(),
            "baselines": baseline, "unavailable": unavailable,
            "probes": sorted(probes, key=lambda p: (p["program"], p.get("baseline", ""), p["probe_id"]))}


def mutate(raw, mutation):
    if mutation is None:
        return raw
    operation = mutation["operation"]
    if operation == "empty-input":
        return b""
    if operation == "missing-input":
        return None
    width = mutation["record_bytes"]
    if not width or len(raw) % width:
        raise ModelError("mutation-record-framing")
    if operation == "duplicate-record":
        return raw + raw[:width]
    if operation == "field-value":
        value = bytes.fromhex(mutation["hex"])
        offset = mutation["offset"]
        if not 0 <= offset <= width - len(value):
            raise ModelError("mutation-layout-escape")
        return raw[:offset] + value + raw[offset + len(value):]
    raise ModelError("unsupported-mutation")
