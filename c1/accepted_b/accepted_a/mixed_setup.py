"""Initialize only the SQLite fake endpoint in mixed mode."""
import os
import sqlite3
from contextlib import closing
from pathlib import Path

from pg_control import initialize


def initialize_mixed(root, seed):
    if os.environ["PARITY_DATABASE"] != "a_mixed_" + root.name:
        raise ValueError("wrong mixed variant")
    path = root / "endpoint.sqlite"
    with path.open("xb"):
        pass
    with closing(sqlite3.connect(path, isolation_level=None)) as endpoint:
        if endpoint.execute("PRAGMA journal_mode=WAL").fetchone() != ("wal",):
            raise ValueError("endpoint WAL")
        endpoint.execute("PRAGMA synchronous=FULL")
        endpoint.executescript(Path(__file__).with_name("sqlite_endpoint.sql").read_text())
    initialize(seed)
