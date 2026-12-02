"""One fresh synthetic C1 matrix, on a reviewer-owned disposable Linux system."""
import argparse
import json
import os
from pathlib import Path
import platform
import re
import sys
from zipfile import ZipFile

from audit import BASE, audit, h
import psycopg
from psycopg import pq

from c1_run import run
from cluster import Cluster, IMAGE, require
from controls import mismatches, rollback
from monitor import Monitor, save

SQLITE = "fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6"
BZIP = "f43989c96507b43abe5eb2eb7cb17c099c79ff433c9706c39f1d8c4e2b786666"
BMAN = "5da8aaf812a9b9dfcbecb5eb7e2fc0a9334781ef3a4ae3fda7a061c30f4c9247"


def precheck(args):
    require(sys.platform == "linux" and platform.machine() == "x86_64" and os.getuid() != 0,
            "ordinary Linux x86_64 user required")
    require(sys.version_info[:2] == (3, 12) and psycopg.__version__ == "3.2.13"
            and pq.__impl__ == "binary", "Python or driver pin")
    require(not any(k.startswith("PG") for k in os.environ), "ambient libpq setting")
    require(re.fullmatch(r"/[a-zA-Z0-9/_.-]+", str(args.output)), "short plain output path")
    require(args.output.parent.resolve(strict=True) == args.output.parent, "resolved output parent")
    if args.bindir:
        require(re.fullmatch(r"/[a-zA-Z0-9/_.-]+", str(args.bindir)), "plain binary directory")
    require(h(args.sqlite_zip) == SQLITE and h(args.b_zip) == BZIP, "input artifact pin")
    require(h(BASE / "MANIFEST.json") == BMAN, "accepted B manifest")
    for row in json.loads((BASE / "MANIFEST.json").read_bytes())["files"]:
        require(h(BASE / row["name"]) == row["sha256"], "accepted B member")
    with ZipFile(args.b_zip) as archive:
        require(archive.testzip() is None, "B CRC")
        return {v: archive.read(f"pg-b/dual-{v}/result.json") for v in ("normal", "ambiguous")}


def matrix(args):
    prior = precheck(args)
    args.output.mkdir(mode=0o700)
    bins = args.bindir
    save(args.output / "inputs.json", dict(sqlite_zip=SQLITE, b_zip=BZIP, b_manifest=BMAN,
         driver=psycopg.__version__, python=sys.version, backend="native" if bins else "docker",
         image=None if bins else IMAGE, native_binaries={n: h(bins/n) for n in
         ("pg_ctl", "postgres", "initdb", "pg_dump")} if bins else {}))
    for cell in ("identity", "rollback", "companion-normal", "restart-normal",
                 "companion-ambiguous", "restart-ambiguous"):
        root = args.output / cell
        root.mkdir(mode=0o700)
        server = Cluster(root, bins)
        try:
            server.initialize()
            if cell == "identity":
                mismatches(server)
            elif cell == "rollback":
                rollback(server)
            else:
                mode, variant = cell.split("-")
                server.setup(variant)
                (root / "B-result.json").write_bytes(prior[variant])
                run(args.sqlite_zip, root / "dual", variant, Monitor(server, mode, variant))
                server.dump(os.environ["PARITY_DATABASE"], "ctl", root / "control-dump.sql")
                server.dump(os.environ["ENDPOINT_DATABASE"], "ep", root / "endpoint-dump.sql")
        finally:
            server.shutdown_owned()
        if cell == "rollback":
            from evidence_archive import controls as verify_controls
            verify_controls(args.output)
        elif cell != "identity":
            save(root / "readback.json", audit(root, mode, variant))
        print("C1 cell retained", cell, flush=True)
    from evidence_archive import pack
    print("C1 evidence ZIP SHA-256", pack(args.output))


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    backend = p.add_mutually_exclusive_group(required=True)
    backend.add_argument("--bindir", type=lambda s: Path(s).resolve(strict=True))
    backend.add_argument("--docker", action="store_true")
    p.add_argument("sqlite_zip", type=lambda s: Path(s).resolve(strict=True))
    p.add_argument("b_zip", type=lambda s: Path(s).resolve(strict=True))
    p.add_argument("output", type=lambda s: Path(s).absolute())
    os.umask(0o077)
    matrix(p.parse_args())
