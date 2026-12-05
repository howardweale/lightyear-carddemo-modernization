"""Canonical signed pair mandate and automatic Tower freeze, schema version two."""
from .schema import (
    FREEZE_V2, FREEZE_V3, FUNDING, PIN_FIELDS, PLAN_V2, PLAN_V3, canonical, decode, digest, fields,
    freeze_arms, integer, pair_key, pin, require, validate_chain,
)

TASK_FREEZE = "305fa405208a0569b9cb52ef602f562a5b3e5c84a3e5f06e117549b1ae303eb2"
SPEND = {
    "combined_cap_micro_usd": 75340000,
    "arm_holds_micro_usd": {"graph-on": 37664000, "graph-off": 37664000},
    "provider": "openai-direct", "model": "gpt-5.4-2026-03-05", "tier": "flex",
    "slot_limits": {"planner": 1, "builder": 1, "analysis": 5, "repair": 5},
    "output_tokens_per_slot": 32000, "window_seconds_per_arm": 17520,
    "count_calls_per_arm": 12, "generation_calls_per_arm": 12, "provider_retries": 0,
}
ACTIONS = ["publish-commitment", "verify-public-proofs", "reserve-and-launch-pair",
           "publish-tower-freeze", "reveal-score", "publish-digest-only-result"]
DISPATCH = ("concurrent", "fixed-alternation-on-off")


def mandate(raw):
    obj = decode(raw)
    dynamic = isinstance(obj, dict) and obj.get("schema") == PLAN_V3
    round_field = "round_rule" if dynamic else "reveal_round"
    fields(obj, ("schema", "funding", "pair", "pins", "venue_id", "chain",
                 "launch_not_before", "launch_before", "freeze_before", round_field,
                 "dispatch", "spend", "actions", "case_count", "disclosure", "seed_rule"))
    require(obj["schema"] in (PLAN_V2, PLAN_V3) and obj["funding"] == FUNDING
            and obj["pair"] == pair_key(FUNDING), "entitlement")
    require(canonical(obj["spend"]) == canonical(SPEND), "spend-policy")
    require(obj["actions"] == ACTIONS and obj["dispatch"] in DISPATCH, "execution-policy")
    require(type(obj["case_count"]) is int and obj["case_count"] == 64
            and obj["disclosure"] == "digest-only"
            and obj["seed_rule"] == "POSTTRAN-BEACON-SEED-v1", "plan-policy")
    fields(obj["pins"], (*PIN_FIELDS, "protocol", "venue_policy", "tower_authority", "result_policy"))
    for value in obj["pins"].values():
        pin(value)
    require(obj["pins"]["task_freeze"] == TASK_FREEZE, "task-freeze")
    validate_chain(obj["chain"])
    for name in ("venue_id", "launch_not_before", "launch_before", "freeze_before"):
        integer(obj[name])
    chain = obj["chain"]
    if dynamic:
        require(obj["round_rule"] == "first-round-at-or-after-verified-freeze-genTime-plus-1800s/v1",
                "dynamic-round-rule")
    else:
        integer(obj["reveal_round"])
        reveal_time = chain["genesis"] + (obj["reveal_round"] - 1) * chain["period"]
        first_round_time = obj["freeze_before"] + 1800
        require(first_round_time <= reveal_time < first_round_time + chain["period"], "pair-schedule")
    require(chain["genesis"] <= obj["launch_not_before"] < obj["launch_before"]
            and obj["freeze_before"] >= obj["launch_before"] + 17520 + 1800, "pair-schedule")
    return obj, obj["launch_not_before"]


def tower_freeze(raw, registered):
    plan, _ = mandate(registered)
    obj = decode(raw)
    dynamic = plan["schema"] == PLAN_V3
    extra = ("terminal_utc_second",) if dynamic else ()
    fields(obj, ("schema", "funding", "pair", "commitment_sha256", "tower_closure",
                 "spend_proof", "dispatch", "closure_proofs", "arms", *extra))
    if dynamic:
        integer(obj["terminal_utc_second"])
        require(plan["launch_not_before"] <= obj["terminal_utc_second"] < plan["freeze_before"],
                "terminal-time")
    require(obj["schema"] == (FREEZE_V3 if dynamic else FREEZE_V2) and obj["commitment_sha256"] == digest(registered)
            and obj["funding"] == plan["funding"] and obj["pair"] == plan["pair"]
            and obj["dispatch"] == plan["dispatch"], "freeze-binding")
    pin(obj["tower_closure"])
    pin(obj["spend_proof"])
    fields(obj["closure_proofs"], ("graph-on", "graph-off"))
    for value in obj["closure_proofs"].values():
        pin(value)
    require(len(set(obj["closure_proofs"].values())) == 2, "closure-alias")
    freeze_arms(obj["arms"])
    return obj
