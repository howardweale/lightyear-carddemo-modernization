"""Offline source navigation for the two public POSTTRAN study arms."""
import hashlib
import json
from pathlib import Path

PROJECTION = "0936b95b3c0f082a68409fc2f46684c0c735797ff82caecb2bd354ee396ce182"
ROLES = {"planner": 112_000, "builder": 128_000, "analysis": 224_000, "repair": 240_000}
TOPICS = ("step", "layout", "validation", "posting", "errors")


def encode(value):
    return json.dumps(value, ensure_ascii=True, separators=(",", ":"), sort_keys=True).encode()


def graph_exchange(arm, role, topic, request_bytes_available):
    """Return a whole encoded graph exchange. A control or ineligible role gets zero bytes."""
    if arm not in ("on", "off") or role not in ROLES or topic not in TOPICS:
        raise ValueError("graph-scope")
    if type(request_bytes_available) is not int or not 0 <= request_bytes_available <= ROLES[role]:
        raise ValueError("role-budget")
    if arm == "off" or role in ("builder", "repair"):
        return b""
    data = Path(__file__).with_name("projection.json").read_bytes()
    if hashlib.sha256(data).hexdigest() != PROJECTION:
        raise ValueError("projection-pin")
    rows = [r for r in json.loads(data) if r["topic"] == topic]
    if not rows:
        raise ValueError("missing-neighborhood")
    # Exact source references only. Witness receipts remain outside this loader.
    answer = encode({"source_edges": rows})
    wire = encode({"query": {"topic": topic}, "reply": answer.decode("ascii")})
    if len(answer) > 7168 or len(wire) > min(8192, request_bytes_available):
        raise ValueError("whole-neighborhood-over-budget")
    return wire
