"""Offline independent readback: Python standard library plus the frozen SQLite checker."""
import argparse
import hashlib
import json
from contextlib import closing
from pathlib import Path

from accepted_a.reference import check

CONTROL = {
    "jobs": "j,priority,sid,state,gen", "balances": "scope,cap,held,paid",
    "money": "j,event,sid,held,paid", "audit": "j,gen,kind",
    "results": "j,gen,sid,value", "meta": "seed",
}
ENDPOINT = {
    "calls": "j,sid,payload", "effects": "sid,j,payload", "invoices": "sid,j,units",
    "unavailable": "j", "excess_charges": "j,sid,units",
}


def logical(db, columns):
    return {name: sorted(db.execute(f"SELECT {fields} FROM {name}").fetchall())
            for name, fields in columns.items()}


def hash_rows(rows):
    encoded = json.dumps(rows, sort_keys=True, separators=(",", ":")).encode("ascii")
    return hashlib.sha256(encoded).hexdigest()


def verify(root, variant):
    if variant not in ("normal", "ambiguous"):
        raise ValueError("variant")
    root = root.resolve()
    report = check.review(root, "public-ci-1", variant == "ambiguous")
    here = Path(__file__).resolve().parent
    ctl = json.loads((here / "accepted_a/REFERENCE.json").read_bytes())["variants"][variant]
    ep = json.loads((here / "ENDPOINT-REFERENCE.json").read_bytes())[variant]
    for name, columns, target in (("control", CONTROL, ctl["logical_sha256"]),
                                  ("endpoint", ENDPOINT, ep)):
        with closing(check.database(root, name)) as db:
            actual = hash_rows(logical(db, columns))
        if actual != target:
            raise ValueError(f"{name} logical digest mismatch")
        report[f"{name}_sha256"] = actual
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("directory", type=Path)
    parser.add_argument("variant", choices=("normal", "ambiguous"))
    args = parser.parse_args()
    print(json.dumps(verify(args.directory, args.variant), sort_keys=True))
