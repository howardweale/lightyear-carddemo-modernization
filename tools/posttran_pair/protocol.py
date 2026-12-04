"""Public records for a single paired operation. No transport or key access."""
from tools.posttran_pair.cli import require
from datetime import datetime, timezone
import hashlib
import hmac
import json
import os
from pathlib import Path
import re
import stat

FUNDING = "709033314016385aa1373eb7003d15b19dff55bc70d92ba7de47d541735783c1"
FREEZE = "305fa405208a0569b9cb52ef602f562a5b3e5c84a3e5f06e117549b1ae303eb2"
HEX = re.compile("[a-f0-9]{64}")
ACTIONS = {"key-test", "custody", "generate", "publish", "offline-check", "issue-seal-preflight", "launch"}
CAPS = (112000, 128000) + (224000, 240000) * 5


def canonical(value):
    return (json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False) + "\n").encode("ascii")


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def hold(cap):
    return (11 * cap + 1) // 2 + (22 * cap + 99 * 32000 + 3) // 4


def publication_order(raw, published_digest):
    require(sha(raw) == published_digest, "asset-pin")
    obj = json.loads(raw)
    require(raw == canonical(obj) and set(obj) == {"schema", "commitment_sha256"} and
            obj["schema"] == "heldout-public-commitment/1" and
            HEX.fullmatch(obj["commitment_sha256"]), "asset-format")
    if int(published_digest[-1], 16) & 1:
        return ("graph-on", "graph-off")
    return ("graph-off", "graph-on")


def owner_dir(path):
    st = path.lstat()
    require(stat.S_ISDIR(st.st_mode) and stat.S_IMODE(st.st_mode) == 0o700 and st.st_uid == os.getuid(),
            "owner-directory")


def fresh(directory, name, raw):
    owner_dir(directory)
    require(Path(name).name == name and name not in (".", ".."), "receipt-name")
    fd = os.open(directory / name, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o400)
    with os.fdopen(fd, "wb") as stream:
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())
    parent = os.open(directory, os.O_RDONLY | os.O_DIRECTORY)
    try:
        os.fsync(parent)
    finally:
        os.close(parent)


def check_decision(row, expected_action, now):
    require(set(row) == {"schema","action","operation","arm","funding","freeze","bindings",
                         "valid_from","valid_until"} and row["schema"] == "posttran-attended-decision/1",
            "decision-fields")
    require(expected_action in ACTIONS and row["action"] == expected_action and
            row["freeze"] == FREEZE and row["funding"] == FUNDING and HEX.fullmatch(row["operation"]),
            "decision-identity")
    paid = expected_action in {"issue-seal-preflight", "launch"}
    require(row["arm"] in (("graph-on", "graph-off") if paid else ("none",)), "decision-arm")
    mandatory = {
        "key-test": {"challenge","marker","designation","lock","custody"},
        "custody": {"kit","profile","lock"}, "generate": {"kit","lock","profile","custody","proposal","host","recipient"},
        "publish": {"asset","completion","destination"}, "offline-check": {"dummy","kit","sandbox"},
        "issue-seal-preflight": {"asset","publication","binding","intent","approval","proofs","order"},
        "launch": {"asset","publication","binding","intent","approval","proofs","order","preflight","balance"}}
    bindings = row["bindings"]
    require(type(bindings) is dict and set(bindings) == mandatory[expected_action] and
            all(HEX.fullmatch(v) for v in bindings.values()), "decision-bindings")
    start, end = (datetime.fromisoformat(row[k].replace("Z", "+00:00")) for k in ("valid_from","valid_until"))
    require(start.tzinfo and end.tzinfo and start <= now < end, "decision-window")


def issue(directory, row, action, *, confirm, report, clock=lambda: datetime.now(timezone.utc)):
    check_decision(row, action, clock())
    raw = canonical(row)
    digest = sha(raw)
    # No file is issued until confirmation. Recheck the window after the human delay.
    report(raw.decode("ascii").rstrip())
    report("DECISION SHA-256 " + digest)
    require(hmac.compare_digest(confirm(), digest[:16]), "confirmation")
    issued_at = clock()
    check_decision(row, action, issued_at)
    fresh(directory, action + ".issued.json", canonical({"issued_at": issued_at.isoformat(), "sha256":digest}))
    fresh(directory, action + ".json", raw)
    report("ISSUED " + action + " " + digest)
    return digest
