"""Foreground Intel command for a staged, independently reviewed immutable runtime."""
from datetime import datetime, timezone
import os
from pathlib import Path
import sys
import time

from tools import intcalc_private_reference_host as host
from tools.posttran_pair.protocol import HEX, fresh, owner_dir
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.controls import Custody, decision, present, private_leaf
from tools.posttran_private.production import run


def execute(control_dir):
    owner_dir(control_dir)
    raw = private_leaf(control_dir/"OPENING.json")
    data = host.strict(raw)
    require(set(data) == {"operation","lock","kit","profile","valid_from","valid_until","paths"} and
            all(HEX.fullmatch(data[k]) for k in ("operation","lock","kit","profile")), "opening")
    start,end = (host.aware(data[k]) for k in ("valid_from","valid_until"))
    require(start <= datetime.now(timezone.utc) < end and (end-start).total_seconds() <= 7200,"opening-window")
    paths = data["paths"]
    require(set(paths) == {"lock_dir","scratch","encrypted"} and all(Path(v).is_absolute() for v in paths.values()),
            "staging-paths")
    # Bind path selection in the reviewed opening decision via kit/preparation descriptor.
    manifest = private_leaf(control_dir/"KIT.json")
    require(sha(manifest) == data["kit"] and host.strict(manifest)["paths"] == paths,"kit")
    lock = private_leaf(control_dir/"LOCK.json")
    require(sha(lock) == data["lock"],"lock-pin")
    profile = private_leaf(control_dir/"PROFILE.json")
    require(sha(profile) == data["profile"],"profile-pin")
    for name in ("CLAIM","POSTFLIGHT.json","custody.json","generate.json","PUBLICATION-CANDIDATE.json"):
        require(not os.path.lexists(control_dir/name),"spent-operation")
    require(not os.path.lexists(paths["encrypted"]),"encrypted-output-exists")
    opening = decision("custody",data["operation"],{k:data[k] for k in ("kit","profile","lock")},start,end)
    present(control_dir,"custody",opening)
    from tools.posttran_pair.audit_bundle import close
    try:
        generate(control_dir, data, paths, profile, lock, end)
    except BaseException:
        close(control_dir, "intel", data["operation"], "refused")
        raise
    print("SITTING", close(control_dir, "intel", data["operation"], "closed"), flush=True)


def generate(control_dir, data, paths, profile, lock, end):
    print("CUSTODY · perform the scoped private-host checkpoint",flush=True)
    observed_after = datetime.now(timezone.utc)
    while datetime.now(timezone.utc) < end and not (control_dir/"CUSTODY.json").is_file():
        time.sleep(.25)
    custody = private_leaf(control_dir/"CUSTODY.json")
    observed = host.aware(host.strict(custody)["observed_at_with_offset"])
    require(observed_after <= observed <= datetime.now(timezone.utc) < end,"fresh-custody")
    joins = {k:data[k] for k in ("kit","profile")}
    for key,name in (("host","HOST.json"),("runtime","RUNTIME-READBACK.json"),("recipient","DESIGNATION.json")):
        joins[key] = sha(private_leaf(control_dir/name))
    joins["custody"] = sha(custody)
    controller = Custody(control_dir,host.strict(profile),data["operation"],joins,end)
    asset = run(Path(paths["lock_dir"]),lock,data["lock"],data["operation"],Path(paths["scratch"]),
                Path(paths["encrypted"]),controller)
    fresh(control_dir,"PUBLICATION-CANDIDATE.json",asset)
    print("COMPLETION READY FOR REVIEW",len(asset),sha(asset),flush=True)


def main():
    require(sys.argv[1:] == ["generate"], "mode")
    execute(Path.cwd())


if __name__ == "__main__":
    from tools.posttran_pair.cli import command
    sys.exit(command("INTEL-GENERATION-REFUSED", main))
