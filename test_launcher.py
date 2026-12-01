import copy
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from acl import probe
from protocol import Exchange, Refusal, peer, raw, read_leaf, sha
from synthetic import APPROVAL, NONCE, OP, PRIVATE, PUBLIC, Desk, initialize

REPORT={}
HERE=Path(__file__).resolve().parent


class Harness:
    def __init__(self, root, kind="private", op=OP, nonce=NONCE):
        self.root=initialize(root,op,nonce)
        self.desks={r:Desk(root,r,kind) for r in ("wsl","windows")}
        self.steps=PRIVATE if kind=="private" else PUBLIC
        self.pos=0

    def tick(self):
        role,phase=self.steps[self.pos]
        self.desks[role].step("send")
        self.desks[peer(role)].step("accept")
        self.desks[role].step("confirm")
        self.pos+=1
        return phase

    def through(self,phase):
        while self.tick()!=phase:
            pass

    def rest(self):
        while self.pos<len(self.steps):
            self.tick()


class Tests(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory(); self.addCleanup(tmp.cleanup)
        self.tmp=Path(tmp.name)
        self.i=0

    def root(self):
        self.i+=1
        parent=self.tmp/str(self.i); parent.mkdir()
        return parent/"op1"

    def runpair(self,stage,change,reason,kind="private"):
        h=Harness(self.root(),kind)
        if stage:
            h.through(stage)
        for d in h.desks.values():
            d.host.update(copy.deepcopy(change))
        with self.assertRaisesRegex(Refusal,reason):
            h.rest()
        return h

    def test_separate_processes_and_actual_checkpoint_bytes(self):
        for flow,steps in (("private",PRIVATE),("public",PUBLIC)):
            root=initialize(self.root())
            procs={}; timeline=[]; by_peer={}
            try:
                for role,program in (("wsl","wsl_launcher.py"),("windows","windows_helper.py")):
                    procs[role]=subprocess.Popen([sys.executable,"-B",str(HERE/program),flow,str(root)],
                        stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.PIPE,text=True)
                for i,(role,phase) in enumerate(steps):
                    for endpoint,action in [(role,"send"),(peer(role),"accept"),(role,"confirm")]:
                        p=procs[endpoint]; p.stdin.write(action+"\n"); p.stdin.flush()
                        update=json.loads(p.stdout.readline())
                        self.assertEqual(update["phase"],phase)
                        timeline.extend(update["new_events"])
                    msg=json.loads(read_leaf(root/peer(role)/f"{i:03}.message"))
                    self.assertEqual(msg["payload_sha256"],sha(read_leaf(root/"receipts"/(phase+".json"))))
                events=[]
                for role,p in procs.items():
                    p.stdin.write("close\n"); p.stdin.flush()
                    row=json.loads(p.stdout.readline())
                    self.assertTrue(row["complete"]); by_peer[role]=row["events"]; events.extend(row["events"])
                    self.assertEqual(p.wait(timeout=10),0)
                docs={p.name:json.loads(read_leaf(p)) for p in sorted((root/"receipts").glob("*.json"))}
                REPORT[flow]={"events_in_order":timeline,"events_by_peer":by_peer,"touches_in_fixture":len(events),
                              "separate_decisions":3 if flow=="private" else 2,
                              "actual_sudo_prompts":0,"actual_uac_prompts":0,
                              "public_fixture_inputs":{str(p.relative_to(root).as_posix()):sha(read_leaf(p))
                                  for x in ("materials","metadata","decisions") for p in sorted((root/x).iterdir())},
                              "checkpoint_records":docs,
                              "index":{k:sha(raw(v)) for k,v in docs.items()}}
                self.assertEqual(sorted(events),sorted(timeline))
                self.assertEqual(len(events),8 if flow=="private" else 5)
            finally:
                for p in procs.values():
                    if p.poll() is None:
                        p.kill(); p.wait(timeout=10)
                    for stream in (p.stdin,p.stdout,p.stderr):
                        stream.close()

    def test_wrong_digest_never_claims_and_wrong_phrase_never_finishes(self):
        for slot,stage in [(0,"issue"),(1,"removal")]:
            h=Harness(self.root()); h.through(stage)
            f=h.root/"decisions"/"foreground-input"
            values=json.loads(f.read_bytes()); values[slot]="incorrect"; f.write_bytes(raw(values))
            with self.assertRaises(Refusal):
                h.rest()
            self.assertEqual((h.root.parent/"replay-namespace"/"authority").exists(),slot==1)
            self.assertFalse((h.root/"receipts"/"terminal").exists())

    def test_approval_joins_and_changed_staging(self):
        h=Harness(self.root()); h.through("propose")
        (h.root/"decisions"/"decision3").write_bytes(raw({"operation":OP,"issued":"0"*64}))
        with self.assertRaisesRegex(Refusal,"decision"):
            h.rest()
        h=Harness(self.root()); h.through("issue")
        (h.root/"materials"/"member-19").write_bytes(b"modified separate paid intent")
        with self.assertRaises(Refusal):
            h.rest()
        self.assertEqual(list((h.root.parent/"replay-namespace").iterdir()),[])

    def test_duplicate_hash_or_device_or_mount(self):
        h=Harness(self.root())
        (h.root/"materials"/"second").write_bytes((h.root/"materials"/"member-0").read_bytes())
        with self.assertRaisesRegex(Refusal,"ambiguous"):
            h.rest()
        self.runpair("metadata",{"devices":["fixture-stick","fixture-stick"]},"stick-authority")
        self.runpair("metadata",{"mounts":[]},"mount-observation")
        self.runpair("metadata",{"designated":False},"stick-authority")

    def test_link_redirection(self):
        h=Harness(self.root())
        a=h.root/"materials"/"member-0"
        os.link(a,h.root/"metadata"/"alias")
        with self.assertRaisesRegex(Refusal,"leaf"):
            h.rest()

    def test_machine_and_operator_checks(self):
        for fault in ("physical_custody","no_processes","no_sandbox_sessions","c06",
                      "disabled_then_stopped","user_group_ok","start_decision","source_ok",
                      "kit_ok","quiet","engine_ok","namespace_ok","guards_clear","stick_decision"):
            with self.subTest(fault=fault):
                h=self.runpair(None,{fault:False},".+")
                self.assertEqual(list((h.root.parent/"replay-namespace").iterdir()),[])

    def test_firewall_interface_and_reachability(self):
        h=Harness(self.root()); h.through("metadata")
        h.desks["windows"].host["scope"]["interface"]="stale-guid"
        with self.assertRaisesRegex(Refusal,"firewall"):
            h.rest()
        self.runpair("metadata",{"reachable":False},"firewall")

    def test_port_amendment_and_second_failure(self):
        base={"first_attach_failed":True}
        self.runpair("metadata",base,"port-amendment")
        for key,value in (("clean_absence",False),("fresh_port","A"),("continuity",False)):
            self.runpair("metadata",{**base,"amendment":True,key:value},"port-amendment")
        self.runpair("metadata",{**base,"amendment":True,"second_attach_ok":False},"second-attach")
        h=Harness(self.root()); h.desks["windows"].host.update(**base,amendment=True); h.rest()
        self.assertEqual(h.desks["windows"].events.count("insert-alternate-port"),1)

    def test_session_invalidation_at_every_boundary(self):
        for flow,steps in (("public",PUBLIC),("private",PRIVATE)):
            for i,step in enumerate(steps):
                for fault in ("signout","pid-loss","reconnected"):
                    with self.subTest(flow=flow,step=step,fault=fault):
                        h=Harness(self.root(),flow)
                        for j in range(i): h.tick()
                        sender=h.desks[step[0]]
                        if fault=="signout":
                            sender.host["connected"]=False
                        elif fault=="pid-loss":
                            sender.host["session"][3]+=1
                        else:
                            sender.host["changed_since_open"]=True
                        with self.assertRaisesRegex(Refusal,"session-lost"): h.tick()
                        with self.assertRaisesRegex(Refusal,"halted"): sender.step("send")
                        self.assertFalse((h.root/"receipts"/"restore.json").exists())

    def test_stale_reordered_corrupted_or_old_window_message(self):
        for change in ({"phase":"claim"},{"seq":8},{"operation":"0"*64},
                       {"window_nonce":"old"},{"previous_ack":"old"},{"sender":"stranger"},
                       {"observed_at":980},{"deadline":1002},{"payload_sha256":"0"*64}):
            h=Harness(self.root()); desk=h.desks["wsl"]; h.desks["windows"].step("send")
            f=h.root/"wsl"/"000.message"; row=json.loads(f.read_bytes()); row.update(change)
            f.write_bytes(raw(row))
            with self.assertRaises(Refusal): desk.step("accept")
            self.assertFalse((h.root/"windows"/"000.ack").exists())
        old=Harness(self.root()); old.desks["windows"].step("send")
        new=Harness(self.root(),op=sha(b"another"),nonce=sha(b"window2"))
        (new.root/"wsl"/"000.message").write_bytes((old.root/"wsl"/"000.message").read_bytes())
        with self.assertRaisesRegex(Refusal,"join"): new.desks["wsl"].step("accept")

    def test_duplicate_missing_ack_expiry_and_external_writer(self):
        h=Harness(self.root())
        with self.assertRaisesRegex(Refusal,"principal"):
            Exchange(h.root,"third").put("wsl","000.message",{})
        with self.assertRaisesRegex(Refusal,"acl-write"):
            Exchange(h.root,"windows").put("windows","000.message",{})
        with self.assertRaisesRegex(Refusal,"acl-read"):
            Exchange(h.root,"wsl").get("windows","000.ack")
        h.desks["windows"].step("send")
        with self.assertRaisesRegex(Refusal,"observation-unavailable"):
            h.desks["windows"].step("confirm")
        h=Harness(self.root()); h.tick()
        with self.assertRaises(Refusal): h.desks["wsl"].step("accept")
        h=Harness(self.root()); h.desks["windows"].now=8200
        with self.assertRaisesRegex(Refusal,"expired"): h.tick()

    def test_public_wait_and_prediction(self):
        self.runpair("metadata",{"actual_public":"wrong"},"public-prediction","public")
        h=self.runpair("public-wait",{"postflight_ok":False},"closing-c06","public")
        self.assertFalse((h.root/"receipts"/"terminal").exists())
        h=Harness(self.root(),"public"); h.through("postflight")
        (h.root/"receipts"/"closing").unlink()
        with self.assertRaises(Refusal): h.tick()

    def test_postclaim_interruptions_and_late_messages(self):
        h=Harness(self.root()); h.through("claim"); before=(h.root.parent/"replay-namespace"/"authority").read_bytes()
        with self.assertRaisesRegex(Refusal,"collision"): Desk(h.root,"wsl","private")
        h.desks["wsl"].host["sender_ok"]=False
        with self.assertRaisesRegex(Refusal,"sender"): h.tick()
        with self.assertRaisesRegex(Refusal,"halted"): h.desks["wsl"].step("send")
        self.assertEqual((h.root.parent/"replay-namespace"/"authority").read_bytes(),before)
        self.assertFalse((h.root/"receipts"/"terminal").exists())

    def test_guard_collision_removal_and_failed_restore(self):
        h=Harness(self.root()); h.through("issue")
        (h.root.parent/"replay-namespace"/"authority").write_bytes(b"prior")
        with self.assertRaisesRegex(Refusal,"collision"): h.tick()
        self.assertTrue((h.root.parent/"replay-namespace"/"commitment").exists())
        self.assertEqual((h.root.parent/"replay-namespace"/"authority").read_bytes(),b"prior")
        self.runpair("sender",{"removed":False},"removal")
        h=self.runpair("postflight",{"restore_ok":False},"restore")
        self.assertEqual(h.desks["windows"].service_state,"locked")
        self.assertFalse((h.root/"receipts"/"restore.json").exists())

    def test_frozen_prompt_contract(self):
        if sys.platform=="linux":
            from foreground_test import check
            REPORT["foreground"]=check()
        else:
            from frozen_prompt import confirm_once
            self.assertEqual(confirm_once(APPROVAL,lambda:APPROVAL,lambda:"public marker"),"public marker")
            REPORT["foreground"]="callback contract only; controlling-terminal test is on Linux"

    def test_exact_public_measurement_decision_and_predicted_bytes(self):
        for name,reason in [("public-measurement","public-decision"),("native-expected","public-prediction"),
                            ("route-expected","public-prediction")]:
            h=Harness(self.root(),"public"); h.through("metadata")
            (h.root/"decisions"/name).write_bytes(b"other")
            with self.assertRaisesRegex(Refusal,reason): h.rest()
            self.assertFalse((h.root/"controls"/"waiting").exists())

    def test_new_operation_refuses_one_prior_commitment(self):
        primary=Harness(self.root()); primary.rest()
        ledger=primary.root.parent/"replay-namespace"
        previous={p.name:sha(read_leaf(p)) for p in ledger.iterdir()}
        other=Harness(primary.root.parent/"op2",op=sha(b"second op"),nonce=sha(b"second nonce"))
        with self.assertRaisesRegex(Refusal,"guard-present"): other.rest()
        self.assertFalse((other.root/"controls"/"proposal").exists())
        self.assertEqual(previous,{p.name:sha(read_leaf(p)) for p in ledger.iterdir()})

    def test_negative_acl_kernel_open(self):
        REPORT["kernel_acl"]=probe()


if __name__=="__main__":
    result=unittest.TextTestRunner(verbosity=2).run(unittest.defaultTestLoader.loadTestsFromTestCase(Tests))
    if not result.wasSuccessful() or result.skipped:
        raise SystemExit(1)
    REPORT["tests"]=result.testsRun
    REPORT["python"]=sys.version
    REPORT["platform"]=sys.platform
    output=Path(sys.argv[1])
    with output.open("xb") as out:
        out.write(raw(REPORT))
