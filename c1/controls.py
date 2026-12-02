"""Separate disposable controls, outside every measured workload database."""
from copy import deepcopy

from cluster import require
from monitor import admit, prove_down, save


def read_rows(db):
    return {name: db.execute(f"SELECT n FROM {name} ORDER BY n").fetchall()
            for name in ("left_rows", "right_rows")}


def rollback(server):
    marker = {"left_rows": [(1,)], "right_rows": [(1,)]}
    dirty = {"left_rows": [(1,), (2,)], "right_rows": [(1,), (2,)]}
    with server.db() as writer, server.db() as observer:
        for table in marker:
            writer.execute(f"CREATE TABLE {table}(n int PRIMARY KEY)")
            writer.execute(f"INSERT INTO {table} VALUES(1)")
        writer.execute("BEGIN")
        xid = writer.execute("SELECT pg_current_xact_id()::text").fetchone()[0]
        for table in marker:
            writer.execute(f"INSERT INTO {table} VALUES(2)")
        visible, committed = read_rows(writer), read_rows(observer)
        require(visible == dirty and committed == marker, "rollback cut")
        active = observer.execute("SELECT state,backend_xid::text FROM pg_stat_activity "
                                  "WHERE pid=%s", (writer.info.backend_pid,)).fetchone()
        require(active == ("idle in transaction", xid), "transaction witness")
        before = server.observe()
        proof = dict(writer=visible, observer=committed, xid=xid, active=active, before=before)
        save(server.root / "rollback-cut.json", proof)
        death = server.crash()
        outcome = prove_down(server, [("writer", writer), ("observer", observer)])
        writer.close()
        observer.close()
    require(server.storage() == before["storage"], "rollback storage")
    server.start()
    server.await_ready()
    after = server.observe()

    def read_restored():
        with server.db() as reader:
            return read_rows(reader)
    restored = admit(before, after, True, read_restored)
    require(restored == marker, "uncommitted rows survived or committed marker lost")
    save(server.root / "rollback-result.json",
         dict(after=after, restored=restored, death=death, down=outcome))


def mismatches(server):
    observed = server.observe()
    entries = []
    with server.db() as db:
        db.execute("CREATE TABLE route_effect(n integer PRIMARY KEY)")
        def route():
            db.execute("INSERT INTO route_effect VALUES(1)")
            raise RuntimeError("mismatch admitted")
        for key in ("storage", "system"):
            expected = deepcopy(observed)
            expected[key] = "synthetic-mismatched-identity"
            try:
                admit(expected, observed, False, route)
            except ValueError as e:
                require(str(e) == "storage or system identifier mismatch", "unexpected refusal")
                entries.append(dict(field=key, expected=expected, observed=observed, refusal=str(e)))
            else:
                raise RuntimeError("missing refusal")
        count = db.execute("SELECT count(*) FROM route_effect").fetchone()[0]
        require(count == 0, "route callback invoked")
    save(server.root / "identity-result.json", dict(cases=entries, routed=count))
