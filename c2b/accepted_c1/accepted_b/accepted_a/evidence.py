"""Verify reference bytes and read the control store through a separate read-only role."""
import hashlib
import json
import sqlite3
from contextlib import closing
from pathlib import Path
from zipfile import ZipFile

from pg_control import session
from reference import check
from reference.stores import connect

PIN = "fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6"
SEED = "public-ci-1"
TABLES = {
    "jobs": "j,priority,sid,state,gen", "balances": "scope,cap,held,paid",
    "money": "seq,j,event,sid,held,paid", "snapshots": "seq,scope,held,paid",
    "audit": "seq,j,gen,kind", "results": "j,gen,sid,value", "meta": "seed",
}


def require(value, message):
    if not value:
        raise ValueError(message)


def compare(label, actual, expected):
    if actual != expected:
        raise ValueError(f"{label}: got {actual!r}, expected {expected!r}")


def unpack(archive, root):
    """Only the exact reviewed 16-member ZIP, into a fresh scratch directory."""
    with archive.open("rb") as source:
        compare("reference ZIP", hashlib.file_digest(source, "sha256").hexdigest(), PIN)
        source.seek(0)
        with ZipFile(source) as z:
            names = {f"{v}/{leaf}" for v in ("normal", "ambiguous")
                     for leaf in ["observations.json", "schedule.json"] +
                     [db + suffix for db in ("control.sqlite", "endpoint.sqlite")
                      for suffix in ("", "-shm", "-wal")]}
            compare("archive inventory", sorted(z.namelist()), sorted(names))
            root.mkdir(mode=0o700)
            for name in sorted(names):
                path = root / name
                path.parent.mkdir(mode=0o700, exist_ok=True)
                with path.open("xb") as out:
                    out.write(z.read(name))
    reports = {v: check.review(root / v, SEED, v == "ambiguous")
               for v in ("normal", "ambiguous")}
    return reports


def canonical(db):
    """IDs and values are stable across schedules. Keep duplicate rows in sorted lists."""
    cols = {**TABLES, "money": "j,event,sid,held,paid", "audit": "j,gen,kind"}
    del cols["snapshots"]  # Checked at every backend's own monetary prefixes.
    return {table: sorted(db.execute(f"SELECT {fields} FROM {table}").fetchall())
            for table, fields in cols.items()}


def compare_logical(actual, expected):
    for name, rows in expected.items():
        compare(name + " count", len(actual[name]), len(rows))
        for i, (left, right) in enumerate(zip(actual[name], rows)):
            compare(f"{name} row {i}", left, right)
    return hashlib.sha256(json.dumps(expected, sort_keys=True, separators=(",", ":"))
                          .encode("ascii")).hexdigest()


def export_control(root):
    """Project native PG rows into the frozen checker's interchange schema."""
    path = root / "control.sqlite"
    with path.open("xb"):
        pass
    with session("a_reader") as pg, closing(sqlite3.connect(path)) as out:
        out.executescript(Path(__file__).with_name("sqlite_control.sql").read_text())
        with pg.transaction(), out:
            pg.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
            for name, fields in TABLES.items():
                marks = ",".join("?" for _ in fields.split(","))
                rows = pg.execute(f"SELECT {fields} FROM {name}")
                out.executemany(f"INSERT INTO {name}({fields}) VALUES({marks})", rows)


def mixed_readback(root, reference):
    export_control(root)
    observed = check.review(root, SEED, root.name == "ambiguous")
    with closing(connect(root, "control", True)) as new, closing(
            connect(reference, "control", True)) as old:
        observed["logical_sha256"] = compare_logical(canonical(new), canonical(old))
    return observed
