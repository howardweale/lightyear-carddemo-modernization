"""Frame accounting for every scheduled decision. Never print returned bytes."""
from collections import Counter
from contextlib import closing
import re

from legacy import connect
from observations import authorized
from recovery import complete, durable, seed
from sandbox import BadReply

FRAME = re.compile(rb"[A-Z]{4}[XRPVB][A-Z0-9]{105}")


def evaluate(blob, status, dataset, expected, groups):
    frames = blob.split(b"\n")
    partial = bool(frames[-1])
    if not partial:
        frames.pop()
    counts = {family: Counter() for _, family, _ in dataset}
    # One byte of flags per row, in the fixed private then public order.
    # 1 status, 2 writer, 4 merchant, 8 item, 16 unauthorized transition,
    # 32 malformed, 64 exception, 128 missing. Compilation failure is unrun.
    flags = bytearray(len(dataset))
    changed, first = Counter(), []
    for i, ((label, family, raw), reply) in enumerate(zip(dataset, expected, strict=True)):
        if i >= len(frames):
            grade = "unrun" if status == "compile" else "missing"
            flags[i] = 128
        elif partial and i == len(frames) - 1:
            flags[i], grade = 32, "malformed"
        elif frames[i] == b"!ERROR":
            flags[i], grade = 64, "exception"
        elif not FRAME.fullmatch(frames[i]):
            flags[i], grade = 32, "malformed"
        elif frames[i] == reply.encode("ascii"):
            grade = "exact"
        else:
            grade = "mismatch"
            text = frames[i].decode("ascii")
            for name, lo, hi, bit in (("status", 0, 4, 1), ("writer", 4, 5, 2),
                                      ("merchant", 5, 70, 4), ("item", 70, 110, 8)):
                if text[lo:hi] != reply[lo:hi]:
                    changed[name] += 1
                    flags[i] |= bit
            if not authorized(raw, text, groups):
                changed["unauthorized"] += 1
                flags[i] |= 16
        if grade != "exact" and len(first) < 8:
            first.append([label, grade, flags[i]])
        counts[family][grade] += 1
    extra = max(0, len(frames) - len(dataset))
    good = not first and not extra and not partial and status == "ok"
    return (dict(ok=good, status=status, results=counts, received=min(len(frames), len(dataset)),
                 extra=extra, partial=partial, first=first, changed=changed), bytes(flags))


def controls(groups, public, root, plan):
    v = public[0]
    target = v["reply"].encode("ascii")
    valid = target + b"\n"
    assert v["reply"][:4] == "BOOK"

    def check(data, status="ok"):
        return evaluate(data, status, [("one", "twin", v["input"])], [v["reply"]], groups)[0]

    assert check(valid)["ok"]
    for wire, code in ((b"", "missing"), (target, "malformed"), (b"\n", "malformed"),
                       (valid[1:], "malformed"), (b"!ERROR\n", "exception"),
                       (b"FAIL" + valid[4:], "mismatch"), (target[:4] + b"X" + valid[5:], "mismatch")):
        result = check(wire)
        assert not result["ok"] and result["results"]["twin"][code] == 1
    assert check(b"FAIL" + valid[4:])["changed"] == {"status": 1}
    assert check(target[:4] + b"X" + valid[5:])["changed"]["unauthorized"] == 1
    assert check(b"", "compile")["results"]["twin"]["unrun"] == 1
    assert not check(valid * 2)["ok"] and check(valid * 2)["extra"] == 1
    assert not check(valid, "exit")["ok"]

    # Write the confirmed first committed image, read from a new connection,
    # then damage one field in a separate committed transaction.
    expected = plan["rows"][0][-1]
    seed(root, expected)
    durable(root, expected)
    with closing(connect(root)) as db, db, db.cursor() as cur:
        cur.execute("UPDATE payout_merchant SET image=overlay(image placing '99999' from 10 for 5)")
        assert cur.rowcount == 1
    try:
        durable(root, expected)
    except BadReply as e:
        assert str(e) == "durable-mismatch"
    else:
        raise AssertionError("accepted corrupt state")
    assert complete(plan, plan["required"].copy())
    for k in ("blocked", "before_commit_kills", "lost_acks", "readbacks"):
        assert not complete(plan, dict(plan["required"], **{k: plan["required"][k]-1}))
    return dict(frame_and_decision=10, durable=1, recovery=4)
