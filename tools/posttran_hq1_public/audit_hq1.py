"""Read-only reconciliation of the closed synthetic namespace returned by Howard."""
from contextlib import closing
from hashlib import sha256
import json
from pathlib import Path
import sqlite3
import sys


def need(value):
    if not value:
        raise ValueError("HQ1 evidence")


def fp(label):
    return sha256(json.dumps(label,separators=(",",":")).encode("ascii")).hexdigest()


def audit(root, expected):
    names = {"one.ready","two.ready","race.go","booking.sqlite","fixture-effect.marker","HQ1-RESULT.json"}
    need({p.name for p in root.iterdir()} == names)
    for n, value in {"one.ready":b"PUBLIC READY\n","two.ready":b"PUBLIC READY\n",
                     "race.go":b"PUBLIC RELEASE\n","fixture-effect.marker":b"PUBLIC SYNTHETIC EFFECT\n"}.items():
        need((root/n).read_bytes() == value)
    raw = (root/"HQ1-RESULT.json").read_bytes()
    need(sha256(raw).hexdigest() == expected)
    row = json.loads(raw)
    need(set(row["race"]) == {"one","two"} and sorted(row["race"].values()) == [0,12])
    winner = next(name for name, code in row["race"].items() if code == 0)
    want = dict(schema="public-booking-hq1/1", race=row["race"], child_exit=73, verification="occupied",
                cleanup="uncertain-effect", leases=1, intents=1, results=0, children_reaped=True)
    need(raw == (json.dumps(want,sort_keys=True,separators=(",",":"))+"\n").encode("ascii"))
    uri = (root/"booking.sqlite").resolve(strict=True).as_uri()+"?mode=ro&immutable=1"
    with closing(sqlite3.connect(uri,uri=True)) as db:
        need(db.execute("PRAGMA integrity_check").fetchall() == [("ok",)])
        need(db.execute("SELECT id,kind,start,end,phase,receipt FROM lease").fetchall()
             == [(fp(winner),"dummy",10,100,"CLEANUP",None)])
        need(db.execute("SELECT id,lease,result FROM effect").fetchall()
             == [(fp("public effect"),fp(winner),None)])
    return {name:sha256((root/name).read_bytes()).hexdigest() for name in sorted(names)}


if __name__=="__main__":
    try:
        print(json.dumps(audit(Path(sys.argv[1]),sys.argv[2]),sort_keys=True))
    except (ValueError, OSError, sqlite3.Error, IndexError, KeyError):
        print("HQ1 EVIDENCE REFUSED")
        sys.exit(2)
