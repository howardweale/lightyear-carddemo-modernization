"""Independent SQLite synthetic settlement adapter for hosted simulation only."""
from pathlib import Path
import sqlite3

_COLS = ("merchant", "balance", "frozen", "paid", "fee", "revision", "checkpoint", "receipt")
_SELECT = f"SELECT {', '.join(_COLS)} FROM ledger WHERE id = 1"
_INSERT = f"INSERT INTO ledger (id, {', '.join(_COLS)}) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?)"
_UPDATE = "UPDATE ledger SET balance=?, frozen=?, paid=?, fee=?, revision=?, checkpoint=?, receipt=? WHERE id = 1"
_DDL = ("CREATE TABLE ledger (id INTEGER PRIMARY KEY CHECK (id = 1), merchant TEXT NOT NULL, balance INTEGER NOT NULL, "
        "frozen INTEGER NOT NULL, paid INTEGER NOT NULL, fee INTEGER NOT NULL, revision INTEGER NOT NULL, "
        "checkpoint INTEGER NOT NULL, receipt TEXT NOT NULL)")


class ColumnStore:
    """Column-based SQLite replacement with explicit transactions and separate durable reads."""

    def __init__(self, path, revision, configuration):
        self.path, self.revision, self.configuration = Path(path), revision, configuration

    def _connect(self, *, readonly=False):
        uri = self.path.resolve().as_uri() + ("?mode=ro" if readonly else "?mode=rw")
        conn = sqlite3.connect(uri, uri=True, isolation_level=None)
        try:
            conn.execute("PRAGMA query_only = ON" if readonly else "PRAGMA synchronous = FULL")
            return conn
        except BaseException:
            conn.close()
            raise

    def restore(self, image):
        # Caller provisions a private test directory. Never remove a previous store.
        self.path.touch(exist_ok=False)
        conn = self._connect()
        try:
            conn.execute("BEGIN IMMEDIATE")
            conn.execute(_DDL)
            conn.execute(_INSERT, tuple(image[k] for k in _COLS))
            conn.execute("COMMIT")
        except BaseException:
            if conn.in_transaction:
                conn.execute("ROLLBACK")
            raise
        finally:
            conn.close()

    def readback(self):
        reader = self._connect(readonly=True)
        try:
            return dict(zip(_COLS, reader.execute(_SELECT).fetchone()))
        finally:
            reader.close()

    def restart(self):
        # No mutable in-memory state; every step and readback uses a fresh durable SQLite connection.
        return None

    def execute(self, cmd):
        conn = self._connect()
        try:
            conn.execute("BEGIN IMMEDIATE")
            _, bal, frz, paid, fee, rev, ckpt, rcpt = conn.execute(_SELECT).fetchone()
            if cmd["id"] == rcpt:
                reply = {"status": "replay", "writer": "none", "fee": 0, "sent": 0}
            else:
                entry, amt, rev, rcpt, rep_fee, sent = cmd["entry"], cmd["amount"], rev + 1, cmd["id"], 0, 0
                if entry == "online":
                    bal += amt
                elif entry == "dispute":
                    frz = amt
                elif entry == "sweep":
                    fee = rep_fee = (bal - frz) // 200
                    sent = bal - frz - rep_fee
                    paid, bal, ckpt = paid + sent, frz, rev
                else:
                    raise ValueError(entry)
                conn.execute(_UPDATE, (bal, frz, paid, fee, rev, ckpt, rcpt))
                reply = {"status": "ok", "writer": entry, "fee": rep_fee, "sent": sent}
            cut = cmd["cut"]
            if cut not in ("before", "after", "none"):
                raise ValueError(cut)
            conn.execute("ROLLBACK" if cut == "before" else "COMMIT")
            return {"commit": cut != "before", "ack": cut == "none", "reply": reply if cut == "none" else None}
        except BaseException:
            if conn.in_transaction:
                conn.execute("ROLLBACK")
            raise
        finally:
            conn.close()
