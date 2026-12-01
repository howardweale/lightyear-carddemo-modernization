"""CI-only engineering capture for the 16 fixed public STEP15 fixtures."""
import json
from hashlib import sha256
from pathlib import Path
import shutil
import subprocess
import tempfile
from zipfile import ZipFile

from lightyear_mainframe import legacy_twin as twin
from lightyear_mainframe import posttran_invariants as invariants

OUTPUT = Path("/output")
KIT = Path("/kit")
CATALOG = "27375794db91d981b22fd7c7af1212d230c30676fdf187a9a261b5342b47c4e1"
OLD_BUILD = "5877ef45221d4bf46088131c71009290f4d240cc4522d936a7bcfec45be479e4"
SOURCE = "708f3cadc555acab63f11e2f3238f5372ac7180e6b01197bf960d96bf0d2e83f"
FAULT = "554-rewrite-error"
CLOCK = "2022-07-18-00.00.00.000000"

def digest(data):
    return sha256(data).hexdigest()

def note(name, obj):
    path = OUTPUT / name
    path.write_text(json.dumps(obj, indent=2, sort_keys=True) + "\n")
    return digest(path.read_bytes())

def require(value, code):
    if not value:
        raise RuntimeError(code)

def build_and_join():
    previous = (KIT / "previous.json").read_bytes()
    require(digest(previous) == OLD_BUILD, "prior-build-pin")
    identities = json.loads(previous)["binaries"]
    root = OUTPUT / "build"
    twin.build(root, jobs={"POSTTRAN"})
    receipt = twin.verify_build(root)
    bin_paths = sorted(k for k in receipt["files"] if "/bin/" in k)
    expected = sorted(k[6:] for k in identities if k.startswith("ascii/POSTTRAN/bin/"))
    require(len(expected) == 5 and expected == bin_paths, "incomplete-binary-set")
    for k in bin_paths:
        require(receipt["files"][k] == identities["ascii/"+k], "historical-binary-mismatch:"+k)
    require(digest((root/"POSTTRAN/CBTRN02C.cbl").read_bytes()) == SOURCE, "original-source")
    deps={}
    for k in bin_paths:
        deps[k]={}
        output=subprocess.check_output(["ldd",str(root/k)],text=True)
        for line in output.splitlines():
            paths=[Path(term) for term in line.split() if term.startswith("/")]
            for path in paths:
                deps[k][path.name] = digest(path.read_bytes())
    packages = subprocess.check_output(["dpkg-query","-W","-f=${binary:Package}\t${Version}\n"],text=True)
    note("build-closure.json",dict(prior_receipt=OLD_BUILD,prior_run=46198086322,prior_artifact=15285040052,
         new_build_receipt=digest((root/"build-receipt.json").read_bytes()), packages=packages.splitlines(),
         binary_sha256={k:receipt["files"][k] for k in bin_paths}, shared_library_sha256=deps,
         compiler=receipt["host"]["compiler"], flags=receipt["flags"], source_sha256=SOURCE,
         independent_operator_comparison="open", private_authority=False))
    return root

def read_catalog(archive):
    raw=archive.read("catalog.json")
    require(digest(raw)==CATALOG,"catalog-pin")
    cases=json.loads(raw)["cases"]
    require(sorted(cases)==[f"W{i:02}" for i in range(1,17)],"case-ids")
    all_members=["catalog.json"]
    for name, row in cases.items():
        dds=row["dds"]
        absent=["DALYTRAN"] if name=="W16" else []
        require(set(dds)==set(twin.FILES["POSTTRAN"])-set(absent) and row["absent_dds"]==absent,"allocation")
        for dd, meta in dds.items():
            data=archive.read(meta["member"])
            width,key=twin.FILES["POSTTRAN"][dd]
            require(meta["member"]==name+"/"+dd+".fb" and meta["lrecl"]==width and meta["key_length"]==key,
                    "dd-descriptor")
            require(len(data)==meta["bytes"]==meta["records"]*width and digest(data)==meta["sha256"],"input-pin")
            all_members.append(meta["member"])
    require(len(all_members)==96 and sorted(all_members)==sorted(archive.namelist()),"archive-members")
    return cases

def capture(root, case, archive, destination):
    bindir=root/"POSTTRAN/bin"
    active=Path(tempfile.mkdtemp(prefix="step15-"))
    try:
        files=active/"files"
        files.mkdir()
        destination.mkdir(parents=True)
        after=destination/"after"
        after.mkdir()
        logs=active/"logs"
        logs.mkdir()
        env=twin.runtime_clock("POSTTRAN",dict(candidate_timestamp=CLOCK))
        before={}
        for dd,(width,key) in twin.FILES["POSTTRAN"].items():
            physical=files/dd
            # Always the same relative program path, even on a missing allocation.
            env["DD_"+dd]="files/"+dd
            meta=case["dds"].get(dd)
            if meta is None: continue
            raw=archive.read(meta["member"])
            ascii_bytes=raw.decode("cp037").encode("ascii")
            require(ascii_bytes.decode("ascii").encode("cp037")==raw,"non-bijective-input")
            before[dd]=twin.frame(ascii_bytes,width)
            flat=active/("before-"+dd)
            flat.write_bytes(ascii_bytes)
            if key: twin.execute([bindir/dd,"load",flat,physical],active,logs/("load-"+dd))
            else: physical.write_bytes(ascii_bytes)
        if not case["absent_dds"]: invariants.require_collation_independent(before)
        proc=twin.execute([bindir/"twin"],active,logs/"program",extra_env=env,allowed=(0,4,12))
        (destination/"stdout.bin").write_bytes(proc.stdout)
        (destination/"stderr.bin").write_bytes(proc.stderr)
        outputs={}
        framed={}
        for dd,(width,key) in twin.FILES["POSTTRAN"].items():
            physical=files/dd
            if not physical.exists():
                require(dd in case["absent_dds"],"lost-dd:"+dd)
                outputs[dd]={"present":False}
                continue
            flat=after/(dd+".ascii.fb")
            if key: twin.execute([bindir/dd,"dump",flat,physical],active,logs/("dump-"+dd))
            else: shutil.copyfile(physical,flat)
            raw=flat.read_bytes()
            require(len(raw)%width==0,"output-length:"+dd)
            framed[dd]=twin.frame(raw,width)
            native=raw.decode("ascii").encode("cp037")
            require(native.decode("cp037").encode("ascii")==raw,"non-bijective-output")
            (after/(dd+".cp037.fb")).write_bytes(native)
            outputs[dd]=dict(present=True,records=len(raw)//width,bytes=len(raw),
                             ascii_sha256=digest(raw),cp037_exchange_sha256=digest(native))
        observation=dict(returncode=proc.returncode,stdout_sha256=digest(proc.stdout),
                         stderr_sha256=digest(proc.stderr),dds=outputs)
        (destination/"observation.json").write_text(json.dumps(observation,sort_keys=True)+"\n")
        return observation, before, framed
    finally:
        shutil.rmtree(active)

def same_bytes(a,b):
    files=sorted(p.relative_to(a) for p in a.rglob("*") if p.is_file())
    require(files==sorted(p.relative_to(b) for p in b.rglob("*") if p.is_file()),"repeat-member-list")
    for name in files: require((a/name).read_bytes()==(b/name).read_bytes(),"repeat-bytes:"+str(name))

def sample(case_id, row, archive,root):
    base=OUTPUT/"observations"/case_id
    first,before,after=capture(root,row,archive,base/"first")
    capture(root,row,archive,base/"second")
    same_bytes(base/"first",base/"second")
    if case_id=="W16":
        require(first["returncode"]==12 and b"ERROR OPENING DALYTRAN" in (base/"first/stdout.bin").read_bytes(),"W16-discriminator")
        checks={"kind":"intentional-missing-DD","missing":"DALYTRAN","passed":True}
    else:
        checks=invariants.check(before,after,timestamp=CLOCK,returncode=first["returncode"])
    (base/"invariants.json").write_text(json.dumps(checks,indent=2,sort_keys=True)+"\n")
    return dict(observation=first,identical=True,invariants_passed=checks["passed"])

def fault_probe(archive,cases):
    root=OUTPUT/"fault-build"
    twin.build(root,jobs={"POSTTRAN"},fault=FAULT)
    twin.verify_build(root)
    out=OUTPUT/"kf005"
    first,before,after=capture(root,cases["W02"],archive,out)
    stdout=(out/"stdout.bin").read_bytes()
    base=OUTPUT/"observations/W02/first/after"
    observed={"reason_109":b"LYF-REASON=0109" in stdout,
              "fault_site":b"LYF|554-rewrite-error|23" in stdout,
              "account_unchanged":before["ACCTFILE"]==after["ACCTFILE"],
              "category_same_as_control":(out/"after/TCATBALF.ascii.fb").read_bytes()==(base/"TCATBALF.ascii.fb").read_bytes() and before["TCATBALF"]!=after["TCATBALF"],
              "transaction_same_as_control":(out/"after/TRANFILE.ascii.fb").read_bytes()==(base/"TRANFILE.ascii.fb").read_bytes() and first["dds"]["TRANFILE"]["records"]==1,
              "reject_empty":after["DALYREJS"]==b"","returned_zero":first["returncode"]==0,
              "no_abend":b"TWIN-CEE3ABD" not in (out/"stderr.bin").read_bytes()}
    note("kf005-observation.json",dict(injected=True, branch=FAULT, checks=observed,
                                      native_fault_proven=False,candidate_fault_proven=False))
    require(all(observed.values()),"KF005-disposition")
    
def main():
    root=build_and_join()
    with ZipFile(KIT/"public-fixtures.zip") as archive:
        cases=read_catalog(archive)
        rows={key:sample(key,row,archive,root) for key,row in sorted(cases.items())}
        note("public-32.json",dict(catalog_sha256=CATALOG,clock=CLOCK,rows=rows,
             all_repeats_equal=True,count=32,oracle_credit=False))
        fault_probe(archive,cases)
    require(all(r["invariants_passed"] for r in rows.values()),"independent-invariant-disagreement")
    print("16 witnesses, 32 byte-identical paired observations; synthetic KF-005 checked",flush=True)

if __name__=="__main__":
    main()
