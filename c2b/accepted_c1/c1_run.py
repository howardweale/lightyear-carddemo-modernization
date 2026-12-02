"""Full synthetic drill in independent control and endpoint PostgreSQL databases."""
import json
import sqlite3
from contextlib import closing
from pathlib import Path

from c1_drill import exercise
from endpoint import session
from evidence import SEED, canonical, compare, compare_logical, export_control, unpack
from offline import ENDPOINT, logical, verify
from reference.stores import connect


def export_endpoint(dest):
    ddl = Path(__file__).resolve().parent / "accepted_b/accepted_a/sqlite_endpoint.sql"
    path = dest / "endpoint.sqlite"
    with path.open("xb"):
        pass
    with session("b_reader") as db, closing(sqlite3.connect(path)) as out:
        out.executescript(ddl.read_text())
        with db.transaction(), out:
            db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
            for table, cols in ENDPOINT.items():
                if table == "calls":
                    cols = "seq," + cols
                marks = ",".join("?" for _ in cols.split(","))
                out.executemany(f"INSERT INTO {table}({cols}) VALUES({marks})",
                                db.execute(f"SELECT {cols} FROM {table}"))


def run(archive, target, variant, monitor):
    target.mkdir(mode=0o700)
    reference = target / "reference"
    expected = unpack(archive, reference)[variant]
    dest = target / variant
    exercise(dest, SEED, variant == "ambiguous", monitor)
    # All child and supervisor connections have now closed. Neither store has an active writer.
    export_endpoint(dest)
    export_control(dest)
    with closing(connect(reference / variant, "endpoint", True)) as ref, session("b_reader") as pg:
        old, new = logical(ref, ENDPOINT), logical(pg, ENDPOINT)
        for name, rows in old.items():
            compare(name + " count", len(new[name]), len(rows))
            for i, (left, right) in enumerate(zip(new[name], rows)):
                compare(f"{name} row {i}", left, right)
    with closing(connect(reference / variant, "control", True)) as old, closing(
            connect(dest, "control", True)) as new:
        compare_logical(canonical(new), canonical(old))
    observed = verify(dest, variant)
    for name, value in expected.items():
        if name != "drain_seconds":
            compare("dual " + name, observed[name], value)
    text = json.dumps(observed, sort_keys=True)
    with (target / "result.json").open("x", encoding="ascii") as f:
        f.write(text + "\n")
    print(text)
