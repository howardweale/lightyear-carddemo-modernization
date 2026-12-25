"""Validate independent answers, frozen case partitions and execution before grading."""
from collections import Counter
import json
import re

from acquire import HERE
from cases import cases
from observations import authorized, fields, materialize
from oracle import CODES, decide, prepare
from packets import digest, encode
from recovery import schedules

EVIDENCE = "609142a745f8e85a215093b8618dbb644706b679d35e0f582df5b5528510074c"
GROUPS = dict(zip("ABCDEFGHILMNOPQRSTUVWX", (
    1296, 324, 2592, 1296, 540, 1728, 576, 2970, 1320, 756, 792, 648, 1296,
    4140, 900, 1632, 312, 1008, 756, 468, 900, 864), strict=True))
FAMILIES = dict(clean=8892, exception=8934, corrupt=9288)


def population():
    counts, data = Counter(), []
    for family, raw in cases():
        assert re.fullmatch("[A-Z0-9]{139}", raw)
        mid = raw[1:4] if raw[1:4] != "000" else raw[34:37]
        group = mid[1]
        assert mid[0] == "M" and group in GROUPS
        counts[group] += 1
        data.append((f"{group}{counts[group]:04}", family, raw))
    assert counts == GROUPS and list(counts) == list(GROUPS)
    assert Counter(x[1] for x in data) == FAMILIES
    assert len({x[2] for x in data}) == len(data) == 27114
    return data


def agreement(prep, binaries, groups, dataset):
    lines = [r[2] for r in dataset]
    aux = prep.prepare(lines)
    answers = [decide(raw) for raw in lines]
    assert len(binaries) == 2 and len(aux) == len(answers)
    for (label, _, raw), a, reply in zip(dataset, aux, answers, strict=True):
        assert a == prepare(raw), "SQL disagreement " + label
        assert authorized(raw, reply, groups), "writer " + label
    for exe in binaries:
        for row, ref, actual in zip(dataset, answers, prep.run(exe, lines, aux), strict=True):
            assert actual == ref, "legacy disagreement " + row[0]
    return answers


def references(broker, prep, binaries, meta):
    assert digest(encode(meta)) == EVIDENCE
    layout = (HERE / "cc.cpy").read_bytes()
    groups = fields(layout)
    public = materialize(json.loads((HERE / "visible.json").read_bytes()), broker.sources, layout)
    visible = [(v["id"], "public", v["input"]) for v in public]
    assert agreement(prep, binaries, groups, visible) == [v["reply"] for v in public]
    assert all(prepare(v["input"]) == v["aux"] for v in public)

    plans = schedules()
    journeys = [(f"K{i:02}-{j:02}", "journey", row[0] + row[1])
                for i, p in enumerate(plans, 1) for j, row in enumerate(p["rows"], 1)]
    assert len(journeys) == 48
    assert agreement(prep, binaries, groups, journeys) == [r[2] for p in plans for r in p["rows"]]
    data = population()
    for i, left in enumerate((visible, journeys, data)):
        for right in (visible, journeys, data)[:i]:
            for select in (lambda s: s, lambda s: s[:34], lambda s: s[1:4],
                           lambda s: s[34:37], lambda s: s[99:102]):
                assert {select(x[2]) for x in left}.isdisjoint(select(y[2]) for y in right)
    answers = agreement(prep, binaries, groups, data)
    assert {r[:4] for r in answers} == CODES and len(CODES) == 40
    assert {r[4] for r in answers} == set("XRPVB")
    assert set("ABC") <= {r[2][37] for r in data}
    return groups, public, plans, data, answers
