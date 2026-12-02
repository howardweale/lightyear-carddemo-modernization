"""Replay recorded monetary history; reconstruct only the available nonmonetary evidence."""
import json
import os
from contextlib import ExitStack, closing

from evidence import SEED, canonical, compare, compare_logical, require
from pg_control import (accept_result, advance, fence, initialize, reserve_batch, session,
                        state_of)
from reference.stores import connect, digest


def prefix(reader, ref, first, last):
    latest = {}
    for table, fields in (("money", "seq,j,event,sid,held,paid"),
                          ("snapshots", "seq,scope,held,paid")):
        sql = f"SELECT {fields} FROM {table} WHERE seq BETWEEN "
        actual = sorted(reader.execute(sql + "%s AND %s", (first, last)).fetchall())
        expected = sorted(ref.execute(sql + "? AND ?", (first, last)).fetchall())
        compare(f"{table} count at {last}", len(actual), len(expected))
        for left, right in zip(actual, expected):
            compare(f"{table} at {right[0:2]}", left, right)
            if table == "snapshots":
                latest[right[1]] = right[2:]
    keys = sorted(latest)
    actual = dict((k, (h, p)) for k, h, p in reader.execute(
        "SELECT scope,held,paid FROM balances WHERE scope=ANY(%s)", (keys,)))
    for key in keys:
        compare(f"committed balance at {last}/{key}", actual.get(key), latest[key])


def prepare_ack(worker, j, cut, bad):
    gen, _, sid = state_of(worker, j)
    if cut == "reserved":
        fence(worker, j, gen)
        gen += 1
    advance(worker, j, gen, "reserved", "intent")
    if cut in ("intent", "effect"):
        fence(worker, j, gen)
        if cut == "effect":
            compare("late result", accept_result(worker, j, gen, sid, digest(f"fixture-result/{sid}/5")),
                    "fenced")
        gen += 1
    if bad:
        compare("quarantine", advance(worker, j, gen, "intent", "quarantine"), "quarantine")
        return
    advance(worker, j, gen, "intent", "ack")
    if cut == "ack":
        fence(worker, j, gen)


def replay(root):
    compare("replay database", os.environ["PARITY_DATABASE"], "a_replay_" + root.name)
    schedule = json.loads((root / "schedule.json").read_bytes())
    cuts, unknown = schedule["cuts"], schedule["unknown"]
    initialize(SEED)
    with ExitStack() as stack:
        scheduler, reader, *workers = [stack.enter_context(session(role)) for role in
                                       ("a_scheduler", "a_reader", "a_worker0", "a_worker1")]
        ref = stack.enter_context(closing(connect(root, "control", True)))
        ep = stack.enter_context(closing(connect(root, "endpoint", True)))
        history = ref.execute("SELECT seq,j,event FROM money ORDER BY seq").fetchall()
        i = 0
        batch = set()
        while i < len(history):
            seq, j, event = history[i]
            if event == "reserve":
                require(not batch, "unfinished batch")
                rows = history[i:i + 50]
                require(len(rows) == 50 and all(e == "reserve" for _, _, e in rows),
                        "reference reservation batch")
                leases = reserve_batch(scheduler)
                compare("leases", leases, [(job, 1) for _, job, _ in rows])
                prefix(reader, ref, seq, rows[-1][0])
                if i == 0:
                    compare("durable batch recovery", reserve_batch(scheduler), leases)
                batch = {job for job, _ in leases}
                if unknown in batch:
                    prepare_ack(workers[unknown//500], unknown, cuts[str(unknown)], True)
                    batch.remove(unknown)
                i += 50
                continue
            require(event == "settle" and j in batch, "unexpected settlement")
            worker = workers[j//500]
            cut = cuts.get(str(j))
            prepare_ack(worker, j, cut, False)
            gen, _, sid = state_of(worker, j)
            invoice = ep.execute("SELECT sid,j,units FROM invoices WHERE j=?", (j,)).fetchone()
            compare("settle", advance(worker, j, gen, "ack", "settled", invoice), "settled")
            prefix(reader, ref, seq, seq)
            if cut == "settled":
                fence(worker, j, gen)
                gen += 1
            compare("result", accept_result(worker, j, gen, sid, digest(f"fixture-result/{sid}/5")),
                    "done")
            batch.remove(j)
            i += 1
        require(not batch, "undisposed jobs")
        # Fenced events were produced above. Replay duplicate invoices using endpoint evidence.
        for j, gen in ref.execute("SELECT j,gen FROM audit WHERE kind='duplicate-invoice' ORDER BY seq"):
            invoice = ep.execute("SELECT sid,j,units FROM invoices WHERE j=?", (j,)).fetchone()
            compare("duplicate invoice", advance(workers[j//500], j, gen, "ack", "settled", invoice),
                    "duplicate-invoice")
        compare("journal clock", reader.execute("SELECT n FROM clock").fetchone(), (len(history),))
        logical = compare_logical(canonical(reader), canonical(ref))
        return {"variant": root.name, "monetary_events": len(history), "snapshots": 4*len(history),
                "logical_sha256": logical, "mode": "recorded-history-replay"}
