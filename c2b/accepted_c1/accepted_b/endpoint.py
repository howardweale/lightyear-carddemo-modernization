"""Independent fake PostgreSQL endpoint. No control-store writes or shared transaction."""
import os

import psycopg
from psycopg import pq

from pg_control import socket_guard


def session(role):
    socket_guard()
    control = os.environ["PARITY_DATABASE"]
    database = os.environ["ENDPOINT_DATABASE"]
    if (control, database) not in {(f"a_mixed_{v}", f"b_endpoint_{v}")
                                   for v in ("normal", "ambiguous")}:
        raise ValueError("endpoint/control variant mismatch")
    if role not in ("b_coordinator", "b_reader", "b_t0", "b_t1"):
        raise ValueError("endpoint role")
    if any(k.startswith("PG") for k in os.environ):
        raise ValueError("ambient libpq configuration")
    if psycopg.__version__ != "3.2.13" or pq.__impl__ != "binary":
        raise ValueError("driver identity")
    db = psycopg.connect(host=os.environ["PARITY_SOCKET"], port=5432, dbname=database,
                         user=role, connect_timeout=5, autocommit=True,
                         options="-c search_path=ep,pg_catalog -c lock_timeout=45s "
                                 "-c statement_timeout=60s -c synchronous_commit=on")
    try:
        row = db.execute("""SELECT current_database(),current_user,inet_server_addr(),
                          current_setting('server_version_num'),current_setting('fsync'),
                          current_setting('synchronous_commit'),rolsuper,rolbypassrls
                          FROM pg_roles WHERE rolname=current_user""").fetchone()
        if row != (database, role, None, "170012", "on", "on", False, False):
            raise ValueError("endpoint identity or durability")
        return db
    except BaseException:
        db.close()
        raise


def initialize(root, seed):
    from pg_control import initialize as initialize_control

    if root.name not in ("normal", "ambiguous") or os.environ["ENDPOINT_DATABASE"] != "b_endpoint_" + root.name:
        raise ValueError("wrong endpoint output")
    with session("b_reader") as db:
        for name in ("effects", "calls", "invoices", "unavailable", "excess_charges"):
            if db.execute(f"SELECT 1 FROM {name} LIMIT 1").fetchone():
                raise ValueError("endpoint already used")
    initialize_control(seed)


def lookup_supported(db, j):
    return db.execute("SELECT 1 FROM unavailable WHERE j=%s", (j,)).fetchone() is None


def invoice_for(db, sid):
    return db.execute("SELECT sid,j,units FROM invoices WHERE sid=%s", (sid,)).fetchone()


def recovery_lookup(db, j, sid):
    if not lookup_supported(db, j):
        raise ValueError("receipt lookup unavailable")
    return invoice_for(db, sid)


def delivery(db, j, sid, payload):
    # Unique insertion serializes concurrent deliveries of the same stable ID.
    # READ COMMITTED gives the subsequent SELECT a view of the winning insert.
    with db.transaction():
        db.execute("SET TRANSACTION ISOLATION LEVEL READ COMMITTED")
        db.execute("INSERT INTO calls(j,sid,payload) VALUES(%s,%s,%s)", (j, sid, payload))
        first = db.execute("""INSERT INTO effects VALUES(%s,%s,%s) ON CONFLICT (sid)
                            DO NOTHING RETURNING j""", (sid, j, payload)).fetchone()
        if first:
            db.execute("INSERT INTO invoices VALUES(%s,%s,60)", (sid, j))
            return
        row = db.execute("SELECT j,payload FROM effects WHERE sid=%s", (sid,)).fetchone()
        if row != (j, payload):
            raise ValueError("send ID payload collision")
        if not lookup_supported(db, j):
            db.execute("INSERT INTO excess_charges VALUES(%s,%s,60)", (j, sid))
