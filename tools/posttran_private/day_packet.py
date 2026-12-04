"""Prepare public controls for independent review ahead of the attended stage command."""
import argparse
import hashlib
import os
from pathlib import Path
import secrets
import subprocess

from tools import intcalc_private_reference_host as h1
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.production import BIN
from tools.posttran_private.staging import FILES, RECIPIENT, marker


def prepare(args):
    # This optional public-only operation needs separate approval. No model or held-out inputs.
    names = FILES[:-1]
    originals = {n:h1.read(args.inputs/n) for n in names}
    rec = h1.strict(originals["DESIGNATION.json"])
    require(rec["program"] == "POSTTRAN" and "heldout-encryption" in rec["purposes"] and
            sha(rec["public_recipient"].encode("ascii")) == RECIPIENT, "recipient-designation")
    resolved_age = args.age.resolve(strict=True)
    with resolved_age.open("rb") as stream:
        require(hashlib.file_digest(stream,"sha256").hexdigest() == BIN["age"], "age-pin")
        day = dict(schema="posttran-intel-day/1",operation=secrets.token_hex(32),challenge_nonce=secrets.token_hex(32),
                   source_commit=args.commit,source_tree=args.tree,interpreter_sha256=args.interpreter_sha256,
                   image=args.image,members=args.members,key_mount=args.key_mount,valid_from=args.valid_from,
                   valid_until=args.valid_until)
        fd = stream.fileno()
        challenge = subprocess.check_output([f"/proc/self/fd/{fd}","--encrypt","-r",rec["public_recipient"]],
                                            input=marker(day),pass_fds=(fd,),stderr=subprocess.DEVNULL,
                                            env={"LC_ALL":"C"},timeout=30)
    require(0 < len(challenge) <= 4096, "key-test")
    originals["PUBLIC-CHALLENGE.age"] = challenge
    day["files"] = {n:sha(b) for n,b in originals.items()}
    args.output.mkdir(mode=0o700)
    for n,raw in {**originals,"DAY.json":canonical(day)}.items():
        h1.exclusive(args.output/n,raw)
    print("PUBLIC DAY FOR REVIEW",sha(canonical(day)),"MARKER",sha(marker(day)),"CIPHERTEXT",sha(challenge))


if __name__ == "__main__":
    parser=argparse.ArgumentParser()
    for field in ("inputs","age","output"):
        parser.add_argument("--"+field,type=Path,required=True)
    for field in ("commit","tree","interpreter-sha256","image","members","key-mount","valid-from","valid-until"):
        parser.add_argument("--"+field,required=True)
    os.umask(0o077)
    prepare(parser.parse_args())
