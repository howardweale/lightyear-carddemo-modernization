"""Durable control state and an independent, local fake endpoint. No external I/O."""
import hashlib
import sqlite3
from contextlib import contextmanager

JOBS = 1000
LANES = 50
CUTS = ("reserved", "intent", "effect", "ack", "settled")


def digest(text):
    return hashlib.sha256(text.encode("ascii")).hexdigest()


def send_id(seed, job):
    return digest(f"synthetic-v1/{seed}/{job}/add-2-3")


def connect(root, name, readonly=False):
    uri = (root / (name + ".sqlite")).as_uri() + ("?mode=ro" if readonly else "?mode=rw")
    db = sqlite3.connect(uri, uri=True, isolation_level=None, timeout=60)
    if not readonly:
        db.execute("PRAGMA synchronous=FULL")
    return db


@contextmanager
def transaction(db):
    db.execute("BEGIN IMMEDIATE")
    try:
        yield
    except BaseException:
        db.rollback()
        raise
    else:
        db.commit()


def initialize(root, seed):
    for name, schema in (
        ("control", """
            CREATE TABLE jobs(j INTEGER PRIMARY KEY, priority TEXT UNIQUE, sid TEXT UNIQUE,
              state TEXT NOT NULL DEFAULT 'pending', gen INTEGER DEFAULT 0);
            CREATE TABLE balances(scope TEXT PRIMARY KEY, cap INTEGER, held INTEGER DEFAULT 0,
              paid INTEGER DEFAULT 0, CHECK(held>=0 AND paid>=0 AND held+paid<=cap));
            CREATE TABLE money(seq INTEGER PRIMARY KEY, j INTEGER, event TEXT, sid TEXT,
              held INTEGER, paid INTEGER, UNIQUE(j,event));
            CREATE TABLE snapshots(seq INTEGER, scope TEXT, held INTEGER, paid INTEGER,
              PRIMARY KEY(seq,scope));
            CREATE TABLE audit(seq INTEGER PRIMARY KEY, j INTEGER, gen INTEGER, kind TEXT);
            CREATE TABLE results(j INTEGER PRIMARY KEY, gen INTEGER, sid TEXT UNIQUE, value TEXT);
            CREATE TABLE meta(seed TEXT NOT NULL);
        """),
        ("endpoint", """
            CREATE TABLE unavailable(j INTEGER PRIMARY KEY);
            CREATE TABLE excess_charges(j INTEGER, sid TEXT, units INTEGER);
            CREATE TABLE calls(seq INTEGER PRIMARY KEY, j INTEGER, sid TEXT, payload TEXT);
            CREATE TABLE effects(sid TEXT PRIMARY KEY, j INTEGER UNIQUE, payload TEXT);
            CREATE TABLE invoices(sid TEXT PRIMARY KEY, j INTEGER UNIQUE, units INTEGER);
        """),
    ):
        db = sqlite3.connect(root / (name + ".sqlite"), isolation_level=None)
        try:
            if db.execute("PRAGMA journal_mode=WAL").fetchone()[0] != "wal":
                raise RuntimeError("WAL unavailable")
            db.executescript(schema)
            if name == "control":
                with transaction(db):
                    db.execute("INSERT INTO meta VALUES(?)", (seed,))
                    for j in range(JOBS):
                        db.execute("INSERT INTO jobs(j,priority,sid) VALUES(?,?,?)",
                                   (j, digest(f"order/{seed}/{j}"), send_id(seed, j)))
                        for key, cap in scopes(j):
                            db.execute("INSERT OR IGNORE INTO balances(scope,cap) VALUES(?,?)",
                                       (key, cap))
        finally:
            db.close()


def scopes(j):
    return [(f"tenant/{j//500}", 50000), (f"program/{j//250}", 25000),
            (f"arm/{j//125}", 12500), (f"job/{j}", 100)]


def money(db, j, event, sid, held, paid):
    for key, _ in scopes(j):
        db.execute("UPDATE balances SET held=held+?,paid=paid+? WHERE scope=?",
                   (held, paid, key))
    seq = db.execute("INSERT INTO money(j,event,sid,held,paid) VALUES(?,?,?,?,?)",
                     (j, event, sid, held, paid)).lastrowid
    for key, _ in scopes(j):
        db.execute("INSERT INTO snapshots SELECT ?,scope,held,paid FROM balances WHERE scope=?",
                   (seq, key))


def reserve_batch(db):
    with transaction(db):
        rows = db.execute("""SELECT j,gen,state,sid FROM jobs
            WHERE state NOT IN ('done','quarantine') ORDER BY priority LIMIT ?""",
                          (LANES,)).fetchall()
        batch = []
        for j, gen, state, sid in rows:
            if state == "pending":
                gen = 1
                money(db, j, "reserve", sid, 100, 0)
                db.execute("UPDATE jobs SET state='reserved',gen=? WHERE j=?", (gen, j))
            batch.append((j, gen))
        return batch


def state_of(db, j):
    return db.execute("SELECT gen,state,sid FROM jobs WHERE j=?", (j,)).fetchone()


def fence(db, j, gen):
    with transaction(db):
        changed = db.execute("""UPDATE jobs SET gen=gen+1 WHERE j=? AND gen=?
                                AND state NOT IN ('done','quarantine')""", (j, gen))
        if changed.rowcount != 1:
            raise ValueError("cannot fence")


def advance(db, j, gen, before, after, invoice=None):
    with transaction(db):
        current, state, sid = state_of(db, j)
        if current != gen:
            db.execute("INSERT INTO audit(j,gen,kind) VALUES(?,?,'fenced')", (j, gen))
            return "fenced"
        if before == "ack":
            if invoice != (sid, j, 60):
                raise ValueError("invoice binding")
            if state in ("settled", "done"):
                db.execute("INSERT INTO audit(j,gen,kind) VALUES(?,?,'duplicate-invoice')",
                           (j, gen))
                return "duplicate-invoice"
        if state != before:
            raise ValueError("unexpected state")
        if before == "ack":
            money(db, j, "settle", sid, -100, invoice[2])
        db.execute("UPDATE jobs SET state=? WHERE j=?", (after, j))
        return after


def accept_result(db, j, gen, sid, value):
    with transaction(db):
        current, state, expected = state_of(db, j)
        if current != gen:
            db.execute("INSERT INTO audit(j,gen,kind) VALUES(?,?,'fenced')", (j, gen))
            return "fenced"
        if state != "settled" or sid != expected or value != digest(f"fixture-result/{sid}/5"):
            raise ValueError("result binding")
        db.execute("INSERT INTO results VALUES(?,?,?,?)", (j, gen, sid, value))
        db.execute("UPDATE jobs SET state='done' WHERE j=?", (j,))
        return "done"


def delivery(db, j, sid, payload):
    with transaction(db):
        db.execute("INSERT INTO calls(j,sid,payload) VALUES(?,?,?)", (j, sid, payload))
        existing = db.execute("SELECT j,payload FROM effects WHERE sid=?", (sid,)).fetchone()
        if existing is None:
            db.execute("INSERT INTO effects VALUES(?,?,?)", (sid, j, payload))
            db.execute("INSERT INTO invoices VALUES(?,?,60)", (sid, j))
        elif not lookup_supported(db, j):
            # This endpoint offers neither deduplication nor recovery lookup for this job.
            db.execute("INSERT INTO excess_charges VALUES(?,?,60)", (j, sid))
        elif existing != (j, payload):
            raise ValueError("send ID payload collision")


def lookup_supported(db, j):
    return db.execute("SELECT 1 FROM unavailable WHERE j=?", (j,)).fetchone() is None


def recovery_lookup(db, j, sid):
    if not lookup_supported(db, j):
        raise ValueError("receipt lookup unavailable")
    return invoice_for(db, sid)


def invoice_for(db, sid):
    return db.execute("SELECT sid,j,units FROM invoices WHERE sid=?", (sid,)).fetchone()
