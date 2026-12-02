"""Synthetic C2a supervisor. No work is assigned by a background loop."""
from copy import deepcopy
from datetime import datetime, timezone
import json
import os
import time

from contract import covered, durability, pos, promotion, require, same
from platforms import NODES
from postgres import until

EMPTY = {"admissions": [], "effects": [], "c2_control": [1], "c2_endpoint": [1]}


class Cell:
    def __init__(self, root, host, topology):
        self.root, self.host, self.pg = root, host, topology
        self.events = root / "faults.jsonl"
        self.events.touch(exist_ok=False)
        self.seq = 0
        self.promotions = 0
        self.admissions = 0
        self.sends = 0
        self.closed_route = False
        self.withdrawn = False
        self.death = None
        self.pin = None

    def log(self, event, **facts):
        r = dict(cell=self.root.name, nonce=self.host.nonce, seq=self.seq, event=event,
                 utc=datetime.now(timezone.utc).isoformat(), monotonic_ns=time.monotonic_ns(), **facts)
        with self.events.open("a", encoding="ascii") as f:
            f.write(json.dumps(r, sort_keys=True) + "\n")
            f.flush()
            os.fsync(f.fileno())
        self.seq += 1

    def outcome(self, tag, node):
        obj = dict(node=node, rows=self.pg.snapshot(node), promotions=self.promotions,
                   admissions=self.admissions, sends=self.sends)
        with (self.root / (tag + ".json")).open("x", encoding="ascii") as f:
            json.dump(obj, f, sort_keys=True)
            f.write("\n")
        return obj["rows"]

    def qualify(self):
        self.log("platform", tools=self.host.setup())
        self.pg.setup()
        p = self.pg.observe("primary")
        required = p["flush"]
        def caught_up():
            nodes = {n: self.pg.observe(n) for n in NODES}
            p, c, s = (nodes[n] for n in NODES)
            if not (covered(p, c, required) and s["rx"] and s["rx"]["status"] == "streaming"
                    and s["rx"]["port"] == c["port"] and s["rx"]["host"] == c["socket"]
                    and s["rx"]["timeline"] == p["timeline"] and s["replay"]
                    and pos(s["replay"]) >= pos(required)):
                return None
            return nodes
        nodes = until(caught_up, "topology catch-up")
        p, c, s = (nodes[n] for n in NODES)
        require(not p["standby"] and c["standby"] and s["standby"], "topology roles")
        inodes = [str(x["storage"][-1]) if self.host.kind == "docker" else tuple(x["storage"][-2:])
                  for x in nodes.values()]
        require(len(set(inodes)) == 3 and len({tuple(x["storage"]) for x in nodes.values()}) == 3 and
                len({x["data"] for x in nodes.values()}) == 3 and
                len({x["system"] for x in nodes.values()}) == 1, "topology identity")
        require([r["name"] for r in p["senders"]] == ["c2_candidate"] and
                [r["name"] for r in c["senders"]] == ["c2_spare"], "topology streams")
        self.pin = dict(**nodes, required=required, sender_flush=p["senders"][0]["flush"])
        self.log("qualified", pin=self.pin)
        for node in NODES:
            require(self.outcome("initial-" + node, node) == EMPTY, "replicated origin markers")
        self.closed_route = True
        self.withdrawn = True
        self.log("withdrawn", previous="primary")

    def cut(self):
        self.death = self.host.kill_primary(self.pin["primary"]["storage"])
        self.log("kill", death=self.death)

    def promote(self, control="observed"):
        require(not self.promotions and self.closed_route, "promotion state")
        fence = self.pg.fence(self.death, self.withdrawn)
        target = "spare" if control == "wrong-member" else "candidate"
        candidate = self.pg.observe(target)
        used = deepcopy(candidate)
        if control == "low-flush":
            low = pos(self.pin["required"]) - 1
            used["receive"] = f"{low >> 32:X}/{low & 0xffffffff:X}"
        if control == "missing-death":
            fence["death"] = None
        self.log("promotion-check", control=control, fence=fence, observed=candidate, supplied=used)
        promotion(self.pin, fence, used)
        # One attempt only, even if the client subsequently loses its response.
        self.promotions += 1
        self.log("promotion-request", node="candidate")
        require(self.pg.value("candidate", "SELECT to_json(pg_promote(true,30))") is True, "promotion")
        leader = self.pg.observe("candidate")
        history = self.pg.lineage(leader)
        self.log("promoted", leader=leader, history=history)

    def admit(self):
        require(self.closed_route and self.promotions == 1 and not self.admissions, "admission state")
        leader = self.pg.observe("candidate")
        rc = self.pg.ping("spare")
        spare = self.pg.observe("spare") if rc == 0 else None
        history = self.pg.lineage(leader)
        fence = self.pg.fence(self.death, self.withdrawn)
        require(fence["dead"] and fence["ready_rc"] == fence["sql_rc"] == 2
                and self.host.identity("primary") == self.pin["primary"]["storage"], "old-primary-returned")
        self.log("admission-check", leader=leader, spare=spare, spare_ping=rc, history=history, fence=fence)
        durability(self.pin, leader, spare, history)
        # Separate, bounded qualification transaction. Commit and observe it on the spare
        # before calling any fixture admission/send path.
        pg = self.pg
        pg.marker("candidate", "c2_control", 2)
        bound = pg.observe("candidate")["flush"]
        def acknowledged():
            p, s = pg.observe("candidate"), pg.observe("spare")
            durability(self.pin, p, s, history)
            return (p, s) if covered(p, s, bound) else None
        p, s = until(acknowledged, "synchronous qualification transaction")
        rows = self.outcome("before-admission", "spare")
        require(rows == dict(EMPTY, c2_control=[1, 2]), "spare marker")
        self.log("durability-restored", leader=p, spare=s, required=bound)
        final_fence = self.pg.fence(self.death, self.withdrawn)
        require(final_fence == fence, "old-primary-fence-changed")
        self.admissions += 1
        self.closed_route = False
        pg.command("candidate", "BEGIN; SET LOCAL synchronous_commit=on; INSERT INTO admissions "
                   "VALUES(1); COMMIT;", "c2_control", "c2_worker")
        self.sends += 1
        pg.command("candidate", "BEGIN; SET LOCAL synchronous_commit=on; INSERT INTO effects "
                   "VALUES(1); COMMIT;", "c2_endpoint", "c2_worker")

    def refused(self, callback, reason, tag):
        try:
            callback()
        except ValueError as e:
            require(str(e) == reason, "wrong refusal: " + str(e))
        else:
            raise AssertionError("unexpected admission at " + tag)
        self.log("refused", reason=reason, tag=tag, observed_after=self.pg.observe("candidate"))
        require(self.outcome(tag, "candidate") == EMPTY, "work during refusal")

    def run(self):
        self.qualify()
        cell = self.root.name
        if cell == "fence":
            self.refused(self.promote, "old-primary-fence", "live-primary")
            require(self.outcome("live-source", "primary") == EMPTY, "live source changed")
            self.cut()
            self.refused(lambda: self.promote("missing-death"), "old-primary-fence", "uncertain-fence")
        elif cell == "eligibility":
            self.cut()
            self.refused(lambda: self.promote("low-flush"), "candidate-wal-fence", "below-fence")
            self.refused(lambda: self.promote("wrong-member"), "candidate-identity", "wrong-member")
        elif cell == "durability":
            self.host.stop("spare")
            require(self.pg.ping("spare") == 2, "spare still available")
            self.log("spare-stopped", storage=self.host.identity("spare"))
            self.cut()
            self.promote()
            self.refused(self.admit, "spare-durability", "spare-offline")
            self.pg.start("spare")
            self.log("spare-restarted", storage=self.host.identity("spare"))
            until(lambda: self.pg.observe("spare")["rx"] and
                  covered(self.pg.observe("candidate"), self.pg.observe("spare"), self.pin["required"]),
                  "spare reattached to new timeline")
            self.admit()
            final = dict(EMPTY, c2_control=[1, 2], admissions=[1], effects=[1])
            require(self.outcome("final", "candidate") == final, "qualification outcomes")
            until(lambda: self.pg.snapshot("spare") == final, "replicated application sentinels")
            require(self.outcome("final-spare", "spare") == final, "replicated outcomes")
        else:
            raise ValueError("unknown cell")
        if cell != "durability":
            last = self.pg.observe("candidate")
            require(last["standby"] and same(last, self.pin["candidate"]), "unexpected promotion")
            require(self.outcome("final", "candidate") == EMPTY, "unexpected writes")
        self.pg.dump("candidate", self.root)
        self.log("closed", last=self.pg.observe("candidate"), old=self.pg.fence(self.death, self.withdrawn),
                 old_storage=self.host.identity("primary"), promotions=self.promotions,
                 admissions=self.admissions, sends=self.sends)
