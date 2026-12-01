"""Synthetic file transport. All host observations come from public fixtures."""
import hashlib
import json
import os
import stat
import tempfile
from pathlib import Path

PEERS = ("wsl", "windows")
ZERO = "0" * 64


class Refusal(Exception):
    pass


def need(ok, code):
    if not ok:
        raise Refusal(code)


def raw(value):
    return (json.dumps(value, ensure_ascii=True, separators=(",", ":"), sort_keys=True,
                       allow_nan=False) + "\n").encode("ascii")


def sha(value):
    return hashlib.sha256(value).hexdigest()


def safe(path):
    """Reject links/junctions on the path inside the temporary fixture tree."""
    info = path.lstat()
    need(not stat.S_ISLNK(info.st_mode) and
         not (getattr(info, "st_file_attributes", 0) & 0x400), "path-redirection")
    return info


def read_leaf(path):
    need(stat.S_ISDIR(safe(path.parent).st_mode), "parent")
    a = safe(path)
    need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_size <= 65536, "leaf")
    with open(path, "rb") as stream:
        b = os.fstat(stream.fileno())
        need(os.path.samestat(a, b), "leaf-swap")
        data = stream.read(65537)
    need(len(data) == a.st_size and os.path.samestat(a, safe(path)), "leaf-changed")
    return data


def publish(path, data):
    safe(path.parent)
    fd, tmp = tempfile.mkstemp(prefix=".writing-", dir=path.parent)
    try:
        with os.fdopen(fd, "wb") as out:
            out.write(data)
            out.flush()
            os.fsync(out.fileno())
        try:
            if os.name=="nt":
                os.rename(tmp,path)  # Windows rename refuses an existing target.
            else:
                import ctypes
                libc=ctypes.CDLL(None,use_errno=True)
                result=libc.renameat2(-100,os.fsencode(tmp),-100,os.fsencode(path),1)
                if result:
                    err=ctypes.get_errno()
                    raise OSError(err,os.strerror(err))
        except FileExistsError as exc:
            raise Refusal("collision") from exc
    finally:
        Path(tmp).unlink(missing_ok=True)


def peer(role):
    need(role in PEERS, "principal")
    return PEERS[1 - PEERS.index(role)]


class Exchange:
    """A fixed peer endpoint. Sender identity is assigned by its adapter."""
    def __init__(self, root, role):
        self.root = Path(root)
        self.role = role

    def leaf(self, recipient, name):
        safe(self.root)
        safe(self.root / recipient)
        return self.root / recipient / name

    def put(self, recipient, name, row):
        need(recipient == peer(self.role), "acl-write")
        publish(self.leaf(recipient, name), raw(row))

    def get(self, recipient, name):
        need(self.role in PEERS and recipient == self.role, "acl-read")
        data = read_leaf(self.leaf(recipient, name))
        parsed = json.loads(data)
        need(raw(parsed) == data, "encoding")
        return parsed


class Link:
    def __init__(self, root, role, operation, nonce, start):
        self.x = Exchange(root, role)
        self.role = role
        self.operation, self.nonce = operation, nonce
        self.start, self.end = start, start + 7200
        self.seq, self.previous = 0, ZERO

    def message(self, sender, phase, payload_sha, now):
        need(self.start <= now < self.end, "expired")
        return dict(schema="public-window-message/1", operation=self.operation,
                    window_nonce=self.nonce, sender=sender, seq=self.seq, phase=phase,
                    previous_ack=self.previous, payload_sha256=payload_sha,
                    observed_at=now, deadline=self.end, checks=["synthetic-observation"])

    def send(self, phase, payload_sha, now):
        msg = self.message(self.role, phase, payload_sha, now)
        self.x.put(peer(self.role), f"{self.seq:03}.message", msg)
        return msg

    def accept(self, phase, payload_sha, now):
        msg = self.x.get(self.role, f"{self.seq:03}.message")
        seen = msg.get("observed_at")
        need(type(seen) is int and seen <= now < self.end and now - seen <= 15, "stale")
        expected = self.message(peer(self.role), phase, payload_sha, seen)
        need(msg == expected, "join")
        ack = self.ack(msg)
        self.x.put(peer(self.role), f"{self.seq:03}.ack", ack)
        self.advance(ack)
        return msg

    def ack(self, msg):
        return {"schema": "public-window-ack/1", "seq": self.seq,
                "operation": self.operation, "nonce": self.nonce, "receiver": peer(msg["sender"]),
                "message_sha256": sha(raw(msg))}

    def confirm(self, msg):
        ack = self.x.get(self.role, f"{self.seq:03}.ack")
        need(ack == self.ack(msg), "ack")
        self.advance(ack)

    def advance(self, ack):
        self.previous = sha(raw(ack))
        self.seq += 1
