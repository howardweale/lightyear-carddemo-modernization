"""Materialize static public fixture data. No target, simulator or compiler is invoked."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
import json
import argparse
import tempfile
import os
from kf005_domain import reviewed_plan, validate_case_plan, public_admission, json_bytes

HERE = Path(__file__).resolve().parent
WIDTHS = {"ACCTFILE":300, "DALYTRAN":350, "DALYREJS":430, "TCATBALF":50, "TRANFILE":350, "XREFFILE":50}
KEYS = {"ACCTFILE":11, "TCATBALF":17, "TRANFILE":16, "XREFFILE":16}
CARD = "4000000000000001"
ACCOUNT = "00000000001"
DATE = "2022-06-10"
CLOCK = "2022-07-18-00.00.00.000000"
TITLES = ("empty batch","clean posting","new category","existing category","repeated category",
          "positive and negative","missing card","missing account","equal limit","one cent over",
          "equal expiry","expired","expired and over","reject then valid","duplicate ID","OPEN failure")

def signed(cents, width):
    digits = str(abs(cents)).zfill(width)
    overpunch = "}JKLMNOPQR" if cents < 0 else "{ABCDEFGHI"
    return digits[:-1] + overpunch[int(digits[-1])]

def transaction(number=1, cents=100, card=CARD):
    return "".join((str(number).zfill(16),"01","0001","PUBLIC".ljust(10),"POSTTRAN PUBLIC WITNESS".ljust(100),
                    signed(cents,11),"000000001","WITNESS".ljust(50),"CITY".ljust(50),"00000".ljust(10),
                    card, DATE+"-12.00.00.000000"," "*26," "*20))

def account(expiry):
    return "".join((ACCOUNT,"Y",signed(1000,12),signed(100000,12),signed(100000,12),
                    "2020-01-01",expiry,"2022-01-01",signed(0,12),signed(0,12),"00000".ljust(10),
                    "PUBLIC".ljust(10)," "*178))

def images(i):
    expiry = DATE if i == 11 else "2022-06-09" if i in (12,13) else "2030-01-01"
    amount = 100000 if i == 9 else 100001 if i in (10,13) else 100
    rows = [transaction(cents=amount)]
    if i == 1: rows = []
    if i == 5: rows += [transaction(2,200)]
    if i == 6: rows += [transaction(2,-100)]
    if i in (7,14): rows = [transaction(card="4999999999999999")]
    if i == 14: rows += [transaction(2)]
    if i == 15: rows *= 2
    datasets = dict(ACCTFILE=[] if i==8 else [account(expiry)], DALYTRAN=rows, DALYREJS=[], TRANFILE=[],
                    TCATBALF=[] if i in (2,3,5) else [ACCOUNT+"01"+"0001"+signed(1050,11)+" "*22],
                    XREFFILE=[CARD+"000000001"+ACCOUNT+" "*14])
    if i == 3: datasets["DALYTRAN"]=[transaction(cents=315)]
    if i == 16: del datasets["DALYTRAN"]
    return datasets

def write_member(z, name, raw):
    entry=ZipInfo(name,(1980,1,1,0,0,0))
    entry.create_system=0  # retain the original Windows ZIP representation
    entry.compress_type=ZIP_DEFLATED
    entry.external_attr=0o100444 << 16
    z.writestr(entry,raw)

def materialize(stage):
    catalog={"schema":"posttran-16-public-fb/1","job":"POSTTRAN","step":"STEP15","program":"CBTRN02C",
             "encoding":"cp037","framing":"concatenated FB logical records, no delimiters","clock":CLOCK,"cases":{}}
    with ZipFile(stage/"public-fixtures.zip","x") as z:
        for i,label in enumerate(TITLES,1):
            ident=f"W{i:02}"
            row={"witness":label,"dds":{}}
            for dd,records in sorted(images(i).items()):
                width=WIDTHS[dd]
                if any(len(record)!=width for record in records): raise ValueError((ident,dd,"width"))
                raw="".join(records).encode("cp037")
                name=f"{ident}/{dd}.fb"
                write_member(z,name,raw)
                row["dds"][dd]={"member":name,"bytes":len(raw),"records":len(records),"lrecl":width,
                                "key_offset":0 if dd in KEYS else None,"key_length":KEYS.get(dd,0),
                                "sha256":sha256(raw).hexdigest()}
            row["absent_dds"]=["DALYTRAN"] if i==16 else []
            catalog["cases"][ident]=row
        raw=(json.dumps(catalog,sort_keys=True,indent=2)+"\n").encode()
        write_member(z,"catalog.json",raw)
        (stage/"catalog.json").write_bytes(raw)

def make(output, plan_path, case_plan):
    # Reject unsupported fault requests before claiming the output directory.
    plan, plan_digest = reviewed_plan(plan_path, "public")
    validate_case_plan(case_plan)
    if sha256(Path(__file__).read_bytes()).hexdigest() != plan["generator_sha256"]:
        raise ValueError("public-generator-pin")
    output = Path(output)
    if output.exists():
        raise ValueError("output-exists")
    with tempfile.TemporaryDirectory(dir=output.parent) as temporary:
        stage=Path(temporary)
        materialize(stage)
        record=public_admission(stage, plan, plan_digest)
        (stage/"PUBLIC-ADMISSION.json").write_bytes(json_bytes(record))
        output.mkdir(mode=0o700)
        for member in ("catalog.json","public-fixtures.zip","PUBLIC-ADMISSION.json"):
            # The receipt moves last. A partial copy has no admission authority.
            os.replace(stage/member,output/member)
    return record

if __name__=="__main__":
    from kf005_domain import read_object
    parser=argparse.ArgumentParser()
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--generator-policy", required=True, type=Path)
    parser.add_argument("--case-plan", required=True, type=Path)
    args=parser.parse_args()
    make(args.output,args.generator_policy,read_object(args.case_plan))
