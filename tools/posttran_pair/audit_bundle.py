"""Close an attended sitting from the immutable local receipt files; include full digests only in public readback."""
from datetime import datetime
from pathlib import Path
import json
import os
import stat
from tools.posttran_pair.journal import SEQUENCES, verify_sitting
from tools.posttran_pair.protocol import canonical, fresh, owner_dir, require, sha


def read_leaf(directory, name):
    fd = os.open(directory/name, os.O_NOFOLLOW | os.O_RDONLY | os.O_NONBLOCK)
    with os.fdopen(fd, "rb") as stream:
        st = os.fstat(fd)
        require(stat.S_ISREG(st.st_mode) and st.st_uid == os.getuid() and st.st_nlink == 1
                and stat.S_IMODE(st.st_mode) == 0o400 and st.st_size <= 65536, "unsafe-receipt")
        raw = stream.read(65537)
        require(len(raw) == st.st_size, "receipt-length")
        return raw


def close(directory, sitting, operation, terminal):
    directory = Path(directory)
    owner_dir(directory)
    receipts = []
    missing = False
    for action in SEQUENCES[sitting]:
        try:
            raw = read_leaf(directory, action + ".json")
        except FileNotFoundError:
            missing = True
            continue
        require(not missing, "skipped-decision")
        decision = json.loads(raw)
        require(raw == canonical(decision), "decision-encoding")
        timing = json.loads(read_leaf(directory, action + ".issued.json"))
        require(set(timing) == {"issued_at","sha256"} and sha(raw) == timing["sha256"], "issued-readback")
        receipts.append({"decision":decision, **timing})
    raw = canonical({"schema":"posttran-closed-sitting/1", "sitting":sitting, "operation":operation,
                     "terminal":terminal, "receipts":receipts})
    verify_sitting(raw, sha(raw))
    fresh(directory, "SITTING.json", raw)
    return sha(raw)
