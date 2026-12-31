"""Isolated offline entry point. Install this reviewed launcher independently of the evidence."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import stat
import subprocess
import sys
import tempfile


def sha(data):
    return hashlib.sha256(data).hexdigest()


def canonical(value):
    return json.dumps(value, sort_keys=True, ensure_ascii=False, allow_nan=False,
                      separators=(",", ":")).encode()


def require(ok):
    if not ok:
        raise ValueError("Invalid audit package")


def pin(value):
    require(isinstance(value, str) and re.fullmatch("[a-f0-9]{64}", value))
    return value


def read(path, limit, expected=None):
    # The custodian must supply an immutable directory, including all parents.
    path = Path(path)
    require(path.absolute() == path.resolve(strict=True))
    info = path.lstat()
    require(stat.S_ISREG(info.st_mode) and not getattr(info, "st_file_attributes", 0) & 0x400
            and info.st_nlink == 1 and info.st_size <= limit)
    fd = os.open(path, os.O_RDONLY | getattr(os, "O_BINARY", 0) |
                 getattr(os, "O_NOFOLLOW", 0) | getattr(os, "O_NONBLOCK", 0))
    with os.fdopen(fd, "rb") as source:
        require(os.path.samestat(info, os.fstat(fd)))
        raw = source.read(limit + 1)
    require(len(raw) == info.st_size and (expected is None or sha(raw) == pin(expected)))
    return raw


def audit(folder, judge_key, witness_key, order_pin, receipt_pin, verifier_pin):
    from importlib.metadata import version

    pin(order_pin)
    pin(receipt_pin)
    pin(verifier_pin)
    require(sys.version_info >= (3, 11) and version("cryptography").startswith("46."))
    folder = Path(folder)
    order_bytes = read(folder / "order.json", 65536, order_pin)
    order = json.loads(order_bytes)
    require(canonical(order) == order_bytes and
            set(order) == {"schema", "bindings", "judge", "observer", "verifier", "controls",
                           "python", "cryptography"}
            and order["python"] == platform.python_version()
            and order["cryptography"] == version("cryptography")
            and order["schema"] == "prism-single/1" and order["verifier"] == verifier_pin)
    completion = read(folder / "complete.json", 65536)
    # Only verified code reaches the interpreter. Never execute from the supplied directory.
    files = {
        "prism.pyz": read(folder / "prism.pyz", 2 << 20, verifier_pin),
        "bindings.json": canonical(order["bindings"]),
        "judge.pem": read(judge_key, 65536, pin(order["judge"])),
        "observer.pem": read(witness_key, 65536, pin(order["observer"])),
        "bundle.json": read(folder / "bundle.json", 8 << 20),
    }
    with tempfile.TemporaryDirectory() as work:
        for name, content in files.items():
            with (Path(work) / name).open("xb") as stream:
                stream.write(content)
        env = {k: os.environ[k] for k in ("SYSTEMROOT", "WINDIR", "SystemDrive") if k in os.environ}
        result = subprocess.run(
            [sys.executable, "-I", "-B", "prism.pyz", "bundle.json", "bindings.json",
             "judge.pem", "observer.pem", "--receipt-sha256", receipt_pin],
            cwd=work, stdin=subprocess.DEVNULL, capture_output=True, env=env,
            timeout=60, check=True)
    verified = json.loads(result.stdout)
    require(sha(canonical(verified)) == receipt_pin and verified["schema"] == "prism-settlement/3"
            and verified["controls"] == order["controls"] and verified["bindings"] == order["bindings"]
            and verified["verdict"] in ("equivalent", "divergent", "indeterminate"))
    require(completion == canonical(dict(
        schema="prism-single-result/1", order=order_pin, verifier=verifier_pin, receipt=receipt_pin,
        verdict=verified["verdict"], steps=verified["steps"], differences=len(verified["differences"]),
        release_authorized=False)))
    return dict(schema="prism-audit/1", replay="reproduced", order=order_pin,
                receipt=receipt_pin, verifier=verifier_pin, verdict=verified["verdict"],
                steps=verified["steps"], differences=len(verified["differences"]),
                python=platform.python_version(), cryptography=version("cryptography"),
                release_authorized=False)


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    for name in ("folder", "judge_key", "witness_key"):
        parser.add_argument(name, type=Path)
    for name in ("order", "receipt", "verifier"):
        parser.add_argument("--" + name + "-sha256", action="append", required=True)
    args = parser.parse_args()
    groups = [args.order_sha256, args.receipt_sha256, args.verifier_sha256]
    try:
        require(all(len(group) == 1 for group in groups))
        summary = audit(args.folder, args.judge_key, args.witness_key, *(g[0] for g in groups))
    except (OSError, ValueError, KeyError, TypeError, AttributeError, ImportError, RuntimeError,
            OverflowError, subprocess.SubprocessError):
        parser.exit(2, "Audit refused. Check the independent pins, runtime and evidence.\n")
    print(canonical(summary).decode("ascii"))


if __name__ == "__main__":
    main()
