"""The six source-bound public envelope checks for both paired arms."""
from datetime import datetime
from tools.posttran_pair.protocol import HEX, require, sha
from lightyear_factory.staged_run_admission import PROOFS, fields, record


def verify(source, intent, inputs, now):
    require(now.tzinfo is not None and set(inputs) == set(intent["proofs"]) == set(PROOFS), "proof-set")
    require(intent["source_commit"] == source["commit"] and intent["source_tree"] == source["tree"]
            and HEX.fullmatch(intent["modules_sha256"]), "proof-source")
    for kind in PROOFS:
        envelope, receipt = inputs[kind]
        row = record(envelope)
        fields(row,"schema kind source_commit source_tree observed_at valid_until passed receipt_sha256 subject_sha256")
        subject = {"public_worker":intent["runtime_profile_sha256"],
                   "measured_bounds_and_deadlines":intent["public_context_sha256"]}.get(kind,intent["modules_sha256"])
        require(row["schema"] == "staged-prerequisite-observation/1" and row["kind"] == kind
                and row["passed"] is True and row["source_commit"] == source["commit"]
                and row["source_tree"] == source["tree"] and row["subject_sha256"] == subject
                and HEX.fullmatch(subject) and 0 < len(receipt) <= 2097152 and sha(receipt) == row["receipt_sha256"]
                and intent["proofs"][kind] == sha(envelope), "proof-join")
        start,end = (datetime.fromisoformat(row[k].replace("Z","+00:00")) for k in ("observed_at","valid_until"))
        require(start.tzinfo and end.tzinfo and start <= now < end,"proof-expired")
