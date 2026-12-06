"""Operator-only proposal for PR 622. Never run from Factory or CI with hardware."""
import argparse
import base64
import getpass
import hashlib
import json
import logging
import os
from pathlib import Path
import re
import sys
import warnings

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from ykman.device import list_all_devices
from yubikit.core.smartcard import SmartCardConnection
from yubikit.piv import KEY_TYPE, PIN_POLICY, SLOT, TOUCH_POLICY, PivSession

TARGET = SLOT(0x82)
DOMAIN = b"LIGHTYEAR-PUBLIC-COMMITMENTS-v1\x00"
DUMMY = "89462dcf3ebf719b62982b0901639b92073a08a16547e460e242a59a9a901289"
FILES = {"COMMITMENT.json": "posttran-beacon-commitment/3"}


class Refusal(Exception):
    pass


def require(ok, label):
    if not ok:
        raise Refusal(label)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def canonical(obj):
    return (json.dumps(obj, ensure_ascii=True, sort_keys=True, separators=(",", ":"),
                       allow_nan=False) + "\n").encode("ascii")


def publisher(session):
    meta = session.get_slot_metadata(TARGET)
    require(meta.generated and meta.key_type == KEY_TYPE.ECCP256 and
            meta.pin_policy == PIN_POLICY.ALWAYS and meta.touch_policy == TOUCH_POLICY.ALWAYS,
            "slot-metadata")
    key = meta.public_key
    der = key.public_bytes(serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
    return key, der


def sign(session, args):
    require(args.file.name in FILES and re.fullmatch("[0-9a-f]{64}", args.file_sha256)
            and re.fullmatch("[0-9a-f]{64}", args.spki_sha256), "review-pins")
    key, spki = publisher(session)
    require(sha(spki) == args.spki_sha256, "publisher-fingerprint")
    with args.file.open("rb") as f:
        raw = f.read(4 * 1024 * 1024 + 1)
    require(len(raw) <= 4 * 1024 * 1024 and sha(raw) == args.file_sha256, "file-digest")
    obj = json.loads(raw)
    require(isinstance(obj, dict) and canonical(obj) == raw and
            obj.get("schema") == FILES[args.file.name], "canonical-statement")
    require(sys.stdin.isatty() and sys.stdout.isatty() and sys.stderr.isatty(), "interactive-console")
    out = args.file.with_name(args.file.name + ".signed.json")
    require(not os.path.lexists(out), "envelope-exists")
    print("SIGN ONCE", args.file.name, args.file_sha256, flush=True)
    warnings.simplefilter("error", getpass.GetPassWarning)
    session.verify_pin(getpass.getpass("PIV PIN (hidden), then touch the key: "))
    sig = session.sign(TARGET, KEY_TYPE.ECCP256, DOMAIN + raw, hashes.SHA256())
    key.verify(sig, DOMAIN + raw, ec.ECDSA(hashes.SHA256()))
    envelope = canonical({"schema": "posttran-beacon-signed/1",
                          "statement_b64": base64.b64encode(raw).decode("ascii"),
                          "signature_der_hex": sig.hex()})
    with out.open("xb") as f:
        f.write(envelope)
        f.flush()
        os.fsync(f.fileno())
    require(out.read_bytes() == envelope, "envelope-readback")
    print("ENVELOPE_VERIFIED", sha(envelope))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--file", type=Path, required=True)
    parser.add_argument("--file-sha256", required=True)
    parser.add_argument("--spki-sha256", required=True)
    args = parser.parse_args()
    logging.disable(logging.CRITICAL)
    devices = list_all_devices([SmartCardConnection])
    require(len(devices) == 1, "one-device")
    device, _ = devices[0]
    with device.open_connection(SmartCardConnection) as connection:
        session = PivSession(connection)
        require(tuple(session.version)[0] == 5 and tuple(session.version) >= (5, 3, 0), "firmware")
        sign(session, args)


if __name__ == "__main__":
    try:
        main()
    except (Exception, KeyboardInterrupt):
        sys.exit("POSTTRAN MANDATE SIGNATURE REFUSED")
