"""Disposable synthetic applications. Start the sender and receiver separately."""
import json
import os
from pathlib import Path
import sqlite3
import sys


def connect():
    db = sqlite3.connect("state.db", isolation_level=None)
    db.execute("PRAGMA synchronous=FULL")
    return db


def receive(fault):
    message = json.loads(sys.stdin.readline())
    payload = json.dumps(message, sort_keys=True)
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        db.execute("INSERT INTO deliveries VALUES (?)", (payload,))
        exists = db.execute("SELECT 1 FROM payments WHERE id=?", (message["id"],)).fetchone()
        if (not exists or fault == "reapply") and fault != "drop":
            db.execute("INSERT INTO payments VALUES (?,?)", (message["id"], payload))
            if fault == "double":
                db.execute("INSERT INTO payments VALUES (?,?)", (message["id"], payload))
        db.commit()


def send(kind, fault, pid_file):
    db = connect()
    Path(pid_file).write_text(str(os.getpid()), encoding="ascii")
    for line in sys.stdin:
        request = json.loads(line)
        op = request["op"]
        if op == "open":
            result = "ready"
        elif op == "stage":
            command = request["command"]
            key = command["id"]
            db.execute("BEGIN IMMEDIATE")
            if kind == "legacy":
                balance, previous = db.execute("SELECT balance, last FROM ledger").fetchone()
                repeat = previous == key
                if not repeat:
                    db.execute("UPDATE ledger SET balance=?, last=?",
                               (balance - command["cents"], key))
            else:
                repeat = bool(db.execute("SELECT 1 FROM debits WHERE id=?", (key,)).fetchone())
                if not repeat:
                    db.execute("INSERT INTO debits VALUES (?,?)", (key, command["cents"]))
            result = "staged"
            if fault == "early":
                db.commit()
        elif op == "commit":
            db.commit()
            value = command["cents"] + int(fault == "cent")
            result = [dict(id=key, data=dict(cents=value, account=command["account"]))]
            if fault == "omit":
                result = []
            if fault == "exit":
                sys.exit(4)
        elif op == "reply":
            result = dict(status="repeat" if repeat else "paid")
        else:
            sys.exit(3)
        frame = json.dumps(dict(op=op, ticket=request["ticket"], value=result))
        tail = b"!" if op == "stage" and fault == "cut_tail" else b""
        sys.stdout.buffer.write(frame.encode("ascii") + b"\n" + tail)
        sys.stdout.buffer.flush()
        if op == "stage" and fault == "cut_exit":
            # Wait until the observer has seen the staged frame and live write lock.
            if sys.stdin.readline().strip() == "exit":
                sys.exit(4)
            sys.exit(5)
        if fault == "premature" and op == "commit":
            print("early reply", flush=True)
    db.close()


if __name__ == "__main__":
    if sys.argv[1] == "receive":
        receive(sys.argv[2])
    else:
        send(*sys.argv[1:])
