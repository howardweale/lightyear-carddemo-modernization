"""Exact post-freeze comparison. The caller supplies qualified isolated executors."""
import base64
import hashlib

from tools.posttran_private.generator import WIDTHS, before_images, input_digest
from .schema import canonical, digest, fields, pin, require

ARMS = ("graph-on", "graph-off")


def observation(row):
    fields(row, ("dds", "rc", "stdout", "stderr"))
    fields(row["dds"], WIDTHS)
    require(type(row["rc"]) is int, "observation-rc")
    for name, value in [*row["dds"].items(), ("stdout", row["stdout"]), ("stderr", row["stderr"])]:
        if name in WIDTHS and value is None:
            continue
        require(isinstance(value, str) and len(value) <= 1398104, "observation-size")
        raw = base64.b64decode(value, validate=True)
        require(base64.b64encode(raw).decode("ascii") == value, "observation-encoding")
        if name in WIDTHS:
            require(len(raw) % WIDTHS[name] == 0, "record-width")
    return canonical(row)


def aggregate(freeze, seed, oracle, candidate, retain=None):
    require(type(seed) is bytes and len(seed) == 32, "verified-seed")
    eligible = {arm: row for arm, row in freeze["arms"].items()
                if row["status"] == "PUBLIC_COMPLETE_HIDDEN_PENDING"}
    scores = {arm: 0 for arm in eligible}
    trace = hashlib.sha256(b"POSTTRAN-BEACON-REPLAY-v1\0")
    for i in range(64):
        if not eligible:
            break
        inputs = before_images(seed, i)
        # Independent fresh reference sandboxes; the reviewed exporter enforces the RC table,
        # reference stop conditions, all six DDs and the expected RC12 stream contract.
        expected = observation(oracle(dict(inputs), i // 4))
        require(expected == observation(oracle(dict(inputs), i // 4)), "oracle-nondeterminism")
        case = {"index": i, "input": input_digest(inputs), "oracle": digest(expected), "arms": {}}
        for arm, row in eligible.items():
            pin(row["jar"])
            actual = observation(candidate(arm, row["operation"], row["jar"], dict(inputs)))
            scores[arm] += int(expected == actual)
            case["arms"][arm] = digest(actual)
        case_raw = canonical(case)
        if retain is not None:
            require(retain(i, case_raw) == digest(case_raw), "case-retention")
        trace.update(case_raw)
    return {arm: ({"matched": scores[arm], "total": 64} if arm in scores else
                  {"status": "PUBLIC_FAIL", "total": 0}) for arm in ARMS}, trace.hexdigest()
