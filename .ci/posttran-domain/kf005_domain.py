"""Public review boundary for POSTTRAN STEP15. No sealed data, authority or execution."""
import argparse
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
DOMAIN = "f9272e013b0c3d792bf371f3675abd53fef583f87c134e472f8b37dfe78ac992"
POLICIES = {
    "public": "ac7f0716f501ff1a5636204612b9a8345ed6e7081f43ad5c9798bd20d18cf43e",
    "heldout": "d016ca378ff9eeeac08a781e81c4a33377a64dcc088e8061d48961de8905aea4",
}
NAMES = {"public":"PUBLIC-GENERATOR-POLICY.json", "heldout":"HELDOUT-GENERATOR-POLICY.json"}
PUBLIC_CATALOG = "27375794db91d981b22fd7c7af1212d230c30676fdf187a9a261b5342b47c4e1"
PUBLIC_ZIP = "6d8bea917371d901877008abff66f251cac38be5221e817d1ece0f05f125125d"
PUBLIC_REQUEST = {"schema":"posttran-case-construction/1", "phase":"before-open",
                  "store":"fresh-exclusive-writable-stable-index",
                  "input_operations":["construct-before-images","omit-DALYTRAN-before-OPEN"],
                  "runtime_interventions":[], "outcome_filter":None}

def sha(raw):
    return hashlib.sha256(raw).hexdigest()

def require(value, code):
    if not value:
        raise ValueError(code)

def json_bytes(value):
    return (json.dumps(value,sort_keys=True,separators=(",",":"),allow_nan=False)+"\n").encode()

def parse(raw):
    def unique(pairs):
        row={}
        for key,value in pairs:
            require(key not in row, "duplicate-field")
            row[key]=value
        return row
    value=json.loads(raw,object_pairs_hook=unique)
    require(type(value) is dict,"object-required")
    return value

def read_object(path):
    return parse(Path(path).read_bytes())

def reviewed_plan(path,scope):
    require(scope in POLICIES,"scope")
    require(sha((HERE/"DOMAIN-POLICY.json").read_bytes())==DOMAIN,"domain-pin")
    raw=Path(path).read_bytes()
    row=parse(raw)
    require(row.get("scope")==scope,"generator-scope")
    require(row.get("domain_policy_sha256")==DOMAIN,"generator-domain")
    require(row.get("permitted_runtime_interventions")==[],"runtime-intervention")
    require(row.get("use_outcome_to_resample") is False,"resampling")
    require(sha(raw)==POLICIES[scope],"generator-policy-pin")
    return row,sha(raw)

def validate_case_plan(row, *, scope="public"):
    require(scope in POLICIES,"scope")
    require(type(row) is dict and row.keys()==PUBLIC_REQUEST.keys(),"case-plan-fields")
    require(row["runtime_interventions"]==[],"runtime-intervention")
    require(row["outcome_filter"] is None,"outcome-filter")
    # Only positive, pre-OPEN data construction operations can be described.
    # A hidden producer may decline to omit a DD. Public generation includes W16.
    allowed=[PUBLIC_REQUEST]
    if scope=="heldout":
        allowed.append(dict(PUBLIC_REQUEST,input_operations=["construct-before-images"]))
    require(any(json_bytes(row)==json_bytes(x) for x in allowed),"case-plan-domain")

def public_admission(stage,plan,plan_digest):
    reviewed,pinned=reviewed_plan(HERE/NAMES["public"],"public")
    require(plan_digest==pinned and json_bytes(reviewed)==json_bytes(plan),"generator-policy-pin")
    require(sha((HERE/"make_public_fixtures.py").read_bytes())==plan["generator_sha256"],"public-generator-pin")
    raw=(stage/"catalog.json").read_bytes()
    require(sha(raw)==PUBLIC_CATALOG==plan["catalog_sha256"],"catalog-pin")
    catalog=parse(raw)["cases"]
    require(list(sorted(catalog))==[f"W{i:02}" for i in range(1,17)],"public-ids")
    archive=stage/"public-fixtures.zip"
    with ZipFile(archive) as z:
        members=["catalog.json"]
        require(z.read("catalog.json")==raw,"embedded-catalog")
        for ident,case in catalog.items():
            require(case["absent_dds"]==(["DALYTRAN"] if ident=="W16" else []),"dd-allocation")
            for dd,meta in case["dds"].items():
                name=f"{ident}/{dd}.fb"
                require(meta["member"]==name,"member")
                payload=z.read(name)
                require(len(payload)==meta["bytes"] and sha(payload)==meta["sha256"],"dd-join")
                members.append(name)
        require(sorted(members)==sorted(z.namelist()) and len(members)==96,"inventory")
    # ZIP compressors may differ across OS releases. The closed, pinned catalog and
    # exact member bytes carry the logical fixture identity. Bind this carrier too.
    return {"schema":"posttran-public-fixture-admission/1","scope":"public-input-bytes-only",
            "domain_policy_sha256":DOMAIN,"generator_policy_sha256":pinned,
            "generator_sha256":plan["generator_sha256"],"case_plan_sha256":sha(json_bytes(PUBLIC_REQUEST)),
            "catalog_sha256":PUBLIC_CATALOG,"carrier_sha256":sha(archive.read_bytes()),
            "original_carrier_sha256":PUBLIC_ZIP,"data_members":95,"case_count":16,
            "run_authority":False}

def verify_public(stage):
    plan,pin=reviewed_plan(HERE/NAMES["public"],"public")
    expected=public_admission(stage,plan,pin)
    require((stage/"PUBLIC-ADMISSION.json").read_bytes()==json_bytes(expected),"admission-bytes")
    return expected

def heldout_contract(plan_path,case_plan):
    plan,pin=reviewed_plan(plan_path,"heldout")
    validate_case_plan(case_plan,scope="heldout")
    require(plan["generator_sha256"] is None,"unreviewed-generator")
    return {"schema":"posttran-heldout-domain-contract/1","scope":"policy-review-only",
            "domain_policy_sha256":DOMAIN,"generator_policy_sha256":pin,
            "case_plan_sha256":sha(json_bytes(case_plan)),"generator_sha256":None,
            "status":"PENDING_FROZEN_PRODUCER","run_authority":False}

def evaluation_disposition(observed):
    # This is the required interface for later, separately reviewed runtime integration.
    # A missing event/receipt cannot satisfy an observation requirement.
    outcomes={"ordinary_io":"compare-all-channels",
              "candidate_account_rewrite_invalid_key":"compare-all-channels",
              "reference_account_rewrite_invalid_key":"stop-preserve-review",
              "unknown":"stop-preserve-review"}
    require(isinstance(observed,str) and observed in outcomes,"observation-category")
    return outcomes[observed]

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    commands=parser.add_subparsers(dest="command",required=True)
    verify=commands.add_parser("verify-public")
    verify.add_argument("stage",type=Path)
    held=commands.add_parser("review-heldout-contract")
    held.add_argument("case_plan",type=Path)
    args=parser.parse_args()
    if args.command=="verify-public":
        record=verify_public(args.stage)
    else:
        record=heldout_contract(HERE/NAMES["heldout"],read_object(args.case_plan))
    print(json_bytes(record).decode(),end="")

if __name__=="__main__":
    main()
