"""Offline C2b audit, including the frozen B monetary-prefix and per-ID reconciliation."""
import argparse
from contextlib import closing
import importlib.util
import json
import re
from pathlib import Path
import tempfile
from zipfile import ZipFile, ZIP_DEFLATED

from paths import C2A
from audit import SID, TABLES, check, h, target
from dump_join import verify_dumps
from offline import verify as verify_b
from reference.stores import connect, scopes

spec = importlib.util.spec_from_file_location("reviewed_c2a_audit", C2A / "audit.py")
c2a = importlib.util.module_from_spec(spec)
spec.loader.exec_module(c2a)

REPORT_PIN = {"normal": "a7c36d8851867883203a51c1115f9fb044d31213d3b5182d6984ce16be2a6c02",
              "ambiguous": "c59cd30593b2b685a1305fa2aee2d28adfd6da2fd8f3dea3b5205ae0cf908592"}
SEQUENCE = ("opened parked effect withdrawn kill-request fenced promotion-request spare-refused "
            "validated routed reconciled finished").split()
NODES = ("primary","candidate","spare")
SNAPS = ("before","candidate-before","spare-before","degraded","after","spare-restored",
         "target","final","final-spare")


def audit_cell(root):
    root=root.resolve(strict=True)
    v=root.name
    check(v in REPORT_PIN,"variant")
    def read(name):
        return json.loads((root/name).read_bytes())
    trace=[json.loads(line) for line in (root/"faults.jsonl").read_bytes().splitlines()]
    check([e["event"] for e in trace]==SEQUENCE,"event sequence")
    nonce=trace[0]["nonce"]
    for i,e in enumerate(trace):
        check((e["seq"],e["variant"],e["nonce"],e["job"],e["sid"])==(i,v,nonce,327,SID) and
              (not i or e["monotonic_ns"]>trace[i-1]["monotonic_ns"]),"event identity")
    ev={e["event"]:e for e in trace}
    init, pin=ev["opened"]["pin"],ev["effect"]["pin"]
    p,c,s=(pin[n] for n in NODES)
    backend=p["storage"][0]
    tools=ev["opened"]["tools"]
    if backend=="docker":
        check(tools["image"]=="docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03"
              and re.fullmatch(r"[a-f0-9]{64}",tools["tool_container"])
              and tools["volumes"]=={n:f"c2a-{nonce}-{n}" for n in (*NODES,"sock")},"engine identity")
    else:
        binaries=tools["binaries"]
        check(backend=="native" and set(binaries)==set("postgres initdb pg_ctl pg_basebackup psql pg_isready pg_dump".split())
              and all(re.fullmatch(r"[a-f0-9]{64}",d) for d in binaries.values()),"native tools")
    for stage in (init,pin):
        primary,candidate,spare=(stage[n] for n in NODES)
        check((primary["standby"],candidate["standby"],spare["standby"])==(False,True,True)
              and len({n["system"] for n in (primary,candidate,spare)})==1 and
              len({tuple(n["storage"][-1:] if n["storage"][0]=="docker" else n["storage"][-2:])
                   for n in (primary,candidate,spare)})==3,"topology")
        for n in NODES:
            r=stage[n]
            check(r["version"]=="170012" and r["listen"]=="" and
                  all(r[k]=="on" for k in ("commit","fsync","full_page_writes")),"durability pins")
        c2a.relationship(primary,candidate,stage["required"])
        check(stage["sender_flush"]==primary["senders"][0]["flush"] and spare["rx"]["port"]==candidate["port"]
              and spare["rx"]["timeline"]==primary["timeline"] and
              c2a.wal(spare["replay"])>=c2a.wal(stage["required"]),"cascade")
    check(all(c2a.identity(init[n],pin[n]) and init[n]["boot"]==pin[n]["boot"] for n in NODES)
          and c2a.wal(pin["required"])>c2a.wal(init["required"]),"fresh post-effect WAL fence")
    pids=ev["parked"]["pids"]
    check(len(pids)==len(set(pids))==51 and ev["effect"]["worker"]==pids[1]
          and ev["effect"]["fence"]==1,"worker barrier")
    f=ev["fenced"]; old=f["old"]; death=old["death"]
    check(death and death["node"]=="primary" and death["signal"]==9 and death["storage"]==p["storage"]
          and death["status"]==(137 if p["storage"][0]=="docker" else -9)
          and c2a.signal_receipt(old,death) and f["broken"]==["control","endpoint"],"old writer fence")
    obs=f["candidate"]
    check(c2a.identity(obs,c) and obs["boot"]==c["boot"] and obs["standby"] and
          obs["checkpoint_tli"]==p["timeline"] and min(c2a.wal(obs[k]) for k in ("receive","replay"))
          >=c2a.wal(pin["required"]) and ev["promotion-request"]["node"]=="candidate","candidate eligibility")
    refused=ev["spare-refused"]; restored=ev["validated"]; hist=refused["history"]
    check(refused["reason"]=="spare-durability" and ev["withdrawn"]["spare"]==s["storage"]
          and refused["spare_probe"]==2 and refused["route_absent"] is True,"spare outage fence")
    check(hist==restored["history"] and hist["child"]>hist["parent"]==p["timeline"] and
          c2a.wal(hist["fork"])>=c2a.wal(pin["required"]),"timeline ancestry")
    last=[x.split(None,2) for x in hist["raw"].splitlines() if x.strip() and not x.startswith("#")][-1]
    check((int(last[0]),last[1])==(hist["parent"],hist["fork"]),"timeline history file")
    for witness in (refused,restored):
        leader=witness["leader"]
        check(c2a.identity(leader,c) and leader["boot"]==c["boot"] and
              not leader["standby"] and leader["timeline"]==hist["child"],"writer identity")
    check(c2a.identity(restored["spare"],s) and restored["old"]==old and
          restored["markers"]==dict(c2_control=[1,2],c2_endpoint=[1],admissions=[],effects=[])
          and c2a.wal(restored["required"])>=c2a.wal(hist["fork"]),"restoration")
    c2a.relationship(restored["leader"],restored["spare"],restored["required"])
    sessions=ev["routed"]["sessions"]
    check([r[:5] for r in sessions]==[["a_scheduler","a_mixed_"+v,c["port"],False,"on"],
                                      ["b_coordinator","b_endpoint_"+v,c["port"],False,"on"]],"routed sessions")
    start=ev["kill-request"]["start_ns"]
    check(ev["withdrawn"]["monotonic_ns"]<=start<=ev["kill-request"]["monotonic_ns"],"recovery clock")
    elapsed=(ev["reconciled"]["monotonic_ns"]-start)/1e9
    check(0<elapsed<=300,"recovery deadline")
    end=ev["finished"]
    check(end["old"]==old and end["old_storage"]==p["storage"] and
          c2a.identity(end["leader"],c) and c2a.identity(end["spare"],s) and
          end["leader"]["timeline"]==hist["child"],"terminal old-primary fence")
    c2a.relationship(end["leader"],end["spare"],end["required"])
    check(read("shutdown.json")==dict(stopped=list(NODES),old_storage=p["storage"]),"shutdown readback")
    tls=re.findall(r"selected new timeline ID: (\d+)",(root/"candidate.log").read_text())
    check(tls==[str(hist["child"])],"server promotion count")
    rows={}
    for name in SNAPS:
        rows[name]=read(name+".json")
        check(set(rows[name])=={k+"."+t for k,tabs in TABLES.items() for t in tabs},"snapshot tables")
        target(rows[name],v,name in ("target","final","final-spare"))
    for event,name in (("effect","before"),("spare-refused","degraded"),("validated","after"),
                       ("reconciled","target"),("finished","final")):
        check(ev[event]["snapshot"]==h(root/(name+".json")),"snapshot digest")
    check(all(rows[n]==rows["before"] for n in SNAPS[1:6]),"committed prefix or degraded work")
    check(rows["final"]==rows["final-spare"],"final replica")
    left,right=rows["after"],rows["target"]
    for key in left:
        if key.startswith("ep.") or key=="ctl.meta":
            check(left[key]==right[key],"extra send before target reconciliation")
    for key,index in (("ctl.jobs",0),("ctl.audit",1),("ctl.results",0),("ctl.money",1)):
        check([r for r in left[key] if r[index]!=327]==[r for r in right[key] if r[index]!=327],
              "unrelated admission or transition")
    affected={key for key,_ in scopes(327)}
    for key,index in (("ctl.balances",0),("ctl.snapshots",1)):
        check([r for r in left[key] if r[index] not in affected]==[r for r in right[key] if r[index] not in affected],
              "unrelated account changed")
    expected="done" if v=="normal" else "quarantine"
    check((ev["reconciled"]["disposition"],ev["reconciled"]["fence"])==(expected,2),"disposition")
    dest=root/"dual"/v
    report=verify_b(dest,v)
    kills=read("dual/"+v+"/observations.json")["kills"]
    check([k[:5] for k in kills if k[0]==327]==[[327,"effect",1,-9,pids[1]]],"worker kill/fence")
    check(h(root/"B-result.json")==REPORT_PIN[v],"archived B result")
    baseline=read("B-result.json")
    check(report==read("dual/result.json") and
          all(report[k]==b for k,b in baseline.items() if k!="drain_seconds"),"B digest and accounting")
    for n in ("candidate","spare"):
        verify_dumps(root/(n+"-dumps"),dest)
    with closing(connect(dest,"endpoint",True)) as ep, closing(connect(dest,"control",True)) as ctl:
        calls=ep.execute("SELECT count(*) FROM calls WHERE j=327").fetchone()[0]
        invoices,units=ep.execute("SELECT count(*),sum(units) FROM invoices WHERE j=327").fetchone()
        paid,held=ctl.execute("SELECT sum(paid),sum(held) FROM money WHERE j=327").fetchone()
    check((calls,invoices,units,paid,held)==(1,1,60,60 if v=="normal" else 0,0 if v=="normal" else 100),
          "job 327 final accounting")
    return dict(report,backend=backend,cell=v,nonce=nonce,system=p["system"],recovery_seconds=elapsed,
                timeline=[hist["parent"],hist["child"]],job327=dict(calls=calls,invoices=invoices,
                invoiced=units,paid=paid,held=held,disposition=expected))


def members():
    names=["inputs.json"]
    for v in REPORT_PIN:
        leaves=["faults.jsonl","shutdown.json","B-result.json","readback.json","dual/result.json"]
        leaves += [n+".json" for n in SNAPS]+[n+".log" for n in NODES]
        leaves += [n+"-dumps/"+s+"-dump.sql" for n in ("candidate","spare") for s in ("control","endpoint")]
        leaves += ["dual/"+v+"/"+n for n in ("control.sqlite","endpoint.sqlite","schedule.json","observations.json")]
        names.extend(v+"/"+leaf for leaf in leaves)
    return sorted(names)


def verify(root):
    config=json.loads((root/"inputs.json").read_bytes())
    check(config["sqlite_zip"]=="fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6"
          and config["b_zip"]=="f43989c96507b43abe5eb2eb7cb17c099c79ff433c9706c39f1d8c4e2b786666","archives")
    check(config["driver"]=="3.2.13" and config["seed"]=="public-ci-1","client inputs")
    reports=[audit_cell(root/v) for v in REPORT_PIN]
    check(all(r["backend"]==config["backend"] for r in reports),"backend join")
    check(all(report==json.loads((root/report["cell"]/"readback.json").read_bytes()) for report in reports)
          and reports[0]["nonce"]!=reports[1]["nonce"] and reports[0]["system"]!=reports[1]["system"],
          "independent cells")
    return reports


def pack(root):
    verify(root)
    path=root/"C2b-evidence.zip"
    with ZipFile(path,"x",compression=ZIP_DEFLATED) as z:
        for n in members():
            z.write(root/n,n)
        z.writestr("SHA256SUMS","".join(h(root/n)+"  "+n+"\n" for n in members()))
    return path


def extract(path,digest,root):
    check(h(path)==digest,"archive hash")
    with ZipFile(path) as z:
        check(sorted(z.namelist())==sorted(members()+["SHA256SUMS"]) and z.testzip() is None,"inventory/CRC")
        for n in members():
            dest=root/n
            dest.parent.mkdir(exist_ok=True,parents=True)
            dest.write_bytes(z.read(n))
        check(z.read("SHA256SUMS")=="".join(h(root/n)+"  "+n+"\n" for n in members()).encode(),"member hashes")


def offline_read(path,digest):
    with tempfile.TemporaryDirectory() as tmp:
        root=Path(tmp)
        extract(path,digest,root)
        return verify(root)


if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("zip",type=Path)
    p.add_argument("sha256")
    a=p.parse_args()
    print(json.dumps(offline_read(a.zip,a.sha256),sort_keys=True))
