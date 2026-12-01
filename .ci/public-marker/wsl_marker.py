"""Read/write only fixed public-marker leaves in the new NTFS scratch directory."""
from contextlib import ExitStack
import errno
import hashlib
import json
import os
import pwd
import re
import stat
import sys
import time
from protocol import Link, Refusal, raw as r1raw
from pathlib import Path

BASE = Path("/mnt/c/Program Files/Lightyear-Public-Exchange-R5")
SCRATCH = Path("/mnt/c/Users/Public/Documents/Lightyear-Public-DrvFS-Check-R5")
MARK = hashlib.sha256(b"lightyear/public-cross-boundary-marker/v1").hexdigest()
ZERO = "0" * 64


PUBLIC_REFUSALS = frozenset({
    "ack-changed",
    "ack-write",
    "scratch-bytes",
    "scratch-write-allowed",
    "arguments",
    "challenge-bytes",
    "clock-ahead",
    "clock-still-behind",
    "consumer-obtained-write",
    "expired",
    "foreign-uid",
    "marker-json",
    "marker-size",
    "marker-type",
    "observation-unavailable",
    "overwrite-possible",
    "principal",
    "probe-missing",
    "probe-os-error",
    "probe-permission",
    "read-only-mount",
    "stale-message",
    "standard-uid",
    "timestamp-type",
    "unexpected-mount",
    "unverified-drvfs",
    "wsl-two",
})


PUBLIC_ERRNOS = (
    "EINVAL",
    "EACCES",
    "EPERM",
    "ENOENT",
    "EEXIST",
    "EIO",
    "EROFS",
    "ENOSPC",
    "ENOSYS",
    "EOPNOTSUPP",
    "ELOOP",
    "ENOTDIR",
    "EISDIR",
    "EAGAIN",
    "EBUSY",
    "EXDEV",
)
ERRNO_NAMES = {getattr(errno, name): name for name in PUBLIC_ERRNOS if hasattr(errno, name)}


class ProbeRefusal(ValueError):
    pass


def public_code(exc):
    if (isinstance(exc, (ProbeRefusal, Refusal)) and len(exc.args) == 1
            and isinstance(exc.args[0], str) and exc.args[0] in PUBLIC_REFUSALS):
        return exc.args[0]
    if isinstance(exc, json.JSONDecodeError):
        return "marker-json"
    if isinstance(exc, OSError) and exc.errno in ERRNO_NAMES:
        return "probe-os-error-" + ERRNO_NAMES[exc.errno]
    if isinstance(exc, PermissionError) and exc.errno is None:
        return "probe-permission"
    if isinstance(exc, FileNotFoundError) and exc.errno is None:
        return "probe-missing"
    if isinstance(exc, OSError):
        return "probe-os-error"
    return "observation-unavailable"


def check(condition, reason):
    if not condition:
        raise ProbeRefusal(reason)


def raw(value):
    return (json.dumps(value, sort_keys=True, separators=(",", ":")) + "\n").encode("ascii")


def digest(data):
    return hashlib.sha256(data).hexdigest()


def drvfs(target=BASE):
    check("wsl2" in Path("/proc/sys/kernel/osrelease").read_text().lower(), "wsl-two")
    rows = []
    for s in Path("/proc/self/mountinfo").read_text().splitlines():
        pre, post = s.split(" - ", 1)
        point = pre.split()[4].replace("\\040", " ").rstrip("/") or "/"
        if str(target) == point or str(target).startswith(point.rstrip("/") + "/"):
            rows.append((len(point), point, post, pre))
    _, point, post, pre = max(rows)
    fs, source, options = post.split()[:3]
    check(point == "/mnt/c", "unexpected-mount")
    check(fs.lower() in ("drvfs", "9p") and
          (fs.lower() == "drvfs" or "aname=drvfs" in options.lower()) and
          (source.lower().startswith("c:") or "path=c:" in options.lower()), "unverified-drvfs")
    check("rw" in pre.split()[5].split(","), "read-only-mount")


def read(fd, name):
    f = os.open(name, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK, dir_fd=fd)
    with os.fdopen(f, "rb") as stream:
        st = os.fstat(f)
        check(stat.S_ISREG(st.st_mode) and st.st_nlink == 1 and 0 < st.st_size <= 1024,
              "marker-type")
        value = stream.read(1025)
        check(len(value) == st.st_size, "marker-size")
        return value


def denied(open_fd):
    try:
        fd = open_fd()
    except OSError as exc:
        if exc.errno in (errno.EACCES, errno.EPERM):
            return True
        raise
    os.close(fd)
    return False


def directory(parent, name):
    return os.open(name, os.O_DIRECTORY | os.O_RDONLY | os.O_NOFOLLOW, dir_fd=parent)


def exclusive_leaf(parent, leaf, data, *, readonly=False):
    flags = os.O_CREAT | os.O_EXCL | os.O_WRONLY | os.O_NOFOLLOW
    fd = os.open(leaf, flags, 0o600, dir_fd=parent)
    with os.fdopen(fd, "wb") as stream:
        check(stream.write(data) == len(data), "ack-write")
        stream.flush()
        if readonly:
            os.fchmod(stream.fileno(), 0o444)
        os.fsync(stream.fileno())


def publish_ack(outgoing, expected):
    exclusive_leaf(outgoing, "000.ack", expected)
    # Attempt only creation, with no write or truncate on unexpected success.
    try:
        duplicate = os.open("000.ack", os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW,
                            0o600, dir_fd=outgoing)
    except OSError as exc:
        if exc.errno != errno.EEXIST:
            raise
    else:
        os.close(duplicate)
        raise ProbeRefusal("overwrite-possible")
    check(read(outgoing, "000.ack") == expected, "ack-changed")


def capability_check():
    check(os.geteuid() not in (0, pwd.getpwnam("nobody").pw_uid), "standard-uid")
    drvfs(SCRATCH)
    with ExitStack() as files:
        fd = os.open("/mnt/c", os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
        files.callback(os.close, fd)
        for part in SCRATCH.parent.relative_to("/mnt/c").parts:
            fd = directory(fd, part)
            files.callback(os.close, fd)
        os.mkdir(SCRATCH.name, 0o700, dir_fd=fd)
        scratch = directory(fd, SCRATCH.name)
        files.callback(os.close, scratch)
        return scratch_capabilities(scratch)


def scratch_capabilities(scratch):
    publish_ack(scratch, b"public DrvFS exclusive-create probe\n")
    marker = b"public DrvFS ordinary-open-denial probe\n"
    exclusive_leaf(scratch, "deny-write.marker", marker, readonly=True)
    check(read(scratch, "deny-write.marker") == marker, "scratch-bytes")
    check(denied(lambda: os.open("deny-write.marker", os.O_WRONLY | os.O_NOFOLLOW |
                                 os.O_NONBLOCK, dir_fd=scratch)), "scratch-write-allowed")
    check(read(scratch, "deny-write.marker") == marker, "scratch-bytes")
    return {"schema": "public-drvfs-capability/1", "exclusive_create": True,
            "collision_eexist": True, "bytes_match": True, "ordinary_write_open_denied": True}


def require_fresh(stamp, clock=time.time, sleep=time.sleep):
    check(type(stamp) is int, "timestamp-type")
    age = int(clock()) - stamp
    check(age >= -2, "clock-ahead")
    if age < 0:
        sleep(-age)
        age = int(clock()) - stamp
        check(age >= 0, "clock-still-behind")
    check(age <= 15, "stale-message")


def standard(op):
    check(os.geteuid() != 0 and os.geteuid() != pwd.getpwnam("nobody").pw_uid, "standard-uid")
    drvfs()
    path = os.open("/mnt/c", os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
    descriptors = [path]
    try:
        for part in ("Program Files", BASE.name):
            path = directory(path, part)
            descriptors.append(path)
        incoming = directory(path, "to-wsl")
        descriptors.append(incoming)
        outgoing = directory(path, "to-windows")
        descriptors.append(outgoing)
        first = read(incoming, "000.message")
        stamp = json.loads(first).get("observed_at")
        require_fresh(stamp)
        operation = digest(("lightyear/public-marker/operation/"+op).encode("ascii"))
        link = Link(BASE,"wsl",operation,op,stamp)
        expected = link.message("windows","opening",MARK,stamp)
        check(first == r1raw(expected), "challenge-bytes")
        check(denied(lambda: os.open("000.message", os.O_WRONLY | os.O_NOFOLLOW,
                                     dir_fd=incoming)), "consumer-obtained-write")
        second = r1raw(link.ack(expected))
        publish_ack(outgoing, second)
        return {"phase":"standard","op":op,"challenge_sha256":digest(first),
                "ack_sha256":digest(second),"real_read":True,"consumer_write_denied":True,
                "atomic_no_replace":True}
    finally:
        for fd in reversed(descriptors):
            os.close(fd)


def foreign(op):
    check(os.geteuid() == os.getuid() == pwd.getpwnam("nobody").pw_uid
          and os.geteuid() != 0, "foreign-uid")
    # A lookup denied on a protected ancestor is a valid access denial.
    # The standard and Windows peers establish both exact leaves exist.
    drvfs()
    read_denied = denied(lambda: os.open(BASE/"to-wsl"/"000.message", os.O_RDONLY | os.O_NOFOLLOW))
    write_denied = denied(lambda: os.open(BASE/"to-windows"/"000.ack", os.O_WRONLY | os.O_NOFOLLOW))
    # A separate Linux UID is not a separate Windows principal. Require an
    # observable, disabled Windows-interpreter dispatch before crediting isolation.
    # A missing/masked binfmt mount or unknown registration is inconclusive.
    try:
        table = Path("/proc/sys/fs/binfmt_misc")
        state = (table/"status").read_text().strip()
        registrations = [p for p in table.iterdir() if p.name not in ("register","status")]
        interop = [p.read_text() for p in registrations if "wsl" in p.name.lower()]
        if state == "disabled":
            interop_disabled = True
        elif state == "enabled" and interop:
            interop_disabled = all(v.splitlines()[0] == "disabled" for v in interop)
            others = [p.read_text().lower() for p in registrations if "wsl" not in p.name.lower()]
            interop_disabled &= not any("interpreter /init" in v and v.startswith("enabled") for v in others)
        else:
            interop_disabled = False
    except (OSError, IndexError):
        interop_disabled = False
    return {"phase":"foreign","op":op,"unrelated_uid_read_denied":read_denied,
            "unrelated_uid_write_denied":write_denied,
            "interop_disabled_observed":bool(interop_disabled),
            "same_distro_token_limit":True}


def main():
    if sys.argv[1:] == ["--drvfs-check"]:
        print(raw(capability_check()).decode("ascii").strip())
        return
    check(len(sys.argv) == 3 and sys.argv[1] in ("standard","foreign") and
          re.fullmatch("[0-9a-f]{64}",sys.argv[2]), "arguments")
    result = {"standard":standard, "foreign":foreign}[sys.argv[1]](sys.argv[2])
    print(raw(result).decode().strip())


def run():
    try:
        main()
    except Exception as exc:
        print(raw({"refusal": public_code(exc)}).decode("ascii").strip())
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(run())
