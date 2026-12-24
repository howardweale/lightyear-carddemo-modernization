"""Rehydrate one frozen public pack and check its complete file inventory."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import sys
from urllib.request import urlopen

ROOT = Path(__file__).resolve().parent
CATALOG = {
    "development": ("HiNoLuGi/big-iron-inn", "aabbd098231cecf900001ca153c00b6776527043",
                    "3b8973db66e6495f8fc39d2e251ef2fd8be1325fc4eaa41ab62295e35b9e1290"),
    "transfer": ("cicsdev/cics-genapp", "f6f3f4b2580d31b7d8dcc31ce3e3676f4cceaaaa",
                 "a06fcc5503bd717cd525ae74314ccd83e3056e280e2b609efca0733085651166"),
}


def prepare(stage, dest):
    owner, sha, freeze = CATALOG[stage]
    data = (ROOT / stage / "INVENTORY.json").read_bytes()
    if hashlib.sha256(data).hexdigest() != freeze:
        raise ValueError("unexpected inventory")
    manifest = json.loads(data)
    if (manifest["repository"], manifest["commit"]) != (owner, sha):
        raise ValueError("unexpected upstream")
    dest.mkdir(parents=True, exist_ok=False)
    (dest / "INVENTORY.json").write_bytes(data)
    for name, digest in manifest["sha256"].items():
        target = dest / name
        if not target.resolve().is_relative_to(dest.resolve()):
            raise ValueError("out of scope entry")
        target.parent.mkdir(parents=True, exist_ok=True)
        if name.startswith("source/"):
            path = name.removeprefix("source/")
            url = f"https://raw.githubusercontent.com/{owner}/{sha}/{path}"
            with urlopen(url, timeout=15) as resp:
                if resp.url != url or resp.status != 200:
                    raise ValueError("unexpected upstream response")
                content = resp.read(1 << 20)
            target.write_bytes(content)
        else:
            shutil.copyfile(ROOT / (stage if name == "SCOPE.md" else "common") / name, target)
        if hashlib.sha256(target.read_bytes()).hexdigest() != digest:
            raise ValueError("input drift for " + name)


if __name__ == "__main__":
    if os.environ.get("GITHUB_ACTIONS") != "true" or os.environ.get("RUNNER_ENVIRONMENT") != "github-hosted":
        raise SystemExit("hosted CI only")
    prepare(sys.argv[1], Path(sys.argv[2]))
