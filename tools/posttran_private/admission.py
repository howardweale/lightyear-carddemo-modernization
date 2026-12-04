"""Read the externally anchored lock before opening seed/answer ports."""
from tools.posttran_pair.cli import require
import hashlib
import json
import os
import stat
from contextlib import ExitStack, contextmanager

ROLES = ("generator", "coverage", "oracle", "exporter", "receiver")
HELPERS = ("ACCTFILE", "TCATBALF", "TRANFILE", "XREFFILE")
MEMBERS = (*ROLES, *HELPERS, "age", "runtime_closure", "domain", "generator_policy", "recipient", "suite")
CAP = 64 * 1024 * 1024


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def canonical(obj):
    return (json.dumps(obj, sort_keys=True, separators=(",", ":"), allow_nan=False) + "\n").encode("ascii")


@contextmanager
def verified_members(root, lock_bytes, expected, *, domain):
    require(domain in ("public-test", "private"), "domain")
    require(sha(lock_bytes) == expected, "lock-pin")
    lock = json.loads(lock_bytes)
    require(canonical(lock) == lock_bytes and set(lock) == {"schema", "domain", "members"}
            and lock["schema"] == "posttran-execution-lock/1" and lock["domain"] == domain, "lock-domain")
    members = lock["members"]
    require(type(members) is dict and set(members) == set(MEMBERS), "members")
    with ExitStack() as stack:
        base = os.open(root, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
        stack.callback(os.close, base)
        if domain == "private":
            require(bool(os.fstatvfs(base).f_flag & os.ST_RDONLY), "immutable-mount")
        files = {}
        identities = set()
        for name in MEMBERS:
            meta = members[name]
            require(isinstance(meta, dict) and set(meta) == {"bytes", "sha256"} and
                    type(meta["bytes"]) is int and 0 < meta["bytes"] <= CAP, "member-shape")
            fd = os.open(name, os.O_RDONLY | os.O_NONBLOCK | os.O_NOFOLLOW, dir_fd=base)
            stream = stack.enter_context(os.fdopen(fd, "rb"))
            st = os.fstat(fd)
            identity = (st.st_dev, st.st_ino)
            require(stat.S_ISREG(st.st_mode) and st.st_nlink == 1 and identity not in identities and
                    st.st_size == meta["bytes"], name + "-pin")
            identities.add(identity)
            digest = hashlib.file_digest(stream, "sha256").hexdigest()
            require(digest == meta["sha256"], name + "-pin")
            stream.seek(0)
            files[name] = stream
        yield files
