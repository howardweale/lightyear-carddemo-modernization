"""Assemble the same public packs with Git blobs instead of per-file HTTP reads."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

BASE = Path(__file__).resolve().parent.parent / "conversion-reuse"
sys.path.insert(0, str(BASE))
import pack
import runner as r


def prepare(stage, temp):
    owner, commit, pin = pack.CATALOG[stage]
    inventory = r.checked(BASE / stage / "INVENTORY.json", pin)
    meta = json.loads(inventory.read_bytes())
    r.require((meta["repository"], meta["commit"]) == (owner, commit), "source changed")
    dest = temp / stage
    dest.mkdir()
    shutil.copyfile(inventory, dest / inventory.name)

    with tempfile.TemporaryDirectory(dir=temp) as cache:
        def git(*args):
            return subprocess.run(["git", "-c", "credential.helper=", *args], cwd=cache, check=True,
                                  env={**os.environ, "GIT_TERMINAL_PROMPT": "0"},
                                  stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, timeout=90).stdout

        git("init", "--bare", "--quiet")
        git("fetch", "--quiet", "--no-tags", "--no-recurse-submodules", "--depth=1",
            f"https://github.com/{owner}.git", commit)
        r.require(git("rev-parse", "FETCH_HEAD").decode().strip() == commit, "wrong revision")
        for name, expected in meta["sha256"].items():
            target = dest / name
            r.require(target.resolve().is_relative_to(dest.resolve()), "outside pack")
            target.parent.mkdir(parents=True, exist_ok=True)
            if name.startswith("source/"):
                data = git("cat-file", "blob", commit + ":" + name.removeprefix("source/"))
                r.require(len(data) <= r.LIMIT, "oversized public file")
                target.write_bytes(data)
            else:
                shutil.copyfile(BASE / (stage if name == "SCOPE.md" else "common") / name, target)
            r.checked(target, expected)
    r.verify_pack(dest, stage)
    print(stage, "verified", pin, flush=True)


if __name__ == "__main__":
    r.require(os.environ.get("GITHUB_ACTIONS") == "true" and
              os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
              os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "hosted first attempt only")
    for stage in ("development", "transfer"):
        prepare(stage, Path(os.environ["RUNNER_TEMP"]))
