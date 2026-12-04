"""External custody evidence and one-time generation decision in an attended Intel control directory."""
from datetime import datetime, timezone, timedelta
import hashlib
import os
import time
from tools import intcalc_private_reference_host as host
from tools.posttran_pair.cli import Refusal
from tools.posttran_pair.protocol import FUNDING, FREEZE, issue
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.receiver import exclusive


def private_leaf(path):
    host.private_control_file(path)
    return host.read(path)


def decision(action, operation, bindings, start, end):
    return {"schema":"posttran-attended-decision/1","action":action,"operation":operation,
            "arm":"none","funding":FUNDING,"freeze":FREEZE,"bindings":bindings,
            "valid_from":start.isoformat(),"valid_until":end.isoformat()}


def present(directory, action, row):
    return issue(directory,row,action,report=lambda text: print(text,flush=True),
                 confirm=lambda:input("First 16 hex of the reviewer's decision hash: "))


class Custody:
    def __init__(self, directory, profile, operation, joins, end):
        self.directory = directory
        self.profile = profile
        self.operation = operation
        self.joins = joins
        self.end = end

    def observation(self, name, *, closing=False):
        raw = private_leaf(self.directory/name)
        row = host.strict(raw)
        host.custody(row,self.operation,self.joins["profile"],self.profile["source_commit"],
                     self.profile["source_tree"],post=closing)
        require(row["public_host_qualification"] == "PASSED" and
                row["qualification_receipt_sha256"] == self.joins["host"],"host-join")
        return row, sha(raw)

    def verify_host_runtime_and_custody(self, held, operation):
        require(operation == self.operation, "operation")
        c, digest = self.observation("CUSTODY.json")
        start = host.aware(c["observed_at_with_offset"])
        now = datetime.now(timezone.utc)
        require(start <= now < self.end and (self.end-start).total_seconds() <= 7200,"custody-window")
        require(self.joins["custody"] == digest, "custody-pin")
        self.start = start
        require(self.end <= start + timedelta(hours=2), "custody-duration")
        q = private_leaf(self.directory/"HOST.json")
        require(sha(q) == self.joins["host"], "host-pin")
        receipt = host.strict(q)
        require(receipt["status"] == "CRITERION_MET" and receipt["source_commit"] == self.profile["source_commit"]
                and receipt["source_tree"] == self.profile["source_tree"] and receipt["cleanup"] is True and
                receipt["public_only"] is True and receipt["comparison_criterion_met"] is True and
                receipt["cases"] == 16 and receipt["probes"] == 9 and
                receipt["profile_sha256"] == self.joins["profile"], "qualified-host")
        recipient = held["recipient"].read().decode("ascii").removesuffix("\n")
        held["recipient"].seek(0)
        designation_raw = private_leaf(self.directory/"DESIGNATION.json")
        designation = host.strict(designation_raw)
        require(sha(designation_raw) == self.joins["recipient"] and
                designation["public_recipient"] == recipient and
                designation["recipient_sha256"] == sha(recipient.encode("ascii")) and
                designation["program"] == "POSTTRAN" and "heldout-encryption" in designation["purposes"] and
                designation["source_commit"] == host.strict(private_leaf(self.directory/"KIT.json"))["source_commit"], "recipient-designation")
        from tools.posttran_private.staging import WINDOWS_SCOPE
        # The container/host supervisor must measure the actual closure separately.
        raw = private_leaf(self.directory/"RUNTIME-READBACK.json")
        require(sha(raw) == self.joins["runtime"], "runtime-readback-pin")
        row = host.strict(raw)
        require(row["operation"] == operation and row["network"] == "none" and row["readonly_root"] is True
                and row["guest_swap_entries"] == 0 and row["core_limits"] == [0,0] and
                row["core_handler_piped"] is False and row["windows_scope"] == WINDOWS_SCOPE and
                row["key_continuity_sha256"] == self.joins["key_continuity"] and
                row["windows_record_sha256"] == sha(private_leaf(self.directory/"WINDOWS-RECORD.txt")) and row["key_absent"] is True
                and row["usbip_rules_disabled"] is True and row["libraries_exact"] is True
                and row["runtime_closure"] == hashlib.file_digest(held["runtime_closure"],"sha256").hexdigest(),
                "runtime-observation")
        return time.monotonic() + (self.end-now).total_seconds()

    def issue_generation(self, operation, lock):
        bindings = {key:self.joins[key] for key in ("kit","profile","custody","host","recipient")}
        bindings.update(lock=lock,proposal=sha(canonical({"operation":operation,"joins":self.joins,
                                                         "lock":lock,"case_count":64})))
        row = decision("generate",operation,bindings,self.start,self.end)
        self.decision = present(self.directory,"generate",row)

    def claim(self, operation):
        with exclusive(self.directory/"CLAIM") as stream:
            stream.write(canonical({"operation":operation,"decision":self.decision}))
            stream.flush()
            os.fsync(stream.fileno())

    def closing_checkpoint(self, operation):
        began = datetime.now(timezone.utc)
        print("CLOSING CHECKPOINT - complete the attended C06 observation now",flush=True)
        while datetime.now(timezone.utc) < self.end:
            if (self.directory/"POSTFLIGHT.json").is_file():
                row, digest = self.observation("POSTFLIGHT.json",closing=True)
                require(began <= host.aware(row["observed_at_with_offset"]) <= datetime.now(timezone.utc),
                        "postflight-time")
                return digest
            time.sleep(0.25)
        raise Refusal("closing-deadline")
