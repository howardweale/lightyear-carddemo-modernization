"""Offline, bounded-memory comparison of ordered exports. No database access."""
import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import re
from time import monotonic_ns

from .settlement_io import read_bounded, regular_reader, strict_json

CHUNK = 65536
NULL = (1 << 64) - 1
MAX = (1 << 63) - 1
SIDES = ("legacy", "target")
PROFILES = ("db2", "ims", "ksds", "esds", "rrds", "generic")


def _require(condition):
    if not condition:
        raise ValueError("Invalid export evidence")


def _pin(value):
    _require(type(value) is str and re.fullmatch("[0-9a-f]{64}", value))
    return bytes.fromhex(value)


def _keys(value, *names):
    _require(type(value) is dict and set(value) == set(names))


def _number(value, low=0, high=MAX):
    _require(type(value) is int and low <= value <= high)
    return value


def _metadata(folder, name, pin):
    raw = read_bounded(folder / name, 1024 * 1024)
    _require(sha256(raw).digest() == _pin(pin))
    return strict_json(raw.decode("utf-8"))


def _plan(folder, plan_pin):
    plan = _metadata(folder, "plan.json", plan_pin)
    _keys(plan, "format", "snapshot", "environments", "datasets")
    _require(plan["format"] == "prism-exports/1")
    _pin(plan["snapshot"])
    environments = plan["environments"]
    _keys(environments, *SIDES)
    _require(len({_pin(value) for value in environments.values()}) == len(SIDES))
    datasets = plan["datasets"]
    _require(type(datasets) is list and 1 <= len(datasets) <= 256)
    schemas = set()
    for item in datasets:
        _keys(item, "profile", "schema", "fields", "min_rows", "min_bytes")
        _require(item["profile"] in PROFILES)
        schemas.add(_pin(item["schema"]))
        _number(item["fields"], 1, 1024)
        _number(item["min_rows"])
        _number(item["min_bytes"])
    _require(len(schemas) == len(datasets) and any(d["min_rows"] for d in datasets))
    return plan


def _inputs(folder, plan_pin, inventory_pin):
    plan = _plan(folder, plan_pin)
    environments, datasets = plan["environments"], plan["datasets"]
    inventory = _metadata(folder, "inventory.json", inventory_pin)
    _keys(inventory, "plan", *SIDES)
    _require(inventory["plan"] == plan_pin)
    identities = set()
    for side in SIDES:
        record = inventory[side]
        _keys(record, "run", "environment", "snapshot", "files")
        identities.update((_pin(environments[side]), _pin(record["run"])))
        _require(record["environment"] == environments[side] and record["snapshot"] == plan["snapshot"])
        files = record["files"]
        _require(type(files) is list and len(files) == len(datasets))
        for item in files:
            _keys(item, "rows", "bytes", "sha256", "control_total")
            _number(item["rows"])
            _number(item["control_total"])
            _number(item["bytes"], HEADER)
            _pin(item["sha256"])
    _require(len(identities) == 4)
    return datasets, inventory


HEADER = 4 + 32 + 1 + 32 + 2


def header(plan_pin, side, run, index):
    """Bind the format, plan, side, capture and zero-based dataset position."""
    return (b"PRX1" + _pin(plan_pin) + bytes([SIDES.index(side)]) + _pin(run)
            + _number(index, 0, 255).to_bytes(2, "big"))


def ims_path(*components):
    """Each component includes segment type and its full local identity."""
    _require(1 <= len(components) <= 256)
    key = bytearray()
    for part in components:
        _require(type(part) is bytes and 1 <= len(part) <= 65533)
        key.extend(len(part).to_bytes(2, "big") + part)
        _require(len(key) <= 65535)
    return bytes(key)


def _key(profile, key):
    _require(type(key) is bytes and 1 <= len(key) <= 65535)
    if profile == "ims":
        offset = count = 0
        while offset < len(key):
            length = int.from_bytes(key[offset:offset + 2], "big")
            _require(length > 0)
            offset += 2 + length
            count += 1
        _require(offset == len(key) and count <= 256)
    if profile in ("esds", "rrds"):
        _require(len(key) == 8 and any(key))


def write_record(stream, profile, key, fields):
    """Helper for ordinary in-memory rows. Large objects may use direct framing."""
    _require(profile in PROFILES)
    _key(profile, key)
    stream.write(len(key).to_bytes(4, "big") + key)
    for field in fields:
        _require(field is None or type(field) is bytes)
        size = NULL if field is None else len(field)
        stream.write(size.to_bytes(8, "big"))
        if field:
            stream.write(field)


def capture(folder, plan_sha256, side, run, index, rows, control_total):
    """Write an ordinary sorted export once. Get control_total from a separate source."""
    plan = _plan(Path(folder), plan_sha256)
    _require(side in SIDES and run not in plan["environments"].values())
    prefix = header(plan_sha256, side, run, index)
    dataset = plan["datasets"][_number(index, 0, len(plan["datasets"]) - 1)]
    _number(control_total)
    path = Path(folder) / f"{side}-{index:03d}.prx"
    count, previous = 0, None
    checksum = sha256()

    class Sink:
        def write(self, data):
            _require(stream.write(data) == len(data))
            checksum.update(data)

    with path.open("xb") as stream:
        sink = Sink()
        sink.write(prefix)
        for key, fields in rows:
            _require(previous is None or previous < key)
            _require(type(fields) in (list, tuple) and len(fields) == dataset["fields"])
            if dataset["profile"] == "esds":
                _require(key == (count + 1).to_bytes(8, "big"))
            write_record(sink, dataset["profile"], key, fields)
            count += 1
            previous = key
        size = stream.tell()
        _require(count == control_total)
    return dict(bytes=size, rows=count, sha256=checksum.hexdigest(), control_total=control_total)


class _Reader:
    def __init__(self, stream, expected, prefix, profile):
        self.stream, self.expected, self.profile = stream, expected, profile
        _require(expected["rows"] == expected["control_total"])
        self.initial = os.fstat(stream.fileno())
        _require(self.initial.st_size == expected["bytes"])
        self.hash, self.size, self.rows, self.key = sha256(), 0, 0, None
        _require(self.take(HEADER) == prefix)
        self.advance()

    def take(self, count):
        _require(0 <= count <= CHUNK and self.size + count <= self.expected["bytes"])
        raw = self.stream.read(count)
        _require(len(raw) == count)
        self.hash.update(raw)
        self.size += count
        return raw

    def advance(self):
        if self.size == self.expected["bytes"]:
            _require(not self.stream.read(1) and self.rows == self.expected["rows"]
                     and self.hash.hexdigest() == self.expected["sha256"])
            final = os.fstat(self.stream.fileno())
            _require(final.st_size == self.size and final.st_mtime_ns == self.initial.st_mtime_ns)
            self.key = None
            return
        _require(self.rows < self.expected["rows"])
        key = self.take(int.from_bytes(self.take(4), "big"))
        _key(self.profile, key)
        if self.profile == "esds":
            _require(key == (self.rows + 1).to_bytes(8, "big"))
        _require(self.key is None or self.key < key)
        self.key = key
        self.rows += 1

    def length(self):
        size = int.from_bytes(self.take(8), "big")
        if size == NULL:
            return None
        return _number(size, 0, self.expected["bytes"] - self.size)


def _field(a, b):
    left, right = a.length() if a else None, b.length() if b else None
    changed = left != right
    x, y = left or 0, right or 0
    while x or y:
        first = a.take(min(CHUNK, x)) if x else b""
        second = b.take(min(CHUNK, y)) if y else b""
        changed |= first != second
        x -= len(first)
        y -= len(second)
    return changed


def _merge(a, b, item):
    missing = extra = changed = 0
    fields = [0] * item["fields"]
    while a.key is not None or b.key is not None:
        only_a = b.key is None or (a.key is not None and a.key < b.key)
        only_b = a.key is None or (b.key is not None and b.key < a.key)
        missing += only_a
        extra += only_b
        different = False
        for i in range(len(fields)):
            delta = _field(None if only_b else a, None if only_a else b)
            if not (only_a or only_b) and delta:
                fields[i] += 1
                different = True
        changed += different
        if not only_b:
            a.advance()
        if not only_a:
            b.advance()
    return dict(legacy_rows=a.rows, target_rows=b.rows, missing=missing, extra=extra,
                changed=changed, field_changes=fields, legacy_bytes=a.size, target_bytes=b.size,
                volume_met=a.rows >= item["min_rows"] and a.size - HEADER >= item["min_bytes"])


def _pair(folder, inventory, item, index):
    def reader(stream, side):
        run = inventory[side]
        prefix = header(inventory["plan"], side, run["run"], index)
        return _Reader(stream, run["files"][index], prefix, item["profile"])

    with regular_reader(folder / f"legacy-{index:03d}.prx") as old, \
            regular_reader(folder / f"target-{index:03d}.prx") as new:
        _require(not os.path.samestat(os.fstat(old.fileno()), os.fstat(new.fileno())))
        return _merge(reader(old, "legacy"), reader(new, "target"), item)


def compare(folder, plan_sha256, inventory_sha256):
    """Only fully consumed pairs earn counts. Preserve earlier differences on later gaps."""
    start = monotonic_ns()
    result = dict(status="indeterminate", expected=None, pairs=[], gaps=[])
    errors = (OSError, ValueError, TypeError, OverflowError, RecursionError)
    try:
        folder = Path(folder)
        datasets, inventory = _inputs(folder, plan_sha256, inventory_sha256)
    except errors:
        result["gaps"].append("metadata")
        return result
    result.update(expected=len(datasets), plan=plan_sha256, inventory=inventory_sha256)
    divergent = False
    for i, item in enumerate(datasets):
        try:
            pair = _pair(folder, inventory, item, i)
        except errors:
            result["gaps"].append([i, "capture"])
            continue
        result["pairs"].append(dict(index=i, **pair))
        divergent |= bool(pair["missing"] or pair["extra"] or pair["changed"])
        if not pair["volume_met"]:
            result["gaps"].append([i, "volume"])
    if not result["gaps"]:
        result["status"] = "different" if divergent else "matched"
    result["elapsed_ns"] = monotonic_ns() - start
    return result


def main(argv=None):
    parser = argparse.ArgumentParser(allow_abbrev=False)
    parser.add_argument("folder")
    parser.add_argument("plan_sha256")
    parser.add_argument("inventory_sha256")
    report = compare(**vars(parser.parse_args(argv)))
    print(json.dumps(report, sort_keys=True))
    return {"matched": 0, "different": 1, "indeterminate": 2}[report["status"]]


if __name__ == "__main__":
    raise SystemExit(main())
