"""Private supervisor boundary. A separate pinned interpreter is the only PIV owner."""
from pathlib import Path
import os
import subprocess

from .schema import digest, require


def sign_once(install, raw):
    # This fresh private directory and immutable interpreter/helper paths are
    # provided by installation. A worker has no access to the directory or stick.
    root = install.private_signing_area()
    source = root / "COMMITMENT.json"
    output = root / "COMMITMENT.json.signed.json"
    py, helper = install.operator_python, install.operator_helper
    require(all(isinstance(p, Path) and p.is_absolute() for p in (root, py, helper)), "signer-path")
    require(digest(py.read_bytes()) == install.operator_python_sha256
            and digest(helper.read_bytes()) == install.operator_helper_sha256, "signer-pin")
    require(not os.path.lexists(output), "envelope-exists")
    with source.open("xb") as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    subprocess.run([str(py), "-I", "-B", str(helper), "--file", str(source),
                    "--file-sha256", digest(raw), "--spki-sha256", install.publisher_sha256],
                   cwd=root, check=True)  # inherited foreground TTY; PIN is never an argument
    return output.read_bytes()
