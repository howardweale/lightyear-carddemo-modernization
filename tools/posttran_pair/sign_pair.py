"""Operator-only single foreground session on the governing Tower workstation.

HTTP-body preservation follows the raw arrayBuffer exporter EA1551B2. The only
permitted connection is the existing Tower at literal IPv4 loopback port 8769.
"""
import base64
import getpass
import http.client
import json
import os
from pathlib import Path
import sys
import uuid
import warnings
from lightyear_control_tower.decisions import digest
from tools.factory_install.journal_head import verified_head
from tools.posttran_pair.protocol import HEX, canonical, require, sha
from tools.posttran_pair.spend import details, pair_plan

ROOT = Path.cwd()


def api(path, token="", body=None):
    conn = http.client.HTTPConnection("127.0.0.1",8769,timeout=20)
    headers = {"Origin":"http://127.0.0.1:8769","Content-Type":"application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    try:
        conn.request("GET" if body is None else "POST", "/api/tower/"+path,
                     body=None if body is None else canonical(body), headers=headers)
        reply = conn.getresponse()
        require(reply.status == 200 and reply.getheader("Content-Type","").startswith("application/json"),
                "local-tower-response")
        raw = reply.read(96*1024*1024+1)
        require(len(raw) <= 96*1024*1024, "proof-size")
        return raw
    finally:
        conn.close()


def sign(control):
    # Paths below are supplied only by an independently reviewed operator-owned control file.
    contract = json.loads((ROOT/"CONTRACT.json").read_bytes())
    ident = digest(contract)
    require(ident == control["contract_digest"] and contract["kind"] == "model-spend-approval" and
            contract["program"] == "POSTTRAN", "reviewed-contract")
    plan = pair_plan(control["pair"],(ROOT/"COMMITMENT.json").read_bytes(),control["publication"],control["client"])
    require(contract["details"] == details(plan), "pair-plan")
    item_id = "factory-" + ident
    target = ROOT/"PAIR-SPEND.proof.json"
    require(not os.path.lexists(target) and not os.path.lexists(ROOT/"BACKFILL.proof.json") and not os.path.lexists(ROOT/"DECISION-ATTEMPT.json"), "fresh-signing")
    from lightyear_factory.tower_authority import configured_authority
    trust = configured_authority()
    key = Path(control["public_key"])
    tower = Path(control["factory_root"])
    require(trust is not None and key.read_bytes() == trust.public_key and
            verified_head(tower,key) == trust.head, "initial-authority")
    with warnings.catch_warnings():
        warnings.simplefilter("error",getpass.GetPassWarning)
        login = json.loads(api("session",body={"credential":getpass.getpass("Tower credential (hidden): ")}))
    token = login["token"]
    try:
        require(login["actor"]["id"] == "howard" and login["actor"]["kind"] == "human" and
                "campaign-authorizer" in login["roles"], "signing-role")
        require(json.loads(api("posttran-close-capability",token)) ==
                {"schema":"posttran-spend-closed-export/1"}, "closed-export-unavailable")
        if control["mode"] == "export-existing":
            item = json.loads(api("item?id="+item_id,token))
            event = control["decision_sha256"]
            require(item["bound"] == {"contract":ident,"request":control["request_sha256"]} and
                    item["latest_decision"]["content_sha256"] == event and HEX.fullmatch(event),
                    "existing-spend-decision")
            print("EXPORT EXISTING PAIR DECISION",event,"PLAN",plan["content_sha256"])
            require(input("Reviewer export-control digest, first 16 hex: ") ==
                    sha((ROOT/"SIGNING-CONTROL.json").read_bytes())[:16], "confirmation")
        else:
            require(control["mode"] == "sign-once","mode")
            item = json.loads(api("review",token,{"id":item_id}))
            require(item["bound"] == {"contract":ident, "request":control["request_sha256"]} and item["kind"] == contract["kind"] and
                    item["latest_decision"] is None, "unsigned-request")
            request = dict(item_id=item_id,request_id=str(uuid.uuid4()),outcome="approve",bound=item["bound"],
                           previous_decision_sha256=None,reason=control["reason"],review_after=control["review_after"])
            decision = {"action":"sign-pair-spend","contract":ident,"plan":plan["content_sha256"],
                        "reason":control["reason"],"outcome":"approve","review_after":control["review_after"],
                        "request_sha256":control["request_sha256"]}
            approval = sha(canonical(decision))
            print("PAIR",control["pair"],"ORDER",*plan["order"],"ASSET",control["publication"]["sha256"])
            print("ARM HOLDS 37664000 EACH; PAIR CEILING 75340000 micro-USD")
            print("REASON",control["reason"],"REVIEW AFTER",control["review_after"])
            print("SIGNING DECISION",approval,flush=True)
            require(input("Reviewer digest, first 16 hex: ") == approval[:16], "confirmation")
            # Persist attempt before POST. A timeout may have recorded the decision. Never resend.
            with (ROOT/"DECISION-ATTEMPT.json").open("xb") as f:
                f.write(canonical({"request_id":request["request_id"],"decision_sha256":approval}))
                f.flush()
                os.fsync(f.fileno())
            event = json.loads(api("decide",token,request))["content_sha256"]
            require(HEX.fullmatch(event),"decision-event")
        # Session closure advances the journal. Export at that new head in the same transaction.
        # Only the server's original UTF-8 proof bytes may be persisted; decoding JSON is for checks.
        backfill_id = control["backfill_decision_sha256"]
        require(HEX.fullmatch(backfill_id), "backfill-id")
        closing_token, token = token, None
        closed = json.loads(api("close-posttran-proof",closing_token,{"spend":event,"backfill":backfill_id}))
        require(set(closed) == {"spend","backfill"}, "proof-pair")
        head = verified_head(tower,key)
        from lightyear_factory.tower_authority import FactoryAuthority
        raw = base64.b64decode(closed["spend"],validate=True)
        prior = base64.b64decode(closed["backfill"],validate=True)
        backfill = json.loads(prior)
        require(backfill["decision_sha256"] == backfill_id, "backfill-join")
        backfill_contract = json.loads((ROOT/"BACKFILL-CONTRACT.json").read_bytes())
        require(digest(backfill_contract) == control["backfill_contract_digest"], "backfill-contract")
        verifier = FactoryAuthority(trust.public_key, head, backfill, backfill_contract,
                                    evidence_root=trust.evidence_root)
        proof = json.loads(raw)
        require(proof["decision_sha256"] == event, "proof-join")
        verifier.spend(plan, proof, contract, phase=1)
        for file, data in ((target,raw),(ROOT/"BACKFILL.proof.json",prior)):
            with file.open("xb") as f:
                f.write(data)
                f.flush()
                os.fsync(f.fileno())
            require(file.read_bytes() == data, "export-readback")
        require(verified_head(tower,key) == head, "head-advanced")
        print("PAIR SPEND SIGNED",event,"RAW PROOF",sha(raw),"BACKFILL",sha(prior),"CLOSED HEAD",head)
    finally:
        if token is not None:
            api("logout",token,{})


def main():
    require(len(sys.argv) == 2, "operator-control-pin")
    control_bytes = (ROOT/"SIGNING-CONTROL.json").read_bytes()
    require(sha(control_bytes) == sys.argv[1], "operator-control-pin")
    sign(json.loads(control_bytes))


if __name__ == "__main__":
    from tools.posttran_pair.cli import command
    from tools.posttran_pair.launcher_codes import LAUNCHER_CODES
    sys.exit(command("PAIR-SIGNING-REFUSED", main, LAUNCHER_CODES))
