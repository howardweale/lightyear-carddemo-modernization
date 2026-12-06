"""Mutual exclusion between the sealed POSTTRAN spend path and the beacon path."""
from .factory_policy import require

ISSUED = "posttran_beacon_spend_issued_v1"


def refuse_legacy_authority(events):
    # The legacy signed contract identifies the program and a plan digest.
    # It does not disclose a funding digest that would let us disambiguate it.
    # An earlier POSTTRAN spend approval is therefore a review stop even unused.
    for event in events:
        if event.get("kind") != "tower_decision":
            continue
        p = event["payload"]
        if (p.get("kind") == "model-spend-approval"
                and p.get("outcome") == "approve"):
            contract = p.get("validation", {}).get("contract", {})
            require(contract.get("program") and contract["program"] != "POSTTRAN",
                    "legacy-spend-overlap")


def refuse_beacon_authority(events, funding):
    for event in events:
        if event.get("kind") == ISSUED:
            require(event["payload"].get("funding") and event["payload"]["funding"] != funding,
                    "beacon-entitlement-issued")
