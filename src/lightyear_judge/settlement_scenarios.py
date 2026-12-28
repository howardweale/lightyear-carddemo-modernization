"""Fixed synthetic settlement profile. No expected answers from a supplier."""
from copy import deepcopy
import re

from lightyear_common.settlement import check, digest, label, state
from .settlement import compare, qualify


ENTRIES = ("online", "dispute", "sweep")
MAX_BUILDERS = 4
ERRORS = (LookupError, TypeError, ValueError, AttributeError, OverflowError, RecursionError)
PROBES = (("state", "checkpoint"), ("state", "paid"), ("state", "fee"),
          ("reply", "sent"), ("state", "frozen"), ("state", "balance"))
LEGACY_CONTROLS = dict(clean="equivalent", writer="divergent", cent="divergent",
                       duplicate="divergent", missing="indeterminate", rollback="indeterminate")


def _expected():
    return dict(receipt_controls=digest(LEGACY_CONTROLS), profile="settlement-probes/1",
                clean="equivalent", probes=[[section, key, "divergent", "indeterminate"]
                                            for section, key in PROBES])


def _hex(value, length=64):
    return isinstance(value, str) and re.fullmatch("[0-9a-f]{%d}" % length, value)


def _cases(seed):
    check(isinstance(seed, dict) and set(seed) == {"initial", "steps"})
    initial, steps = seed["initial"], seed["steps"]
    state(initial)
    check(isinstance(steps, list) and len(steps) == 3)
    seen = {initial["receipt"]}
    for entry, cmd in zip(ENTRIES, steps):
        check(isinstance(cmd, dict) and set(cmd) == {"id", "amount", "entry", "cut"}
              and cmd["entry"] == entry and cmd["cut"] == "none"
              and label(cmd["id"]) and cmd["id"] not in seen
              and type(cmd["amount"]) is int and 0 <= cmd["amount"] <= 10**12)
        seen.add(cmd["id"])
    check(steps[0]["amount"] >= 2 and steps[1]["amount"] > 0 and steps[2]["amount"] == 0)
    check(all(0 <= v <= 10**12 for v in initial.values() if type(v) is int)
          and initial["balance"] >= max(initial["frozen"], steps[1]["amount"]))

    def case(name, commands):
        return deepcopy(dict(name=name, plan=dict(initial=initial, steps=commands)))

    for prefix, order in (("payment-first", steps), ("dispute-first", [steps[1], steps[0], steps[2]])):
        yield case(prefix, order)
        for i, cmd in enumerate(order):
            for cut in ("before", "after"):
                yield case(f"{prefix}.{cmd['entry']}.{cut}",
                           order[:i] + [dict(cmd, cut=cut)] + order[i:])
    for name, delta in (("minus-cent", -1), ("plus-cent", 1)):
        yield case(name, [dict(steps[0], amount=steps[0]["amount"] + delta)] + steps[1:])

    # Keep the first batch on disk. Exercise a new posting, changed hold and later sweep.
    free = (f"later{i}" for i in range(7) if f"later{i}" not in seen)
    later = [dict(cmd, id=next(free)) for cmd in steps]
    for name, amount in (("release", 0), ("resize", max(1, steps[1]["amount"] - 1))):
        later[1]["amount"] = 2 if amount == steps[1]["amount"] else amount
        yield case(name, steps + later)


def freeze(common, builders, seed):
    """Create the independent operator contract before seeing any results."""
    check(isinstance(common, dict) and set(common) == {
        "scope", "source", "configuration", "legacy_binary", "legacy_decoder"})
    check(label(common["scope"]) and _hex(common["source"], 40)
          and all(_hex(common[k]) for k in ("configuration", "legacy_binary", "legacy_decoder")))
    check(isinstance(builders, list) and 2 <= len(builders) <= MAX_BUILDERS)
    artifacts, decoders = {common["legacy_binary"]}, {common["legacy_decoder"]}
    for item in builders:
        check(isinstance(item, dict) and set(item) == {"candidate", "replacement_decoder"})
        binary, decoder = item["candidate"], item["replacement_decoder"]
        check(_hex(binary) and _hex(decoder) and binary not in artifacts and decoder not in decoders)
        artifacts.add(binary)
        decoders.add(decoder)
    return deepcopy(dict(schema="settlement-matrix/1", common=common, controls=digest(_expected()),
                         builders=builders, cases=list(_cases(seed))))


def checked(contract, pin):
    """Reconstruct every cell. A pin over a shortened schedule is insufficient."""
    expected = freeze(contract["common"], contract["builders"], contract["cases"][0]["plan"])
    check(_hex(pin) and digest(expected) == pin == digest(contract))
    return expected


def bindings(contract, builder, case):
    return dict(contract["common"], **contract["builders"][builder],
                challenge=digest(contract["cases"][case]["plan"]))


def calibrate():
    """Check the existing judge and independently probe same-status and missing effects."""
    controls = _expected()
    check(qualify() == controls["receipt_controls"])
    initial = dict(merchant="probe", balance=201, frozen=1, paid=0, fee=0,
                   revision=2, checkpoint=0, receipt="prior")
    cmd = dict(entry="sweep", amount=0, id="close", cut="none")
    plan = dict(initial=initial, steps=[cmd])
    written = dict(initial, balance=1, paid=199, fee=1, revision=3, checkpoint=3, receipt="close")
    row = dict(input=cmd, before=initial, commit=True, ack=True, state=written,
               reply=dict(status="ok", writer="sweep", fee=1, sent=199))
    check(compare(plan, [row], [deepcopy(row)]) ==
          dict(verdict=controls["clean"], steps=1, differences=[]))
    for section, field, changed, missing in controls["probes"]:
        trial = deepcopy(row)
        trial[section][field] += 1
        check(compare(plan, [row], [trial]) ==
              dict(verdict=changed, steps=1, differences=[[0, section, field]]))
        del trial[section][field]
        check(compare(plan, [row], [trial]) ==
              dict(verdict=missing, steps=0, differences=[]))
    return digest(controls)
