import os
from pathlib import Path
from lightyear_spectrum.core import Inputs, digest, encode

ROOT = Path(os.environ["SPECTRUM_FIXTURE_ROOT"]).resolve()
MANIFEST = Path(os.environ.get("SPECTRUM_MANIFEST_PATH", ROOT / "outputs/ACQUISITION-MANIFEST"))
PIN = "4bd8d7ddeae4031a3437d9dd923ecbf0a77896032f85e2cbd54b6f259db77ad8"

def inputs():
    return Inputs(ROOT, MANIFEST.read_bytes(), PIN)


def rehash(row):
    row.pop("content_hash", None)
    row["content_hash"] = digest(encode(row))
    return row


def proposition(**changes):
    row = {"program": "fixture", "entry": "entry", "case": "public-fixture",
           "condition": "only this input", "claim": "exact observed effect", "scope": "fixture",
           "source": {}, "observation": {}, "representation": {}, "applicability": {}}
    row.update(changes)
    return row
