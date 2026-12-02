"""Pack allowlisted evidence; verify ZIP bytes, ledger joins and both isolated controls offline."""
import argparse
import hashlib
import json
import tempfile
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

from audit import audit, check, h, validate_server

CELLS = ("companion-normal", "restart-normal", "companion-ambiguous", "restart-ambiguous")


def members():
    files = ["inputs.json", "identity/identity-result.json", "identity/postgres.log",
             "rollback/rollback-cut.json", "rollback/rollback-result.json", "rollback/postgres.log"]
    for cell in CELLS:
        variant = cell.split("-")[1]
        files.extend(cell + "/" + name for name in ("before.json", "after.json", "target.json",
                     "events.jsonl", "postgres.log", "B-result.json", "control-dump.sql",
                     "endpoint-dump.sql", "dual/result.json", "readback.json"))
        files.extend(f"{cell}/dual/{variant}/{leaf}" for leaf in
                     ("observations.json", "schedule.json", "control.sqlite", "endpoint.sqlite"))
    return sorted(files)


def controls(root):
    get = lambda name: json.loads((root / name).read_bytes())
    identity = get("identity/identity-result.json")
    check(identity["routed"] == 0 and [r["field"] for r in identity["cases"]]
          == ["storage", "system"], "identity control")
    for row in identity["cases"]:
        differences = [k for k, v in row["observed"].items() if row["expected"][k] != v]
        check(differences == [row["field"]] and row["refusal"] == "storage or system identifier mismatch",
              "identity refusal")
    cut, result = get("rollback/rollback-cut.json"), get("rollback/rollback-result.json")
    clean = {"left_rows": [[1]], "right_rows": [[1]]}
    dirty = {"left_rows": [[1], [2]], "right_rows": [[1], [2]]}
    check(cut["active"] == ["idle in transaction", cut["xid"]] and cut["xid"].isdigit()
          and cut["writer"] == dirty and cut["observer"] == clean and result["restored"] == clean,
          "multi-table rollback")
    validate_server(cut["before"], result["after"], True)
    check(result["death"]["signal"] == 9 and result["down"] ==
          {"broken": ["writer", "observer"], "probe_refused": True}, "rollback crash")


def verify_dir(root):
    inputs = json.loads((root / "inputs.json").read_bytes())
    check(inputs["sqlite_zip"] == "fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6"
          and inputs["b_zip"] == "f43989c96507b43abe5eb2eb7cb17c099c79ff433c9706c39f1d8c4e2b786666",
          "baseline artifact pins")
    controls(root)
    for cell in CELLS:
        mode, variant = cell.split("-")
        report = audit(root / cell, mode, variant)
        check(report == json.loads((root / cell / "readback.json").read_bytes()), "cell readback")
    starts = [json.loads((root / c / "events.jsonl").read_text().splitlines()[0]) for c in CELLS]
    check(len({e["nonce"] for e in starts}) == len(starts), "reused cell journal")
    check(len({e["server"]["system"] for e in starts}) == len(starts), "reused measured database")


def pack(root):
    verify_dir(root)
    files = members()
    path = root / "C1-evidence.zip"
    with ZipFile(path, "x", compression=ZIP_DEFLATED) as z:
        for name in files:
            z.write(root / name, name)
        z.writestr("SHA256SUMS", "".join(f"{h(root / name)}  {name}\n" for name in files))
    digest = h(path)
    verify_zip(path, digest)
    return digest


def verify_zip(path, expected):
    check(h(path) == expected, "archive digest")
    with tempfile.TemporaryDirectory() as temp, ZipFile(path) as z:
        root = Path(temp)
        files = members()
        check(sorted(z.namelist()) == sorted(files + ["SHA256SUMS"]) and z.testzip() is None,
              "archive inventory/CRC")
        sums = []
        for name in files:
            data = z.read(name)
            dest = root / name
            dest.parent.mkdir(exist_ok=True, parents=True)
            dest.write_bytes(data)
            sums.append(f"{hashlib.sha256(data).hexdigest()}  {name}\n")
        check(z.read("SHA256SUMS") == "".join(sums).encode("ascii"), "member digests")
        verify_dir(root)


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("zip", type=Path)
    p.add_argument("sha256")
    a = p.parse_args()
    verify_zip(a.zip, a.sha256)
    print("C1 four reconciled cells and two isolated controls verified")
