"""PostgreSQL control adapter for the public SQLite-endpoint fixture."""
import os
from pathlib import Path

import psycopg
from psycopg import pq

from reference.stores import JOBS, LANES, digest, scopes, send_id

ROLES = {"a_scheduler", "a_worker0", "a_worker1", "a_reader"}
DATABASES = {f"a_{mode}_{variant}" for mode in ("replay", "mixed")
             for variant in ("normal", "ambiguous")}


def session(role):
    socket_guard()
    database = os.environ["PARITY_DATABASE"]
    if role not in ROLES or database not in DATABASES:
        raise ValueError("unrecognised fixture role or database")
    if any(k.startswith("PG") for k in os.environ):
        raise ValueError("ambient libpq configuration")
    if psycopg.__version__ != "3.2.13" or pq.__impl__ != "binary":
        raise ValueError("driver identity")
    db = psycopg.connect(host=os.environ["PARITY_SOCKET"], port=5432, user=role,
                         dbname=database, connect_timeout=5, autocommit=True,
                         options="-c search_path=ctl,pg_catalog -c lock_timeout=45s "
                                 "-c statement_timeout=60s -c synchronous_commit=on")
    try:
        flags = db.execute("""SELECT current_user,current_database(),inet_server_addr(),
              current_setting('server_version_num'),current_setting('fsync'),
              current_setting('synchronous_commit'),rolsuper,rolbypassrls FROM pg_roles
              WHERE rolname=current_user""").fetchone()
        if flags != (role, database, None, "170012", "on", "on", False, False):
            raise ValueError("control session identity or durability")
        return db
    except BaseException:
        db.close()
        raise


def initialize(seed):
    with session("a_scheduler") as db, db.transaction():
        lock_clock(db)
        if db.execute("SELECT 1 FROM meta").fetchone():
            raise ValueError("control store already initialized")
        db.execute("INSERT INTO meta VALUES(%s)", (seed,))
        groups = {}
        for j in range(JOBS):
            groups.update({key: (j//500, cap) for key, cap in scopes(j)})
        with db.cursor() as cur:
            cur.executemany("INSERT INTO balances(scope,tenant,cap) VALUES(%s,%s,%s)",
                            [(key, *values) for key, values in sorted(groups.items())])
            cur.executemany("INSERT INTO jobs(j,priority,sid) VALUES(%s,%s,%s)",
                            [(j, digest(f"order/{seed}/{j}"), send_id(seed, j)) for j in range(JOBS)])


def lock_clock(db):
    if db.execute("SELECT n FROM clock WHERE singleton FOR UPDATE").fetchone() is None:
        raise ValueError("missing journal clock")


def record_money(db, j, event, sid):
    # Caller holds the transactional clock lock before taking job/account locks.
    held, paid = (100, 0) if event == "reserve" else (-100, 60)
    seq, = db.execute("UPDATE clock SET n=n+1 WHERE singleton RETURNING n").fetchone()
    db.execute("INSERT INTO money(seq,j,event,sid,held,paid) VALUES(%s,%s,%s,%s,%s,%s)",
               (seq, j, event, sid, held, paid))
    for scope, _ in scopes(j):
        row = db.execute("""UPDATE balances SET held=held+%s,paid=paid+%s
                  WHERE scope=%s AND tenant=%s RETURNING held,paid""",
                         (held, paid, scope, j//500)).fetchone()
        if row is None:
            raise ValueError("missing budget")
        db.execute("INSERT INTO snapshots VALUES(%s,%s,%s,%s,%s)", (seq, scope, j//500, *row))


def reserve_batch(db):
    with db.transaction():
        lock_clock(db)
        rows = db.execute("""SELECT j,gen,state,sid FROM jobs
          WHERE state NOT IN ('done','quarantine') ORDER BY priority LIMIT %s FOR UPDATE""",
                          (LANES,)).fetchall()
        batch = []
        for j, gen, state, sid in rows:
            if state == "pending":
                record_money(db, j, "reserve", sid)
                gen = 1
                db.execute("UPDATE jobs SET state='reserved',gen=1 WHERE j=%s", (j,))
            batch.append((j, gen))
        return batch


def state_of(db, j, lock=False):
    stmt = "SELECT gen,state,sid FROM jobs WHERE j=%s"
    row = db.execute(stmt + (" FOR UPDATE" if lock else ""), (j,)).fetchone()
    if row is None:
        raise ValueError("unknown or invisible job")
    return row


def fence(db, j, gen):
    with db.transaction():
        n = db.execute("""UPDATE jobs SET gen=gen+1 WHERE j=%s AND gen=%s
                        AND state NOT IN ('done','quarantine')""", (j, gen)).rowcount
        if n != 1:
            raise ValueError("cannot fence")


def audit(db, j, gen, reason):
    db.execute("INSERT INTO audit(j,gen,kind) VALUES(%s,%s,%s)", (j, gen, reason))
    return reason


def advance(db, j, gen, before, after, invoice=None):
    edges = {("reserved", "intent"), ("intent", "ack"), ("intent", "quarantine"),
             ("ack", "settled")}
    if (before, after) not in edges:
        raise ValueError("unexpected transition")
    with db.transaction():
        if before == "ack":
            lock_clock(db)
        current, state, sid = state_of(db, j, True)
        if current != gen:
            return audit(db, j, gen, "fenced")
        if before == "ack":
            if invoice != (sid, j, 60):
                raise ValueError("invoice binding")
            if state in ("settled", "done"):
                return audit(db, j, gen, "duplicate-invoice")
        if state != before:
            raise ValueError("unexpected state")
        if before == "ack":
            record_money(db, j, "settle", sid)
        db.execute("UPDATE jobs SET state=%s WHERE j=%s", (after, j))
        return after


def accept_result(db, j, gen, sid, value):
    with db.transaction():
        current, state, expected = state_of(db, j, True)
        if current != gen:
            return audit(db, j, gen, "fenced")
        if state != "settled" or sid != expected or value != digest(f"fixture-result/{sid}/5"):
            raise ValueError("result binding")
        db.execute("INSERT INTO results(j,gen,sid,value) VALUES(%s,%s,%s,%s)",
                   (j, gen, sid, value))
        db.execute("UPDATE jobs SET state='done' WHERE j=%s", (j,))
        return "done"


def worker_role(j):
    return f"a_worker{j//500}"


def socket_guard():
    path = Path(os.environ["PARITY_SOCKET"])
    if not path.is_absolute() or not (path / ".s.PGSQL.5432").is_socket():
        raise ValueError("expected local disposable PostgreSQL socket")
