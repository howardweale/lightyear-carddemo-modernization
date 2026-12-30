"""Extract field evidence from reviewed free-format COBOL procedure fragments.

The scheduler supplies occurrences and dynamic call bindings, never read/write sets.
Reject statements outside this narrow grammar instead of inferring zero dependencies.
"""
from hashlib import sha256
import re

from lightyear_common.settlement import check, digest, label

NAME = r"[a-z][a-z0-9-]*"
CONTEXT = {"id", "source", "sha256", "entry", "at", "key", "product", "route", "first",
           "last", "day", "condition", "committed", "observed", "targets", "initial"}


def discover(schedule, sources, initial):
    """Record the reads, writes, conditions and calls in each scheduled COBOL fragment.

    Checks each source hash and refuses statements it does not know.
    """
    rows = []
    for item in schedule:
        check(CONTEXT <= set(item) <= CONTEXT | {"binding"}
              and label(item["id"]) and all(type(item[k]) is int for k in ("first", "last", "day"))
              and all(item[k] is None or type(item[k]) is bool for k in ("condition", "committed")))
        raw = sources[item["source"]]
        check(sha256(raw).hexdigest() == item["sha256"])
        row = dict(item, declared=[], reads=[], writes=[], conditional=[], calls=[], dispatch=[],
                   anchors={}, definite=[])
        targets = set()

        def add(kind, field, number):
            if field not in row[kind]:
                row[kind].append(field)
            row["anchors"].setdefault(kind + "/" + field, []).append(number)

        depth = 0
        for pos, line in enumerate(raw.decode("ascii").splitlines(), 1):
            s = " ".join(line.lower().split())
            if not s or s.startswith("*>"):
                continue
            if "line" not in row:
                header = re.fullmatch(rf"procedure division(?: using ((?:{NAME} )*{NAME}))?\.", s)
                check(header)
                row["line"] = pos
                for arg in (header[1] or "").split():
                    add("declared", arg, pos)
            elif m := re.fullmatch(rf"move ({NAME}|[0-9]+) to ({NAME})", s):
                if not m[1].isdigit():
                    add("reads", m[1], pos)
                add("writes", m[2], pos)
                if not depth:
                    row["definite"].append(m[2])
            elif m := re.fullmatch(rf"if ({NAME}) (=|>|<) ([0-9]+|{NAME})", s):
                depth += 1
                add("conditional", m[1], pos)
                if not m[3].isdigit():
                    add("conditional", m[3], pos)
            elif s == "end-if":
                depth -= 1
                check(depth >= 0)
            elif m := re.fullmatch(rf'call "({NAME})"', s):
                add("calls", m[1], pos)
            elif m := re.fullmatch(rf"call ({NAME})", s):
                add("dispatch", m[1], pos)
                targets.add(m[1])
                check(label(item["targets"].get(m[1])))
                add("calls", item["targets"][m[1]], pos)
            elif s == "goback.":
                check(not depth and not row.get("end"))
                row["end"] = pos
            else:
                raise ValueError("Unsupported settlement source statement")
            check(row.get("end", pos) == pos)
        check("end" in row and targets == set(item["targets"]))
        for field, anchor in item["initial"].items():
            check(field in initial and item["key"] == initial["merchant"] and field in row["declared"]
                  and anchor == digest([initial, field]))
        rows.append(row)
    return rows
