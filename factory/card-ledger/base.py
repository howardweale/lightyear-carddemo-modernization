"""Shared hosted-only reference driver for Harbor."""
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
COMMAND = re.compile(r"[SAKTPLNVDHZX][0-9]{12}[RGBX][0-9]{3}[NFR][ECP]")
LINE = re.compile(rb"[ -~]{1,240}\n")
WIDTHS = [4, 4, 2, 4, 1, 13, 2, 23, 36, 23, 10, 11, 57]


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def emit(kind, data):
    print("HL01", kind, json.dumps(data, ensure_ascii=True, separators=(",", ":")), flush=True)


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
    check(local == {p for p in pins if p.startswith("factory/card-ledger/")}, "local inventory")
    emit("start", dict(head=os.environ["GITHUB_SHA"], pins=sha((ROOT / "pins.json").read_bytes()),
                       compiler=subprocess.check_output(["cobc", "-V"], text=True).splitlines()[0]))


def compile_original(out):
    units = sorted(p.name for p in SRC.glob("*.cob") if p.name != "main.cob")
    check(len(units) >= 8 and all(re.fullmatch(r"[a-z][a-z0-9_-]*\.cob", p) for p in units), "units")
    subprocess.run(["cobc", "-free", "-x", "-o", str(out), "main.cob", *units],
                   cwd=SRC, timeout=90, check=True)


def payload(records):
    check(1 <= len(records) <= 70 and all(COMMAND.fullmatch(x) for x in records), "request format")
    check(all(1 <= int(x[14:17]) <= 360 and x[14:17] == records[0][14:17] and
              int(x[7:13]) <= 250000 for x in records), "day or amount")
    seeds = [x for x in records if x[0] == "S"]
    keys = [x[1:3] for x in seeds]
    check(2 <= len(seeds) <= 4 and records[:len(seeds)] == seeds and keys == sorted(set(keys)) and
          len({x[3:5] for x in seeds}) == len(seeds) and
          all(x[1:3] != "00" and x[3:5] != "00" and x[5:7] == "00" and x[13] in "RGB" and
              x[17:] == "NE" for x in seeds) and all(x[13] == "X" for x in records[len(seeds):]),
          "invalid session")
    return ("\n".join(records) + "\n.\n").encode("ascii")


def original(program, records):
    with tempfile.TemporaryDirectory() as tmp:
        result = subprocess.run([str(program)], input=payload(records), cwd=tmp,
                                env={"LC_ALL": "C", "PATH": "/usr/bin:/bin"},
                                capture_output=True, timeout=5, check=True)
    lines = result.stdout.splitlines(keepends=True)
    check(not result.stderr and len(lines) == len(records) and
          all(LINE.fullmatch(x) and [len(f) for f in x[:-1].split(b"|")] == WIDTHS for x in lines),
          "reference response")
    check(sum(x.startswith(b"SAVE|") for x in lines) <= 20, "session item cap")
    return lines


def reference(program, records):
    first = original(program, records)
    second = original(program, records)
    check(first == second, "reference disagreement")
    return first
