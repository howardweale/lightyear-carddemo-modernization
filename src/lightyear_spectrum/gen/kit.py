"""Exact acquisition of build flags and the run kit's own probe seeds."""
import json
from pathlib import Path

from .model import ModelError
from .probes import member


def load_kit(root):
    root = Path(root).resolve()
    files = {}

    def read(path):
        target = root / path
        if target.is_symlink() or root not in target.resolve().parents:
            raise ModelError("kit-link-or-escape")
        raw = target.read_bytes()
        files[path] = raw
        return raw

    read("REFERENCE-BUILD-PROFILE.json")
    for pattern in ("probes/*.cob", "probes/*.cbl", "probes/data/*", "reproduce/scripts/*.sh"):
        for path in sorted(root.glob(pattern)):
            if path.is_file():
                read(path.relative_to(root).as_posix())
    for path in sorted(root.glob("witnesses/*/receipt.json")):
        key = path.relative_to(root).as_posix()
        receipt = json.loads(read(key))
        if "program" not in receipt and "programs" not in receipt:
            continue
        folder = key.rsplit("/", 1)[0]
        if "program" in receipt:
            read(folder + "/bindings.tsv")
            for item in receipt.get("inputs", {}).values():
                key = item["path"]
                if not (key.startswith(folder + "/inputs/") or key == folder + "/database.before.json"):
                    raise ModelError("seed-outside-witness-inputs")
                # Validate before opening, not after acquisition.
                if ".." in key.split("/") or "\\" in key or ":" in key:
                    raise ModelError("noncanonical-seed-member")
                read(key)
            database = root / (folder + "/database.before.json")
            if database.exists():
                read(folder + "/database.before.json")
    return files
