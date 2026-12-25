"""Hosted reference bridge. The workflow pins every installed function and source."""
from contextlib import closing, contextmanager
import os
from pathlib import Path
import re
import subprocess
import tempfile

import psycopg2
from psycopg2.extras import execute_values

from packets import require

HERE = Path(__file__).resolve().parent
UNITS = HERE / "units"


def connect(root):
    return psycopg2.connect(host=root, dbname="postgres", connect_timeout=5,
                            options="-c lock_timeout=30000 -c statement_timeout=35000")


@contextmanager
def cluster():
    require(os.environ.get("GITHUB_ACTIONS") == "true"
            and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted"
            and os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "requires hosted first attempt")
    pg = Path("/usr/lib/postgresql/16/bin")
    with tempfile.TemporaryDirectory() as root:
        data = Path(root) / "db"
        subprocess.run([pg / "initdb", "--auth-local=peer", "--auth-host=reject", "--locale=C",
                        "--encoding=UTF8", "-D", data], check=True, timeout=60, stdout=subprocess.DEVNULL)
        ctl = [pg / "pg_ctl", "-D", data, "-w"]
        opts = f"-k {root} -c listen_addresses='' -c fsync=on -c synchronous_commit=on"
        subprocess.run(ctl + ["-l", Path(root) / "server.log", "-o", opts, "start"],
                       timeout=90, check=True, stdout=subprocess.DEVNULL)
        try:
            with closing(connect(root)) as db, db, db.cursor() as cur:
                cur.execute("SELECT current_setting('fsync'), current_setting('synchronous_commit'), "
                            "current_setting('listen_addresses'), current_setting('transaction_isolation')")
                require(cur.fetchone() == ("on", "on", "", "read committed"), "database settings")
                version = db.server_version
                require(160000 <= version < 170000, "PostgreSQL version")
            yield root, version
        finally:
            subprocess.run(ctl + ["-m", "fast", "stop"], timeout=90, check=True,
                           stdout=subprocess.DEVNULL)


def build_pair(folder):
    modules = sorted(p.name for p in UNITS.glob("*.cob"))
    require(len(modules) == 48, "link inventory")
    builds = []
    for order in (modules, modules[::-1]):
        exe = Path(folder) / ("cc" + str(len(builds)))
        subprocess.run(["cobc", "-free", "-I", str(HERE), "-x", "-o", exe, HERE / "driver.cob", *order],
                       cwd=UNITS, check=True, timeout=120)
        builds.append(exe)
    return builds


def decode(line):
    require(re.fullmatch("[A-Z0-9]{139}", line), "wire framing")

    def number(i, n):
        value = line[i:i+n]
        return int(value) if value.isdigit() else 0

    # Only preparation sees these sanitized numbers. COBOL receives the original bytes.
    return (line[0], line[37], number(80, 8), number(72, 8), number(25, 7),
            number(110, 7), number(64, 8), number(56, 8), line[32], line[124])


class Preparation:
    """Execute the pinned schedule over restored images using a real PostgreSQL relation."""

    def __init__(self, db):
        self.db = db
        rows = (UNITS / "N74026.ctl").read_text("ascii").splitlines()
        require(rows == ["FLOW PAYOUT", "FIRST N50146", "ROUTE cc-plan N13862 level",
                         "BIND level N27619", "BIND banded N89305", "LAST N45923",
                         "BATCH SC N82517", "ONLINE N46183"], "unreviewed schedule")
        first, last = rows[1].split()[1], rows[5].split()[1]
        _, _, relation, default = rows[2].split()
        binds = dict(r.split()[1:] for r in rows[3:5])
        self.batch = frozenset(rows[6].split()[1])
        mapping = [tuple(row.split(",")) for row in (UNITS / (relation + ".csv")).read_text("ascii").splitlines()]
        require(mapping == [("A", "level"), ("B", "banded")], "unreviewed route rows")
        with db, db.cursor() as cur:
            for name in (first, *binds.values(), last):
                cur.execute((UNITS / (name + ".sql")).read_text("ascii"))
            cur.execute("CREATE TABLE tariff_map (plan text PRIMARY KEY, rule text NOT NULL)")
            cur.executemany("INSERT INTO tariff_map VALUES (%s,%s)", mapping)
            cur.execute("SELECT plan,rule FROM tariff_map ORDER BY plan")
            require(cur.fetchall() == mapping, "route installation")
        # Function identifiers are solely from the exact schedule allowlist.
        # Request fields are always bound as data. A missing key uses the declared default.
        self.query = f"""
            WITH input(i,op,plan,lim,paid,amt,face,pool,held,flag,speed) AS (VALUES %s),
            priced AS MATERIALIZED (
                SELECT t.*, e."cc-room" AS room, e."cc-basis" AS basis,
                       CASE WHEN m.rule = 'banded' THEN 'banded' ELSE '{default}' END AS route,
                       CASE WHEN m.rule = 'banded'
                         THEN (SELECT "cc-rate" FROM {binds['banded']}(t.op,t.held,e."cc-room",e."cc-basis"))
                         ELSE (SELECT "cc-rate" FROM {binds[default]}(t.op,t.held,e."cc-room",e."cc-basis"))
                       END AS rate
                FROM input AS t LEFT JOIN tariff_map AS m ON m.plan=t.plan
                CROSS JOIN LATERAL {first}(t.op,t.lim,t.paid,t.amt,t.face,t.pool) AS e
            )
            SELECT p.i,p.route,p.room,p.basis,p.rate,a."cc-portion" FROM priced AS p
            CROSS JOIN LATERAL {last}(p.op,p.flag,p.speed,p.held,p.room,p.basis,p.rate) AS a
            ORDER BY p.i
        """

    def prepare(self, lines):
        require(lines, "empty preparation")
        args = [(i, *decode(line)) for i, line in enumerate(lines)]
        with self.db, self.db.cursor() as cur:
            results = execute_values(cur, self.query, args, page_size=400, fetch=True)
        fields = []
        for n, (line, result) in enumerate(zip(lines, results, strict=True)):
            i, route, room, basis, rate, portion = result
            require(i == n and route == ("banded" if line[37] == "B" else "level"), "route selection")
            values = f"{room:08d}{basis:08d}{rate:04d}{portion:08d}"
            require(len(values) == 28 and values.isdigit(), "auxiliary width")
            fields.append(values)
        return fields

    def run(self, exe, lines, aux):
        frames = [("B" if raw[0] in self.batch else "O") + raw + tail + "\n"
                  for raw, tail in zip(lines, aux, strict=True)]
        require(frames and all(len(f) == 169 for f in frames), "input frame size")
        proc = subprocess.run([exe], input="".join(frames).encode("ascii"), cwd=UNITS,
                              capture_output=True, timeout=120)
        require(proc.returncode == 0 and not proc.stderr, "reference process")
        rows = proc.stdout.split(b"\n")
        require(len(rows) == len(lines)+1 and rows[-1] == b"", "reference completeness")
        require(all(re.fullmatch(rb"[A-Z]{4}[XRPVB][A-Z0-9]{105}", r) for r in rows[:-1]),
                "reference framing")
        return [row.decode("ascii") for row in rows[:-1]]
