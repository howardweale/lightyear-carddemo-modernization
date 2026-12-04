"""Frame private inputs and measured answers directly into pinned age encryption."""
import base64
import hashlib
import json
import os
import re
import secrets
import selectors
import time
import subprocess
from zipfile import ZipFile
from tools.posttran_private import generator
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.exporter import capture, volatile_root

SUITE = "6d8bea917371d901877008abff66f251cac38be5221e817d1ece0f05f125125d"
DOMAIN = "f9272e013b0c3d792bf371f3675abd53fef583f87c134e472f8b37dfe78ac992"


def public_ids(handle):
    with ZipFile(handle) as archive:
        catalog = json.loads(archive.read("catalog.json"))
        cases = catalog["cases"]
        require(sorted(cases) == [f"W{i:02}" for i in range(1, 17)], "public-population")
        return {generator.input_digest({dd: archive.read(meta["member"]) for dd, meta in case["dds"].items()})
                for case in cases.values()}


def records(seed, public, observe):
    seen = set(public)
    for i in range(64):
        inputs = generator.before_images(seed, i)
        identity = generator.input_digest(inputs)
        require(identity not in seen, "repeated-input")
        seen.add(identity)
        first = observe(inputs, i // 4)
        require(first == observe(inputs, i // 4), "reference-nondeterminism")
        yield canonical({"index": i, "input_sha256": identity, "before": {
            key: base64.b64encode(raw).decode("ascii") for key, raw in inputs.items()},
            "observed": first})


def exclusive(path):
    return os.fdopen(os.open(path, os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW | os.O_WRONLY, 0o400), "wb")


def write_until(fd, frame, deadline):
    data = memoryview(frame)
    with selectors.DefaultSelector() as poll:
        poll.register(fd, selectors.EVENT_WRITE)
        while data:
            remaining = deadline - time.monotonic()
            require(remaining > 0 and poll.select(remaining), "encryption-deadline")
            try:
                n = os.write(fd, data)
            except BlockingIOError:
                continue
            require(n > 0, "encryption-closed")
            data = data[n:]


def encrypt(handles, lock_sha, operation, scratch, out, deadline):
    # 'out' is a freshly claimed owner-only directory. The custody controller owns claim/postflight.
    volatile_root(scratch)
    require(re.fullmatch("[0-9a-f]{64}", operation) and re.fullmatch("[0-9a-f]{64}", lock_sha), "operation")
    recipient = handles["recipient"].read().decode("ascii").rstrip("\n")
    require(re.fullmatch("age1[023456789acdefghjklmnpqrstuvwxyz]{58}", recipient), "recipient")
    public = public_ids(handles["suite"])
    require(len(public) == 16, "public-identities")
    age = handles["age"].fileno()
    seed = secrets.token_bytes(32)
    commitment = hashlib.sha256()
    with exclusive(out / "answers.age") as sink:
        with subprocess.Popen([f"/proc/self/fd/{age}", "--encrypt", "-r", recipient],
                              stdin=subprocess.PIPE, stdout=sink, stderr=subprocess.DEVNULL,
                              env={"LC_ALL": "C"}, pass_fds=(age,)) as proc:
            try:
                os.set_blocking(proc.stdin.fileno(),False)
                def observe(inputs, stratum):
                    require(time.monotonic() < deadline,"answer-deadline")
                    return capture(scratch, handles, inputs, stratum)
                for frame in records(seed, public, observe):
                    commitment.update(frame)
                    write_until(proc.stdin.fileno(), frame, deadline)
                proc.stdin.close()
                require(proc.wait(timeout=min(60,max(0, deadline-time.monotonic()))) == 0, "encryption")
            finally:
                if proc.poll() is None:
                    proc.kill()
                    proc.wait()
        sink.flush()
        os.fsync(sink.fileno())
    with (out / "answers.age").open("rb") as ciphertext:
        encrypted = hashlib.file_digest(ciphertext, "sha256").hexdigest()
    return {"schema": "posttran-private-completion/1", "operation": operation, "lock_sha256": lock_sha,
            "count": 64, "frames_sha256": commitment.hexdigest(), "ciphertext_sha256": encrypted}
