"""Prescribed races, real JVM cuts and separate readback of all PostgreSQL rows."""
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing, ExitStack
import time

from journeys import plans
from legacy import connect
from oracle import decide
from sandbox import Client, BadReply, demand


def schedules():
    result = []
    for k, spec in enumerate(plans()):
        merchant, items = spec["merchant"], spec["items"].copy()
        mid = f"K{k+1:02}"
        assert merchant[:3] == mid and len(merchant) == 65
        assert all(v[:7] == mid + key and len(v) == 40 for key, v in items.items())
        rows = []
        for i, (cmd, status, writer, cut) in enumerate(spec["steps"]):
            key = cmd[4:8]
            assert cmd[1:4] == mid and cut in ("", "pre", "post")
            before = merchant + items[key]
            reply = decide(cmd + before)
            assert reply[:5] == status + writer
            if cut:
                assert writer != "X" and spec["steps"][i+1][0] == cmd
                assert spec["steps"][i+1][1] == ("ECHO" if cut == "post" else status)
            if cut != "pre":
                merchant, items[key] = reply[5:70], reply[70:]
            rows.append((cmd, before, reply, cut, (merchant, items.copy())))
        assert (merchant, items) == (spec["final_merchant"], spec["final_items"])
        j = spec["race"]
        assert j == (3, 3, 0)[k] and len(rows) == 16
        assert "".join(row[0][0] for row in rows[j:j+2]) == ("PS", "SP", "RR")[k]
        assert rows[j+1][2][:5] == "MVERX"
        writes = sum(r[2][4] != "X" and r[3] != "pre" for r in rows)
        lost = sum(r[3] == "post" for r in rows)
        assert writes == (7, 6, 4)[k] and lost == (3, 3, 2)[k]
        assert sum(r[3] == "pre" for r in rows) == 1
        required = dict(started=16, verified=16, readbacks=16, returned=15-lost, blocked=1,
                        commits=15, writes=writes, before_commit_kills=1, lost_acks=lost)
        result.append(dict(name=spec["name"], seed=(spec["merchant"], spec["items"]),
                           rows=rows, race=j, required=required))
    assert len(result) == 3 and sum(1 + len(p["seed"][1]) for p in result) == 14
    return result


def seed(root, state):
    merchant, items = state
    with closing(connect(root)) as db, db, db.cursor() as c:
        c.execute("""DROP TABLE IF EXISTS payout_item, payout_merchant;
                     CREATE TABLE payout_merchant (
                         id text PRIMARY KEY, image text NOT NULL CHECK(length(image)=65));
                     CREATE TABLE payout_item (
                         k text PRIMARY KEY, image text NOT NULL CHECK(length(image)=40))""")
        c.execute("INSERT INTO payout_merchant VALUES (%s,%s)", (merchant[:3], merchant))
        c.executemany("INSERT INTO payout_item VALUES (%s,%s)", list(items.items()))
    assert readback(root) == state


def readback(root):
    with closing(connect(root)) as db, db, db.cursor() as c:
        c.execute("SELECT id,image FROM payout_merchant")
        assert c.rowcount == 1
        mid, merchant = c.fetchone()
        assert mid == merchant[:3]
        c.execute("SELECT k,image FROM payout_item")
        return merchant, dict(c.fetchall())


def lock(db, cmd):
    with db.cursor() as c:
        c.execute("SELECT image FROM payout_merchant WHERE id=%s FOR UPDATE", (cmd[1:4],))
        assert c.rowcount == 1
        merchant = c.fetchone()[0]
        c.execute("SELECT image FROM payout_item WHERE k=%s FOR UPDATE", (cmd[4:8],))
        assert c.rowcount == 1
        return merchant + c.fetchone()[0]


def persist(db, cmd, reply):
    # Stage only exact, permission-checked images. Batch never updates an item.
    with db.cursor() as c:
        c.execute("UPDATE payout_merchant SET image=%s WHERE id=%s", (reply[5:70], cmd[1:4]))
        assert c.rowcount == 1
        if reply[4] != "B":
            assert reply[4] in "RPV"
            c.execute("UPDATE payout_item SET image=%s WHERE k=%s", (reply[70:], cmd[4:8]))
            assert c.rowcount == 1
    assert lock(db, cmd) == reply[5:]


def durable(root, expected):
    demand(readback(root) == expected, "durable-mismatch")


def drive(root, db, client, item, actual, counts):
    cmd, before, reply, cut, expected = item
    demand(actual == before, "restored-state")
    client.send(actual)
    if reply[4] != "X":
        staged = client.read()
        demand(staged == "S" + reply, "stage-mismatch")
        persist(db, cmd, staged[1:])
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
        counts["writes"] += int(reply[4] != "X")
        if cut == "post":
            client.finish(cut=True)
            counts["lost_acks"] += 1
        else:
            client.send("OK")
            demand(client.read() == "R" + reply, "return-mismatch")
            client.finish()
            counts["returned"] += 1
    durable(root, expected)
    counts["readbacks"] += 1
    counts["verified"] += 1


def race(root, box, pair, counts):
    """Block the second transaction on the merchant and verify the blocker in PostgreSQL."""
    owner, waiter = pair
    with ExitStack() as stack:
        a, b = [stack.enter_context(Client(box)) for _ in pair]
        left, right = [stack.enter_context(closing(connect(root))) for _ in pair]
        a.start(owner[0], counts)
        actual = lock(left, owner[0])
        b.start(waiter[0], counts)
        # Only the lock thread touches the waiting connection until it returns.
        owner_pid, waiter_pid = left.get_backend_pid(), right.get_backend_pid()
        assert owner_pid != waiter_pid
        with ThreadPoolExecutor(max_workers=1) as pool:
            blocked = pool.submit(lock, right, waiter[0])
            try:
                deadline = time.monotonic() + 8
                with closing(connect(root)) as observer, observer.cursor() as c:
                    while True:
                        c.execute("SELECT pg_blocking_pids(%s)", (waiter_pid,))
                        if owner_pid in c.fetchone()[0]:
                            break
                        if time.monotonic() > deadline:
                            raise RuntimeError("missing database contention")
                        time.sleep(.02)
                counts["blocked"] += 1
                drive(root, left, a, owner, actual, counts)
            finally:
                left.rollback()
            actual = blocked.result(timeout=10)
        drive(root, right, b, waiter, actual, counts)


def complete(plan, counts):
    return counts == plan["required"]


def journey(root, box, plan):
    seed(root, plan["seed"])
    rows, j = plan["rows"], plan["race"]
    counts = dict.fromkeys(plan["required"], 0)
    try:
        for i, item in enumerate(rows):
            if i == j:
                race(root, box, rows[j:j+2], counts)
            elif i != j+1:
                with Client(box) as client, closing(connect(root)) as db:
                    client.start(item[0], counts)
                    drive(root, db, client, item, lock(db, item[0]), counts)
        demand(complete(plan, counts), "incomplete-evidence")
        return dict(counts, error=None, unrun=0)
    except BadReply as exc:
        return dict(counts, error=str(exc), unrun=len(rows)-counts["started"])
