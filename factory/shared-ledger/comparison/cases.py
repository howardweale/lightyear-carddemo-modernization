"""Independent restored inputs for Crosscurrent. Iteration is the only entry."""

from itertools import product


_LAYOUT = (
    ("op", 1), ("mid", 3), ("key", 4), ("day", 4), ("ticket", 5),
    ("mwant", 5), ("iwant", 3), ("amount", 7), ("flag", 1), ("fault", 1),
    ("account", 3), ("plan", 1), ("gate", 1), ("today", 4), ("mrev", 5),
    ("free", 8), ("held", 8), ("pool", 8), ("paid", 8), ("limit", 8),
    ("phase", 1), ("bseq", 5), ("bbase", 5),
    ("owner", 3), ("ref", 4), ("state", 1), ("irev", 3), ("face", 7),
    ("bond", 7), ("speed", 1), ("stamp", 4), ("iseq", 5), ("ibase", 5),
)
_TEXT = (
    "op", "mid", "key", "flag", "fault", "account", "plan", "gate",
    "phase", "owner", "ref", "state", "speed",
)
_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
_MAX = 99_999_999
_REFS = ("0001", "0X00", "A02Z", "9999", "ZZZZ", "1000")
_TERMS = (
    (1, 1, "N"), (5, 1, "E"), (80, 80, "E"), (75_001, 74_999, "N"),
    (123_457, 3921, "N"), (4_999_995, 1, "E"), (5_000_000, 777_777, "E"),
    (9_999_999, 9_999_999, "N"),
)

# Phase, batch ticket, revisions since batch base, revisions since item
# base, age in days. Include both sides of a sweep and of a close.
_PERIODS = (
    ("0", 0, None, 1, 0),
    ("1", 73, 1, 2, 0),
    ("1", 870, 2, 7, 5),
    ("1", 3, 9, 3, 0),
    ("0", 6, 2, 6, 1),
    ("0", 99_999, 4, 1, 0),
)


def _mid(group, lane):
    return "M" + group + _ALPHABET[lane]


def _merchant(mid, plan, *, gate="O", today=381, mrev=2400, free=32_000_000,
              held=0, pool=0, paid=0, limit=_MAX, phase="0", bseq=0, bbase=0):
    return dict(account=mid, plan=plan, gate=gate, today=today, mrev=mrev,
                free=free, held=held, pool=pool, paid=paid, limit=limit,
                phase=phase, bseq=bseq, bbase=bbase)


def _slot(mid, ref="0000"):
    return dict(owner=mid, ref=ref, state="U", irev=0, face=0, bond=0,
                speed="0", stamp=0, iseq=0, ibase=0)


def _position(mid, ref, state, rev, terms, stamp, seq, base):
    face, bond, speed = terms
    return dict(owner=mid, ref=ref, state=state, irev=rev, face=face,
                bond=bond, speed=speed, stamp=stamp, iseq=seq, ibase=base)


def _dated(mid, plan, period, state, terms, rev, seq, *, today=381,
           mrev=2400, **balances):
    phase, batch, gap, distance, age = _PERIODS[period]
    bank = _merchant(mid, plan, today=today, mrev=mrev, phase=phase,
                     bseq=batch, bbase=0 if gap is None else mrev - gap,
                     **balances)
    if state == "U":
        item = _slot(mid, _REFS[period])
    else:
        item = _position(mid, _REFS[period], state, rev, terms,
                         today - age, seq, mrev - distance)
    return bank, item


def _fresh(op, bank, item, *, ticket=91_000, request=83, speed="N", fault="0"):
    amount = {"R": request, "P": item["face"]}.get(op, 0)
    command = dict(op=op, mid=bank["account"], key=item["ref"], day=bank["today"],
                   ticket=0 if op == "I" else ticket, mwant=bank["mrev"],
                   iwant=item["irev"], amount=amount,
                   flag=speed if op == "R" else "0", fault=fault)
    return command | bank | item


def _twins(control, edits):
    # Every edit starts from the same intact, fresh command and locked rows.
    yield "clean", control
    for patch in edits:
        yield "corrupt", control | patch


def _request_bands():
    amounts = {
        "N": (1, 2, 26, 27, 39, 40, 41, 53, 54, 79, 80, 81,
              159, 160, 161, 9999, 10_000, 10_001, 99_999, 1_000_001,
              4_999_999, 5_000_000, 5_000_001, 9_999_999),
        "E": (5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 75,
              80, 85, 195, 200, 205, 395, 400, 405, 10_005, 2_500_000,
              4_999_995, 5_000_000),
    }
    for plan, speed in product("ABC", "NE"):
        for n, amount in enumerate(amounts[speed]):
            mid = _mid("A", n)
            paid = (0, 1, 77_777_777, 804_021)[n % 4]
            for band, pressure in product((-1, 0, 1), repeat=2):
                room = 2 * amount + band
                bank = _merchant(mid, plan, paid=paid, limit=paid + room,
                                 held=room + pressure, pool=amount + 1,
                                 today=9 + n * 397, mrev=11 + n * 101)
                yield "clean", _fresh("R", bank, _slot(mid, _REFS[n % 6]),
                                      ticket=1 + n, request=amount, speed=speed)


def _cash_windows():
    # Hand-selected funding windows. Move source and destination independently.
    windows = (
        ("N", 1, 2), ("N", 40, 41), ("N", 41, 43), ("N", 80, 81),
        ("N", 81, 85), ("N", 9_999_999, 10_249_999),
        ("E", 5, 6), ("E", 25, 26), ("E", 40, 41), ("E", 80, 83),
        ("E", 200, 210), ("E", 5_000_000, 5_187_500),
    )
    for n, (speed, amount, funds) in enumerate(windows):
        mid = _mid("B", n)
        for plan, source, space in product("ABC", (-1, 0, 1), (-1, 0, 1)):
            bank = _merchant(mid, plan, free=funds + source, held=_MAX - funds - space,
                             paid=392, limit=392 + amount * (1 + n % 2))
            yield "clean", _fresh("R", bank, _slot(mid, "7UN0"), request=amount,
                                  speed=speed, ticket=99_998)


def _settlements():
    # Exercise stored terms independently of the current plan and age.
    for n, terms in enumerate(_TERMS):
        mid = _mid("C", n)
        face, bond, _ = terms
        total = face + bond
        edges = (
            ("O", face, bond, total), ("D", face + 1, bond + 1, total + 1),
            ("F", face, bond, total), ("O", face - 1, bond, total),
            ("D", face, bond - 1, total), ("D", face, bond, total - 1),
        )
        for plan, period, edge in product("ABC", range(6), edges):
            gate, room, pool_space, free_space = edge
            bank, item = _dated(mid, plan, period, "H", terms, 1 + 2 * n, 50 + n,
                                gate=gate, held=total + period, paid=_MAX - room,
                                free=_MAX - free_space, pool=_MAX - pool_space)
            for op in "PVI":
                yield "clean", _fresh(op, bank, item, ticket=51 + n)


def _sweeps():
    # Pool and available space. Small residues, decimal carries and wide products.
    sizes = (
        (0, 1), (1, 1), (3, 1), (4, 1), (5, 1), (6, 1), (9, 2), (10, 1),
        (11, 3), (19, 3), (20, 4), (21, 6), (99, 9), (100, 30),
        (101, 20), (9999, 1999), (10_000, 1000), (10_001, 3000),
        (1_073_742, 214_748), (9_999_999, 999_999), (10_000_000, 3_000_000),
        (50_000_005, 10_000_001), (99_999_998, 29_999_999), (_MAX, 19_999_999),
    )
    for n, (pool, space) in enumerate(sizes):
        mid = _mid("D", n)
        room = (1, 501, 10_000_001, 97_000_000)[n % 4]
        for plan, delta, prior, free in product(
            "ABC", (-1, 0, 1), (False, True), (0, _MAX - space, _MAX - space + 1)
        ):
            bank = _merchant(mid, plan, gate="ODF"[n % 3], pool=pool, free=free,
                             held=room + delta, paid=712_301, limit=712_301 + room,
                             bseq=999 if prior else 0, bbase=2380 if prior else 0)
            yield "clean", _fresh("S", bank, _slot(mid), ticket=1000 if prior else 1)


def _close_dates():
    # Batch base, current revision, last ticket, paid, held, reserve.
    snapshots = (
        (0, 1, 1, 0, 0, 0), (1, 2, 2, 1, 1, 1),
        (9, 13, 91, 10_000, 502, 31), (800, 901, 99_997, _MAX, _MAX, _MAX),
        (99_996, 99_997, 99_998, _MAX - 1, 0, _MAX),
        (99_977, 99_998, 88_888, 0, _MAX, 5),
    )
    for n, (base, rev, seq, paid, held, pool) in enumerate(snapshots):
        mid = _mid("E", n)
        days = (1, 2, 9, 10, 99, 999, 1000, 9997, 9998, 9999)
        for plan, gate, day in product("ABC", "ODF", days):
            bank = _merchant(mid, plan, gate=gate, today=day, mrev=rev, free=_MAX,
                             paid=paid, held=held, pool=pool, phase="1",
                             bseq=seq, bbase=base)
            yield "clean", _fresh("C", bank, _slot(mid), ticket=seq + 1)


def _online_states():
    for plan, gate, state, period, size in product(
        "ABC", "ODF", "UHPV", range(6), (0, 1)
    ):
        mid = _mid("F", period * 2 + size)
        terms = _TERMS[1 if size == 0 else 7]
        rev = (1 if state == "H" else 2) + 990 * size
        bank, item = _dated(mid, plan, period, state, terms, rev, rev,
                            gate=gate, held=2 * terms[0], paid=terms[0],
                            pool=8765, today=(10, 9999)[size])
        for op in "RPVI":
            call = _fresh(op, bank, item, ticket=item["iseq"] + 1,
                          request=(5_000_000, 17)[size], speed="EN"[size])
            if op == "P" and state == "U":
                call["amount"] = 1
            yield "clean", call


def _openings():
    balances = ((0, 0, 0), (2, 9, 1), (105, 5, 100), (_MAX, _MAX, _MAX))
    for n, (free, pool, limit) in enumerate(balances):
        mid = _mid("G", n)
        for plan, gate, day in product("ABC", "ODF", (1, 2, 100, 9999)):
            bank = _merchant(mid, plan, gate=gate, today=day, mrev=0,
                             free=free, pool=pool, limit=limit)
            item = _slot(mid, "0009")
            yield "clean", _fresh("I", bank, item)
            yield "clean", _fresh("S", bank, _slot(mid), ticket=1)
            yield "clean", _fresh("R", bank, item, ticket=1, request=1)
            yield "clean", _fresh("R", bank, item, ticket=1, request=100, speed="E")


def _retries(original, alternatives):
    other_day = original["today"] if original["day"] != original["today"] else 0
    edits = (
        {}, *alternatives,
        dict(day=other_day), dict(mwant=original["mwant"] + 1),
        dict(iwant=original["iwant"] + 1),
        dict(amount=0 if original["amount"] else 1),
        dict(flag="E" if original["flag"] == "N" else "N"),
        dict(ticket=original["ticket"] - 1), dict(ticket=0),
        dict(day=0, mwant=0, iwant=999, amount=7, flag="X"),
    )
    for patch, fault in product(edits, "012"):
        yield "exception", original | patch | dict(fault=fault)


def _item_history():
    # Odd and even item revisions, stream ticket, merchant revision.
    histories = (
        (1, 2, 2, 57), (3, 4, 101, 194), (97, 98, 99_997, 99_997),
        (997, 996, 99_998, 99_998), (999, 998, 99_998, 99_999),
    )
    for n, (odd, even, ticket, mrev) in enumerate(histories):
        for period, (state, op) in product(range(6), (("H", "R"), ("P", "P"), ("V", "V"))):
            mid = _mid("H", n * 6 + period)
            terms = _TERMS[(n + period) % 8]
            rev = odd if state == "H" else even
            seq = 99_999 if n == 4 and state != "H" else ticket
            bank, item = _dated(mid, "ABC"[n % 3], period, state, terms, rev, seq,
                                today=9999 - n, mrev=mrev, gate="FDO"[period % 3],
                                paid=terms[0], held=terms[0] + terms[1], pool=_MAX)
            call = _fresh(op, bank, item, ticket=seq, request=terms[0], speed=terms[2])
            original = call | dict(day=item["stamp"], mwant=item["ibase"], iwant=rev - 1)
            alternatives = tuple(dict(op=other) for other in "RPV" if other != op)
            yield from _retries(original, alternatives)


def _batch_history():
    histories = (
        (1, 2, 2), (9, 10, 401), (72, 103, 9998),
        (99_997, 99_998, 99_997), (42, 99_999, 99_998),
    )
    for n, (base, rev, ticket) in enumerate(histories):
        mid = _mid("I", n)
        for day, (phase, op, other) in product((2, 10, 5000, 9999),
                                               (("0", "C", "S"), ("1", "S", "C"))):
            seq = 99_999 if phase == "0" and n == 4 else ticket
            bank = _merchant(mid, "BCA"[n % 3], mrev=rev, today=day, phase=phase,
                             bbase=base, bseq=seq, held=_MAX, pool=8_100_007,
                             paid=0 if n < 2 or (phase == "0" and rev == base + 1) else 3_100_099, free=_MAX)
            call = _fresh(op, bank, _slot(mid), ticket=seq)
            original = call | dict(day=day - 1 if phase == "0" else day, mwant=base)
            yield from _retries(original, (dict(op=other), dict(op=other, day=0)))


def _controls(group):
    # One lane per operation and profile. Every control has a new command,
    # current revisions, valid balances, adequate capacity and a usable slot.
    for index, op in enumerate("RPVISC"):
        for n in range(6):
            mid = _mid(group, index * 6 + n)
            plan = "ABC"[n % 3]
            terms = _TERMS[(0, 1, 3, 4, 6, 7)[n]]
            face, bond, _ = terms
            gate = {"R": "O", "P": "OD"[n % 2]}.get(op, "FOD"[n % 3])
            funds = dict(gate=gate, today=20 + 1900 * n, mrev=3000 + 971 * n,
                         held=face + bond + n + 1, free=34_000_000 + 711 * n,
                         pool=3 + n * 1_000_019, paid=face + n + 1,
                         limit=face + n + 20_000_001)
            if op in "SC":
                seq = (0, 2, 9, 10, 301, 80_001)[n] if op == "S" else 1 + 700 * n
                bank = _merchant(mid, plan, phase="1" if op == "C" else "0",
                                 bseq=seq, bbase=81 + n if seq else 0, **funds)
                item = _slot(mid)
            else:
                state = {"R": "UUPUVU", "P": "HHHHHH", "V": "HHHHHH",
                         "I": "UHPVPH"}[op][n]
                rev = 2 * n + (3 if state == "H" else 4)
                bank, item = _dated(mid, plan, n, state, terms, rev,
                                    41 + 173 * n, **funds)
            yield _fresh(op, bank, item, ticket=91_000 + n,
                         request=face, speed=terms[2])


def _command_fields():
    for row in _controls("L"):
        yield "clean", row
        day, rev, index = row["day"], row["mrev"], row["irev"]
        ticket = 1 if row["op"] == "I" else 0
        amount = 0 if row["amount"] else 1
        stale = dict(mwant=rev - 1, iwant=index + 1)
        edits = (
            dict(ticket=ticket), dict(ticket=99_999),
            dict(day=0), dict(day=day - 1), dict(day=day + 1),
            dict(flag="X"), dict(flag="0" if row["op"] == "R" else "E"),
            dict(amount=amount), dict(mwant=rev - 1), dict(mwant=rev + 1),
            dict(iwant=index + 1), dict(iwant=999), dict(fault="1"), dict(fault="2"),
            stale | dict(ticket=ticket, flag="X", amount=amount, day=0, fault="1"),
            stale | dict(flag="X", amount=amount, day=0, fault="1"),
            stale | dict(amount=amount, day=0, fault="1"),
            stale | dict(day=0, fault="1"), stale | dict(fault="1"),
            stale | dict(fault="2"),
        )
        for patch in edits:
            yield "exception", row | patch


def _counters():
    frontier = (99_997, 99_998, 99_999)
    for op, rev, offset, ticket, gate, fault in product(
        "RPVI", frontier, (0, 2, 4), frontier, "ODF", "02"
    ):
        mid = _mid("M", offset)
        state, irev = ("V", 994 + offset) if op == "R" else ("H", 995 + offset)
        bank, item = _dated(mid, "B", 4, state, _TERMS[2], irev, ticket - 1,
                            gate=gate, mrev=rev, held=160, limit=500)
        yield "exception", _fresh(op, bank, item, ticket=ticket, fault=fault)
    for op, rev, ticket, day, phase, fault in product(
        "SC", frontier, frontier, (9998, 9999), "01", "02"
    ):
        mid = _mid("M", 5)
        bank = _merchant(mid, "C", mrev=rev, today=day, phase=phase,
                         bseq=ticket - 1, bbase=rev - 1, pool=_MAX)
        yield "exception", _fresh(op, bank, _slot(mid), ticket=ticket, fault=fault)


def _amount_grid():
    amounts = (0, 1, 4, 5, 6, 49, 50, 4_999_995, 4_999_999,
               5_000_000, 5_000_005, 9_999_999)
    for n, room in enumerate((0, 4_999_999, 9_999_999)):
        mid = _mid("N", n)
        for plan, speed, amount, fault in product("ABC", "NE", amounts, "012"):
            bank = _merchant(mid, plan, limit=room + 3, paid=3, held=room + n)
            yield "exception", _fresh("R", bank, _slot(mid, "9V31"), request=amount,
                                      speed=speed, fault=fault)


def _competing_constraints():
    # Combine gate and lifecycle constraints with independent shortages.
    balances = (
        (101, 200, 103, 0), (100, 0, _MAX, _MAX), (99, 0, 103, _MAX),
        (0, 0, _MAX, _MAX), (80, 200, _MAX, 0), (100, 200, 103, _MAX),
    )
    for n, (room, free, held, pool) in enumerate(balances):
        mid = _mid("O", n)
        for op, state, gate, fault, delta in product(
            "RP", "UHPV", "ODF", "012", (-1, 0, 1)
        ):
            bank, item = _dated(mid, "ABC"[n % 3], n, state, (100, 3, "E"),
                                3 if state == "H" else 4, 201, gate=gate,
                                paid=100, limit=100 + room, free=free, held=held, pool=pool)
            call = _fresh(op, bank, item, fault=fault)
            yield "exception", call | dict(amount=(80 if op == "R" else 100) + delta)


def _independent_streams():
    # Deliberately interleave ticket magnitudes on the two streams.
    streams = (
        ("V", 2, 99_999, "0"), ("P", 99_999, 2, "0"), ("H", 99_998, 3, "1"),
        ("H", 50_000, 50_000, "1"), ("V", 99_998, 99_998, "0"), ("P", 3, 50_000, "1"),
    )
    tickets = (1, 2, 3, 4, 49_999, 50_000, 50_001, 99_997, 99_998, 99_999)
    for n, (state, iseq, bseq, phase) in enumerate(streams):
        mid = _mid("W", n)
        bank = _merchant(mid, "B", phase=phase, bseq=bseq, bbase=1777,
                         free=6_000_000, held=6_000_000, pool=91, paid=0)
        item = _position(mid, "X110", state, 1 if state == "H" else 2,
                         _TERMS[6], 380, iseq, 1002)
        for op, ticket, fault in product("RPVSC", tickets, "012"):
            row = _slot(mid) if op in "SC" else item
            yield "exception", _fresh(op, bank, row, ticket=ticket, fault=fault)


def _letter_edits(row, lane):
    letters = "AZOIXB"
    for field, width in _LAYOUT:
        if field in _TEXT:
            continue
        original = str(row[field]).zfill(width)
        for pos in range(width):
            letter = letters[(lane + width + pos) % len(letters)]
            yield {field: original[:pos] + letter + original[pos + 1:]}


def _numeric_positions():
    for lane, row in enumerate(_controls("P")):
        yield from _twins(row, _letter_edits(row, lane))


def _merchant_damage():
    for row in _controls("Q"):
        rev = row["mrev"]
        opening = dict(mrev=0, mwant=0, bseq=0, bbase=0, phase="0")
        swept = dict(phase="1", bseq=3, bbase=1)
        closed = dict(phase="0", bseq=2, bbase=1)
        edits = (
            dict(account="000"), dict(plan="D"), dict(plan="0"),
            dict(gate="0"), dict(gate="X"), dict(today=0), dict(phase="2"),
            dict(phase="A"), dict(limit=row["paid"] - 1), dict(paid=row["limit"] + 1),
            opening | dict(paid=0), opening | dict(held=0),
            dict(bseq=0, bbase=0, phase="1"), dict(bseq=0, bbase=1, phase="0"),
            swept | dict(bbase=rev), closed | dict(bbase=rev + 1),
            swept | dict(bseq=99_999), closed | dict(today=1, day=1),
            closed | dict(bseq=1), closed | dict(bbase=0),
            closed | dict(bbase=rev - 1), closed | dict(bbase=rev),
            swept | dict(bbase=99_999), opening | dict(bseq=1, held=0, paid=0, phase="1"),
        )
        yield from _twins(row, edits)


def _item_damage():
    for n, terms in enumerate(_TERMS):
        face, bond, _ = terms
        for state, k in product("HPV", range(4)):
            mid = _mid("R", 4 * n + k)
            rev = (3, 17, 401, 995)[k] + (state != "H")
            # Retain a distinction between even states even if state is erased.
            bank, item = _dated(mid, "ACB"[n % 3], k, state, terms, rev, rev + 99,
                                held=face + bond, paid=face if state == "P" else 0, pool=1)
            op = "PVII"[k] if state == "H" else "I"
            row = _fresh(op, bank, item)
            excess = dict(bond=face + 1) if face < 9_999_999 else dict(face=9_999_998)
            stream = dict(iseq=99_999) if state == "H" else dict(state="H")
            edits = (
                dict(owner="000"), dict(state="X"), dict(ref="0000"), dict(irev=0),
                dict(face=0), dict(bond=0), excess, dict(speed="0"), dict(speed="X"),
                dict(stamp=0), dict(iseq=rev - 1), dict(ibase=rev - 2),
                dict(speed="E", face=4_999_999, bond=1),
                dict(speed="E", face=5_000_005, bond=1),
                dict(irev=rev - 1), stream,
            )
            yield from _twins(row, edits)


def _unused_damage():
    for row in _controls("S"):
        if row["op"] in "PV":
            continue
        mid = row["mid"]
        control = row | _slot(mid, row["key"]) | dict(iwant=0)
        occupied = _position(mid, "0000", "H", 1, (5, 1, "E"),
                             row["today"], 7, row["mrev"] - 1)
        edits = (
            dict(irev=1), dict(face=1), dict(bond=1), dict(speed="N"),
            dict(speed="E"), dict(speed="1"), dict(stamp=1), dict(iseq=1),
            dict(ibase=1), dict(state="H"), dict(state="0"),
            occupied | dict(key="0000", iwant=1),
        )
        yield from _twins(control, edits)


def _link_damage():
    for n, terms in enumerate(_TERMS):
        mid = _mid("T", n)
        face, bond, _ = terms
        for state, period in product("HPV", range(6)):
            rev = 11 if state == "H" else 12
            bank, item = _dated(mid, "BAC"[n % 3], period, state, terms, rev, 91,
                                held=face + bond, paid=face)
            op = "PVI"[n % 3] if state == "H" else "I"
            row = _fresh(op, bank, item)
            now, current = row["today"], row["mrev"]
            checkpoint = (dict(ibase=row["bbase"]) if row["bseq"]
                          else dict(stamp=now - 1))
            if period in (0, 2, 4):
                timing = dict(phase="0", bseq=4, bbase=current - 2,
                              ibase=current - 3, stamp=now)
            else:
                timing = dict(phase="1", bseq=1, bbase=current - 3,
                              ibase=current - 2, stamp=now - 1)
            backing = {
                "H": dict(held=face + bond - 1),
                "P": dict(phase="0", bseq=0, bbase=0, stamp=now, paid=face - 1),
                "V": dict(phase="0", bseq=0, bbase=0, stamp=1),
            }
            edits = (
                dict(ibase=current), dict(ibase=current + 1), dict(stamp=now + 1),
                checkpoint, timing, backing[state],
            )
            yield from _twins(row, edits)


def _routing_damage():
    for row in _controls("U"):
        wrong = "0000" if row["key"] != "0000" else "0001"
        misplaced = _slot(row["mid"], wrong) | dict(key=wrong, iwant=0)
        edits = (
            dict(mid="000"), dict(op="0"), dict(op="X"), dict(fault="3"),
            dict(fault="9"), dict(fault="B"), dict(account="X00"),
            dict(owner="X00"), dict(account="X00", owner="X00"),
            dict(key="T000"), dict(ref="T000"), dict(key=wrong),
            misplaced, misplaced | dict(owner="X00"), dict(owner="000"),
            dict(op="Z", plan="X"), dict(key="T000", flag="X", ticket=0),
            dict(fault="3", op="X"), dict(mid="000", op="X"),
            misplaced | dict(ticket=99_999, fault="1"),
        )
        yield from _twins(row, edits)


def _mixed_damage():
    for row in _controls("V"):
        edits = (
            dict(amount="00X0000", op="X", paid="0000000B", face="O000000"),
            dict(day="0A00", gate="X", owner="000", fault="1"),
            dict(op="9", plan="X", speed="X", key="Y0Y0"),
            dict(plan="X", state="Z", key="Y0Y0", iwant=988),
            dict(free="00A00001", held="999X9999", pool="1Z234567", bond="000A001"),
            dict(paid=_MAX, limit=0, stamp="999X", ticket=0),
            dict(bbase="AAA11", iseq="QQQQQ", flag="B", day=0),
            dict(irev="X99", account="X00", key="Y0Y0", fault="2"),
            dict(speed="X", owner="X00", day=0, mwant=0),
            dict(owner="X00", ticket=0, amount=17, flag="B", day=0),
            dict(owner="000", fault="Z", mwant="0000X", phase="2"),
            dict(today="AAAA", day="AAAA", ticket="DDDDD", iseq="DDDDD"),
        )
        yield from _twins(row, edits)


def _minimum_bases():
    # The smallest legal item base can be zero. Retain that base both at
    # the original revision and with an intervening merchant write.
    for n, terms in enumerate((_TERMS[0], _TERMS[2], _TERMS[5], _TERMS[7])):
        face, bond, speed = terms
        for k, odd in enumerate((1, 9, 99, 997)):
            for state, gap in product("HPV", (0, 1)):
                mid = _mid("X", 8 * n + 2 * k + gap)
                rev = odd + (state != "H")
                current = rev + gap
                day = (1, 9, 100, 9998)[k]
                bank = _merchant(mid, "ABC"[k % 3], mrev=current, today=day,
                                 gate="ODF"[n % 3], held=face + bond, paid=face)
                item = _position(mid, "0002", state, rev, terms, day, rev, rev - 1)
                inquiry = _fresh("I", bank, item)
                edits = (
                    dict(ibase=current, ticket=1),
                    dict(ibase=current, flag="E", amount=1, fault="1"),
                    dict(stamp=day + 1, day=0, mwant=0),
                    dict(iseq=rev - 1, ibase=current),
                    dict(ref="0020", ibase=current),
                )
                yield from _twins(inquiry, edits)
                op = "R" if state == "H" else state
                call = _fresh(op, bank, item, ticket=rev, request=face, speed=speed)
                retry = call | dict(mwant=rev - 1, iwant=rev - 1)
                yield "exception", retry | dict(fault="1")
                yield "exception", call
                yield "exception", retry | dict(amount=abs(retry["amount"] - 1))


def _image(row, family, group):
    mid = row["mid"]
    anchor = row["account"] if mid == "000" else mid
    if not anchor.startswith("M" + group) or len(row) != len(_LAYOUT):
        raise ValueError("scenario partition")
    if family != "corrupt" and (mid == "000" or mid != row["owner"]
                                or mid != row["account"] or row["key"] != row["ref"]):
        raise ValueError("unintentional key mismatch")
    parts = []
    for name, width in _LAYOUT:
        value = row[name]
        if name in _TEXT:
            part = value
        elif type(value) is int:
            part = str(value).zfill(width)
        elif family == "corrupt" and isinstance(value, str):
            part = value
        else:
            raise ValueError(name)
        if len(part) != width or any(c not in _ALPHABET for c in part):
            raise ValueError(name)
        parts.append(part)
    record = "".join(parts)
    if len(record) != 139:
        raise ValueError("record width")
    return record


def cases():
    """Yield every scenario in a fixed order, rejecting any construction error."""
    # The second merchant character partitions groups. Even a damaged mid
    # retains the original account. Counts include the adjacent clean twins.
    groups = (
        ("A", _request_bands, 1296),
        ("B", _cash_windows, 324),
        ("C", _settlements, 2592),
        ("D", _sweeps, 1296),
        ("E", _close_dates, 540),
        ("F", _online_states, 1728),
        ("G", _openings, 576),
        ("H", _item_history, 2970),
        ("I", _batch_history, 1320),
        ("L", _command_fields, 756),
        ("M", _counters, 792),
        ("N", _amount_grid, 648),
        ("O", _competing_constraints, 1296),
        ("P", _numeric_positions, 4140),
        ("Q", _merchant_damage, 900),
        ("R", _item_damage, 1632),
        ("S", _unused_damage, 312),
        ("T", _link_damage, 1008),
        ("U", _routing_damage, 756),
        ("V", _mixed_damage, 468),
        ("W", _independent_streams, 900),
        ("X", _minimum_bases, 864),
    )
    totals = {"clean": 0, "exception": 0, "corrupt": 0}
    seen = set()
    for group, build, expected in groups:
        count = 0
        for family, row in build():
            record = _image(row, family, group)
            if record in seen:
                raise ValueError(f"duplicate in {build.__name__} at {count}")
            seen.add(record)
            totals[family] += 1
            count += 1
            yield family, record
        if count != expected:
            raise ValueError(f"{build.__name__} count {count}")
    if len(seen) != 27_114 or totals != {"clean": 8892, "exception": 8934, "corrupt": 9288}:
        raise ValueError("suite totals")
