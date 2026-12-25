"""Controlled interleavings for two real PostgreSQL sessions and independent JVMs."""
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing, contextmanager, ExitStack
import os
from pathlib import Path
import subprocess
import tempfile
import time

import psycopg2

from acquire import execute
from oracle import decide
from sandbox import Client, BadReply, demand


def connect(root):
    return psycopg2.connect(host=root, dbname="postgres", connect_timeout=5,
                            options="-c lock_timeout=30000 -c statement_timeout=35000")


@contextmanager
def cluster():
    assert os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted"
    pg = Path("/usr/lib/postgresql/16/bin")
    with tempfile.TemporaryDirectory(prefix="bw-pg-") as root:
        data = Path(root) / "db"
        subprocess.run([pg / "initdb", "--auth-local=peer", "--auth-host=reject", "--locale=C",
                        "--encoding=UTF8", "-D", data], check=True, timeout=60, stdout=subprocess.DEVNULL)
        ctl = [pg / "pg_ctl", "-D", data, "-w"]
        opts = f"-k {root} -c listen_addresses='' -c fsync=on -c synchronous_commit=on"
        subprocess.run(ctl + ["-l", Path(root) / "server.log", "-o", opts, "start"],
                       timeout=90, check=True)
        try:
            with closing(connect(root)) as con, con, con.cursor() as cur:
                cur.execute("""CREATE TABLE sender (id integer PRIMARY KEY, cash text NOT NULL,
                                income text NOT NULL, seqno text NOT NULL);
                               CREATE TABLE payment (k text PRIMARY KEY, held text NOT NULL,
                                instruction text NOT NULL, receipt text NOT NULL, checkpoint text NOT NULL)""")
                cur.execute("SELECT current_setting('fsync'), current_setting('synchronous_commit'), "
                            "current_setting('listen_addresses'), current_setting('transaction_isolation')")
                assert cur.fetchone() == ("on", "on", "", "read committed")
                assert 160000 <= con.server_version < 170000
                version = con.server_version
            yield root, version
        finally:
            subprocess.run(ctl + ["-m", "fast", "stop"], timeout=90, check=True)


EMPTY = "000100000" + "0"*14 + "0041N" + "0"*32 + "NN" + "0"*15 + "N000000"
KEYS = ("901101", "901102")


def test_plan(reverse, builds):
    """Precompute a deterministic serial order, including the shared loser projection."""
    first, other = KEYS[::-1] if reverse else KEYS
    sent = "DECL" if reverse else "PAID"
    closed = "BACK" if reverse else "DONE"
    script = [
        (first, "P0", "BOOK", "pre"),       # terminate before commit
        (first, "P0", "BOOK", "post"),      # simultaneous contender waits
        (other, "P0", "FUND", ""),
        (first, "P0", "DUPE", ""),
        (first, "RT", "TIME", ""),
        (first, "RV" if reverse else "R0", sent, "post"),
        (first, "RL", "LOCK", ""),
        (first, "R0", closed, "post"),
        (first, "RK", "BUSY", ""),
        (first, "R0", "SAVE", "post"),
        (first, "R0", "SAME", ""),
        (first, "P0", "DUPE", ""),
        (first, "Q0", "FINL", ""),
        (other, "Q0", "OPEN", ""),
    ]
    states = dict.fromkeys(KEYS, EMPTY)
    plan = []
    for key, action, code, cut in script:
        command = action[0] + key + "060000S045D12" + action[1] + "007"
        before = states[key]
        reply = decide(command + before)
        assert len(before) == 84 and reply[:4] == code
        if cut != "pre":
            states[key] = reply[5:]
            peer = other if key == first else first
            a, b = states[key], states[peer]
            states[peer] = a[:9] + b[9:15] + a[15:27] + b[27:]
        plan.append((command, before, reply, cut, dict(states)))
    for exe in builds:
        assert execute(exe, [s[0] + s[1] for s in plan]) == [s[2] for s in plan]
    # Separate conservation, single debit, settlement and refund invariants.
    final = states[first]
    assert int(final[:9]) == (100000 if reverse else 39898)
    assert int(final[15:23]) == (0 if reverse else 102)
    assert int(final[68:77]) == (0 if reverse else 60000)
    assert final[23:27] == "0043" and int(final[9:15]) == 0
    assert final[27] == final[60] == final[61] == final[77] == ("V" if reverse else "S")
    assert final[78:] == first and states[other][27:] == EMPTY[27:]
    return plan


def seed(root):
    with closing(connect(root)) as db, db, db.cursor() as c:
        c.execute("TRUNCATE sender, payment")
        c.execute("INSERT INTO sender VALUES (1,'000100000','00000000','0041')")
        for k in KEYS:
            c.execute("INSERT INTO payment VALUES (%s,%s,%s,%s,%s)",
                      (k, EMPTY[9:15], EMPTY[27:61], EMPTY[61:77], EMPTY[77:]))


def read(c, key):
    c.execute("SELECT cash,held,income,seqno,instruction,receipt,checkpoint FROM sender "
              "CROSS JOIN payment WHERE sender.id=1 AND k=%s", (key,))
    assert c.rowcount == 1
    return "".join(c.fetchone())


def readback(root):
    with closing(connect(root)) as db, db, db.cursor() as c:
        return {key: read(c, key) for key in KEYS}


def lock(db):
    with db.cursor() as c:
        c.execute("SELECT id FROM sender WHERE id=1 FOR UPDATE")
        assert c.fetchone() == (1,)


def change(c, key, reply):
    s = reply[5:]
    if reply[4] == "D":
        c.execute("UPDATE sender SET cash=%s, income=%s, seqno=%s WHERE id=1",
                  (s[:9], s[15:23], s[23:27]))
        assert c.rowcount == 1
        c.execute("UPDATE payment SET held=%s, instruction=%s WHERE k=%s", (s[9:15], s[27:61], key))
    elif reply[4] == "O":
        c.execute("UPDATE payment SET receipt=%s WHERE k=%s", (s[61:77], key))
    else:
        assert reply[4] == "K"
        c.execute("UPDATE payment SET checkpoint=%s WHERE k=%s", (s[77:], key))
    assert c.rowcount == 1


def drive(root, db, client, item, counts):
    cmd, before, reply, cut, expected = item
    key = cmd[1:7]
    with db.cursor() as c:
        actual = read(c, key)
        demand(actual == before, "restored-state")
        client.send(actual)
        if reply[4] != "X":
            staged = client.read()
            demand(staged == "S" + reply, "stage-mismatch")
            # No arbitrary SQL. Restrict writes to the validated writer and owning fields.
            change(c, key, staged[1:])
            assert read(c, key) == reply[5:]
            if cut == "pre":
                client.finish(cut=True)
                counts["before_commit_kills"] += 1
                db.rollback()
            else:
                client.send("OK")
        if cut != "pre":
            demand(client.read() == "C", "commit-protocol")
            db.commit()
            counts["commits"] += 1
            if reply[4] != "X":
                counts["writes"] += 1
            if cut == "post":
                client.finish(cut=True)
                counts["lost_acks"] += 1
            else:
                client.send("OK")
                demand(client.read() == "R" + reply, "return-mismatch")
                client.finish()
                counts["returned"] += 1
    demand(readback(root) == expected, "durable-mismatch")
    counts["verified"] += 1


def race(root, box, pair, counts):
    """Block the second transaction on the sender and verify the blocker in PostgreSQL."""
    owner, waiter = pair
    with ExitStack() as stack:
        a, b = [stack.enter_context(Client(box)) for _ in pair]
        left, right = [stack.enter_context(closing(connect(root))) for _ in pair]
        a.start(owner[0], counts)
        lock(left)
        b.start(waiter[0], counts)
        with ThreadPoolExecutor(max_workers=1) as pool:
            blocked = pool.submit(lock, right)
            try:
                deadline = time.monotonic() + 8
                with closing(connect(root)) as observer, observer.cursor() as c:
                    while True:
                        c.execute("SELECT pg_blocking_pids(%s)", (right.get_backend_pid(),))
                        if left.get_backend_pid() in c.fetchone()[0]:
                            break
                        if time.monotonic() > deadline:
                            raise RuntimeError("missing database contention")
                        time.sleep(.02)
                counts["blocked"] += 1
                drive(root, left, a, owner, counts)
            finally:
                left.rollback()
            blocked.result(timeout=10)
        drive(root, right, b, waiter, counts)


def journey(root, box, plan):
    seed(root)
    assert readback(root) == dict.fromkeys(KEYS, EMPTY)
    counts = dict(started=0, verified=0, returned=0, blocked=0, commits=0, writes=0,
                  before_commit_kills=0, lost_acks=0)
    try:
        for i, item in enumerate(plan):
            if i == 1:
                race(root, box, plan[1:3], counts)
            elif i != 2:
                with Client(box) as client, closing(connect(root)) as db:
                    client.start(item[0], counts)
                    lock(db)
                    drive(root, db, client, item, counts)
        assert counts == dict(started=14, verified=14, returned=9, blocked=1,
                              commits=13, writes=4, before_commit_kills=1, lost_acks=4)
        return dict(counts, error=None, untested=0)
    except BadReply as exc:
        return dict(counts, error=str(exc), untested=len(plan)-counts["started"])
