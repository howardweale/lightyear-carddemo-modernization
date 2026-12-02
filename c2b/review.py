"""C2b measured promotion, one fresh topology per variant, no reruns."""
import argparse
import json
import os
from pathlib import Path
import platform
import re
import sys
import uuid
from zipfile import ZipFile

import psycopg
from psycopg import pq
from paths import C1, C2A
from audit import h
from c1_run import run
from contract import covered, require
from measured_platforms import Engine, Native
from monitor import save
from postgres import until
from promotion_drill import PromotionDrill
from readback import audit_cell, offline_read, pack
from workload import WorkTopology

SQLITE="fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6"
BZIP="f43989c96507b43abe5eb2eb7cb17c099c79ff433c9706c39f1d8c4e2b786666"


def complete(pg,monitor,variant):
    bound=pg.observe("candidate")["flush"]
    def synced():
        p,s=pg.observe("candidate"),pg.observe("spare")
        return (p,s) if covered(p,s,bound) else None
    p,s=until(synced,"final replica flush/replay")
    rows,dg=monitor.snap("final","candidate",final=True)
    monitor.snap("final-spare","spare",rows,final=True)
    for node in ("candidate","spare"):
        pg.workload_dumps(variant,node)
    require(pg.leaf.is_symlink() and pg.leaf.readlink()==pg.socket("candidate"),"terminal writer route")
    pg.leaf.unlink()
    old=monitor.fence()
    require(old["dead"] and old["ready_rc"]==old["sql_rc"]==2,"terminal old-primary probe")
    monitor.event("finished",snapshot=dg,required=bound,leader=p,spare=s,old=old,
                  old_storage=pg.host.identity("primary"))


def main():
    parser=argparse.ArgumentParser()
    mode=parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--docker",action="store_true")
    mode.add_argument("--bindir",type=lambda s:Path(s).resolve(strict=True))
    parser.add_argument("sqlite_zip",type=lambda s:Path(s).resolve(strict=True))
    parser.add_argument("b_zip",type=lambda s:Path(s).resolve(strict=True))
    parser.add_argument("output",type=lambda s:Path(s).absolute())
    a=parser.parse_args()
    require(sys.platform=="linux" and platform.machine()=="x86_64" and sys.version_info[:2]==(3,12)
            and os.getuid()!=0 and psycopg.__version__=="3.2.13" and pq.__impl__=="binary","review platform")
    require(not any(k.startswith("PG") for k in os.environ),"ambient libpq setting")
    root=a.output
    require(root.parent.resolve(strict=True)==root.parent and len(str(root))<60 and
            re.fullmatch(r"/[A-Za-z0-9/_.-]+",str(root)),"short fresh path")
    if a.bindir:
        require(re.fullmatch(r"/[A-Za-z0-9/_.-]+",str(a.bindir)),"plain binary directory")
    require(h(a.sqlite_zip)==SQLITE and h(a.b_zip)==BZIP,"reference artifacts")
    for source,digest in ((C1,"f275913db0048cacdf630eec264c50a376b0218e8d7962662ded1b6a00b19ad0"),
                          (C2A,"e13c2ac423e6523275e47967e51d75dcd0b5d5c8735fbcab2f6d2a3b97464d5a")):
        require(h(source/"MANIFEST.json")==digest,"baseline manifest")
        for member in json.loads((source/"MANIFEST.json").read_bytes())["files"]:
            require(h(source/member["name"])==member["sha256"],"baseline bytes")
    with ZipFile(a.b_zip) as z:
        require(z.testzip() is None,"B CRC")
        baselines={v:z.read(f"pg-b/dual-{v}/result.json") for v in ("normal","ambiguous")}
    os.umask(0o077)
    root.mkdir(mode=0o700)
    save(root/"inputs.json",dict(sqlite_zip=SQLITE,b_zip=BZIP,driver=psycopg.__version__,
                                 backend="native" if a.bindir else "docker",seed="public-ci-1"))
    for variant,baseline in baselines.items():
        out=root/variant
        out.mkdir(mode=0o700)
        (out/"B-result.json").write_bytes(baseline)
        host=(Native if a.bindir else Engine)(out,uuid.uuid4().hex,a.bindir)
        pg=WorkTopology(host)
        try:
            tools=host.setup()
            pg.setup()
            pg.schemas(variant)
            monitor=PromotionDrill(pg,variant,tools)
            run(a.sqlite_zip,out/"dual",variant,monitor)
            complete(pg,monitor,variant)
        finally:
            save(out/"shutdown.json",host.close())
        summary=audit_cell(out)
        save(out/"readback.json",summary)
        print(json.dumps(summary,sort_keys=True),flush=True)
    archive=pack(root)
    digest=h(archive)
    offline_read(archive,digest)
    print("C2b-evidence.zip",digest)


if __name__=="__main__":
    main()
