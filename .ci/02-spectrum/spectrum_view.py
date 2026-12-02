"""Read-only views of the pinned, reviewer-side public contract catalog."""
import hashlib
import json
from pathlib import Path

CATALOG = "e966bf4ed0caf38fa01570d22f2f92966a2c27af4d7f6792240e62ff84d0f2e5"


def program_view(program, *, include_unknowns=False):
    if program not in ("INTCALC", "POSTTRAN") or type(include_unknowns) is not bool:
        raise ValueError("spectrum-scope")
    raw = Path(__file__).with_name("claims.json").read_bytes()
    if hashlib.sha256(raw).hexdigest() != CATALOG:
        raise ValueError("spectrum-catalog-pin")
    facts, unknowns = [], []
    for row in json.loads(raw):
        if row["program"] != program:
            continue
        item = {key: row[key] for key in ("claim_id", "condition", "case", "claim", "scope", "state")}
        if row["state"] == "confirmed":
            facts.append(item)
        elif include_unknowns:
            unknowns.append(item)
    return {"program": program, "confirmed": facts, "unknowns": unknowns}
