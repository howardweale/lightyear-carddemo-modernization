"""Read a SYN1 deployment review against an independently designated digest."""
from tools.posttran_beacon.lock_review import DEPLOYED, GATES
from tools.posttran_beacon.schema import decode, fields, integer, pin, require
from .terminal import record, retained

LOCK = "syn1-harness-lock/2"


def reviewed_harness(wrapper, review_pin, read):
    """The reviewer supplies review_pin. Every remaining reference is content addressed."""
    fields(wrapper, ("schema", "harness_lock", "deployment_review"))
    require(wrapper["schema"] == LOCK and wrapper["deployment_review"] == review_pin,
            "deployment-review-pin")
    review = record(read, review_pin)
    fields(review, ("schema", "candidate", "gates"))
    require(review["schema"] == "syn1-deployment-review/1", "deployment-review")
    candidate = record(read, review["candidate"])
    fields(candidate, ("schema", "source_manifest", "harness_lock", "members"))
    require(candidate["schema"] == "syn1-deployment-candidate/1"
            and candidate["harness_lock"] == wrapper["harness_lock"], "deployment-subject")
    retained(read, candidate["source_manifest"])
    harness = record(read, wrapper["harness_lock"])
    members = candidate["members"]
    fields(members, DEPLOYED)
    for member in members.values():
        fields(member, ("bytes", "sha256"))
        integer(member["bytes"])
        pin(member["sha256"])
    require(harness["native_verifier"] == members["quicknet_native"]["sha256"], "native-verifier")
    fields(review["gates"], GATES)
    for gate, sha in review["gates"].items():
        receipt = record(read, sha)
        fields(receipt, ("schema", "candidate", "gate", "passed", "evidence"))
        require(receipt["schema"] == "syn1-deployment-gate/1" and receipt["gate"] == gate
                and receipt["candidate"] == review["candidate"] and receipt["passed"] is True,
                "deployment-gate")
        require(bool(retained(read, receipt["evidence"])), "empty-gate-evidence")
    return harness
