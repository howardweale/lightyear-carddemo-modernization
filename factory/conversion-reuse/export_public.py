"""Write only bounded public-generation files to standard runner logs, never scoring data."""
import base64
import hashlib
import os
from pathlib import Path
import sys
import zlib

if os.environ.get("GITHUB_ACTIONS") != "true" or os.environ.get("RUNNER_ENVIRONMENT") != "github-hosted":
    raise SystemExit("hosted CI only")

root = Path(sys.argv[1])
for stage in ("controls", "development", "transfer"):
    folder = root / stage
    for filename in ("receipt.json", "trace.json", "Candidate.java"):
        f = folder / filename
        if not f.exists():
            continue
        if f.is_symlink() or not f.is_file() or f.stat().st_size > 400000:
            raise SystemExit("invalid output")
        data = f.read_bytes()
        armored = base64.b64encode(zlib.compress(data)).decode("ascii")
        prefix = "INQUIRY1 " + stage + " " + filename
        print(prefix, "SHA256", hashlib.sha256(data).hexdigest(), len(data))
        for i in range(0, len(armored), 1000):
            print(prefix, i // 1000, armored[i:i+1000])
        print(prefix, "END")
