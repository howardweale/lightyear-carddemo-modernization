"""Attended public challenge. Only pinned age reads the identity on the RO mount."""
from datetime import datetime, timezone
import hashlib
import os
from pathlib import Path
import stat
import subprocess

from tools import intcalc_private_reference_host as h1
from tools.public_age_canary import check_usb_mount
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.controls import decision, present
from tools.posttran_private.production import BIN
from tools.posttran_private.staging import marker, window


def checkbox(label):
    require(input(label + " [OBSERVED]: ") == "OBSERVED", "confirmation")


def custody(control, day, profile, *, closing=False):
    label = "closing" if closing else "opening"
    print("Complete the reviewed " + label + " C01-C06 sheet in the same private desktop session.")
    group = input("Observed docker-users group state (PRESENT or ABSENT): ")
    checks = {k:False for k in h1.PRE + h1.POST}
    for k in h1.PRE + (h1.POST if closing else []):
        print(k)
    checkbox("All listed items individually verified; stop on any missing observation")
    checks.update(dict.fromkeys(h1.PRE + (h1.POST if closing else []), True))
    row = dict(schema="ha-separate-account-custody-return/1", status="OBSERVED",
               observed_at_with_offset=datetime.now(timezone.utc).isoformat(), operation_id=day["operation"],
               private_profile_commitment_sha256=day["files"]["PROFILE.json"],
               reviewed_source_commit=profile["source_commit"], reviewed_source_tree=profile["source_tree"],
               raw_private_evidence_retained_by="Howard", raw_private_values_included=False,
               docker_users_group_state=group, engine_kind="PRIVATE_DISTRO_ENGINE",
               public_host_qualification="PASSED", qualification_receipt_sha256=day["files"]["HOST.json"],
               checks=checks, administrators_including_howard_trusted=True, no_swap_required=False,
               no_hibernation_required=False, crash_dump_controls_required=False, execution_authorized=False)
    h1.custody(row, day["operation"], day["files"]["PROFILE.json"], profile["source_commit"],
               profile["source_tree"], post=closing)
    window(day)
    h1.exclusive(control / ("POSTFLIGHT.json" if closing else "CUSTODY.json"), canonical(row))


def mount_pair(path):
    require(path.is_absolute() and path == path.resolve(strict=True), "key-mount")
    pairs = []
    for line in Path("/proc/self/mountinfo").read_text().splitlines():
        left, right = line.split(" - ", 1)
        fields = left.split()
        if fields[4] == str(path):
            require(right.split()[0] == "vfat", "key-mount")
            pairs.append((int(fields[0]),fields[2]))
    require(len(pairs) == 1, "key-mount")
    check_usb_mount(*pairs[0])
    return pairs[0]


def absent(pair):
    remaining = [line.split(" - ", 1)[0].split() for line in Path("/proc/self/mountinfo").read_text().splitlines()]
    require(all(f[0] != str(pair[0]) and f[2] != pair[1] for f in remaining) and
            not os.path.lexists(Path("/sys/dev/block") / pair[1]), "key-removal")
    for dev in Path("/sys/class/block").iterdir():
        require(not any(p.startswith("usb") for p in dev.resolve(strict=True).parts), "key-removal")


def decrypt(day, payload):
    location = Path(day["key_mount"])
    pair = mount_pair(location)
    with (Path(day["members"]) / "age").open("rb") as age:
        require(hashlib.file_digest(age,"sha256").hexdigest() == BIN["age"], "age-pin")
        key = os.open(location / "ly-identity.txt", os.O_PATH | os.O_NOFOLLOW)
        try:
            info = os.fstat(key)
            require(stat.S_ISREG(info.st_mode) and info.st_dev == location.stat().st_dev and
                    mount_pair(location) == pair, "key-mount")
            end = window(day)[1]
            result = subprocess.run([f"/proc/self/fd/{age.fileno()}", "--decrypt", "-i", f"/proc/self/fd/{key}"],
                                    input=payload, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                                    pass_fds=(age.fileno(), key), env={"LC_ALL":"C"},
                                    timeout=min(90,(end-datetime.now(timezone.utc)).total_seconds()))
        finally:
            os.close(key)
    require(result.returncode == 0 and result.stdout == marker(day), "key-test")
    return pair


def test_key(control, day, files):
    start,end = window(day)
    bindings = {"challenge":sha(files["PUBLIC-CHALLENGE.age"]), "marker":sha(marker(day)),
                "designation":sha(files["DESIGNATION.json"]), "lock":sha(files["LOCK.json"]),
                "custody":sha(h1.read(control/"CUSTODY.json"))}
    issued = present(control,"key-test",decision("key-test",day["operation"],bindings,start,end))
    checkbox("Insert the designated stick under the reviewed route and verify the read-only mount")
    pair = decrypt(day,files["PUBLIC-CHALLENGE.age"])
    checkbox("Unmount, detach, unbind, remove LY-KEY, verify both Windows firewall rules disabled and WSL absence")
    absent(pair)
    window(day)
    row = {"operation":day["operation"],"decision":issued,"mount_id":pair[0],"device":pair[1],
           "plaintext_sha256":bindings["marker"],"removed":True,"firewall_disabled_attested":True}
    h1.exclusive(control/"KEY-CONTINUITY.json",canonical(row))
    return pair
