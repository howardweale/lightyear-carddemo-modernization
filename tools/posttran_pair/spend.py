"""Bind one phase of one sealed Tower plan to both nontransferable public arms."""
from lightyear_control_tower.decisions import digest
from lightyear_factory.tower_authority import configured_authority
from tools.posttran_pair.protocol import CAPS, FREEZE, FUNDING, HEX, publication_order, require

SNAPSHOT = "gpt-5.4-2026-03-05"


def pair_plan(pair_id, asset, publication, client):
    require(HEX.fullmatch(pair_id) and HEX.fullmatch(client), "pair-source")
    require(set(publication) == {"release_id","asset_id","sha256","effective_at"} and
            all(type(publication[k]) is int and publication[k] > 0 for k in ("release_id","asset_id")),
            "real-publication")
    from datetime import datetime
    require(datetime.fromisoformat(publication["effective_at"].replace("Z","+00:00")).tzinfo is not None,
            "publication-time")
    order = publication_order(asset, publication["sha256"])
    body = {"schema":"posttran-pair-spend-plan/1","pair":pair_id,"funding_sha256":FUNDING,
            "freeze_sha256":FREEZE,"publication":publication,"order":list(order),"model":SNAPSHOT,
            "client":client,"transport":"openai-direct-flex","input_count_calls":24,"model_calls":24,
            "arm_window_seconds":17520,"max_output_tokens_per_slot":32000,"retries":0,
            "role_input_caps":list(CAPS),"nontransferable_micro_usd":{"graph-on":37664000,"graph-off":37664000},
            "pair_cap_micro_usd":75340000,"phases":{"1":{"model_calls":24,"input_tokens":4*sum(CAPS),
            "output_tokens":24*32000,"hours":2*17520/3600,"api_equivalent_hard_cap_usd":75.34}}}
    return {**body,"content_sha256":digest(body)}


def details(plan):
    phase = plan["phases"]["1"]
    return dict(plan_sha256=plan["content_sha256"],client=plan["client"],transport=plan["transport"],
                model=plan["model"],calls=phase["model_calls"],input_tokens=phase["input_tokens"],
                output_tokens=phase["output_tokens"],hours=phase["hours"],
                dollar_cap=phase["api_equivalent_hard_cap_usd"],phase=1)


def authenticate(expected_plan, expected_contract, proof, *, authority_required, authority_loader=None):
    authority = (authority_loader or configured_authority)()
    require(type(authority_required) is bool and (authority is not None or not authority_required),
            "governing-authority-missing")
    if authority is None:
        require(proof is None, "unconfigured-proof")
        return None
    require(isinstance(proof,dict) and proof.get("schema") == "tower-decision-proof/1" and
            expected_contract["kind"] == "model-spend-approval" and expected_contract["program"] == "POSTTRAN"
            and expected_contract["details"] == details(expected_plan), "pair-spend-proof")
    authority.spend(expected_plan, proof, expected_contract, phase=1)
    from lightyear_control_tower.beacon_entitlement import refuse_beacon_authority
    refuse_beacon_authority(proof["journal"]["events"], expected_plan["funding_sha256"])
    from datetime import date, datetime, timezone
    event_id = proof["decision_sha256"]
    events = [event for event in proof["journal"]["events"] if event["content_sha256"] == event_id]
    require(len(events) == 1, "spend-event")
    deadline = events[0]["payload"].get("review_after")
    require(isinstance(deadline, str) and datetime.now(timezone.utc).date() < date.fromisoformat(deadline),
            "spend-review-due")
    return event_id
