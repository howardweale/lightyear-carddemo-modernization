"""Canonical public statements for the POSTTRAN paired measurement."""
import hashlib
import json
import re


PLAN = "posttran-beacon-commitment/1"
FREEZE = "posttran-beacon-pair-freeze/1"
ENVELOPE = "posttran-beacon-signed/1"
FUNDING = "709033314016385aa1373eb7003d15b19dff55bc70d92ba7de47d541735783c1"
PIN_FIELDS = ("task_freeze", "execution_lock", "generator", "coverage", "oracle",
              "exporter", "verifier", "runtime", "scoring", "encoder", "exclusions")
PLAN_V2 = "posttran-beacon-commitment/2"
FREEZE_V2 = "posttran-beacon-pair-freeze/2"
PLAN_V3 = "posttran-beacon-commitment/3"
FREEZE_V3 = "posttran-beacon-pair-freeze/3"
FILENAMES = {PLAN_V3: "COMMITMENT.json", FREEZE_V3: "PAIR-FREEZE.json",
             PLAN: "COMMITMENT.json", PLAN_V2: "COMMITMENT.json",
             FREEZE: "PAIR-FREEZE.json", FREEZE_V2: "PAIR-FREEZE.json"}


class Refused(ValueError):
    pass


def require(condition, label):
    if not condition:
        raise Refused(label)


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def canonical(obj):
    return (json.dumps(obj, ensure_ascii=True, sort_keys=True, separators=(",", ":"),
                       allow_nan=False) + "\n").encode("ascii")


def decode(raw):
    obj = json.loads(raw)
    require(canonical(obj) == raw, "canonical-bytes")
    return obj


def fields(obj, names):
    require(isinstance(obj, dict) and set(obj) == set(names), "fields")


def pin(value):
    require(isinstance(value, str) and re.fullmatch("[0-9a-f]{64}", value), "digest")


def integer(value):
    require(type(value) is int and 0 < value < 2**63, "positive-integer")


def pair_key(funding):
    pin(funding)
    return digest(b"POSTTRAN-PAIR-ENTITLEMENT-v1" + bytes.fromhex(funding))


def validate_chain(chain):
    fields(chain, ("hash", "public_key", "scheme", "genesis", "period"))
    pin(chain["hash"])
    require(isinstance(chain["public_key"], str) and
            re.fullmatch("(?:[0-9a-f]{2}){48}|(?:[0-9a-f]{2}){96}", chain["public_key"]), "beacon-key")
    require(isinstance(chain["scheme"], str) and re.fullmatch("[a-z0-9-]+", chain["scheme"]), "scheme")
    integer(chain["genesis"])
    integer(chain["period"])


def plan(raw):
    obj = decode(raw)
    fields(obj, ("schema", "funding", "pair", "pins", "venue_id", "chain", "order_round",
                 "freeze_before", "reveal_round", "case_count", "disclosure", "seed_rule", "order_rule"))
    require(obj["schema"] == PLAN and obj["funding"] == FUNDING and
            obj["pair"] == pair_key(FUNDING), "entitlement")
    require(type(obj["case_count"]) is int and obj["case_count"] == 64 and
            obj["disclosure"] == "digest-only" and obj["seed_rule"] == "POSTTRAN-BEACON-SEED-v1"
            and obj["order_rule"] == "O-last-byte-low-bit-1-on-first", "plan-policy")
    fields(obj["pins"], PIN_FIELDS)
    for value in obj["pins"].values():
        pin(value)
    chain = obj["chain"]
    validate_chain(chain)
    for value in (obj["venue_id"], obj["order_round"], obj["freeze_before"], obj["reveal_round"]):
        integer(value)
    order = chain["genesis"] + (obj["order_round"] - 1) * chain["period"]
    reveal = chain["genesis"] + (obj["reveal_round"] - 1) * chain["period"]
    require(order < obj["freeze_before"] <= reveal - 86400, "round-schedule")
    return obj, order


def freeze(raw, registered):
    obj = decode(raw)
    fields(obj, ("schema", "funding", "pair", "commitment_sha256", "tower_closure", "arms"))
    require(obj["schema"] == FREEZE and obj["commitment_sha256"] == digest(registered) and
            obj["funding"] == FUNDING and obj["pair"] == pair_key(FUNDING), "freeze-binding")
    pin(obj["tower_closure"])
    freeze_arms(obj["arms"])
    return obj


def freeze_arms(arms):
    fields(arms, ("graph-on", "graph-off"))
    for arm in arms.values():
        fields(arm, ("operation", "status", "jar", "build", "lineage", "public_result",
                     "models_closed", "provider_closed", "spend"))
        for key in ("operation", "public_result", "models_closed", "provider_closed", "spend"):
            pin(arm[key])
        require(arm["status"] in ("PUBLIC_COMPLETE_HIDDEN_PENDING", "PUBLIC_FAIL"), "disposition")
        for key in ("jar", "build", "lineage"):
            if arm["status"] != "PUBLIC_FAIL" or arm[key] is not None:
                pin(arm[key])
        require(len({arm[key] is None for key in ("jar", "build", "lineage")}) == 1, "artifact-set")
    require(arms["graph-on"]["operation"] != arms["graph-off"]["operation"], "arm-alias")
