"""Read-only SYN1 commitment validation. All evaluator inputs here are public digest records."""
from tools.posttran_beacon.schema import decode, digest, fields, integer, pin, require

SCHEMA = "syn1-beacon-commitment/1"
ORACLE_PROFILE = "e35f9f87726c36d7c8878257b2244822cd9c4bb9afc87e510834ca73a834e76b"
SEED_LABEL = "SYN1-BEACON-SEED-v1"
ROUND_RULE = "first-round-at-or-after-verified-freeze-genTime-plus-1800s/v1"
PUBLISHER = "d36eea77cd5656dfda9348d441d2db9305a505c27e9fa00c3776265dc8f010cb"
VENUE = "howardweale/lightyear-public-commitments"
GENESIS = "837c5f6296b15e51bcbb1444e64c03f417754846"
QUICKNET = "52db9ba70e0cc0f6eaf7803dd07447a1f5477735fd3f661792ba94600c84e971"


SUBSCRIPTION = "syn1-beacon-commitment/2"
ALLOWANCE = "syn1-subscription-entitlement/1"
ACCOUNTING = digest(b"SYN1 one subscription run per arm; no metered fallback; billed USD unknown/v1")


def pair_key(entitlement):
    pin(entitlement)
    return digest(b"SYN1-PAIR-ENTITLEMENT-v1\0" + bytes.fromhex(entitlement))


def validate(raw, *, entitlement_raw, approved_entitlement_sha256, evaluator_raw,
             reviewed_evaluator_sha256):
    """The two independent review pins must come from outside the submitted commitment."""
    pin(approved_entitlement_sha256)
    pin(reviewed_evaluator_sha256)
    require(digest(entitlement_raw) == approved_entitlement_sha256, "approved-entitlement")
    require(digest(evaluator_raw) == reviewed_evaluator_sha256, "reviewed-evaluator")
    authority = decode(entitlement_raw)
    subscription = authority.get("schema") == ALLOWANCE
    if subscription:
        fields(authority, ("schema", "pair_serial", "evaluator", "accounting_policy", "allowances"))
        require(authority["accounting_policy"] == ACCOUNTING, "accounting-policy")
        fields(authority["allowances"], ("off", "on"))
        for count in authority["allowances"].values():
            require(type(count) is int and count == 1, "arm-allowance")
    else:
        fields(authority, ("schema", "pair_serial", "evaluator", "combined_micro_usd", "holds"))
        require(authority["schema"] == "syn1-pair-entitlement/1", "entitlement-scope")
        integer(authority["combined_micro_usd"])
        fields(authority["holds"], ("off", "on"))
        for hold in authority["holds"].values():
            integer(hold)
        require(sum(authority["holds"].values()) <= authority["combined_micro_usd"], "holds")
    require(authority["evaluator"] == reviewed_evaluator_sha256, "entitlement-scope")
    integer(authority["pair_serial"])

    study = decode(evaluator_raw)
    fields(study, ("schema", "scenario_count", "generator", "coverage_policy", "observation_contract",
                   "oracle_profile", "source", "step_manifest", "preview_report", "arms"))
    require(study["schema"] == "syn1-evaluator-designation/1", "evaluator-schema")
    integer(study["scenario_count"])
    for field in ("generator", "coverage_policy", "observation_contract", "oracle_profile",
                  "source", "step_manifest", "preview_report"):
        pin(study[field])
    # The full reviewed digest is bound by the independent evaluator designation.
    require(study["oracle_profile"] == ORACLE_PROFILE, "oracle-profile")
    fields(study["arms"], ("off", "on"))
    for sha in study["arms"].values():
        pin(sha)
    require(study["arms"]["off"] != study["arms"]["on"], "arm-alias")

    doc = decode(raw)
    fields(doc, ("schema", "entitlement", "pair", "evaluator", "execution_lock", "venue_policy",
                 "chain", "seed_rule", "round_rule", "launch_not_before", "launch_before",
                 "freeze_before", "disclosure"))
    require(doc["schema"] == (SUBSCRIPTION if subscription else SCHEMA) and doc["entitlement"] == approved_entitlement_sha256 and
            doc["pair"] == pair_key(approved_entitlement_sha256) and
            doc["evaluator"] == reviewed_evaluator_sha256, "commitment-binding")
    pin(doc["execution_lock"])
    pin(doc["venue_policy"])
    require(doc["chain"] == QUICKNET and doc["seed_rule"] == SEED_LABEL and
            doc["round_rule"] == ROUND_RULE and doc["disclosure"] == "digest-only", "protocol")
    for field in ("launch_not_before", "launch_before", "freeze_before"):
        integer(doc[field])
    require(doc["launch_not_before"] < doc["launch_before"] < doc["freeze_before"], "window")
    return doc
