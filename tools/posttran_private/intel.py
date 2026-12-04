"""Attended host entry. The same immutable checkout serves both stage and generate."""
from datetime import datetime, timezone
from pathlib import Path
import os
import sys
import time

from tools import intcalc_private_reference_host as h1
from tools.posttran_pair.audit_bundle import close, read_leaf
from tools.posttran_pair.cli import command
from tools.posttran_private import continuity, production, staging, supervisor
from tools.posttran_private.admission import canonical, require, sha, verified_members
from tools.posttran_private.controls import decision, present

REPO = Path(__file__).resolve().parents[2]


def sitting(run, day, leaves, profile, observe, key_test, launch):
    control = run/"controls"
    require(read_leaf(control,"STAGED.json") == staging.verify(control,leaves), "kit")
    h1.exclusive(control/"STARTED", canonical({"operation":day["operation"]}))
    start,end = staging.window(day)
    opening = h1.strict(leaves["OPENING.json"])
    try:
        observe()
        present(control,"custody",decision("custody",day["operation"],
                {k:opening[k] for k in ("kit","profile","lock")},start,end))
        continuity.custody(control,day,profile)
        pair = key_test(control,day,leaves)
        continuity.absent(pair)
        staging.window(day)
        launch(day,profile,REPO,run)
        candidate = read_leaf(control,"PUBLICATION-CANDIDATE.json")
        completion = read_leaf(run/"output"/"encrypted","completion.json")
        result = h1.strict(completion)
        require(result["operation"] == day["operation"] and result["count"] == 64 and
                result["windows_exposure"] == staging.WINDOWS_SCOPE and
                result["windows_record_sha256"] == day["files"]["WINDOWS-RECORD.txt"] and
                candidate == canonical({"schema":"heldout-public-commitment/1","commitment_sha256":sha(completion)}),
                "asset-pin")
    except BaseException:
        close(control,"intel-key-test",day["operation"],"refused")
        raise
    print("SITTING",close(control,"intel-key-test",day["operation"],"closed"),flush=True)


def main():
    require(sys.argv[1:] in (["stage"],["generate"]) and os.getuid() != 0 and sys.stdin.isatty(), "mode")
    os.umask(0o077)
    packet = h1.private_directory(Path.home()/".lightyear-posttran-day")
    day,files = staging.inputs(packet)
    if sys.argv[1] == "stage":
        pin = sha(canonical(day))
        print("REVIEWED DAY SHA-256", pin, flush=True)
        require(input("First 16 hex from independent day review: ") == pin[:16], "confirmation")
    profile = h1.strict(files["PROFILE.json"])
    leaves = staging.records(day,files)
    parent = h1.private_directory(profile["private_root"])
    require(sha(Path(sys.executable).read_bytes()) == day["interpreter_sha256"], "interpreter")
    deadline = staging.window(day)[1]
    commands = h1.Commands(profile["binaries"],time.monotonic()+(deadline-datetime.now(timezone.utc)).total_seconds(),
                           deadline.timestamp())
    # Verify the reviewed generation checkout separately from original H1 source identity.
    h1.source_identity(commands,{**profile,"source_commit":day["source_commit"],"source_tree":day["source_tree"]})
    machine = h1.Host(profile,commands)
    machine.filesystem(parent)
    members = staging.resolved(day["members"])
    require({entry.name for entry in members.iterdir()} == set(h1.strict(leaves["LOCK.json"])["members"]), "members")
    with verified_members(members, leaves["LOCK.json"], staging.LOCK, domain="private") as held:
        production.executable_closure(held, Path(production.generator.__file__).with_name("generator-policy.json"))
        require(held["recipient"].read() == h1.strict(leaves["DESIGNATION.json"])["public_recipient"].encode("ascii"),
                "recipient-designation")
    if sys.argv[1] == "stage":
        staging.stage(parent,day["operation"],leaves)
    else:
        run = parent/("posttran-"+day["operation"])
        sitting(run,day,leaves,profile,machine.observe,continuity.test_key,supervisor.sandbox)


if __name__ == "__main__":
    sys.exit(command("INTEL-GENERATION-REFUSED",main))
