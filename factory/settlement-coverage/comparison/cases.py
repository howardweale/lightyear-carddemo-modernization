"""Deterministic Breakwater inputs. Each group owns its command keys.

The families identify ordinary workflows, operational challenges and
structural damage. All numbers in the fixture tables are input values.
"""

from itertools import combinations
from typing import NamedTuple


class _Row(NamedTuple):
    key: int
    op: str = "P"
    amount: int = 50001
    tier: str = "G"
    age: int = 30
    rail: str = "D"
    risk: int = 59
    fault: str = "0"
    day: int = 7
    cash: int = 500000000
    held: int = 0
    income: int = 49999999
    seq: int = 99
    stage: str = "N"
    ref: int = 0
    face: int = 0
    fee: int = 0
    book: int = 0
    version: int = 0
    proof: int = 0
    closed: int = 0
    result: str = "N"
    receipt: str = "N"
    paid: int = 0
    credit: int = 499999999
    mark: str = "N"
    cursor: int = 0


def _sample(family, row, **changes):
    r = row._replace(**changes)
    return family, (
        f"{r.op}{r.key:06d}{r.amount:06d}{r.tier}{r.age:03d}{r.rail}"
        f"{r.risk:02d}{r.fault}{r.day:03d}"
        f"{r.cash:09d}{r.held:06d}{r.income:08d}{r.seq:04d}{r.stage}"
        f"{r.ref:06d}{r.face:06d}{r.fee:04d}{r.book:03d}{r.version:04d}"
        f"{r.proof:06d}{r.closed:03d}{r.result}{r.receipt}{r.paid:06d}"
        f"{r.credit:09d}{r.mark}{r.cursor:06d}"
    )


def _keys():
    yield 200001
    yield 799999
    # Multiplication by a power of two permutes the odd-sized interior.
    for i in range(599997):
        yield 200002 + (65536 * i) % 599997


# Day and offsets for the two sets of cash probes.
_DAYS = (
    (1, 0, 0), (6, 0, 0), (7, 0, 13), (8, 0, 0), (14, 0, 13),
    (993, 0, 0), (994, 0, 13), (995, 0, 0), (999, 0, 0),
)

# Cash for a unit principal, then two (principal, cash) landmarks.
# These straddle the first change above the minimum and a rounding tie.
_D1 = (8, (4412, 4420), (15000, 15026))
_D2 = (8, (2679, 2687), (11250, 11282))
_D3 = (8, (7500, 7508), (10500, 10511))
_D4 = (8, (3572, 3580), (15000, 15032))
_I1 = (40, (6270, 6310), (15000, 15095))
_I2 = (40, (5338, 5378), (12500, 12593))
_I3 = (40, (7054, 7094), (10625, 10685))
_I4 = (40, (5896, 5936), (15000, 15101))

# Tier, age, risk, cap, cash at the cap on rails D and I,
# followed by the two sets of tariff landmarks.
_PROFILES = (
    ("S", 29, 39,  60000,  60102,  60378, _D1, _I1),
    ("S", 29, 40,  57000,  57160,  57422, _D2, _I2),
    ("S", 30, 59, 120000, 120204, 120756, _D1, _I1),
    ("S", 30, 60, 117000, 117328, 117866, _D2, _I2),
    ("G", 29, 39, 225000, 225380, 226415, _D1, _I1),
    ("G", 29, 40, 222000, 222619, 223640, _D2, _I2),
    ("G", 30, 59, 450000, 450762, 452832, _D1, _I1),
    ("G", 30, 60, 447000, 448249, 450305, _D2, _I2),
    ("V", 29, 39, 400000, 400400, 402240, _D3, _I3),
    ("V", 29, 40, 397000, 397834, 399660, _D4, _I4),
    ("V", 30, 59, 800000, 800800, 804480, _D3, _I3),
    ("V", 30, 60, 797000, 798674, 802340, _D4, _I4),
)


def _balances(row, center):
    yield _sample("exception", row, cash=center - 1)
    yield _sample("clean", row, cash=center)
    yield _sample("clean", row, cash=center + 1)


def _pricing(keys):
    # 12 profiles x 9 days x 2 rails x (18 clean, 7 exception).
    for tier, age, risk, cap, d_cash, i_cash, d, i in _PROFILES:
        for day, dx, ix in _DAYS:
            for rail, edge, shift, (small, low, tie) in (
                ("D", d_cash, dx, d), ("I", i_cash, ix, i),
            ):
                row = _Row(next(keys), tier=tier, age=age, risk=risk,
                           rail=rail, day=day, income=50000000, seq=0)
                for amount in (1, 2, low[0] - 1, low[0], low[0] + 1,
                               tie[0] - 1, tie[0], tie[0] + 1, cap - 1, cap):
                    yield _sample("clean", row, amount=amount)
                for amount in (0, cap + 1, 999999):
                    yield _sample("exception", row, amount=amount)
                for amount, cash in ((1, small), low, tie, (cap, edge)):
                    yield from _balances(row._replace(amount=amount), cash + shift)


def _discount(keys):
    # The two cash columns on each rail are for 99999 and 100000.
    # 8 profiles x 9 days x 2 rails x 3 principals x (3 clean, 1 exception).
    for tier, age, risk, d, i in (
        ("S", 30, 59, (100169, 100170), (100629, 100630)),
        ("S", 30, 60, (100279, 100280), (100739, 100740)),
        ("G", 29, 39, (100169, 100167), (100629, 100627)),
        ("G", 29, 40, (100279, 100277), (100739, 100737)),
        ("G", 30, 59, (100169, 100167), (100629, 100627)),
        ("G", 30, 60, (100279, 100277), (100739, 100737)),
        ("V", 30, 59, (100099, 100100), (100559, 100560)),
        ("V", 30, 60, (100209, 100210), (100669, 100670)),
    ):
        for day, dx, ix in _DAYS:
            for rail, shift, (left, middle) in (("D", dx, d), ("I", ix, i)):
                base = _Row(next(keys), tier=tier, age=age, risk=risk,
                            rail=rail, day=day, income=0, seq=9997, credit=0)
                for amount, cash in ((99999, left), (100000, middle),
                                     (100001, middle + 1)):
                    row = base._replace(amount=amount)
                    yield _sample("clean", row)
                    yield from _balances(row, cash + shift)


def _risks(keys):
    low = (0, 9, 10, 11, 29, 30, 31, 39, 40, 41, 58, 59)
    mid = (60, 61, 69, 70, 71, 78, 79)
    high = (80, 81, 85, 86)
    top = (87, 88, 89, 90, 91, 98, 99)
    young, older = (0, 28, 29), (30, 31, 999)
    # For each tier and day, 6 x (23, 7), 3 x (12, 18), 3 x (19, 11).
    for tier in "SGV":
        for day in (6, 7):
            for rail, ages, ordinary, challenges in (
                ("D", young + older, low + mid + high, top),
                ("I", young, low, mid + high + top),
                ("I", older, low + mid, high + top),
            ):
                base = _Row(next(keys), tier=tier, rail=rail, day=day)
                for age in ages:
                    for risk in ordinary:
                        yield _sample("clean", base, age=age, risk=risk)
                    for risk in challenges:
                        yield _sample("exception", base, age=age, risk=risk)


def _ordering(keys):
    # Start at the exact balance. Combine the six independent changes
    # with each of two mutually exclusive principal changes.
    # 48 groups x (1 clean, 6 + 15 + 2 x (1 + 6 + 1) exception).
    for tier, age, risk, cap, d, i, _, _ in _PROFILES:
        for day, dx, ix in _DAYS[2:4]:
            for rail, cash in (("D", d + dx), ("I", i + ix)):
                row = _Row(next(keys), amount=cap, tier=tier, age=age,
                           rail=rail, risk=risk, day=day, cash=cash, seq=9997)
                changes = (
                    dict(fault="L"), dict(seq=9998), dict(cash=cash - 1),
                    dict(risk=87), dict(rail="Z"), dict(tier="X"),
                )
                yield _sample("clean", row)
                for edit in changes:
                    yield _sample("exception", row, **edit)
                for left, right in combinations(changes, 2):
                    yield _sample("exception", row, **(left | right))
                for amount in (0, cap + 1):
                    yield _sample("exception", row, amount=amount)
                    for edit in changes:
                        yield _sample("exception", row, amount=amount, **edit)
                    yield _sample("exception", row, fault="L", seq=9998,
                                  cash=cash - 1, amount=amount, risk=87,
                                  rail="Z", tier="X")


class _Account(NamedTuple):
    face: int
    fee: int
    book: int
    closed: int
    day: int
    seq: int
    cash: int
    income: int
    credit: int


def _states(key, ref, a):
    """Eight independent snapshots, with no history required by the caller."""
    empty = _Row(key, amount=a.face, day=a.day, cash=a.cash, income=a.income,
                 seq=a.seq, credit=a.credit)
    pending = empty._replace(stage="H", ref=ref, face=a.face, held=a.face,
                             fee=a.fee, book=a.book, version=a.seq)
    sent = pending._replace(receipt="S", paid=a.face)
    refused = pending._replace(receipt="V")
    common = dict(held=0, proof=ref, closed=a.closed, version=a.seq - 1)
    settled = sent._replace(stage="S", result="S", **common)
    reversed_ = refused._replace(stage="V", result="V", **common)
    return (empty, pending, sent, refused, settled, reversed_,
            settled._replace(mark="S", cursor=ref),
            reversed_._replace(mark="V", cursor=ref))


def _defects(r, other):
    """Each inner tuple varies one structural requirement.

    When a dependent field must move with the edit, keep it consistent
    where representable. In particular, a future book date cannot enclose
    a valid close date. The fee field ends at 9999.
    """
    if r.stage == "N":
        return (
            (dict(held=1), dict(ref=r.key), dict(face=1), dict(fee=1),
             dict(book=1), dict(version=1), dict(proof=r.key), dict(closed=1),
             dict(result="S"), dict(result="V"), dict(result="Z")),
            (dict(paid=1), dict(receipt="Z")),
            (dict(receipt="S"), dict(receipt="V")),
            (dict(cursor=r.key), dict(mark="S"), dict(mark="V"), dict(mark="Z")),
        )

    links = (
        dict(book=0), dict(book=r.day + 1), dict(version=0),
        dict(version=r.seq + 1), dict(ref=0, proof=0, cursor=0),
        dict(face=0, held=0, paid=0),
    )
    payment = (
        dict(paid=1), dict(paid=0 if r.receipt == "S" else r.face),
        dict(receipt="Z", paid=0),
    )
    if r.stage == "H":
        return (
            links,
            (dict(held=0), dict(held=r.face - 1), dict(held=r.face + 1)),
            (dict(income=r.fee - 1),),
            (dict(proof=r.ref), dict(closed=r.book), dict(result="S"),
             dict(result="V"), dict(result="Z")),
            payment,
            (dict(cursor=r.ref), dict(mark="S", cursor=r.ref),
             dict(mark="V", cursor=r.ref), dict(mark="Z", cursor=r.ref)),
        )

    opposite = {"S": "V", "V": "S"}[r.stage]
    return (
        links,
        (dict(held=1), dict(proof=0), dict(proof=other), dict(closed=0),
         dict(closed=r.book - 1), dict(closed=r.day + 1), dict(result="N"),
         dict(result=opposite), dict(result="Z"), dict(version=r.seq)),
        payment,
        (dict(receipt="N", paid=0),
         dict(receipt=opposite, paid=r.face if opposite == "S" else 0)),
        (dict(mark="N", cursor=r.ref), dict(mark="Z", cursor=r.ref),
         dict(mark=opposite, cursor=r.ref), dict(mark=r.stage, cursor=0),
         dict(mark=r.stage, cursor=other)),
    )


def _damage(row, other):
    groups = _defects(row, other)
    for group in groups:
        for edit in group:
            yield _sample("corrupt", row, **edit)
    # Use one representative per group. In a receipt conflict preserve
    # the bad paid amount even when the paired edit would clear it.
    representatives = [group[0] for group in groups]
    for first, second in combinations(representatives, 2):
        yield _sample("corrupt", row, **(second | first))
    combined = {}
    for edit in reversed(representatives):
        combined.update(edit)
    yield _sample("corrupt", row, **combined)
    yield _sample("corrupt", row, stage="Z")
    yield _sample("corrupt", row, stage="Z", **combined)


def _structure(keys):
    # Face, fee, book, close, day, sequence, cash, income, credit.
    fixtures = (
        _Account(112, 1, 2, 2, 3, 2, 1000, 1, 0),
        _Account(9999, 8, 9, 10, 10, 99, 999999, 9, 100000),
        _Account(100000, 987, 99, 100, 101, 1000, 500000000, 987, 499999999),
        _Account(447000, 9999, 997, 998, 998, 9997, 1000000, 50000000, 1),
    )
    c, e = "clean", "exception"
    noisy = dict(amount=0, tier="X", rail="Z", age=0, risk=99, fault="L")
    # Command changes, foreign reference flag, control families in _states order.
    contexts = (
        (dict(op="Q"), False, (c,) * 8),
        (dict(op="Q", **noisy), True, (c,) * 8),
        (dict(op="Q", fault="V", amount=1), True, (c,) * 8),
        (dict(op="Q", fault="K", risk=87), False, (c,) * 8),
        (dict(op="P"), False, (c,) + (e,) * 7),
        (dict(op="P", amount=0), False, (e,) * 8),
        (dict(op="P", **noisy), True, (e,) * 8),
        (dict(op="P", amount=1), False, (c,) + (e,) * 7),
        (dict(op="R"), False, (e, c, c, c, c, c, e, e)),
        (dict(op="R", **noisy), True, (e,) * 8),
        (dict(op="R", fault="K"), False, (e, c, c, c, e, e, e, e)),
        (dict(op="R", fault="L"), False, (e, c, e, e, c, c, e, e)),
        (dict(op="X"), False, (e,) * 8),
        (dict(op="X", **noisy), True, (e,) * 8),
        (dict(op="X", amount=1, fault="T"), True, (e,) * 8),
        (dict(op="X", fault="K"), False, (e,) * 8),
    )
    # Per context, 8 controls plus single edits, pairs, combined and two
    # invalid-stage probes for each of the eight snapshots.
    # 19+6+3, 3 x (22+15+3), 4 x (26+10+3) = 304 damaged records.
    for index, (command, foreign, families) in enumerate(contexts):
        account = fixtures[index % 4]
        for slot, family in enumerate(families):
            key, other = next(keys), next(keys)
            ref = other if foreign else key
            row = _states(key, ref, account)[slot]._replace(**command)
            yield _sample(family, row)
            yield from _damage(row, key if foreign else other)


# Decimal carry boundaries, leading zeros and the largest representable
# local amounts. These are independent valid ledger fixtures, including
# held records whose charges need not match a new quote.
_ACCOUNTS = (
    _Account(1, 0, 1, 1, 1, 2, 0, 0, 0),
    _Account(2, 1, 1, 2, 2, 3, 9, 1, 9),
    _Account(9, 6, 6, 6, 7, 9, 99, 7, 99),
    _Account(10, 7, 7, 7, 7, 10, 100, 7, 100),
    _Account(99, 8, 7, 8, 9, 11, 999, 9, 999),
    _Account(100, 38, 9, 10, 11, 98, 1000, 39, 1000),
    _Account(999, 39, 13, 14, 15, 99, 9999, 39, 9999),
    _Account(1000, 40, 14, 14, 15, 100, 10000, 100, 10000),
    _Account(9999, 51, 1, 99, 99, 999, 99999, 999, 99999),
    _Account(10000, 52, 99, 100, 100, 1000, 100000, 1000, 100000),
    _Account(99999, 99, 100, 100, 101, 1001, 999999, 9999, 999999),
    _Account(100000, 100, 101, 700, 993, 9994, 1000000, 10000, 1000000),
    _Account(800000, 999, 993, 994, 995, 9995, 9999999, 999999, 9999999),
    _Account(800001, 1000, 994, 994, 999, 9996, 99999999, 1000000, 99999999),
    _Account(999998, 9998, 1, 998, 999, 9997, 499999999, 49999999, 499999999),
    _Account(999999, 9999, 999, 999, 999, 9998, 500000000, 50000000, 500000000),
)


def _faults(row, ordinary, challenges):
    for fault in ordinary:
        yield _sample("clean", row, fault=fault)
    for fault in challenges:
        yield _sample("exception", row, fault=fault)


def _workflows(keys):
    # Per account, 8 x (3, 1), 7 x (0, 10), 2 x (19, 21).
    noisy = dict(tier="X", rail="Z", risk=99, age=999)
    for a in _ACCOUNTS:
        key, foreign = next(keys), next(keys)
        rows = _states(key, key, a)
        neighbor = a.face + 1 if a.face < 999999 else 999998
        for row in rows:
            yield _sample("clean", row, op="Q")
            yield _sample("clean", row, op="Q", fault="K", amount=0, **noisy)
            yield _sample("clean", row, op="Q", key=foreign, fault="L", **noisy)
            yield _sample("exception", row, op="X", key=foreign, fault="T", **noisy)
        for row in rows[1:]:
            for amount in (a.face, neighbor, 0):
                yield _sample("exception", row, amount=amount)
                yield _sample("exception", row, key=foreign, amount=amount)
            for amount in (a.face, neighbor):
                yield _sample("exception", row, amount=amount, fault="L", **noisy)
            yield _sample("exception", row, op="R", key=foreign)
            yield _sample("exception", row, op="R", key=foreign,
                          fault="K", amount=0, **noisy)

        for command in (dict(op="R"), dict(op="R", amount=0, **noisy)):
            snapshots = [r._replace(**command) for r in rows]
            yield from _faults(snapshots[0], "", "0TVLK")
            yield from _faults(snapshots[1], "0LK", "TV")
            for row in snapshots[2:4]:
                yield from _faults(row, "0TVK", "L")
            for row in snapshots[4:6]:
                yield from _faults(row, "0TVL", "K")
            for row in snapshots[6:]:
                yield from _faults(row, "", "0TVLK")


def _sequences(keys):
    # Per account, 2 x (16, 4 + 40), then (12, 8), then (8, 12).
    for a in _ACCOUNTS:
        key = next(keys)
        rows = _states(key, key, a)
        for receipt in rows[2:4]:
            for seq in (1, 2, 9997, 9998):
                row = receipt._replace(op="R", seq=seq, version=seq)
                yield from _faults(row, "0TVK", "L")
            for seq, version in (
                (2, 1), (1000, 999), (9997, 9996), (9998, 9997),
                (9998, 1), (9999, 9998), (9999, 9999), (9999, 1),
            ):
                row = receipt._replace(op="R", seq=seq, version=version)
                yield from _faults(row, "", "0TVLK")
        for seq, version in ((1, 1), (9998, 1), (9999, 9999), (9999, 9998)):
            row = rows[1]._replace(op="R", seq=seq, version=version)
            yield from _faults(row, "0LK", "TV")
        # Closed records can retain an old version and no current income.
        for row in rows[4:6]:
            stale = row._replace(op="R", seq=9999, version=1, income=0)
            yield from _faults(stale, "0TVL", "K")
        for row in rows[6:]:
            stale = row._replace(op="R", seq=9999, version=1, income=0)
            yield from _faults(stale, "", "0TVLK")


def _capacity(keys):
    # Each profile has 6 sequences x 4 balances x 5 faults.
    for tier, rail, age, risk, day, amount, cash in (
        ("S", "D", 0, 0, 1, 1, 8),
        ("S", "I", 29, 59, 7, 1, 53),
        ("G", "D", 29, 39, 6, 99999, 100169),
        ("G", "D", 29, 40, 7, 100000, 100277),
        ("G", "I", 30, 59, 8, 100000, 100627),
        ("G", "I", 30, 60, 14, 100001, 100751),
        ("V", "D", 999, 86, 999, 797000, 798674),
        ("V", "I", 31, 79, 994, 797000, 802353),
    ):
        base = _Row(next(keys), amount=amount, tier=tier, rail=rail, age=age,
                    risk=risk, day=day, income=0, credit=0)
        for seq in (0, 1, 9996, 9997):
            for balance in (cash, cash + 1):
                yield from _faults(base._replace(seq=seq, cash=balance), "0TVK", "L")
            for balance in (0, cash - 1):
                yield from _faults(base._replace(seq=seq, cash=balance), "", "0TVLK")
        for seq in (9998, 9999):
            for balance in (0, cash - 1, cash, cash + 1):
                yield from _faults(base._replace(seq=seq, cash=balance), "", "0TVLK")


def _overlap(keys):
    # Pairs share an initial sender account. Each side supplies the face,
    # held fee and remaining cash in a snapshot where that side won.
    # The three starting balances straddle the combined debit by one.
    pairs = (
        ("S", "D", 0, 0, 1, 16, (1, 7, 8), (2, 7, 7)),
        ("S", "I", 29, 39, 6, 96, (9, 39, 48), (10, 39, 47)),
        ("S", "I", 29, 39, 7, 122, (9, 52, 61), (10, 52, 60)),
        ("G", "D", 30, 59, 8, 200335, (99999, 170, 100166), (100000, 167, 100168)),
        ("G", "I", 30, 59, 994, 201281, (99999, 643, 100639), (100000, 640, 100641)),
        ("V", "I", 30, 60, 999, 1201999, (397000, 2660, 802339), (797000, 5340, 399659)),
    )
    # 6 pairs x 3 sequence ranges x 2 sides x (8 clean, 10 exception).
    for tier, rail, age, risk, day, short, first, second in pairs:
        for initial, held, closed in ((0, 1, 2), (9996, 9997, 9998), (9997, 9998, 9999)):
            for (face, fee, rest), (_, other_fee, left) in ((first, second), (second, first)):
                key = next(keys)
                profile = dict(tier=tier, rail=rail, age=age, risk=risk)
                start = _Row(key, amount=face, day=day, seq=initial,
                             income=0, credit=0, **profile)
                for cash in (short, short + 1, short + 2):
                    yield _sample("clean", start, cash=cash)
                yield _sample("exception", start, seq=held, cash=left, income=other_fee)

                # Independent retries before and after close, on both branches.
                account = _Account(face, fee, day, day, day, held, rest, fee, 0)
                pending, sent, refused, done, undone, marked, cleared = (
                    r._replace(**profile) for r in _states(key, key, account)[1:]
                )
                paid = dict(seq=closed, version=held, credit=face)
                restored = dict(seq=closed, version=held, cash=short, income=0)
                for row in (pending, sent._replace(credit=face), refused,
                            done._replace(**paid), undone._replace(**restored)):
                    yield _sample("exception", row)
                    yield _sample("clean", row, op="R")
                for row in (marked._replace(**paid), cleared._replace(**restored)):
                    yield _sample("exception", row)
                    yield _sample("exception", row, op="R")


def cases():
    """Yield 23,184 unique (family, input) pairs in a fixed order."""
    keys = _keys()
    #                              clean   exception   corrupt
    yield from _pricing(keys)     # 3888        1512         0
    yield from _discount(keys)    # 1296         432         0
    yield from _risks(keys)       # 1386         774         0
    yield from _ordering(keys)    #   48        1776         0
    yield from _structure(keys)   #   45          83      4864
    yield from _workflows(keys)   #  992        1920         0
    yield from _sequences(keys)   #  832        1728         0
    yield from _capacity(keys)    #  256         704         0
    yield from _overlap(keys)     #  288         360         0
    # Total                         9031        9289      4864
