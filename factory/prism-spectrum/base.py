"""Shared public acquisition and scoring helpers for hosted CI only."""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[1]
SOURCES = ("desk.cob", "stock.cob", "tariff.cob", "deskrec.cpy")
LINE = re.compile(rb"[A-Z]{2}\|\d{2}\|\d{3}\|\d{8}\|\d{10}\|\d{2}\|\d{2}\|\d{2}\n")


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def emit(kind, data):
    print("PS01", kind, json.dumps(data, ensure_ascii=True, separators=(",", ":")), flush=True)


def start():
    check(os.environ.get("GITHUB_ACTIONS") == "true" and
          os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
          os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "first hosted attempt only")
    pins = json.loads((ROOT / "pins.json").read_bytes())
    for name, expected in pins.items():
        path = REPO / name
        check(path.resolve() == path and sha(path.read_bytes()) == expected, "pinned input changed")
    emit("start", dict(head=os.environ["GITHUB_SHA"], pins=sha((ROOT / "pins.json").read_bytes()),
                       compiler=subprocess.check_output(["cobc", "-V"], text=True).splitlines()[0]))


def compile_original(out, changed=False):
    src = ROOT / "source"
    tariff = ROOT / "change/tariff.cob" if changed else src / "tariff.cob"
    subprocess.run(["cobc", "-free", "-x", "-o", str(out), "desk.cob", "stock.cob", str(tariff)],
                   cwd=src, timeout=45, check=True)


def payload(records):
    return ("\n".join(records) + "\n.\n").encode("ascii")


def original(program, records):
    with tempfile.TemporaryDirectory() as tmp:
        result = subprocess.run([str(program)], input=payload(records), cwd=tmp,
                                capture_output=True, timeout=5, check=True)
    lines = result.stdout.splitlines(keepends=True)
    check(not result.stderr and len(lines) == len(records) and all(LINE.fullmatch(x) for x in lines),
          "invalid reference response")
    return lines
