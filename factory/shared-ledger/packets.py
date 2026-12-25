"""Deterministic packets and replay. No answer key or evaluation inputs here."""
from hashlib import sha256
import json
import re

ATTEMPTS = 5
MODULE = re.compile(r"(N[0-9]{5})\.(cob|sql|ctl|map|csv)")
TOKEN = re.compile(r"[A-Z0-9_-]+")
INITIAL = {"B": "PAYOUT", "C": "ALL PATHS CONTRACTS", "D": "ALL"}


def require(ok, message):
    if not ok:
        raise ValueError(message)


def digest(data):
    return sha256(data).hexdigest()


def encode(obj):
    return (json.dumps(obj, ensure_ascii=True, separators=(",", ":"), sort_keys=True) + "\n").encode("ascii")


def hits(name, data):
    # The study format forbids block comments and comment markers in literals.
    suffix = name.split(".")[1]
    marker = {"cob": "*>", "sql": "--"}.get(suffix, "#")
    tokens = set()
    for line in data.decode("ascii").splitlines():
        if suffix == "sql":
            require("/*" not in line and "*/" not in line, "unsupported block comment")
        content = line.partition(marker)[0]
        require(content.count("'") % 2 == 0 and content.count('"') % 2 == 0,
                "ambiguous comment or multiline string")
        tokens.update(TOKEN.findall(content.upper()))
    return tokens


def inventory(sources, layout):
    """Build an unranked, exact-token index without exposing arbitrary literals."""
    by_id = {}
    for name, data in sorted(sources.items()):
        match = MODULE.fullmatch(name)
        require(match and match[1] not in by_id, "invalid or repeated module")
        require(data and data.isascii() and b"\r" not in data and data.endswith(b"\n"), "source bytes")
        by_id[match[1]] = name
    require(by_id, "empty inventory")
    declarations = set()
    for line in layout.decode("ascii").upper().splitlines():
        m = re.match(r"^\s*\d\d\s+(CC-[A-Z0-9_-]+)(?:[.\s]|$)", line.partition("*>")[0])
        if m:
            declarations.add(m[1])
    require(declarations, "no layout declarations")
    index = {token: [] for token in sorted(declarations | set(by_id))}
    sizes = {}
    for key, name in sorted(by_id.items()):
        sizes[key] = [name, len(sources[name])]
        for token in hits(name, sources[name]) & index.keys():
            index[token].append(key)
    return by_id, {"inventory.json": encode(sizes), "index.json": encode(index)}


class Packets:
    """Supply the frozen selector output as IDs, canonical paths and observations."""
    def __init__(self, sources, by_id, selected, paths, contracts):
        self.sources = dict(sources)
        self.by_id = dict(by_id)
        self.selected = frozenset(selected)
        require(self.selected and self.selected <= self.by_id.keys(), "unknown selection")
        require(len(self.by_id) == len(self.sources) and set(self.by_id.values()) == set(self.sources),
                "inventory drift")
        require(all(MODULE.fullmatch(name) and name.split(".")[0] == key
                    for key, name in self.by_id.items()), "misbound ID")
        self.paths, self.contracts = encode(paths), encode(contracts)
        self.b_size = sum(len(sources[by_id[k]]) for k in self.selected) + len(self.paths)
        self.cap = 100 * ((115 * self.b_size + 9999) // 10000)
        require(sum(map(len, sources.values())) > self.cap, "full inventory fits cap")

    def fixed(self, arm):
        require(arm in INITIAL, "unknown default")
        names = sorted(self.by_id[k] for k in self.selected) if arm == "B" else sorted(self.sources)
        packet = {name: self.sources[name] for name in names}
        if arm in ("B", "C"):
            packet["paths.json"] = self.paths
        if arm == "C":
            packet["contracts.json"] = self.contracts
        return packet

    def attempt(self, arm, line, delivered):
        """No side effects on refusal. Fixed requests are mandatory until delivered."""
        if not line or len(line) > 2048 or not re.fullmatch(r"[A-Z0-9]+(?: [A-Z0-9]+)*", line):
            return "syntax", {}
        if arm in INITIAL and not delivered:
            if line != INITIAL[arm]:
                return "initial", {}
            new = self.fixed(arm)
        else:
            if arm not in ("A", "B") or not line.startswith("FILE "):
                return "outside", {}
            ids = line.split(" ")[1:]
            if len(ids) != len(set(ids)):
                return "duplicate", {}
            if any(k not in self.by_id for k in ids):
                return "unknown", {}
            names = sorted(self.by_id[k] for k in ids)
            new = {n: self.sources[n] for n in names if n not in delivered}
            if not new:
                return "repeat", {}
        size = sum(map(len, delivered.values())) + sum(map(len, new.values()))
        if arm in ("A", "B") and size > self.cap:
            return "over-cap", {}
        return "ok", new

    def replay(self, arm, commands):
        require(arm in ("A", "B", "C", "D") and type(commands) is list, "bad session")
        delivered, rows, stopped = {}, [], False
        for line in commands:
            require(type(line) is str and not stopped and len(rows) < ATTEMPTS, "closed session")
            if line == "STOP":
                stopped = True
                continue
            status, new = self.attempt(arm, line, delivered)
            delivered.update(new)
            rows.append(dict(code=status, request_sha256=digest(line.encode("utf-8")),
                             added={name: digest(data) for name, data in sorted(new.items())},
                             total=sum(map(len, delivered.values()))))
        return delivered, dict(attempts=rows, stop=stopped, automatic=len(rows) == ATTEMPTS)

    def verify(self, arm, commands, receipt):
        delivered, expected = self.replay(arm, commands)
        require(encode(receipt) == encode(expected), "receipt drift")
        require(expected["stop"] or expected["automatic"], "unfinished session")
        require(arm not in INITIAL or self.fixed(arm).items() <= delivered.items(), "missing default")
        return delivered
