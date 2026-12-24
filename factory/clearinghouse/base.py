"""Shared hosted-only reference driver for Clearinghouse."""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[1]
SRC = ROOT / "source"
COMMAND = re.compile(r"[A-Z]{2}[0-9]{19}[NFR][0-9]{3}")
LINE = re.compile(rb"[!-~]{249}\n")


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def emit(kind, data):
    print("CH01", kind, json.dumps(data, ensure_ascii=True, separators=(",", ":")), flush=True)


def start():
    check(os.environ.get("GITHUB_ACTIONS") == "true" and
          os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
          os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "hosted first attempt only")
    pins = json.loads((ROOT / "pins.json").read_bytes())
    for name, expected in pins.items():
        path = REPO / name
        check(path.resolve() == path and sha(path.read_bytes()) == expected, "pinned input changed")
    local = {p.relative_to(REPO).as_posix() for p in ROOT.rglob("*")
             if p.is_file() and p != ROOT / "pins.json"}
    check(local == {p for p in pins if p.startswith("factory/clearinghouse/")}, "local inventory")
    emit("start", dict(head=os.environ["GITHUB_SHA"], pins=sha((ROOT / "pins.json").read_bytes()),
                       compiler=subprocess.check_output(["cobc", "-V"], text=True).splitlines()[0]))


def compile_original(out):
    units = sorted(p.name for p in SRC.glob("*.cob") if p.name != "main.cob")
    check(len(units) >= 64 and all(re.fullmatch(r"[a-z][a-z0-9_-]*\.cob", p) for p in units), "units")
    subprocess.run(["cobc", "-free", "-x", "-o", str(out), "main.cob", *units],
                   cwd=SRC, timeout=180, check=True)


WIDTHS = [4, 2, 3, 1, 2, 3, 6, 2, 2, 2, 10, 10, 10, 2, 2, 10, 10, 10, 2, 2, 2, 2,
          6, 6, 6, 6, 6, 6, 3, 3, 2, 2, 2, 2, 3, 12, 12, 12, 9, 3, 9]
SETUP = {"CF", "OA", "OM"}
FAMILIES = {"wallet": {"LD", "WD", "TR", "LK"}, "authorization": {"AU", "CA", "VO", "EX"},
            "settlement": {"BP", "RJ", "RC", "DY"}, "aftercare": {"RF", "DS", "RV", "ST"},
            "inquiry": {"QA", "QM", "QT"}, "other": {"ZZ", "CF"}}
BATCH = {"BP", "RJ", "RC", "DY", "EX"}


def validate(commands, cuts, lo, hi):
    check(type(commands) is list and 1 <= len(commands) <= 220, "scenario size")
    check(type(cuts) is list and cuts == sorted(set(cuts)) and
          all(type(x) is int and 0 < x < len(commands) for x in cuts), "restart positions")
    check(commands[0][:2] == "CF", "missing configuration")
    ops = SETUP.union(*FAMILIES.values())
    for cmd in commands:
        check(COMMAND.fullmatch(cmd) and cmd[:2] in ops and
              int(cmd[2:4]) <= 8 and int(cmd[4:6]) <= 6 and
              int(cmd[6:8]) <= 40 and int(cmd[8:10]) <= 40 and
              int(cmd[10:16]) <= 400000 and 1 <= int(cmd[16:19]) <= 360 and
              lo <= int(cmd[22:]) <= hi, "invalid request")


def segments(commands, cuts):
    for lo, hi in zip([0] + cuts, cuts + [len(commands)], strict=True):
        yield commands[lo:hi], hi < len(commands)


def payload(commands, save, state):
    head = [] if state is None else [b"@" + state]
    return b"\n".join(head + [x.encode("ascii") for x in commands] + [b"!" if save else b"."]) + b"\n"


def original(program, commands, cuts):
    state, rows = None, []
    for part, save in segments(commands, cuts):
        with tempfile.TemporaryDirectory() as tmp:
            run = subprocess.run([str(program)], input=payload(part, save, state), cwd=tmp,
                                 env={"LC_ALL": "C", "PATH": "/usr/bin:/bin"},
                                 capture_output=True, timeout=8, check=True)
        lines = run.stdout.splitlines(keepends=True)
        check(not run.stderr and len(lines) == len(part) + int(save), "reference count")
        if save:
            snapshot = lines.pop()
            check(re.fullmatch(rb"[ -~]{1,7500}\n", snapshot), "reference checkpoint")
            state = snapshot[:-1]
        check(all(LINE.fullmatch(x) and [len(f) for f in x[:-1].split(b"|")] == WIDTHS for x in lines), "reference response")
        rows.extend(lines)
    return rows


def reference(program, commands, cuts):
    live = original(program, commands, [])
    resumed = original(program, commands, cuts)
    check(live == resumed, "original differs on restart or repeat")
    return live
