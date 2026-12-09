"""Confirmed-only, whole-chain retrieval; canonical count and generation wires."""
from copy import deepcopy
from dataclasses import dataclass
import re

from .core import FORBIDDEN, Refused, digest, encode, settle_dependencies

ROLES = ("planner", "builder", "analysis", "repair")
RESPONSE_LIMIT = 7168
EXCHANGE_LIMIT = 8192


def channel(row):
    obs = row["observation"]
    if "channel" in obs:
        return obs["channel"]
    member = obs["capture_member"].rsplit("/", 1)[-1]
    return {"stdout.bin": "stdout", "stderr.bin": "stderr",
            "observation.json": "exit"}.get(member, member.removesuffix(".ascii.fb"))


def source_core(inputs, program, rows):
    """Source navigation only. No broad behavior is promoted by these declarations."""
    name = {"INTCALC": "CBACT04C", "POSTTRAN": "CBTRN02C"}[program]
    text = inputs.read("work/inputs/spec/mainframe/public-source/" + name + ".cbl").decode()
    modes = [[m[2], m[1]] for m in re.finditer(r"\bOPEN\s+(INPUT|OUTPUT|I-O)\s+([A-Z0-9-]+)", text)]
    layouts = sorted(set(re.findall(r"\bCOPY\s+(CV[A-Z0-9]+)\.", text)))
    return {"program": program, "entry": "STEP15", "declared_io_modes": modes,
            "layout_ids": layouts, "confirmed_ids": sorted(r["claim_id"] for r in rows
                if r["program"] == program and r["state"] == "confirmed")}


@dataclass(frozen=True)
class Page:
    response: bytes
    count_wire: bytes
    generation_wire: bytes


class Index:
    """The searchable object contains no reviewer receipts, excerpts or unknown rows."""
    def __init__(self, rows, cores, *, inputs=None):
        self.inputs = inputs
        self.rows = []
        for row in rows:
            expected = deepcopy(row)
            content_hash = expected.pop("content_hash")
            if digest(encode(expected)) != content_hash:
                raise Refused("stale-claim-content-hash")
        for row in settle_dependencies(rows):
            if row["state"] != "confirmed":
                continue
            provenance = {key: row[key] for key in ("source", "receipts", "provenance") if key in row}
            if FORBIDDEN.search(encode(provenance).decode("ascii")):
                raise Refused("forbidden-provenance")
            item = {key: row[key] for key in ("claim_id", "program", "entry", "condition",
                                             "claim", "scope", "representation", "chain_id", "applicability")}
            item["channel"] = channel(row)
            item["field"] = row["source"].get("layout_node", "").split(":")[-2:-1]
            if "430-byte reject" in row["claim"]:
                item["field"] = ["WS-VALIDATION-FAIL-REASON"]
            self.rows.append(item)
        self.rows.sort(key=lambda r: (r["program"], r["entry"], r["chain_id"], r["claim_id"]))
        self.cores = deepcopy(cores)
        confirmed = {r["claim_id"] for r in self.rows}
        for core in self.cores.values():
            if not set(core["confirmed_ids"]) <= confirmed:
                raise Refused("unconfirmed-core-reference")
        self.snapshot = digest(encode({"rows": self.rows, "cores": self.cores}))

    def retrieve(self, *, role, query, feedback, history, framing, headroom=8192,
                 response_limit=7168, cursor=None):
        if digest(encode({"rows": self.rows, "cores": self.cores})) != self.snapshot:
            raise Refused("stale-materialized-index")
        if self.inputs is not None:
            for key in self.inputs.items:
                self.inputs.read(key)
        if role not in ROLES or not isinstance(query, dict):
            raise Refused("role-or-query")
        if (set(query) - {"program", "entry", "channel", "handle", "field", "condition"}
                or query.get("program") not in self.cores or query.get("entry") != "STEP15"
                or any(not isinstance(v, str) or len(v) > 256 for v in query.values())):
            raise Refused("query-scope")
        if (type(headroom) is not int or type(response_limit) is not int or
                not 0 < headroom <= 8192 or not 0 < response_limit <= 7168):
            raise Refused("byte-budget")
        if not isinstance(history, list) or not isinstance(framing, dict):
            raise Refused("complete-exchange-required")
        if feedback is not None and (not isinstance(feedback, dict) or
                set(feedback) - {"public", "failed", "channel", "condition"} or
                feedback.get("public") is not True or feedback.get("failed") is not True):
            raise Refused("failing-public-feedback-required")
        if feedback is not None and any(not isinstance(v, str) or len(v) > 256
                for k, v in feedback.items() if k in ("channel", "condition")):
            raise Refused("public-feedback-selector")
        if any(k in query for k in ("channel", "handle", "field", "condition")) and (
                role not in ("analysis", "repair") or feedback is None):
            raise Refused("role-feedback-grant")
        selected = []
        if role in ("analysis", "repair") and feedback is not None:
            # Every selector is exact; feedback supplies a failing public selector.
            selectors = {k: v for k, v in query.items() if k not in ("program", "entry")}
            for k in ("channel", "condition"):
                if k in feedback:
                    if k in selectors and selectors[k] != feedback[k]:
                        raise Refused("feedback-selector-conflict")
                    selectors[k] = feedback[k]
            if not selectors:
                raise Refused("missing-failing-selector")
            for row in self.rows:
                if row["program"] != query["program"] or row["entry"] != query["entry"]:
                    continue
                if all((v in row["field"] if k == "field" else
                        row["channel"] == v if k == "handle" else row.get(k) == v)
                       for k, v in selectors.items()):
                    selected.append(row["chain_id"])
        chains = []
        for key in sorted(set(selected)):
            chains.append([r for r in self.rows if r["chain_id"] == key])
        binding = digest(encode({"snapshot": self.snapshot, "role": role,
                                 "query": query, "feedback": feedback}))

        def token(position):
            return {"binding": binding, "next_chain": position}

        start = 0
        if cursor is not None:
            if (not isinstance(cursor, dict) or set(cursor) != {"binding", "next_chain"}
                    or cursor["binding"] != binding or type(cursor["next_chain"]) is not int
                    or not 0 <= cursor["next_chain"] <= len(chains)):
                raise Refused("stale-pagination-cursor")
            start = cursor["next_chain"]
        args = {"role": role, "query": query, "feedback": feedback, "cursor": cursor}

        def pack(items, position, reason=None):
            body = {"core": self.cores[query["program"]], "claims": items,
                    "complete": position == len(chains) and reason is None,
                    "incomplete": reason, "next_cursor": token(position)
                    if position < len(chains) and reason != "oversize-chain" else None}
            response = encode(body)
            wires = [encode({"phase": phase, "framing": framing, "history": history,
                             "tool_arguments": args, "tool_result": response.decode("ascii")})
                     for phase in ("count", "generation")]
            page = Page(response, *wires)
            fits = len(response) <= response_limit and all(len(w) <= min(headroom, 8192) for w in wires)
            return page, fits

        missing = "no-confirmed-neighborhood" if feedback is not None and not chains and role in ("analysis", "repair") else None
        result, fits = pack([], start, missing)
        if not fits:
            # No representable response can conceal oversized caller history/framing.
            raise Refused("incomplete-unrepresentable-exchange")
        items, position = [], start
        while position < len(chains):
            candidate, fits = pack(items + chains[position], position + 1)
            if fits:
                items += chains[position]
                position += 1
                result = candidate
                continue
            if items:
                page, fits = pack(items, position, "pagination")
            else:
                page, fits = pack([], position, "oversize-chain")
            if not fits:
                raise Refused("incomplete-unrepresentable-exchange")
            return page
        return result
