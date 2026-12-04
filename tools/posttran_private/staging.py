"""One-operation day packet, prepared independently and addressed by its reviewed SHA."""
from datetime import datetime, timezone
from pathlib import Path
import os
import re

from tools import intcalc_private_reference_host as h1
from tools.posttran_pair.protocol import HEX, fresh, owner_dir
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.controls import private_leaf

LOCK = "ba039e31b0c80bc9dbe90bab41a8064497f37e48e0df0038bc2344cfc02f1140"
PROFILE = "143800f79d8705bff134f2864af36b0276d182b686188c35c7148cef1af3fee2"
HOST = "15b60d90347fb86a4fbb131337b465aff1d3f3b03e9594a27b266ae49ea4a1fa"
RECIPIENT = "16b83eb531b8f5515466f259be25633da296e5477bb8d2c78ca42cd41fd1f773"
FILES = ("PROFILE.json", "HOST.json", "DESIGNATION.json", "LOCK.json",
         "WINDOWS-RECORD.txt", "PUBLIC-CHALLENGE.age")
PATHS = {"lock_dir": "/members", "scratch": "/volatile/private", "encrypted": "/output/encrypted"}
WINDOWS_SCOPE = "Windows paging, hibernation and dumps were recorded, not excluded."


def window(row):
    begin, end = (h1.aware(row[k]) for k in ("valid_from", "valid_until"))
    require(begin <= datetime.now(timezone.utc) < end and
            0 < (end - begin).total_seconds() <= 7200, "opening-window")
    return begin, end


def marker(row):
    return canonical({"purpose": "POSTTRAN public key continuity", "operation": row["operation"],
                      "nonce": row["challenge_nonce"], "recipient_sha256": RECIPIENT})


def resolved(directory):
    path = Path(directory)
    require(path.is_absolute() and path.resolve(strict=True) == path and path.is_dir() and
            not any(c in str(path) for c in (",", ":", "\n")), "staging-paths")
    return path


def inputs(packet):
    owner_dir(resolved(packet))
    # The operator confirms these bytes against an independent digest before first use.
    require({entry.name for entry in packet.iterdir()} == {*FILES,"DAY.json"}, "members")
    raw = private_leaf(packet / "DAY.json")

    day = h1.strict(raw)
    require(canonical(day) == raw, "kit")
    keys = "schema operation source_commit source_tree interpreter_sha256 image valid_from valid_until files members key_mount challenge_nonce".split()
    require(day.keys() == set(keys) and day["schema"] == "posttran-intel-day/1" and
            HEX.fullmatch(day["operation"]) and HEX.fullmatch(day["challenge_nonce"]) and HEX.fullmatch(day["interpreter_sha256"]) and
            re.fullmatch(r"sha256:[0-9a-f]{64}", day["image"]) and
            all(re.fullmatch(r"[0-9a-f]{40}", day[k]) for k in ("source_commit","source_tree")),
            "opening")
    window(day)
    require(set(day["files"]) == set(FILES), "members")
    files = {name: private_leaf(packet / name) for name in FILES}
    require(all(sha(raw) == day["files"][name] for name, raw in files.items()), "kit")
    return day, files


def records(day, files):
    profile = h1.strict(files["PROFILE.json"])
    h1.profile(profile)
    host = h1.strict(files["HOST.json"])
    require(sha(files["PROFILE.json"]) == PROFILE and sha(files["HOST.json"]) == HOST and
            host["profile_sha256"] == PROFILE and host["source_commit"] == profile["source_commit"] and
            host["source_tree"] == profile["source_tree"] and host["status"] == "CRITERION_MET" and
            host["cases"] == 16 and host["probes"] == 9 and host["public_only"] is True and
            host["cleanup"] is True and host["comparison_criterion_met"] is True, "qualified-host")
    require(sha(files["LOCK.json"]) == LOCK, "lock-pin")
    designation = h1.strict(files["DESIGNATION.json"])
    require(designation["program"] == "POSTTRAN" and "heldout-encryption" in designation["purposes"]
            and designation["source_commit"] == day["source_commit"] and
            sha(designation["public_recipient"].encode("ascii")) == designation["recipient_sha256"] == RECIPIENT,
            "recipient-designation")
    windows = files["WINDOWS-RECORD.txt"]
    encoding = "utf-16" if windows.startswith((b"\xff\xfe", b"\xfe\xff")) else "utf-8-sig"
    lines = windows.decode(encoding).splitlines()
    require(len(lines) >= 3 and lines[0] == "POWERCFG /A (read locally in the operator language)",
            "windows-record")
    observation = h1.strict(lines[-1].encode())
    require({"active_pagefiles","allocated_mib","auto_pagefile","hibernate_enabled","hiberfile_present",
             "fast_startup","crash_dump_mode","cim_debug_info_type","wsl2_config","boot_utc",
             "physical_page_residency"} <= observation.keys(), "windows-record")
    begin, end = window(day)
    require(observation["schema"] == "posttran-windows-backing-observation/1" and
            begin <= h1.aware(observation["observed_utc"]) <= datetime.now(timezone.utc) < end,
            "runtime-observation")
    kit = canonical({"day": sha(canonical(day)), "paths": PATHS, "files": day["files"],
                     "image": day["image"], "source_commit": day["source_commit"],
                     "source_tree": day["source_tree"], "windows_scope": WINDOWS_SCOPE})
    opening = canonical({**{k:day[k] for k in ("operation","valid_from","valid_until")},
                         "kit":sha(kit),"lock":LOCK,"profile":PROFILE,"paths":PATHS})
    return {**files,"KIT.json":kit,"OPENING.json":opening}


def stage(parent, operation, leaves):
    owner_dir(resolved(parent))
    require(HEX.fullmatch(operation), "operation")
    run = parent / ("posttran-" + operation)
    run.mkdir(mode=0o700)
    control = run / "controls"
    control.mkdir(mode=0o700)
    (run / "output").mkdir(mode=0o700)
    for name, raw in leaves.items():
        h1.exclusive(control / name, raw)
    staged = verify(control, leaves)
    fresh(control, "STAGED.json", staged)
    for directory in (run, parent):
        fd = os.open(directory, os.O_DIRECTORY | os.O_NOFOLLOW)
        try:
            os.fsync(fd)
        finally:
            os.close(fd)
    print("STAGED", operation, sha(staged), flush=True)
    return run


def verify(control, leaves):
    owner_dir(resolved(control))
    require(all(private_leaf(control / name) == raw for name,raw in leaves.items()), "kit")
    return canonical({name:sha(raw) for name,raw in leaves.items()})
