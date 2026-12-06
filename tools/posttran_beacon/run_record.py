"""Persistent single-use effects. A crash after intent requires read-only reconciliation."""
from contextlib import closing
from pathlib import Path
import sqlite3

from .schema import digest, pin, require


class RunRecord:
    def __init__(self, database, pair, commitment):
        self.database, self.pair = Path(database), pair
        pin(pair)
        pin(commitment)
        # The qualified installation owns a fixed durable namespace and parent. Callers
        # cannot choose a new database for the same entitlement.
        with closing(self.connect()) as db, db:
            db.execute("BEGIN IMMEDIATE")
            db.execute("CREATE TABLE IF NOT EXISTS entitlement(pair TEXT PRIMARY KEY, commitment TEXT NOT NULL)")
            db.execute("CREATE TABLE IF NOT EXISTS effects(pair TEXT, name TEXT, input TEXT, output TEXT, PRIMARY KEY(pair,name))")
            db.execute("INSERT OR IGNORE INTO entitlement VALUES(?,?)", (pair, commitment))
            require(db.execute("SELECT commitment FROM entitlement WHERE pair=?", (pair,)).fetchone()
                    == (commitment,), "entitlement-conflict")

    def connect(self):
        db = sqlite3.connect(self.database, timeout=10)
        db.execute("PRAGMA synchronous=FULL")
        return db

    def once(self, name, binding, effect):
        pin(binding)
        with closing(self.connect()) as db, db:
            db.execute("INSERT INTO effects VALUES(?,?,?,NULL)", (self.pair, name, binding))
        raw = effect()
        require(type(raw) is bytes and raw, "effect-readback")
        with closing(self.connect()) as db, db:
            n = db.execute("UPDATE effects SET output=? WHERE pair=? AND name=? AND input=? AND output IS NULL",
                           (digest(raw), self.pair, name, binding)).rowcount
            require(n == 1, "effect-state")
        return raw
