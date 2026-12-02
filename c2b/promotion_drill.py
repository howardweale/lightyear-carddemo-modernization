"""Supervisor only. The worker never receives privileged observations or an invoice from this monitor."""
import json
import os
import time
from datetime import datetime, timezone

import psycopg
from paths import C2A
from audit import SID, h, target
from contract import covered, durability, pos, promotion, require, same
from monitor import save
from postgres import until

NODES = ("primary","candidate","spare")


class PromotionDrill:
    def __init__(self, pg, variant, tools):
        self.pg, self.host, self.variant = pg, pg.host, variant
        self.root = pg.host.root
        self.journal = self.root/"faults.jsonl"
        self.journal.touch(exist_ok=False)
        self.seq = 0
        self.initial = self.topology()
        self.event("opened", tools=tools, pin=self.initial, contract=C2A.name)
        pg.route("primary")

    def event(self, name, **values):
        row = dict(event=name, seq=self.seq, nonce=self.host.nonce, variant=self.variant,
                   job=327, sid=SID, monotonic_ns=time.monotonic_ns(),
                   utc=datetime.now(timezone.utc).isoformat(), **values)
        with self.journal.open("a",encoding="ascii") as f:
            f.write(json.dumps(row,sort_keys=True)+"\n")
            f.flush()
            os.fsync(f.fileno())
        self.seq += 1

    def topology(self):
        required = self.pg.observe("primary")["flush"]
        def sample():
            nodes = {n:self.pg.observe(n) for n in NODES}
            p,c,s = (nodes[n] for n in NODES)
            require(len({tuple(x["storage"]) for x in nodes.values()}) == 3
                    and len({x["system"] for x in nodes.values()}) == 1, "topology identity")
            if not (covered(p,c,required) and s["rx"] and s["rx"]["status"]=="streaming"
                    and s["rx"]["timeline"]==p["timeline"] and s["rx"]["port"]==c["port"]
                    and s["rx"]["host"]==c["socket"] and s["replay"] and pos(s["replay"])>=pos(required)):
                return None
            require([x["name"] for x in p["senders"]]==["c2_candidate"] and
                    [x["name"] for x in c["senders"]]==["c2_spare"], "unexpected peer")
            return dict(**nodes, required=required, sender_flush=p["senders"][0]["flush"])
        return until(sample,"replicated prefix fence")

    def snap(self, name, node, expected=None, final=False):
        rows = self.pg.prefix_at(node)
        target(rows,self.variant,final)
        if expected is not None:
            require(rows==expected,"committed prefix changed: "+name)
        path = self.root/(name+".json")
        save(path,rows)
        return rows,h(path)

    def paused(self, pids):
        require(len(set(pids))==len(pids)==51,"all lanes parked")
        self.event("parked",pids=pids)

    def fence(self):
        return self.pg.fence(self.death,not os.path.lexists(self.pg.leaf))

    def cut(self, ctl, remote, sid, gen, worker):
        require((sid,gen)==(SID,1),"target generation")
        pg=self.pg
        prefix, dg=self.snap("before","primary")
        # Capture the required LSN after the durable effect, independently of the earlier topology read.
        self.pin=self.topology()
        for n in NODES:
            require(same(self.pin[n],self.initial[n]) and self.pin[n]["boot"]==self.initial[n]["boot"],
                    "node changed before cut")
        self.snap("candidate-before","candidate",prefix)
        self.snap("spare-before","spare",prefix)
        self.event("effect",pin=self.pin,worker=worker,fence=gen,snapshot=dg)
        pg.withdraw()
        self.host.stop("spare")
        require(pg.ping("spare")==2,"spare not stopped")
        self.event("withdrawn",spare=self.host.identity("spare"))
        self.start_ns=time.monotonic_ns()
        self.event("kill-request",start_ns=self.start_ns)
        self.death=self.host.kill_primary(self.pin["primary"]["storage"])
        broken=[]
        for label,db in (("control",ctl),("endpoint",remote)):
            try:
                db.execute("SELECT 1")
            except psycopg.OperationalError:
                require(db.broken,"stale session not broken")
                broken.append(label)
            else:
                raise ValueError("old session survived kill")
        evidence=self.fence()
        candidate=pg.observe("candidate")
        self.event("fenced",old=evidence,broken=broken,candidate=candidate)
        promotion(self.pin,evidence,candidate)
        self.event("promotion-request",node="candidate")
        require(pg.value("candidate","SELECT to_json(pg_promote(true,30))") is True,"promotion refused")
        leader=pg.observe("candidate")
        history=pg.lineage(leader)
        spare_probe=pg.ping("spare")
        absent=not os.path.lexists(pg.leaf)
        require(spare_probe==2 and absent,"gate during spare outage")
        try:
            durability(self.pin,leader,None,history)
        except ValueError as exc:
            require(str(exc)=="spare-durability","unexpected refusal")
        else:
            raise AssertionError("admitted without spare")
        _,dg=self.snap("degraded","candidate",prefix)
        self.event("spare-refused",leader=leader,history=history,reason="spare-durability",snapshot=dg,
                   spare_probe=spare_probe,route_absent=absent)
        pg.start("spare")
        def synced(bound):
            leader,spare=pg.observe("candidate"),pg.observe("spare")
            if not covered(leader,spare,bound):
                return None
            durability(self.pin,leader,spare,history)
            return leader,spare
        until(lambda:synced(self.pin["required"]),"spare follow")
        # Dedicated C2a schema. Both B stores stay quiescent while proving synchronous commit.
        pg.marker("candidate","c2_control",2)
        bound=pg.observe("candidate")["flush"]
        leader,spare=until(lambda:synced(bound),"qualification flush/replay")
        markers=pg.snapshot("spare")
        require(markers==dict(c2_control=[1,2],c2_endpoint=[1],admissions=[],effects=[]),"replicated marker")
        _,dg=self.snap("after","candidate",prefix)
        self.snap("spare-restored","spare",prefix)
        require(self.fence()==evidence and self.host.identity("primary")==self.pin["primary"]["storage"],
                "old primary fence changed")
        self.event("validated",leader=leader,spare=spare,history=history,required=bound,markers=markers,
                   snapshot=dg,old=evidence)
        self.deadline()
        pg.route("candidate")

    def deadline(self):
        require(time.monotonic_ns()-self.start_ns<=300_000_000_000,"300-second recovery limit")

    def routed(self, ctl, remote):
        sessions=[]
        for db in (ctl,remote):
            sessions.append(list(db.execute("SELECT current_user,current_database(), "
                    "current_setting('port')::int,pg_is_in_recovery(),current_setting('synchronous_commit'),"
                    "pg_backend_pid(),backend_start::text FROM pg_stat_activity WHERE pid=pg_backend_pid()").fetchone()))
        require(all(r[2:5]==[self.pin["candidate"]["port"],False,"on"] for r in sessions),"wrong writer route")
        self.event("routed",sessions=sessions)

    def reconciled(self,sid,disposition,gen):
        require((sid,gen)==(SID,2),"target fence")
        _,dg=self.snap("target","candidate",final=True)
        self.deadline()
        self.event("reconciled",snapshot=dg,disposition=disposition,fence=gen)
