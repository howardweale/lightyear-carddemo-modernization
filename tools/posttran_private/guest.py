"""Runs inside the pinned isolated image. Generates only after same-guest measurements."""
from datetime import datetime, timezone
from pathlib import Path
import sys

from tools import intcalc_private_reference_host as h1
from tools.posttran_pair.audit_bundle import read_leaf
from tools.posttran_pair.cli import command
from tools.posttran_pair.protocol import fresh
from tools.posttran_private import continuity, production, staging, supervisor
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.controls import Custody, private_leaf


class AttendedCustody(Custody):
    def closing_checkpoint(self, operation):
        began = datetime.now(timezone.utc)
        continuity.custody(self.directory, self.day, self.profile, closing=True)
        row,digest = self.observation("POSTFLIGHT.json",closing=True)
        require(operation == self.operation and began <= h1.aware(row["observed_at_with_offset"])
                <= datetime.now(timezone.utc) < self.end, "postflight-time")
        return digest


def enter(control, *, measure=supervisor.measure, run=production.run):
    staged = h1.strict(read_leaf(control,"STAGED.json"))
    leaves = {n:private_leaf(control/n) for n in (*staging.FILES,"KIT.json","OPENING.json")}
    require(staged == {n:sha(b) for n,b in leaves.items()}, "kit")
    opening = h1.strict(leaves["OPENING.json"])
    kit = h1.strict(leaves["KIT.json"])
    require(opening["kit"] == sha(leaves["KIT.json"]) and
            opening["lock"] == staging.LOCK == sha(leaves["LOCK.json"]) and
            opening["profile"] == staging.PROFILE == sha(leaves["PROFILE.json"]) and
            sha(leaves["HOST.json"]) == staging.HOST and kit["paths"] == opening["paths"] == staging.PATHS,
            "lock-pin")
    op = opening["operation"]
    day = {**opening,"files":kit["files"],"image":kit["image"]}
    start,end = staging.window(day)
    key = h1.strict(private_leaf(control/"KEY-CONTINUITY.json"))
    issued = h1.strict(read_leaf(control,"key-test.json"))
    require(key["decision"] == sha(canonical(issued)) and issued["operation"] == key["operation"] == op
            and issued["bindings"]["challenge"] == sha(leaves["PUBLIC-CHALLENGE.age"])
            and issued["bindings"]["marker"] == key["plaintext_sha256"]
            and issued["bindings"]["custody"] == sha(private_leaf(control/"CUSTODY.json")),
            "key-test")
    paths = {k:Path(v) for k,v in opening["paths"].items()}
    measure(control,day,paths["lock_dir"],paths["scratch"])
    joins = {k:opening[k] for k in ("kit","profile")}
    for label,name in (("host","HOST.json"),("custody","CUSTODY.json"),("recipient","DESIGNATION.json"),
                       ("runtime","RUNTIME-READBACK.json"),("key_continuity","KEY-CONTINUITY.json")):
        joins[label] = sha(private_leaf(control/name))
    controller = AttendedCustody(control,h1.strict(leaves["PROFILE.json"]),op,joins,end)
    controller.day = day
    asset = run(paths["lock_dir"],leaves["LOCK.json"],opening["lock"],op,paths["scratch"],
                paths["encrypted"],controller)
    fresh(control,"PUBLICATION-CANDIDATE.json",asset)
    print("COMPLETION READY FOR REVIEW",len(asset),sha(asset),flush=True)


if __name__ == "__main__":
    sys.exit(command("INTEL-GENERATION-REFUSED",lambda: enter(Path.cwd())))
