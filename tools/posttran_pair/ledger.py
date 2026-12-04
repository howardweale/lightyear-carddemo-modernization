"""A single-use, owner-only pair ledger. Commit holds before handing any bytes to transport."""
from contextlib import contextmanager
import sqlite3
from tools.posttran_pair.protocol import CAPS, hold, owner_dir, require


@contextmanager
def transaction(db):
    db.execute("BEGIN IMMEDIATE")
    try:
        yield
        db.commit()
    except BaseException:
        db.rollback()
        raise


class PairLedger:
    def __init__(self, directory, pair_id, order, verify_spend):
        self.verify_spend = verify_spend
        self.verify_spend()
        owner_dir(directory)
        require(tuple(sorted(order)) == ("graph-off","graph-on"), "arm-order")
        self.db = sqlite3.connect(directory/"pair.sqlite3", isolation_level=None, timeout=10)
        self.db.execute("PRAGMA synchronous=FULL")
        self.db.execute("PRAGMA foreign_keys=ON")
        with transaction(self.db):
            self.db.execute("CREATE TABLE IF NOT EXISTS pair(id INTEGER PRIMARY KEY CHECK(id=1),"
                            " pair_id TEXT NOT NULL, first_arm TEXT NOT NULL)")
            self.db.execute("INSERT OR IGNORE INTO pair VALUES(1,?,?)",(pair_id,order[0]))
            require(self.db.execute("SELECT pair_id, first_arm FROM pair").fetchall() ==
                    [(pair_id,order[0])], "pair-identity")
            self.db.execute("CREATE TABLE IF NOT EXISTS arms(arm TEXT PRIMARY KEY, operation TEXT UNIQUE,"
                            " status TEXT NOT NULL)")
            self.db.execute("CREATE TABLE IF NOT EXISTS slots(arm TEXT REFERENCES arms(arm),"
                            " slot INTEGER, amount INTEGER NOT NULL, settled INTEGER, PRIMARY KEY(arm,slot))")
        self.order = order

    def claim(self, arm, operation):
        require(arm in self.order,"arm")
        with transaction(self.db):
            if arm == self.order[1]:
                require(self.db.execute("SELECT status FROM arms WHERE arm=?",(self.order[0],)).fetchone()
                        == ("closed",),"first-closure")
            self.db.execute("INSERT INTO arms VALUES(?,?,'claimed')",(arm,operation))

    def reserve(self, arm, slot):
        self.verify_spend()
        with transaction(self.db):
            require(self.db.execute("SELECT status FROM arms WHERE arm=?",(arm,)).fetchone() ==
                    ("claimed",),"arm-claim")
            prev = self.db.execute("SELECT slot,amount,settled FROM slots WHERE arm=? ORDER BY slot",(arm,)).fetchall()
            require(type(slot) is int and slot == len(prev) and slot < len(CAPS) and
                    all(i == row[0] and row[2] is not None for i,row in enumerate(prev)), "slot-sequence")
            amount = hold(CAPS[slot])
            total = self.db.execute("SELECT COALESCE(SUM(amount),0) FROM slots").fetchone()[0]
            require(sum(row[1] for row in prev)+amount <= 37664000 and total+amount <= 75328000,"hard-limit")
            self.db.execute("INSERT INTO slots VALUES(?,?,?,NULL)",(arm,slot,amount))
        return amount

    def settle(self, arm, slot, accounted):
        with transaction(self.db):
            result = self.db.execute("UPDATE slots SET settled=? WHERE arm=? AND slot=? AND settled IS NULL"
                                     " AND ? BETWEEN 0 AND amount",(accounted,arm,slot,accounted))
            require(type(accounted) is int and result.rowcount == 1,"settlement")

    def close(self, arm):
        with transaction(self.db):
            unresolved, count = self.db.execute("SELECT COUNT(*)-COUNT(settled),COUNT(*) FROM slots "
                                               "WHERE arm=?",(arm,)).fetchone()
            require(count in (2,4,6,8,10,12) and unresolved == 0,"arm-unsettled")
            require(self.db.execute("UPDATE arms SET status='closed' WHERE arm=? AND status='claimed'",
                                    (arm,)).rowcount == 1,"arm-state")
