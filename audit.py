"""Re-audit downloaded public CI evidence using the four pinned public inputs, without Docker."""
import argparse
import json
from pathlib import Path
from qualify import load, PINS, ORACLE, FREEZE, ROOT, WITNESSES
import worker as w


def read(path):
    raw=path.read_bytes()
    data=json.loads(raw)
    w.require(w.canonical(data)==raw,"canonical")
    return data


def audit(evidence):
    cases=load()
    index=read(evidence/"RESULT.json")
    w.require(index["public_inputs"]==PINS and index["oracle"]==ORACLE and index["freeze"]==FREEZE
              and index["per_arm"]=={"graph-on":16,"graph-off":16},"result-pins")
    hashes={}
    source=(ROOT/"fixtures/positive/Main.java").read_bytes()
    for arm in ("graph-on","graph-off","mismatch"):
        folder=evidence/arm
        build=read(folder/"BUILD.json")
        chosen=source if arm!="mismatch" else source.replace(b'        finish();',
            b'        Collections.reverse(state.get("TRANFILE"));\n        finish();')
        w.require(build["source_sha256"]==w.sha(chosen) and build["worker_sha256"]==w.sha((ROOT/"worker.py").read_bytes())
                  and build["helper_sha256"]==w.HELPER and build["compiler_image"]==w.JDK
                  and build["arm"]==("graph-on" if arm=="mismatch" else arm)
                  and build["jar_sha256"]==w.sha((folder/"worker-fixture.jar").read_bytes())
                  and build["label"]==("mismatch" if arm=="mismatch" else "positive"),"build-identity")
        for case in (("W05",) if arm=="mismatch" else WITNESSES):
            before,(files,out,err,rc),digest=cases[case]
            base=folder/case
            rec=read(base/"receipt.json")
            w.require(rec["freeze"]==FREEZE and rec["oracle"]==ORACLE and rec["runtime_image"]==w.JRE
                      and rec["arm"]==build["arm"] and rec["witness"]==case and rec["observation_sha256"]==digest
                      and rec["build_sha256"]==w.sha(w.canonical(build)) and rec["jar_sha256"]==build["jar_sha256"]
                      and rec["worker_sha256"]==build["worker_sha256"]
                      and rec["input_sha256"]=={dd:w.sha(x) for dd,x in before.items()},"receipt-pin")
            leaves={"receipt.json","stdout.bin","stderr.bin"}
            expected_diffs=[]
            for dd,ref in files.items():
                observed=base/(dd+".fb")
                if ref is None:
                    w.require(not observed.exists() and rec["dds"][dd]==dict(
                        observed=dict(present=False,bytes=None,sha256=None,ordered_records=None),
                        expected=dict(present=False,bytes=None,sha256=None,ordered_records=None),match=True),"absence")
                    continue
                leaves.add(observed.name)
                raw=observed.read_bytes()
                meta=rec["dds"][dd]
                for key,b in (("expected",ref),("observed",raw)):
                    n=w.WIDTH[dd]
                    w.require(meta[key]==dict(present=True,bytes=len(b),sha256=w.sha(b),
                        ordered_records=[w.sha(b[i:i+n]) for i in range(0,len(b),n)]),"dd-hashes")
                w.require(meta["match"] is (raw==ref),"dd-match")
                if raw!=ref:
                    expected_diffs.append(dd)
                    w.require(arm=="mismatch" and dd=="TRANFILE" and len(ref)==700 and raw==ref[350:]+ref[:350],"order")
            w.require({p.name for p in base.iterdir()}==leaves,"leaves")
            for key,raw in (("stdout",out),("stderr",err)):
                w.require((base/(key+".bin")).read_bytes()==raw and rec["streams"][key]==dict(
                    observed_sha256=w.sha(raw),expected_sha256=w.sha(raw),observed_bytes=len(raw),
                    expected_bytes=len(raw),match=True),"streams")
            w.require(rec["returncode"]=={"expected":rc,"observed":rc} and rec["differences"]==expected_diffs
                      and rec["exact"] is (arm!="mismatch") and expected_diffs==(["TRANFILE"] if arm=="mismatch" else []),"verdict")
            if arm=="mismatch":
                w.require(index["mismatch_receipt_sha256"]==w.sha(w.canonical(rec)),"mismatch-pin")
            else:
                hashes[arm+"/"+case]=w.sha(w.canonical(rec))
    controls=read(evidence/"CONTROLS.json")
    w.require(len(controls)==11 and w.sha(w.canonical(controls))==index["controls_sha256"] and hashes==index["receipts"],"index")
    probes=[c for c in controls if c["control"]=="isolated-public-probe"]
    w.require({(c["arm"],c["witness"]) for c in probes}=={(a,s) for a in ("graph-on","graph-off") for s in ("W01","W02")},"probes")
    for probe in probes:
        b=read(evidence/probe["arm"]/"ISOLATION-BUILD.json")
        w.require(probe["build"]==w.sha(w.canonical(b)) and b["arm"]==probe["arm"]
                  and b["source_sha256"]==w.sha((ROOT/"fixtures/isolation/Main.java").read_bytes())
                  and probe["rc"]==0 and probe["stdout_sha256"]==w.sha(b"PUBLIC-ISOLATION-OK\n"),"isolation")
    for name,reason in (("other-arm-build","arm-or-witness"),("outside-public-population","arm-or-witness"),("substituted-input","public-input-join")):
        w.require(dict(control=name,refusal=reason) in controls,"refusal")
    for key in ("DALYTRAN","stdout","stderr","returncode"):
        w.require(dict(control="W16-altered-"+key,detected=True) in controls,"comparison")
    print("AUDITED 32 POSITIVES, 1 REORDERED JVM OUTPUT, 11 CONTROLS")


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("evidence",type=Path)
    audit(parser.parse_args().evidence)
