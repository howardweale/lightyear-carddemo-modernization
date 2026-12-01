"""Public-only simulator. There is no live backend."""
import copy
import json
import os
from pathlib import Path
from protocol import Link, PEERS, Refusal, need, publish, raw, read_leaf, safe, sha

PRIVATE = (("windows","opening"),("wsl","metadata"),("windows","mount"),
           ("wsl","propose"),("wsl","issue"),("wsl","claim"),("wsl","sender"),
           ("windows","removal"),("wsl","terminal"),("windows","postflight"),
           ("windows","restore"))
PUBLIC = (("windows","opening"),("wsl","metadata"),("wsl","public-issue"),("wsl","public-wait"),
          ("windows","postflight"),("wsl","terminal"),("windows","restore"))

SESSION = [24, "public-desktop", "public-logon", 810, "creation-token"]
SCOPE = {"local":"fixture-L","remote":"fixture-R","interface":"fixture-if-now",
         "port":3240,"program":"fixture-usbipd","broad_enabled":False}
ROLES = tuple(f"evidence-{n:02}" for n in range(19)) + ("paid-intent",)
OP = sha(b"public operation")
NONCE = sha(b"public nonce")
MOUNT = {"id":300,"device":"8:65","flags":["nodev","noexec","nosuid","ro"]}
BASE = {"session":SESSION,"session_count":1,"connected":True,"observable":True,
        "changed_since_open":False,"scope":SCOPE,"reachable":True,"devices":["fixture-stick"],
        "vid_pid":"fixture-vid-pid","designated":True,"mounts":[MOUNT],"quiet":True,
        "source_ok":True,"kit_ok":True,"engine_ok":True,"namespace_ok":True,
        "guards_clear":True,"sender_ok":True,"removed":True,"firewalls_off":True,
        "c06":True,"groups":[True]*6,"service":"CodexSandboxService.OpenAI.Codex","no_processes":True,
        "no_sandbox_sessions":True,"service_baseline":["Automatic","Running"],
        "disabled_then_stopped":True,"user_group_ok":True,"restore_ok":True,
        "postflight_ok":True,"continuity":True,"first_attach_failed":False,
        "amendment":False,"clean_absence":True,"fresh_port":"B","old_port":"A",
        "second_attach_ok":True,"physical_custody":True,"no_copy":True,
        "removal_attested":True,"start_decision":True,"stick_decision":True,
        "actual_public":"synthetic NATIVE + ROUTE","predicted_public":"synthetic NATIVE + ROUTE"}
def fixture_bytes(name):
    return ("public synthetic " + name + "\n").encode()

MANIFEST = {k:(len(fixture_bytes(k)),sha(fixture_bytes(k))) for k in ROLES}
ORIGIN = {"input":"synthetic-input","origin":"synthetic-source"}
COMPLETION = raw({"bindings":ORIGIN})
METADATA = {"input":sha(ORIGIN["input"].encode()),"bindings":sha(raw(ORIGIN))}
PROPOSAL = raw({"operation":OP,"nonce":NONCE,"evidence":{k:v[1] for k,v in MANIFEST.items()},
                "mount":MOUNT,"metadata":METADATA,"window":[1000,8200]})
APPROVAL = sha(PROPOSAL)
CLAIM = sha(raw({"approval":APPROVAL,"operation":OP}))
REMOVAL = "REMOVED NO-COPY CODEX-STOPPED " + CLAIM


def initialize(root, operation=OP, nonce=NONCE):
    root = Path(root)
    root.mkdir(mode=0o700)
    (root.parent/"replay-namespace").mkdir(mode=0o700,exist_ok=True)
    safe(root.parent/"replay-namespace")
    for leaf in (*PEERS,"materials","metadata","controls","decisions","receipts","journal"):
        (root/leaf).mkdir(mode=0o700)
    for n,k in enumerate(ROLES):
        publish(root/"materials"/f"member-{n}",fixture_bytes(k))
    publish(root/"metadata"/"completion",COMPLETION)
    approval=sha(raw({**json.loads(PROPOSAL),"operation":operation,"nonce":nonce}))
    claim=sha(raw({"approval":approval,"operation":operation}))
    # These files stand for decisions/readbacks supplied by the test custodian.
    publish(root/"decisions"/"decision3",raw({"operation":operation,"issued":approval}))
    publish(root/"decisions"/"foreground-input",raw([approval,"REMOVED NO-COPY CODEX-STOPPED "+claim,"POSTFLIGHT"]))
    publish(root/"controls"/"synthetic-fixture",raw({"kind":"generated public fixture","version":1}))
    public_decision=raw({"mode":"public measurement","operation":operation,"window_nonce":nonce})
    publish(root/"decisions"/"public-measurement",public_decision)
    for name in ("native","route"):
        measured=raw({"schema":"synthetic-"+name+"/1","private_execution_authorized":False})
        publish(root/"decisions"/(name+"-expected"),measured)
    publish(root/"decisions"/"opening",raw({"operation":operation,"nonce":nonce,"approval":approval,"claim":claim,"window":[1000,8200]}))
    return root


def inventory(root):
    safe(root/"materials")
    seen = {}
    reverse = {expected:role for role,expected in MANIFEST.items()}
    for entry in (root/"materials").iterdir():
        data = read_leaf(entry)
        role = reverse.get((len(data),sha(data)))
        need(role is not None and role not in seen,"ambiguous-or-unlisted")
        seen[role] = sha(data)
    need(set(seen)==set(ROLES),"missing-evidence")
    return seen


class Desk:
    """One role per process, exclusive operation journal, synthetic host state."""
    def __init__(self, root, role, flow):
        self.root,self.role,self.flow = Path(root), role, flow
        self.guards=self.root.parent/"replay-namespace"
        need(read_leaf(self.root/"controls"/"synthetic-fixture")==raw({"kind":"generated public fixture","version":1}),"fixture-only")
        opening=json.loads(read_leaf(self.root/"decisions"/"opening"))
        self.op,self.nonce=opening["operation"],opening["nonce"]
        self.approval,self.claim=opening["approval"],opening["claim"]
        self.steps = {"private":PRIVATE,"public":PUBLIC}[flow]
        self.link = Link(root,role,self.op,self.nonce,1000)
        self.host = copy.deepcopy(BASE)
        self.halted = False
        self.pending = None
        self.events = []
        self.service_state = "baseline"
        self.claimed = False
        self.now = 1001
        # A second process for the same role cannot resume a consumed fixture.
        publish(self.root/"journal"/role,raw({"operation":self.op,"role":role}))

    def same_desk(self):
        h=self.host
        need(h["observable"] and h["connected"] and h["session_count"]==1 and
             h["session"]==SESSION and not h["changed_since_open"],"session-lost")
        need(1000<=self.now<8200,"expired")

    def checkpoint(self,phase):
        expectations = {
            "opening":{"groups":6,"private_desktop":True,"service_locked":True},
            "metadata":{"evidence_members":19,"intent_separate":True,**METADATA},
            "mount":{"mount":MOUNT,"narrow_rule":True,"broad_rule":False},
            "propose":{"proposal":self.approval},"issue":{"issued":self.approval},
            "claim":{"claim":self.claim},"sender":{"claim":self.claim,"child":1533},
            "removal":{"claim":self.claim,"absent":True,"rules_off":True},
            "public-issue":{"measurement":True},"public-wait":{"prediction_sha256":sha(BASE["predicted_public"].encode())},
            "terminal":{"synthetic_result":"SYNTHETIC-PASS"},
            "postflight":{"closing_sha256":sha(raw({"c06":True,"op":self.op}))},
            "restore":{"engine_quiet":True,"service_restored":True,"rules_off":True},
        }
        return {"schema":"synthetic-checkpoint/1","operation":self.op,"flow":self.flow,
                "phase":phase,"observations":expectations[phase]}

    def foreground(self):
        return json.loads(read_leaf(self.root/"decisions"/"foreground-input"))

    def observe(self,phase):
        h=self.host
        if phase=="opening":
            need(h["start_decision"] and h["physical_custody"],"opening-attestation")
            need(h["service"]==BASE["service"] and h["service_baseline"]==BASE["service_baseline"] and
                 h["disabled_then_stopped"] and h["user_group_ok"] and h["c06"] and
                 h["no_processes"] and h["no_sandbox_sessions"] and h["groups"]==[True]*6,"opening-c06")
            self.service_state="locked"; self.events += ["start","uac","physical-custody"]
        elif phase=="metadata":
            need(all(h[k] for k in ("source_ok","kit_ok","quiet","engine_ok","namespace_ok",
                                    "guards_clear")),"preflight")
            inventory(self.root)
            if self.flow=="private":
                need(not any(os.path.lexists(self.guards/name) for name in ("authority","commitment")),"guard-present")
            data=read_leaf(self.root/"metadata"/"completion")
            need(sha(data)==sha(COMPLETION),"completion")
            bindings=json.loads(data)["bindings"]
            metadata={"input":sha(bindings["input"].encode()),"bindings":sha(raw(bindings))}
            need(metadata==METADATA,"origin")
            publish(self.root/"controls"/"metadata",raw(metadata))
        elif phase=="mount":
            need(h["stick_decision"] and h["designated"] and h["vid_pid"]==BASE["vid_pid"]
                 and h["devices"]==["fixture-stick"],"stick-authority")
            need(h["scope"]==SCOPE and h["reachable"],"firewall")
            self.events.append("insert")
            if h["first_attach_failed"]:
                self.events.append("attach-stopped")
                need(h["amendment"] and h["clean_absence"] and h["continuity"] and
                     h["fresh_port"]!=h["old_port"],"port-amendment")
                self.same_desk()
                need(h["scope"]==SCOPE and h["reachable"] and h["devices"]==["fixture-stick"],
                     "port-scope")
                self.events += ["remove-after-fault","insert-alternate-port"]
                need(h["second_attach_ok"],"second-attach")
            need(len(h["mounts"])==1 and h["mounts"][0]==MOUNT,"mount-observation")
            publish(self.root/"controls"/"observed-mount",raw(h["mounts"][0]))
        elif phase=="propose":
            detected=json.loads(read_leaf(self.root/"controls"/"observed-mount"))
            value=raw({"operation":self.op,"nonce":self.nonce,"evidence":inventory(self.root),
                       "mount":detected,"metadata":json.loads(read_leaf(self.root/"controls"/"metadata")),
                       "window":[1000,8200]})
            publish(self.root/"controls"/"proposal",value)
        elif phase=="issue":
            decision=json.loads(read_leaf(self.root/"decisions"/"decision3"))
            proposal=read_leaf(self.root/"controls"/"proposal")
            need(decision=={"operation":self.op,"issued":sha(proposal)},"decision")
            publish(self.root/"controls"/"approval",proposal)
        elif phase=="claim":
            issued=read_leaf(self.root/"controls"/"approval")
            need(issued==read_leaf(self.root/"controls"/"proposal") and
                 self.foreground()[0]==sha(issued)==self.approval,"typed-digest")
            inventory(self.root); need(h["guards_clear"] and h["mounts"]==[MOUNT] and h["continuity"],"guards-or-mount")
            self.events.append("type-digest")
            publish(self.guards/"commitment",raw({"operation":self.op}))
            publish(self.guards/"authority",raw({"claim":self.claim}))
            self.claimed=True
        elif phase=="sender":
            need(self.claimed and h["sender_ok"],"sender")
            publish(self.root/"controls"/"broker",raw({"claim":self.claim,"child":1533}))
        elif phase=="removal":
            broker=json.loads(read_leaf(self.root/"controls"/"broker"))
            need(broker=={"claim":self.claim,"child":1533} and h["removed"] and
                 h["clean_absence"] and h["firewalls_off"],"removal")
            self.events.append("remove")
        elif phase=="public-issue":
            expected=raw({"mode":"public measurement","operation":self.op,"window_nonce":self.nonce})
            need(read_leaf(self.root/"decisions"/"public-measurement")==expected,"public-decision")
            publish(self.root/"controls"/"public-approval",expected)
        elif phase=="public-wait":
            for kind in ("native","route"):
                actual=raw({"schema":"synthetic-"+kind+"/1","private_execution_authorized":False})
                predicted=read_leaf(self.root/"decisions"/(kind+"-expected"))
                need(actual==predicted and sha(actual)==sha(predicted),"public-prediction")
            need(h["actual_public"]==h["predicted_public"],"public-prediction")
            publish(self.root/"controls"/"waiting",raw({"waiting":True}))
        elif phase=="terminal":
            if self.flow=="private":
                need(self.claimed and h["no_copy"] and h["removal_attested"] and
                     self.foreground()[1]=="REMOVED NO-COPY CODEX-STOPPED "+self.claim,"removal-attestation")
                self.events.append("removal-phrase")
            else:
                need(self.foreground()[2]=="POSTFLIGHT" and
                     read_leaf(self.root/"receipts"/"closing")==raw({"c06":True,"op":self.op}),
                     "postflight-required")
                self.events.append("postflight-foreground")
            publish(self.root/"receipts"/"terminal",raw({"result":"SYNTHETIC-PASS"}))
        elif phase=="postflight":
            prerequisite = (self.root/"controls"/"waiting" if self.flow=="public"
                            else self.root/"receipts"/"terminal")
            expected=raw({"waiting":True} if self.flow=="public" else {"result":"SYNTHETIC-PASS"})
            need(read_leaf(prerequisite)==expected and h["c06"] and h["postflight_ok"] and
                 h["no_processes"] and h["no_sandbox_sessions"] and h["physical_custody"] and h["groups"]==[True]*6,
                 "closing-c06")
            self.events.append("closing-attestation")
            publish(self.root/"receipts"/"closing",raw({"c06":True,"op":self.op}))
        elif phase=="restore":
            need(self.service_state=="locked" and h["restore_ok"] and h["quiet"] and
                 h["firewalls_off"] and read_leaf(self.root/"receipts"/"closing")==raw({"c06":True,"op":self.op}),
                 "restore")
            self.service_state="restored"
        else:
            raise Refusal("unknown-phase")

    def step(self,action):
        try:
            need(not self.halted,"halted")
            self.same_desk()
            need(self.link.seq<len(self.steps),"terminal-state")
            owner,phase=self.steps[self.link.seq]
            if action=="send":
                need(self.role==owner and self.pending is None,"phase")
                self.observe(phase)
                value=raw(self.checkpoint(phase))
                publish(self.root/"receipts"/(phase+".json"),value)
                self.pending=self.link.send(phase,sha(value),self.now)
            elif action=="accept":
                need(self.role!=owner and self.pending is None,"phase")
                self.link.accept(phase,sha(raw(self.checkpoint(phase))),self.now)
            elif action=="confirm":
                need(self.pending is not None and self.role==owner,"phase")
                self.link.confirm(self.pending); self.pending=None
            else:
                raise Refusal("unknown-action")
            return phase
        except (Refusal, OSError, KeyError, ValueError, TypeError, IndexError) as e:
            self.halted=True
            # Synthetic public readback only. Partial guards and prior files stay put.
            reason=str(e) if isinstance(e,Refusal) else "observation-unavailable"
            self.events.append("refused-"+reason)
            raise Refusal(reason) from e
