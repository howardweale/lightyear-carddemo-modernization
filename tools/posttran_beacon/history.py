"""Read a complete local copy of the small public commitments branch, offline."""
import base64
import json
import os
from pathlib import Path
import re
import subprocess

from cryptography.exceptions import InvalidSignature
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec

from .schema import ENVELOPE, FILENAMES, FREEZE_V2, FREEZE_V3, FUNDING, canonical, digest, fields, pair_key, require


DOMAIN = b"LIGHTYEAR-PUBLIC-COMMITMENTS-v1\x00"
MAX_BLOB = 4 * 1024 * 1024


def publisher(spki, fingerprint):
    require(digest(spki) == fingerprint, "publisher-pin")
    key = serialization.load_der_public_key(spki)
    require(isinstance(key, ec.EllipticCurvePublicKey) and
            isinstance(key.curve, ec.SECP256R1), "publisher-type")
    return key


def signed_statement(blob, key):
    try:
        envelope = json.loads(blob)
    except (ValueError, UnicodeError):
        return None
    if not isinstance(envelope, dict) or envelope.get("schema") != ENVELOPE:
        return None
    # A third party cannot create a conflict with an unauthenticated envelope.
    try:
        raw = base64.b64decode(envelope["statement_b64"], validate=True)
        sig = bytes.fromhex(envelope["signature_der_hex"])
        key.verify(sig, DOMAIN + raw, ec.ECDSA(hashes.SHA256()))
    except (InvalidSignature, KeyError, ValueError, TypeError):
        return None
    fields(envelope, ("schema", "statement_b64", "signature_der_hex"))
    obj = json.loads(raw)
    require(isinstance(obj, dict), "signed-document")
    if obj.get("funding") != FUNDING and obj.get("pair") != pair_key(FUNDING):
        return None
    require(obj.get("schema") in FILENAMES and obj.get("funding") == FUNDING and
            obj.get("pair") == pair_key(FUNDING), "signed-alias")
    require(raw == canonical(obj), "signed-noncanonical")
    return obj["schema"], raw


class History:
    def __init__(self, repository):
        self.repo = Path(repository).resolve(strict=True)

    def git(self, *args):
        env = {k: os.environ[k] for k in ("PATH", "SystemRoot") if k in os.environ}
        env.update(GIT_CONFIG_NOSYSTEM="1", GIT_CONFIG_GLOBAL=os.devnull, GIT_ALLOW_PROTOCOL="",
                   GIT_NO_LAZY_FETCH="1", GIT_NO_REPLACE_OBJECTS="1", LC_ALL="C")
        return subprocess.check_output(["git", "-C", str(self.repo), *args], env=env,
                                       stdin=subprocess.DEVNULL, stderr=subprocess.PIPE)

    def entries(self, commit):
        result = {}
        for row in self.git("ls-tree", "-r", "-z", commit).split(b"\0"):
            if row:
                meta, name = row.split(b"\t", 1)
                mode, kind, oid = meta.decode("ascii").split()
                require(mode == "100644" and kind == "blob", "venue-regular-files")
                result[name.decode("utf-8")] = oid
        return result

    def blob(self, oid):
        require(int(self.git("cat-file", "-s", oid)) <= MAX_BLOB, "venue-blob-size")
        return self.git("cat-file", "blob", oid)

    def audit(self, *, branch, genesis, prior, tip, key, expected, external=(), round_lock=None):
        for oid in (genesis, prior, tip):
            require(isinstance(oid, str) and re.fullmatch("[a-f0-9]{40}", oid), "commit-id")
        require(branch == "main", "venue-branch")
        require(self.git("rev-parse", "refs/heads/main").decode().strip() == tip, "branch-tip")
        require(self.git("rev-parse", "--is-shallow-repository").strip() == b"false", "shallow-history")
        grafts = self.git("rev-parse", "--path-format=absolute", "--git-path", "info/grafts").decode().strip()
        require(not Path(grafts).exists(), "grafted-history")
        parents = [row.split() for row in self.git("rev-list", "--parents", "--topo-order", "--reverse", tip).decode().splitlines()]
        require([r[0] for r in parents if len(r) == 1] == [genesis] and
                prior in {r[0] for r in parents}, "history-replaced")
        seen = set()
        evidence = {}
        immutable = {}
        prefix = f"pairs/{pair_key(FUNDING)}/"

        def collect(blob):
            entry = signed_statement(blob, key)
            if entry is not None:
                kind, raw = entry
                require(evidence.setdefault(FILENAMES[kind], raw) == raw, "duplicate-entitlement-record")

        for ancestry in parents:
            commit = ancestry[0]
            entries = self.entries(commit)
            # Each child keeps all published pair paths from each of its parents.
            scoped = {p: oid for p, oid in entries.items() if p.startswith(prefix)}
            for parent in ancestry[1:]:
                require(immutable[parent].items() <= scoped.items(), "pair-path-replaced")
            immutable[commit] = scoped
            for oid in set(entries.values()) - seen:
                collect(self.blob(oid))
                seen.add(oid)
        for blob in external:
            collect(blob)
        at_tip = immutable[tip]
        if FREEZE_V3 in expected:
            lock_path = prefix + "ROUND-LOCK.json"
            require(isinstance(round_lock, bytes) and lock_path in at_tip and
                    self.blob(at_tip[lock_path]) == round_lock, "public-round-lock")
        for kind, raw in expected.items():
            path = prefix + FILENAMES[kind]
            require(path in at_tip and self.blob(at_tip[path]) == raw, "published-bytes")
            if kind in (FREEZE_V2, FREEZE_V3):
                # Authority is checked by the Tower verifier at the audit boundary.
                require(path + ".signed.json" not in at_tip and FILENAMES[kind] not in evidence,
                        "unexpected-human-freeze")
                continue
            require(evidence.get(FILENAMES[kind]) == raw, "published-signed-bytes")
            require(path + ".signed.json" in at_tip and
                    signed_statement(self.blob(at_tip[path + ".signed.json"]), key) == (kind, raw),
                    "canonical-publisher-envelope")
        return {kind: digest(raw) for kind, raw in expected.items()}
