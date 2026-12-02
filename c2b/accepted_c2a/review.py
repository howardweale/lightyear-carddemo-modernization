"""Run a single fresh matrix as an ordinary Linux reviewer on disposable storage."""
import argparse
import json
import os
from pathlib import Path
import re
import sys
import uuid

from audit import CELLS, audit_cell, offline, pack, sha
from contract import require
from drill import Cell
from platforms import Engine, Native
from postgres import Topology


def main():
    p = argparse.ArgumentParser()
    mode = p.add_mutually_exclusive_group(required=True)
    mode.add_argument("--docker", action="store_true")
    mode.add_argument("--bindir", type=lambda d: Path(d).resolve(strict=True))
    p.add_argument("output", type=Path)
    args = p.parse_args()
    root = args.output.absolute()
    require(sys.platform == "linux" and sys.version_info >= (3,11) and os.getuid() != 0,
            "ordinary Linux user and Python 3.11+ required")
    require(root.parent.resolve(strict=True) == root.parent and len(str(root)) < 60 and
            re.fullmatch(r"/[A-Za-z0-9/_.-]+", str(root)), "fresh short output path")
    require(not any(k.startswith("PG") for k in os.environ), "ambient libpq settings")
    if args.bindir:
        require(re.fullmatch(r"/[A-Za-z0-9/_.-]+", str(args.bindir)), "plain tool directory")
    os.umask(0o077)
    root.mkdir(mode=0o700)
    for name in CELLS:
        here = root/name
        here.mkdir(mode=0o700)
        backend = Native if args.bindir else Engine
        host = backend(here, uuid.uuid4().hex, args.bindir)
        cell = Cell(here, host, Topology(host))
        try:
            cell.run()
        finally:
            # Close only this cell's services. Keep every data directory/volume and journal.
            status = host.close()
            with (here/"shutdown.json").open("x", encoding="ascii") as f:
                json.dump(status,f,sort_keys=True)
                f.write("\n")
        print(json.dumps(audit_cell(here),sort_keys=True),flush=True)
    path = pack(root)
    digest = sha(path.read_bytes())
    print(json.dumps(offline(path,digest),sort_keys=True))
    print("C2a-evidence.zip",digest)


if __name__ == "__main__":
    main()
