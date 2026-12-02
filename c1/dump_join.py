"""Compare native pg_dump COPY rows against the independently checked SQLite exports."""
from collections import Counter
from contextlib import closing
import re

from reference.stores import connect, scopes


def verify_dumps(root, dest):
    tenants = {key: j // 500 for j in range(1000) for key, _ in scopes(j)}
    for store, schema, tables in [
        ("control", "ctl", {"jobs", "money", "snapshots", "balances", "meta", "audit", "clock", "results"}),
        ("endpoint", "ep", {"effects", "invoices", "calls", "excess_charges", "unavailable"})
    ]:
        seen = set()
        with closing(connect(dest, store, True)) as db, (root / (store + "-dump.sql")).open() as f:
            for line in f:
                if not line.startswith("COPY "):
                    continue
                m = re.fullmatch(r"COPY (\w+)\.(\w+) \(([\w, ]+)\) FROM stdin;\n", line)
                if not m or m[1] != schema or m[2] not in tables - seen:
                    raise ValueError("unexpected dump relation")
                table = m[2]
                seen.add(table)
                fields = m[3].split(", ")
                if table == "clock":
                    if fields != ["singleton", "n"]:
                        raise ValueError("clock schema")
                    expected = [("t", str(db.execute("SELECT MAX(seq) FROM money").fetchone()[0]))]
                else:
                    available = [r[1] for r in db.execute(f"PRAGMA table_info({table})")]
                    extra = ["tenant"] if table in ("balances", "snapshots") else []
                    if sorted(fields) != sorted(available + extra):
                        raise ValueError("dump/export column mismatch")
                    expected = []
                    for row in db.execute(f"SELECT * FROM {table}"):
                        record = dict(zip(available, row))
                        if extra:
                            record["tenant"] = tenants[record["scope"]]
                        expected.append(tuple(str(record[k]) for k in fields))
                actual = []
                for line in f:
                    if line.rstrip("\n") == "\\.":
                        break
                    actual.append(tuple(line.rstrip("\n").split("\t")))
                else:
                    raise ValueError("truncated COPY")
                if Counter(actual) != Counter(expected):
                    raise ValueError(f"native dump mismatch {schema}.{table}")
        if seen != tables:
            raise ValueError("incomplete dump")
