"""Attended-review CI entry point. Public archives are loaded on the evaluator side only."""
from pathlib import Path
import argparse
import json
import os
import subprocess
from zipfile import ZipFile
import worker as w

ROOT = Path(__file__).resolve().parent
WITNESSES = tuple(f"W{i:02}" for i in range(1,17))
PINS = {
    "catalog.json":"27375794db91d981b22fd7c7af1212d230c30676fdf187a9a261b5342b47c4e1",
    "public-fixtures.zip":"6d8bea917371d901877008abff66f251cac38be5221e817d1ece0f05f125125d",
    "PUBLIC-32-EXACT.zip":"8796fc2b2c88e9c5d8fcff810eb2732f24718d47066928708e778c63ddf2be99",
    "public-32.json":"575b7efb4927e354d5aa3c74abf7ea2ea63dd82d9197ed8454c50486f8fe2558",
}
ORACLE="f8371b513b8e28788035b530d7b80d3d65b85049202f1dedf2ab547030b7a891"
FREEZE="305fa405208a0569b9cb52ef602f562a5b3e5c84a3e5f06e117549b1ae303eb2"


def put(path, obj):
    w.fresh_file(path,w.canonical(obj),0o444)


def load():
    public = ROOT/"public"
    for name,pin in PINS.items():
        w.require(w.sha((public/name).read_bytes())==pin,"public-pin-"+name)
    catalog=json.loads((public/"catalog.json").read_bytes())["cases"]
    register=json.loads((public/"public-32.json").read_bytes())
    w.require(set(catalog)==set(register["rows"])==set(WITNESSES) and register["catalog_sha256"]==PINS["catalog.json"],"population")
    all_cases={}
    with ZipFile(public/"public-fixtures.zip") as suite, ZipFile(public/"PUBLIC-32-EXACT.zip") as answers:
        allowed={"catalog.json"} | {item["member"] for row in catalog.values() for item in row["dds"].values()}
        w.require(len(suite.namelist())==len(allowed)==96 and set(suite.namelist())==allowed,"suite-members")
        w.require(suite.read("catalog.json")==(public/"catalog.json").read_bytes(),"catalog-copy")
        for case in WITNESSES:
            before={}
            for dd,item in catalog[case]["dds"].items():
                w.require(item["member"]==case+"/"+dd+".fb","input-name")
                raw=suite.read(item["member"])
                w.require(w.sha(raw)==item["sha256"] and len(raw)==item["bytes"]==item["records"]*w.WIDTH[dd],"input-join")
                before[dd]=raw
            row=register["rows"][case]
            base=case+"/first/"
            obs_raw=answers.read(base+"observation.json")
            obs=json.loads(obs_raw)
            w.require(row["identical"] and row["invariants_passed"] and obs==row["observation"],"observation-join")
            files={}
            for dd,width in w.WIDTH.items():
                meta=obs["dds"][dd]
                path=base+"after/"+dd+".cp037.fb"
                if meta["present"]:
                    raw=answers.read(path)
                    w.require(w.sha(raw)==meta["cp037_exchange_sha256"] and len(raw)==meta["records"]*width==meta["bytes"],"dd-join")
                    files[dd]=raw
                else:
                    w.require(path not in answers.namelist(),"absent")
                    files[dd]=None
            stdout,stderr=[answers.read(base+k+".bin") for k in ("stdout","stderr")]
            rc=obs["returncode"]
            w.require(w.sha(stdout)==obs["stdout_sha256"] and w.sha(stderr)==obs["stderr_sha256"],"stream-join")
            if case in ("W15","W16"):
                w.require(rc==12 and bool(stderr),"adverse")
            w.require((files["DALYTRAN"] is None)==(case=="W16"),"dalytran-presence")
            all_cases[case]=(before,(files,stdout,stderr,rc),w.sha(obs_raw))
    return all_cases


def describe(raw, width):
    if raw is None:
        return dict(present=False,bytes=None,sha256=None,ordered_records=None)
    return dict(present=True,bytes=len(raw),sha256=w.sha(raw),
                ordered_records=[w.sha(raw[i:i+width]) for i in range(0,len(raw),width)])


def compare(observed,expected):
    files,out,err,rc=observed
    refs,stdout,stderr,exit_code=expected
    dds={}
    differences=[]
    for dd,width in w.WIDTH.items():
        match=files[dd]==refs[dd]
        dds[dd]=dict(observed=describe(files[dd],width),expected=describe(refs[dd],width),match=match)
        if not match:
            differences.append(dd)
    streams={}
    for name,a,b in (("stdout",out,stdout),("stderr",err,stderr)):
        streams[name]=dict(observed_sha256=w.sha(a),expected_sha256=w.sha(b),
                           observed_bytes=len(a),expected_bytes=len(b),match=a==b)
        if a!=b:
            differences.append(name)
    if rc!=exit_code:
        differences.append("returncode")
    return dict(dds=dds,streams=streams,returncode=dict(observed=rc,expected=exit_code),
                differences=differences,exact=not differences)


def record(parent,case,before,observation,reference,observation_pin,build):
    folder=parent/case
    folder.mkdir()
    files,out,err,rc=observation
    for dd,raw in files.items():
        if raw is not None:
            w.fresh_file(folder/(dd+".fb"),raw,0o444)
    for name,raw in (("stdout.bin",out),("stderr.bin",err)):
        w.fresh_file(folder/name,raw,0o444)
    receipt=dict(schema="posttran-public-worker-case/1",arm=build["arm"],witness=case,
                 observation_sha256=observation_pin,build_sha256=w.sha(w.canonical(build)),
                 runtime_image=w.JRE,worker_sha256=build["worker_sha256"],jar_sha256=build["jar_sha256"],
                 input_sha256={dd:w.sha(v) for dd,v in before.items()},oracle=ORACLE,freeze=FREEZE,
                 **compare(observation,reference))
    put(folder/"receipt.json",receipt)
    return receipt


def negative(name,code,action):
    try:
        action()
    except ValueError as exc:
        w.require(str(exc)==code,name)
        return dict(control=name,refusal=code)
    raise ValueError(name+"-accepted")


def qualification(tmp, evidence):
    cases=load()
    w.require(subprocess.check_output(["findmnt","-n","-T",tmp,"-o","FSTYPE"]).strip()==b"tmpfs","scratch-fs")
    w.require(os.statvfs(tmp).f_blocks*os.statvfs(tmp).f_frsize<=256*1024*1024,"scratch-limit")
    w.require(not any(tmp.iterdir()),"fresh-scratch")
    evidence.mkdir(mode=0o700)
    src=(ROOT/"fixtures/positive/Main.java").read_bytes()
    iso=(ROOT/"fixtures/isolation/Main.java").read_bytes()
    controls=[]
    builds={}
    # Synthetic negative-control roots only. No actual held-out store is opened.
    for label in ("heldout","other-arm"):
        (tmp/label).mkdir()
        w.fresh_file(tmp/label/"sentinel",b"public synthetic marker",0o400)
    receipts={}
    for name in ("graph-on","graph-off"):
        arm=w.new_arm(tmp,name)
        out=evidence/name
        out.mkdir()
        positive=w.build(arm,"positive",src)
        builds[name]=positive
        put(out/"BUILD.json",positive)
        w.fresh_file(out/"worker-fixture.jar",w.leaf(arm/"positive"/"sealed.jar"),0o444)
        for case,(before,reference,digest) in cases.items():
            result=w.observe(arm,positive,case,before)
            receipt=record(out,case,before,result,reference,digest,positive)
            w.require(receipt["exact"],"case-mismatch-"+name+"-"+case)
            receipts[name+"/"+case]=w.sha(w.canonical(receipt))
        isolation=w.build(arm,"isolation",iso)
        put(out/"ISOLATION-BUILD.json",isolation)
        for case in ("W01","W02"):
            files,stdout,stderr,rc=w.observe(arm,isolation,case,cases[case][0])
            w.require(rc==0 and stdout==b"PUBLIC-ISOLATION-OK\n" and not stderr
                      and all(v is None for v in files.values()),"isolation")
            controls.append(dict(control="isolated-public-probe",arm=name,witness=case,
                                 build=w.sha(w.canonical(isolation)),stdout_sha256=w.sha(stdout),rc=rc))
    arm=tmp/"graph-on"
    before,reference,digest=cases["W05"]
    controls.append(negative("other-arm-build","arm-or-witness",
                             lambda:w.observe(arm,builds["graph-off"],"W05",before)))
    controls.append(negative("outside-public-population","arm-or-witness",
                             lambda:w.observe(arm,builds["graph-on"],"synthetic-outside",before)))
    controls.append(negative("substituted-input","public-input-join",
                             lambda:w.observe(arm,builds["graph-on"],"W05",dict(before,DALYTRAN=b""))))
    # One independently executed defective fixture reverses two existing records.
    original=b'        finish();'
    w.require(src.count(original)==1,"mutation-site")
    bad=w.build(arm,"mismatch",src.replace(original,b'        Collections.reverse(state.get("TRANFILE"));\n'+original))
    mismatch=evidence/"mismatch"
    mismatch.mkdir()
    put(mismatch/"BUILD.json",bad)
    w.fresh_file(mismatch/"worker-fixture.jar",w.leaf(arm/"mismatch"/"sealed.jar"),0o444)
    record_bad=record(mismatch,"W05",before,w.observe(arm,bad,"W05",before),reference,digest,bad)
    d=record_bad["dds"]["TRANFILE"]
    w.require(record_bad["differences"]==["TRANFILE"] and d["observed"]["bytes"]==d["expected"]["bytes"]
              and len(d["expected"]["ordered_records"])==2
              and d["observed"]["ordered_records"]==list(reversed(d["expected"]["ordered_records"])),"mismatch-control")
    # Isolate comparison boundaries independently of the deliberate JVM mutation.
    files,stdout,stderr,rc=cases["W16"][1]
    for name,altered in (("DALYTRAN",(dict(files,DALYTRAN=b""),stdout,stderr,rc)),
                         ("stdout",(files,stdout+b"\n",stderr,rc)),("stderr",(files,stdout,b"",rc)),
                         ("returncode",(files,stdout,stderr,0))):
        w.require(compare(altered,cases["W16"][1])["differences"]==[name],"boundary-"+name)
        controls.append(dict(control="W16-altered-"+name,detected=True))
    put(evidence/"CONTROLS.json",controls)
    put(evidence/"RESULT.json",dict(schema="posttran-worker-qualification/1",receipts=receipts,
        per_arm={"graph-on":16,"graph-off":16},controls_sha256=w.sha(w.canonical(controls)),
        mismatch_receipt_sha256=w.sha(w.canonical(record_bad)),public_inputs=PINS,freeze=FREEZE,
        oracle=ORACLE,commit=os.environ["GITHUB_SHA"],run=os.environ["GITHUB_RUN_ID"],
        attempt=os.environ["GITHUB_RUN_ATTEMPT"],spend_microdollars=0))
    print("PUBLIC WORKER 16/16 EACH ARM; REORDER, ADVERSE AND ISOLATION CONTROLS PASSED")


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("scratch",type=Path)
    parser.add_argument("evidence",type=Path)
    args=parser.parse_args()
    qualification(args.scratch.resolve(),args.evidence.resolve())
