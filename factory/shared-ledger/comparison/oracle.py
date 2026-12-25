"""Pure decisions for the fixed-width Crosscurrent ledger."""

CODES = frozenset(
    (
        "FORM OPER MIMG IIMG KEYS SLOT LINK TICK PAST ECHO "
        "CLSH FLAG AMNT DATE BUSY MVER IVER IDLE SENT VOID "
        "TIED HELD MEND IEND GATE LIVE REST FACE CAPX CASH "
        "DONE NEED LAST OVER FAIL BOOK PAID BACK SWPT NEXT"
    ).split()
)

_MAX_BALANCE = 99_999_999


def _number(field: str) -> int:
    """Preparation alone treats a corrupt numeric field as zero."""
    return int(field) if field.isdigit() else 0


def prepare(record: str) -> str:
    c, m, i = record[:34], record[34:99], record[99:]
    op, plan = c[0], m[3]
    held = _number(m[22:30])
    room = max(0, _number(m[46:54]) - _number(m[38:46]))
    if op == "R":
        basis = _number(c[25:32])
    elif op in "PVI":
        basis = _number(i[11:18])
    elif op in "SC":
        basis = _number(m[30:38])
    else:
        basis = 0

    # Only plan B selects the banded tariff. The wire rate excludes speed.
    if op in "SC":
        rate = 2000
        if plan == "B":
            rate = 1000 if held > room else 3000
        portion = basis * rate // 10_000
    else:
        rate = 250
        if plan == "B":
            rate = 375 if 2 * basis > room else 125
        choice = c[32] if op == "R" else i[25]
        k = rate
        if choice == "E":
            k += 125 if held > room else 75
        portion = (basis * k + 9999) // 10_000
    return f"{room:08d}{basis:08d}{rate:04d}{portion:08d}"


def _valid_batch(phase, bseq, bbase, mrev, today, paid):
    if bseq == 0:
        return phase == "0" and bbase == 0
    if bbase >= mrev:
        return False
    if phase == "1":
        return bseq < 99_999
    return (
        phase == "0" and today >= 2 and bseq >= 2 and bbase >= 1
        and (mrev != bbase + 1 or paid == 0)
    )


def _linked(stamp, ibase, today, mrev, phase, bseq, bbase):
    if ibase >= mrev or stamp > today:
        return False
    if bseq == 0 or ibase > bbase:
        return stamp == today
    if ibase == bbase:
        return False
    return phase == "1" or stamp < today


def decide(record: str) -> str:
    aux = prepare(record)
    room, basis, portion = int(aux[:8]), int(aux[8:16]), int(aux[20:])
    c, m, i = record[:34], record[34:99], record[99:]
    unchanged = "X" + record[34:]

    # Validate the raw groups in order before converting any of their fields.
    op, mid, key, flag, fault = c[0], c[1:4], c[4:8], c[32], c[33]
    if not c[8:32].isdigit() or mid == "000" or fault not in "012":
        return "FORM" + unchanged
    if op not in "RPVISC":
        return "OPER" + unchanged
    day, ticket = int(c[8:12]), int(c[12:17])
    mwant, iwant, amount = int(c[17:22]), int(c[22:25]), int(c[25:32])
    batch = op in "SC"

    if not m[5:54].isdigit() or not m[55:65].isdigit():
        return "MIMG" + unchanged
    account, plan, gate = m[:3], m[3], m[4]
    today, mrev = int(m[5:9]), int(m[9:14])
    free, held, pool = int(m[14:22]), int(m[22:30]), int(m[30:38])
    paid, limit = int(m[38:46]), int(m[46:54])
    phase, bseq, bbase = m[54], int(m[55:60]), int(m[60:65])
    if account == "000" or plan not in "ABC" or gate not in "ODF":
        return "MIMG" + unchanged
    if today == 0 or paid > limit or (mrev == 0 and (held or paid)):
        return "MIMG" + unchanged
    if not _valid_batch(phase, bseq, bbase, mrev, today, paid):
        return "MIMG" + unchanged

    if not i[8:25].isdigit() or not i[26:40].isdigit():
        return "IIMG" + unchanged
    owner, ref, state = i[:3], i[3:7], i[7]
    irev, face, bond = int(i[8:11]), int(i[11:18]), int(i[18:25])
    speed, stamp = i[25], int(i[26:30])
    iseq, ibase = int(i[30:35]), int(i[35:40])
    if owner == "000" or state not in "UHPV":
        return "IIMG" + unchanged
    if state == "U":
        if i[8:] != "0" * 32:
            return "IIMG" + unchanged
    else:
        if ref == "0000" or min(irev, face, bond, stamp) == 0 or bond > face:
            return "IIMG" + unchanged
        if speed not in "NE" or iseq < irev or ibase < irev - 1:
            return "IIMG" + unchanged
        if speed == "E" and (face > 5_000_000 or face % 5):
            return "IIMG" + unchanged
        if state == "H":
            if irev % 2 == 0 or iseq == 99_999:
                return "IIMG" + unchanged
        elif irev % 2:
            return "IIMG" + unchanged

    if not (mid == account == owner and key == ref):
        return "KEYS" + unchanged
    if batch != (key == "0000"):
        return "SLOT" + unchanged
    if state != "U":
        if not _linked(stamp, ibase, today, mrev, phase, bseq, bbase):
            return "LINK" + unchanged
        if state == "H" and face + bond > held:
            return "LINK" + unchanged
        if state == "P" and stamp == today and face > paid:
            return "LINK" + unchanged

    # A tied ticket compares the original payload before fresh command checks.
    if (op == "I") != (ticket == 0) or (op in "RS" and ticket == 99_999):
        return "TICK" + unchanged
    if op != "I":
        last = bseq if batch else iseq
        if ticket < last:
            return "PAST" + unchanged
        if ticket == last:
            if batch:
                prior = ("S", today) if phase == "1" else ("C", today - 1)
                expected = (*prior, bbase, 0, 0, "0")
            else:
                # A positive item ticket excludes U.
                prior_op = "R" if state == "H" else state
                prior_amount = 0 if state == "V" else face
                prior_flag = speed if state == "H" else "0"
                expected = (prior_op, stamp, ibase, irev - 1, prior_amount, prior_flag)
            match = (op, day, mwant, iwant, amount, flag) == expected
            return ("ECHO" if match else "CLSH") + unchanged

    if flag not in ("NE" if op == "R" else "0"):
        return "FLAG" + unchanged
    if (op in "RP") != (amount > 0):
        return "AMNT" + unchanged
    if op == "R" and flag == "E" and (amount > 5_000_000 or amount % 5):
        return "AMNT" + unchanged
    if day != today:
        return "DATE" + unchanged
    if fault == "1":
        return "BUSY" + unchanged
    if mwant != mrev:
        return "MVER" + unchanged
    if iwant != irev:
        return "IVER" + unchanged
    if op == "I":
        if state == "H":
            tied = gate == "F" or basis > room or pool + bond > _MAX_BALANCE
            return ("TIED" if tied else "HELD") + unchanged
        return {"U": "IDLE", "P": "SENT", "V": "VOID"}[state] + unchanged

    if mrev == 99_999 or (op in "RS" and mrev == 99_998):
        return "MEND" + unchanged
    if not batch and (irev == 999 or (op == "R" and irev == 998)):
        return "IEND" + unchanged
    if (op == "R" and gate != "O") or (op == "P" and gate == "F"):
        return "GATE" + unchanged
    if (op == "R" and state == "H") or (op in "PV" and state != "H"):
        return "LIVE" + unchanged
    if op == "R" and state in "PV" and stamp == today:
        return "REST" + unchanged
    if op == "P" and amount != face:
        return "FACE" + unchanged
    if op in "RP" and basis > room:
        return "CAPX" + unchanged
    if op == "R" and free < basis + portion:
        return "CASH" + unchanged
    if op == "S" and phase == "1":
        return "DONE" + unchanged
    if op == "C" and phase == "0":
        return "NEED" + unchanged
    if op == "C" and today == 9999:
        return "LAST" + unchanged
    if (
        (op == "R" and held + basis + portion > _MAX_BALANCE)
        or (op == "P" and max(pool + bond, paid + basis) > _MAX_BALANCE)
        or (op == "V" and free + face + bond > _MAX_BALANCE)
        or (op == "S" and free + portion > _MAX_BALANCE)
    ):
        return "OVER" + unchanged
    if fault == "2":
        return "FAIL" + unchanged

    # Only a success reaches the edits. Each checkpoint uses the old mrev.
    if batch:
        writer = "B"
        if op == "S":
            status, phase = "SWPT", "1"
            free, pool = free + portion, pool - portion
        else:
            status, phase = "NEXT", "0"
            today, paid = today + 1, 0
        checkpoint = f"{phase}{ticket:05d}{mrev:05d}"
    else:
        writer, checkpoint = op, m[54:]
        terms = i[11:26]
        if op == "R":
            status, state = "BOOK", "H"
            total = basis + portion
            free, held = free - total, held + total
            terms = f"{basis:07d}{portion:07d}{flag}"
        elif op == "P":
            status, state = "PAID", "P"
            held -= face + bond
            pool, paid = pool + bond, paid + basis
        else:
            status, state = "BACK", "V"
            total = face + bond
            held, free = held - total, free + total
        i = (
            i[:7] + state + f"{irev + 1:03d}" + terms
            + f"{today:04d}{ticket:05d}{mrev:05d}"
        )
    m = (
        m[:5] + f"{today:04d}{mrev + 1:05d}{free:08d}{held:08d}{pool:08d}{paid:08d}"
        + m[46:54] + checkpoint
    )
    return status + writer + m + i
