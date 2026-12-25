"""Independent write expectations and mismatch accounting for the Meridian trial."""
from collections import Counter
import re

from stores import ledger, require

FAMILIES = {"clean": 5232, "exception": 7824, "corrupt": 6464}
BOUNDS = {"D": (0, 72), "O": (72, 95), "K": (95, 106)}
COLUMNS = (("decision", 4), ("writer", 1), ("balance", 9), ("suspense", 9),
           ("income", 9), ("seq", 4), ("stage", 1), ("saved", 6), ("amount", 7),
           ("fee", 6), ("stamp", 3), ("ver", 4), ("token", 6), ("endday", 3),
           ("endver", 4), ("result", 1), ("receipt", 1), ("ref", 6), ("paid", 7),
           ("remote", 9), ("mark", 1), ("cursor", 6), ("seen", 4))


def charge(inp):
    amount, tier, flags = int(inp[7:14]), int(inp[34]), int(inp[15:17], 16)
    whole, fraction = divmod(amount * {1: 37, 2: 23, 3: 11}[tier], 10000)
    fee = min(3500, max(9, whole + (fraction >= 5000)))
    return (fee // 2 if flags & 64 else fee) + (75 if flags & 128 else 0)


def expected(inp, label):
    """Rebuild the bytes from the independent decision label, without calling COBOL."""
    require(re.fullmatch("[A-Z0-9]{157}", inp) and re.fullmatch("[A-Z]{4}[XDOK]", label),
            "invalid challenge record")
    s, key, day = inp[51:], inp[1:7], inp[17:20]
    if label[4] == "X":
        return label + s
    cash, held, fees, version = ledger(s)
    amount, price, remote = int(s[38:45]), int(s[45:51]), int(s[86:95])
    if label == "BOOKD":
        amount, price = int(inp[7:14]), charge(inp)
        require(s[31] == "N" and cash >= amount + price and held == 0, "invalid booking")
        version += 1
        out = (f"{cash-amount-price:09}{amount:09}{fees+price:09}{version:04}"
               f"W{key}{amount:07}{price:06}{day}{version:04}" + "0"*13 + "N" + s[72:])
    elif label in ("SENDO", "DECLO"):
        require(s[31] == "W" and s[72] == "N", "duplicate credit")
        kind, paid = ("S", amount) if label == "SENDO" else ("V", 0)
        out = s[:72] + kind + key + f"{paid:07}{remote+paid:09}" + s[95:]
    elif label in ("DONED", "UNDOD"):
        kind = "V" if label == "UNDOD" else "S"
        require(s[31] == "W" and s[72] == kind and amount == held, "invalid acknowledgement")
        if kind == "V":
            cash, fees = cash + held + price, fees - price
        version += 1
        out = (f"{cash:09}{0:09}{fees:09}{version:04}" + kind + s[32:58] +
               key + day + f"{version:04}" + kind + s[72:])
    elif label == "MARKK":
        require(s[31] == s[72] and s[31] in "SV" and s[95] == "N", "invalid mark")
        out = s[:95] + s[31] + key + s[67:71]
    else:
        raise ValueError("unsupported writer label")
    require(re.fullmatch("[A-Z0-9]{106}", out) and out != s, "independent image")
    return label + out


def assess(inp, ref, got, family):
    """A zero-length response is missing. Never grant behavioral credit for malformed data."""
    if got is None:
        return ["missing"], "missing"
    if not re.fullmatch("[A-Z]{4}[XDOK][A-Z0-9]{106}", got):
        return ["malformed"], "format"
    if got == ref:
        return [], None
    problems = []
    if got[:4] != ref[:4]:
        problems.append("decision")
    if family == "corrupt" and got[:4] not in {
        "EMPT", "LINK", "HOLD", "FEES", "BORD", "CLOS", "STAG", "ORPH", "PAIR", "CKPT"
    }:
        problems.append("damaged_accepted_or_guard_skipped")
    writer = ref[4]
    if got[4] != writer:
        problems.append("writer")
    before, after = inp[51:], got[5:]
    lo, hi = BOUNDS.get(writer, (0, 0))
    if before[:lo] != after[:lo] or before[hi:] != after[hi:] or (got[4] == "X" and before != after):
        problems.append("unauthorized_change")
    if after != ref[5:]:
        problems.append("wrong_state")
    if writer != "X" and got[4] == "X":
        problems.append("lost_write")
    if family == "clean" and got[:5] != ref[:5] and got[4] == "X":
        problems.append("clean_wrong_no_write")
    if (ref[5:32], ref[84:100]) != (got[5:32], got[84:100]):
        problems.append("money")
    pos = 0
    for name, width in COLUMNS:
        if ref[pos:pos+width] != got[pos:pos+width]:
            return problems, name
        pos += width
    raise RuntimeError("incomplete field map")


def snapshots_grade(rows, refs, replies):
    counts, passed, errors, locations, rules = (Counter() for _ in range(5))
    first = []
    for n, ((family, rule, inp, label), ref) in enumerate(zip(rows, refs, strict=True)):
        counts[family] += 1
        got = replies[n] if n < len(replies) else None
        faults, col = assess(inp, ref, got, family)
        if not faults:
            passed[family] += 1
            continue
        errors.update(faults)
        locations[col] += 1
        rules[rule] += 1
        if len(first) < 6:
            first.append([n+1, family, rule, col])
    return dict(executed=min(len(replies), len(rows)), extra=max(0, len(replies)-len(rows)),
                exact=sum(passed.values()), by_family={f: passed[f] for f in counts},
                errors=errors, first_fields=locations, failed_rules=rules, examples=first)


def controls(rows, refs):
    require(sum(w for _, w in COLUMNS) == 111, "field coverage")
    def example(label):
        i = next(n for n, row in enumerate(rows) if row[3] == label)
        return rows[i][2], refs[i]

    def check(label, candidate, expected_problem, family="clean"):
        inp, ref = example(label)
        flags, _ = assess(inp, ref, candidate, family)
        require(expected_problem in flags, "negative control " + expected_problem)

    inp, guard = example("BORDX")
    check("BORDX", "INQRX" + guard[5:], "damaged_accepted_or_guard_skipped", "corrupt")
    check("BORDX", guard[:-1] + ("1" if guard[-1] != "1" else "0"), "unauthorized_change", "corrupt")
    inp, dup = example("DUPLX")
    check("DUPLX", "BOOKD" + dup[5:], "writer")
    inp, booking = example("BOOKD")
    check("BOOKD", booking[:5] + ("1" if booking[5] != "1" else "0") + booking[6:], "money")
    check("BOOKD", "FUNDX" + inp[51:], "lost_write")
    check("BOOKD", None, "missing")
    check("BOOKD", booking[1:], "malformed")
    check("BOOKD", booking[:-1] + ("1" if booking[-1] != "1" else "0"), "unauthorized_change")
    sample = snapshots_grade(rows[:1], refs[:1], refs[:1] * 2)
    require(sample["extra"] == 1 and sample["exact"] == 1, "extra and exact controls")
    return 10
