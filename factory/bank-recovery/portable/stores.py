"""One synthetic partition per directory. Only the trusted host accesses stores."""
from contextlib import closing, contextmanager
import os
from pathlib import Path
import signal
import sqlite3
import subprocess
import tempfile

import psycopg2


def require(ok, label):
    if not ok:
        raise RuntimeError(label)


@contextmanager
def cluster():
    """No TCP listener or passwords. Local Unix peer auth in a private directory."""
    require(os.environ.get("GITHUB_ACTIONS") == "true" and
            os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
            os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "hosted first attempt only")
    binpath = Path("/usr/lib/postgresql/16/bin")
    with tempfile.TemporaryDirectory(prefix="mr-pg-") as root:
        data = Path(root) / "data"
        subprocess.run([binpath / "initdb", "--auth-local=peer", "--auth-host=reject",
                        "--encoding=UTF8", "--locale=C", "-D", data], check=True,
                       stdout=subprocess.DEVNULL, timeout=60)
        control = [binpath / "pg_ctl", "-D", data, "-w"]
        opts = f"-k {root} -c listen_addresses='' -c fsync=on -c synchronous_commit=on"
        subprocess.run(control + ["-l", Path(root) / "server.log", "-o", opts, "start"],
                       check=True, timeout=90)
        try:
            with closing(connect(root)) as con, con, con.cursor() as cur:
                cur.execute("""CREATE TABLE account_book (
                    acct int PRIMARY KEY, balance bigint, suspense bigint, income bigint, revision int);
                    CREATE TABLE outbox (
                    acct int PRIMARY KEY REFERENCES account_book, after_image char(41) NOT NULL)""")
                cur.execute("SELECT current_setting('server_version'), current_setting('fsync'), "
                            "current_setting('synchronous_commit'), current_setting('listen_addresses')")
                version, fsync, sync, listener = cur.fetchone()
                require((fsync, sync, listener) == ("on", "on", ""), "database settings")
            yield Path(root), version
        finally:
            subprocess.run(control + ["-m", "fast", "stop"], check=True, timeout=90)


def connect(root):
    return psycopg2.connect(host=str(root), dbname="postgres", connect_timeout=5,
                            options="-c lock_timeout=5000 -c statement_timeout=10000")


def ledger(s):
    return int(s[:9]), int(s[9:18]), int(s[18:27]), int(s[27:31])


def as_text(row):
    a, b, c, v, image = row
    return f"{a:09}{b:09}{c:09}{v:04}" + image


def endpoint(folder):
    return sqlite3.connect(folder / "credit.sqlite", timeout=5)


def initialize(root, key, profile, state):
    require(key.isdigit() and len(key) == 6 and len(profile) == 30 and len(state) == 106,
            "seed widths")
    folder = root / key
    folder.mkdir()
    with closing(connect(root)) as con, con, con.cursor() as cur:
        cur.execute("INSERT INTO account_book VALUES(%s,%s,%s,%s,%s)", (key, *ledger(state)))
        cur.execute("INSERT INTO outbox VALUES(%s,%s)", (key, state[31:72]))
    with closing(endpoint(folder)) as con, con:
        con.executescript("""
          PRAGMA synchronous=FULL;
          CREATE TABLE receiver(id TEXT PRIMARY KEY, available INTEGER NOT NULL);
          CREATE TABLE posting(id TEXT PRIMARY KEY, kind TEXT, paid INTEGER);
        """)
        con.execute("INSERT INTO receiver VALUES(?,?)", (key, int(state[86:95])))
        if state[72:86] != "N" + "0"*13:
            con.execute("INSERT INTO posting VALUES(?,?,?)", (state[73:79], state[72], int(state[79:86])))
    # Two-level customer/mandate tree. No IMS database or native DL/I calls.
    parent = folder / profile[:6]
    parent.mkdir()
    (parent / "mandate").write_bytes(profile[6:].encode("ascii"))
    if state[95:] != "N" + "0"*10:
        (folder / "checkpoint").write_bytes((key + state[95:]).encode("ascii"))
    require(read(root, key) == profile + state, "seed round trip")


def read(root, key):
    folder = root / key
    parent, = [p for p in folder.iterdir() if p.is_dir()]
    profile = parent.name + (parent / "mandate").read_bytes().decode("ascii")
    with closing(connect(root)) as con, con, con.cursor() as cur:
        cur.execute("SELECT a.balance,a.suspense,a.income,a.revision,b.after_image "
                    "FROM account_book a JOIN outbox b USING(acct) WHERE acct=%s", (key,))
        local = as_text(cur.fetchone())
    with closing(endpoint(folder)) as con:
        remote, = con.execute("SELECT available FROM receiver WHERE id=?", (key,)).fetchone()
        rows = con.execute("SELECT kind,id,paid FROM posting").fetchall()
        require(len(rows) <= 1, "multiple receipts")
        receipt = "N" + "0"*13
        if rows:
            kind, ref, paid = rows[0]
            receipt = f"{kind}{ref}{paid:07}"
    checkpoint = folder / "checkpoint"
    raw = checkpoint.read_bytes().decode("ascii") if checkpoint.exists() else key + "N" + "0"*10
    require(len(raw) == 17 and raw[:6] == key, "bad keyed record")
    return profile + local + receipt + f"{remote:09}" + raw[6:]


def boundary(cut, point):
    if cut == point:
        # Only this disposable synthetic writer, never a server or a process group.
        os.kill(os.getpid(), signal.SIGKILL)


def apply(root, key, before, writer, after, cut):
    folder = root / key
    if writer == "D":
        with closing(connect(root)) as con, con.cursor() as cur:
            cur.execute("SELECT a.balance,a.suspense,a.income,a.revision,b.after_image "
                        "FROM account_book a JOIN outbox b USING(acct) WHERE acct=%s FOR UPDATE", (key,))
            require(as_text(cur.fetchone()) == before[:72], "stale local state")
            cur.execute("UPDATE account_book SET balance=%s,suspense=%s,income=%s,revision=%s "
                        "WHERE acct=%s AND revision=%s", (*ledger(after), key, ledger(before)[3]))
            require(cur.rowcount == 1, "lost version")
            cur.execute("UPDATE outbox SET after_image=%s WHERE acct=%s", (after[31:72], key))
            require(cur.rowcount == 1, "missing outbox")
            boundary(cut, "before")
            con.commit()
            boundary(cut, "after")
    elif writer == "O":
        with closing(endpoint(folder)) as con:
            con.execute("PRAGMA synchronous=FULL")
            con.execute("BEGIN IMMEDIATE")
            con.execute("INSERT INTO posting VALUES(?,?,?)", (key, after[72], int(after[79:86])))
            changed = con.execute("UPDATE receiver SET available=? WHERE id=? AND available=?",
                                  (int(after[86:95]), key, int(before[86:95])))
            require(changed.rowcount == 1 and after[73:79] == key, "credit collision")
            boundary(cut, "before")
            con.commit()
            boundary(cut, "after")
    elif writer == "K":
        with (folder / "pending").open("wb") as handle:
            handle.write((key + after[95:]).encode("ascii"))
            handle.flush()
            os.fsync(handle.fileno())
        boundary(cut, "before")
        os.replace(folder / "pending", folder / "checkpoint")
        fd = os.open(folder, os.O_RDONLY | os.O_DIRECTORY)
        try:
            os.fsync(fd)
        finally:
            os.close(fd)
        boundary(cut, "after")
    else:
        raise ValueError("writer")


def persist(root, key, before, reply, cut=None):
    require(len(reply) == 111 and len(before) == 106, "response length")
    writer, after = reply[4], reply[5:]
    if writer == "X":
        require(not cut and before == after, "refusal mutated state or did not reach cut")
        return before
    lo, hi = {"D": (0, 72), "O": (72, 95), "K": (95, 106)}[writer]
    require(after[:lo] == before[:lo] and after[hi:] == before[hi:], "cross-store write")
    require(cut in (None, "before", "after"), "bad cut")
    if cut:
        # Single-threaded parent holds no connections. A clean exit misses the cut.
        child = os.fork()
        if child == 0:
            try:
                apply(root, key, before, writer, after, cut)
            finally:
                os._exit(81)
        _, status = os.waitpid(child, 0)
        require(os.waitstatus_to_exitcode(status) == -signal.SIGKILL, "writer did not die at cut")
    else:
        apply(root, key, before, writer, after, None)
    observed = read(root, key)[30:]
    require(observed == (before if cut == "before" else after), "durability mismatch")
    return observed
