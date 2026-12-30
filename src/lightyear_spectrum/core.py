"""Offline Spectrum admission. No network, provider, process or runtime interfaces."""
from copy import deepcopy
from dataclasses import dataclass, field
from hashlib import sha256
import json
from pathlib import Path, PurePosixPath
import re


def encode(value):
    """Return canonical ASCII JSON bytes."""
    return json.dumps(value, sort_keys=True, separators=(",", ":"),
                      ensure_ascii=True, allow_nan=False).encode("ascii")


def digest(value):
    """Return the SHA-256 of bytes as hex."""
    return sha256(value).hexdigest()


class Refused(ValueError):
    pass


class Stale(Refused):
    def __init__(self, message, *, observations=(), receipts=()):
        super().__init__(message)
        self.observations = list(observations)
        self.receipts = list(receipts)


FORBIDDEN = re.compile(
    r"held.?out|hidden|sealed|generator|answer.?key|mutant|candidate.?ledger|"
    r"paid.?run|preview.?run|syn[12]|maintec|credential|api.?key", re.I)
KINDS = {"public-source", "frozen-graph", "reviewed-catalog",
         "visible-run-receipt", "visible-run-capture"}


def safe_path(value):
    if (not isinstance(value, str) or not value or "\\" in value or ":" in value
            or "\x00" in value or FORBIDDEN.search(value)):
        raise Refused("forbidden-input-path")
    parts = value.split("/")
    if any(part in ("", ".", "..") for part in parts) or PurePosixPath(value).is_absolute():
        raise Refused("noncanonical-input-path")
    if parts[:2] != ["work", "inputs"]:
        raise Refused("outside-input-root")
    return value


class Inputs:
    """Exact allowlist checked BEFORE opening input files; each read verifies its pin."""
    def __init__(self, root, manifest, expected_sha256):
        self.root = Path(root).absolute()
        raw = bytes(manifest)
        if digest(raw) != expected_sha256:
            raise Refused("acquisition-manifest-pin")
        body = json.loads(raw)
        self.items = {}
        for item in body["items"]:
            key = safe_path(item["path"])
            source = item["source"]
            if (item["kind"] not in KINDS or source.get("repo") !=
                    "howardweale/lightyear-carddemo-modernization"):
                raise Refused("input-provenance")
            # local_source is acquisition history, never an input capability.
            origin = {k: v for k, v in source.items() if k != "note"}
            if FORBIDDEN.search(encode(origin).decode("ascii")):
                raise Refused("forbidden-provenance")
            if not (re.fullmatch(r"[0-9a-f]{40}", source.get("commit", "")) or
                    source.get("release_tag") and source.get("asset")):
                raise Refused("unpinned-origin")
            if key in self.items or not re.fullmatch(r"[0-9a-f]{64}", item["sha256"]):
                raise Refused("invalid-allowlist")
            self.items[key] = deepcopy(item)

    def read(self, value):
        key = safe_path(value)
        if key not in self.items:
            raise Refused("input-not-allowlisted")
        target = self.root.joinpath(*key.split("/"))
        if target.resolve() != target or any(p.is_symlink() for p in
                                            (target, *target.parents)):
            raise Refused("input-link-or-escape")
        try:
            raw = target.read_bytes()
        except FileNotFoundError as error:
            raise Refused("missing-input") from error
        if digest(raw) != self.items[key]["sha256"]:
            raise Stale("stale-input-digest")
        return raw

    def json(self, value):
        return json.loads(self.read(value))


def provenance_closure(graph, roots):
    """Check every reachable ancestor, including DERIVED_FROM, before selection."""
    nodes = {node["id"]: node for node in graph.get("nodes", [])}
    ancestry = {}
    for edge in graph.get("edges", []):
        if edge.get("relation", "").upper() == "DERIVED_FROM":
            ancestry.setdefault(edge["source"], []).append(edge)
    seen, todo = set(), list(roots)
    while todo:
        key = todo.pop()
        if key in seen:
            continue
        seen.add(key)
        if key not in nodes:
            raise Refused("missing-provenance-node")
        node = nodes[key]
        metadata = {k: node[k] for k in ("id", "properties", "provenance") if k in node}
        if FORBIDDEN.search(encode(metadata).decode("ascii")):
            raise Refused("forbidden-provenance")
        props = node.get("properties", {})
        if props.get("visibility", "shared") not in ("shared", "public"):
            raise Refused("nonpublic-provenance")
        for source in node.get("source", []):
            safe_path("work/inputs/" + source["path"])
        for edge in ancestry.get(key, []):
            if FORBIDDEN.search(encode(edge).decode("ascii")):
                raise Refused("forbidden-provenance")
            todo.append(edge["target"])
    return sorted(seen)


@dataclass
class Evidence:
    anchor: bool = False
    witness: bool = False
    reviewed: bool = False
    stale: bool = False
    forbidden: bool = False
    # All observations for the SAME proposition/conditions, including disagreements.
    observations: list = field(default_factory=list)
    receipts: list = field(default_factory=list)
    missing: list = field(default_factory=list)


def admit(proposition, evidence):
    """Generic evidence join; a nearby observation does not prove this proposition."""
    required = {"program", "entry", "case", "condition", "claim", "scope", "source",
                "observation", "representation", "applicability"}
    if not required <= proposition.keys():
        raise Refused("incomplete-proposition")
    row = deepcopy(proposition)
    outputs = {encode(x) for x in evidence.observations}
    if evidence.stale or evidence.forbidden or len(outputs) > 1:
        state = "disputed/stale"
    elif evidence.witness and not evidence.anchor and outputs:
        state = "observed-only"
    elif evidence.anchor and evidence.witness and evidence.reviewed and outputs:
        state = "confirmed"
    else:
        state = "unconfirmed"
    row.update(state=state, receipts=deepcopy(evidence.receipts),
               observations=deepcopy(evidence.observations), missing=deepcopy(evidence.missing))
    row["content_hash"] = digest(encode(row))
    return row


def settle_dependencies(rows):
    """Invalidate transitive conclusions; absent and cyclic dependencies fail closed."""
    rows = deepcopy(rows)
    by_id = {r["claim_id"]: r for r in rows}
    if len(by_id) != len(rows):
        raise Refused("duplicate-claim-id")
    visiting, done = set(), set()

    def visit(key):
        if key in visiting:
            raise Refused("cyclic-claim-dependency")
        if key in done:
            return
        visiting.add(key)
        row = by_id[key]
        for dependency in row.get("depends_on", []):
            if dependency not in by_id:
                row["state"] = "disputed/stale"
            else:
                visit(dependency)
                if by_id[dependency]["state"] != "confirmed":
                    row["state"] = "disputed/stale"
        visiting.remove(key)
        done.add(key)
        row.pop("content_hash", None)
        row["content_hash"] = digest(encode(row))
    for key in by_id:
        visit(key)
    return sorted(rows, key=lambda r: (r["program"], r["case"], r["claim_id"]))
