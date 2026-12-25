"""Independent, stateless reference for Breakwater revision 1."""

from typing import NamedTuple


# Unique terminal statuses in order of first appearance in the specification.
CODES = (
    "EMPT", "STAG", "LINK", "HOLD", "FEES", "BORD", "CLOS", "RCPT", "PAIR", "MARK",
    "OPEN", "WAIT", "FINL", "OPER", "KEYS",
    "ZERO", "DUPE", "CLAS", "TIER", "RAIL", "RISK", "CAPX", "FUND", "FULL",
    "LOCK", "BOOK", "NONE", "TIME", "DECL", "PAID", "RACE", "DONE", "BACK",
    "SAME", "BUSY", "SAVE",
)


class _State(NamedTuple):
    cash: int
    held: int
    income: int
    seq: int
    stage: str
    ref: int
    face: int
    fee: int
    book: int
    version: int
    proof: int
    closed: int
    result: str
    receipt: str
    paid: int
    credit: int
    mark: str
    cursor: int

    def encode(self) -> str:
        return (
            f"{self.cash:09d}{self.held:06d}{self.income:08d}{self.seq:04d}"
            f"{self.stage}{self.ref:06d}{self.face:06d}{self.fee:04d}"
            f"{self.book:03d}{self.version:04d}{self.proof:06d}{self.closed:03d}"
            f"{self.result}{self.receipt}{self.paid:06d}{self.credit:09d}"
            f"{self.mark}{self.cursor:06d}"
        )


def _decode(raw: str) -> _State:
    """Offsets are relative to the start of the 84-character state."""
    return _State(
        cash=int(raw[0:9]),
        held=int(raw[9:15]),
        income=int(raw[15:23]),
        seq=int(raw[23:27]),
        stage=raw[27],
        ref=int(raw[28:34]),
        face=int(raw[34:40]),
        fee=int(raw[40:44]),
        book=int(raw[44:47]),
        version=int(raw[47:51]),
        proof=int(raw[51:57]),
        closed=int(raw[57:60]),
        result=raw[60],
        receipt=raw[61],
        paid=int(raw[62:68]),
        credit=int(raw[68:77]),
        mark=raw[77],
        cursor=int(raw[78:84]),
    )


def _terms(risk: int, age: int, rail: str, tier: str) -> tuple[int, int, int]:
    band = risk // 10 + (2 if age < 30 else 0)

    rate = {"D": 17, "I": 63}.get(rail, 0)
    if band >= 6:
        rate += 11
    if tier == "V" and rate >= 7:
        rate -= 7

    limit = {"S": 120000, "G": 450000, "V": 800000}.get(tier, 0)
    if age < 30:
        limit //= 2
    if band >= 6 and limit >= 3000:
        limit -= 3000
    return band, rate, limit


def _structural_error(s: _State, day: int) -> str | None:
    if s.stage == "N":
        if any((s.held, s.ref, s.face, s.fee, s.book, s.version, s.proof, s.closed)):
            return "EMPT"
        if s.result != "N":
            return "EMPT"
    else:
        if s.stage not in ("H", "S", "V"):
            return "STAG"
        if (
            not s.ref or not s.face
            or not 1 <= s.book <= day
            or not 1 <= s.version <= s.seq
            or s.fee > 9999
        ):
            return "LINK"
        if s.stage == "H":
            if s.held != s.face:
                return "HOLD"
            if s.income < s.fee:
                return "FEES"
            if s.proof or s.closed or s.result != "N":
                return "BORD"
        elif (
            s.held or s.proof != s.ref
            or not s.book <= s.closed <= day
            or s.result != s.stage
            or s.version >= s.seq
        ):
            return "CLOS"

    if s.receipt not in ("N", "S", "V") or s.paid != (s.face if s.receipt == "S" else 0):
        return "RCPT"
    if s.stage != "H" and s.receipt != s.stage:
        return "PAIR"

    if s.mark == "N":
        if s.cursor:
            return "MARK"
    elif s.stage not in ("S", "V") or s.mark != s.stage or s.cursor != s.ref:
        return "MARK"
    return None


def decide(line: str) -> str:
    """Evaluate one 108-character input and return 89 characters without LF."""
    if len(line) != 108 or not line.isascii():
        raise ValueError("Expected a 108-character ASCII record")

    op = line[0]
    key = int(line[1:7])
    amount = int(line[7:13])
    tier = line[13]
    age = int(line[14:17])
    rail = line[17]
    risk = int(line[18:20])
    fault = line[20]
    day = int(line[21:24])
    raw = line[24:]
    s = _decode(raw)

    def unchanged(status: str) -> str:
        return status + "X" + raw

    band, rate, limit = _terms(risk, age, rail, tier)
    error = _structural_error(s, day)
    if error is not None:
        return unchanged(error)

    if op == "Q":
        if s.stage == "N":
            return unchanged("OPEN")
        if s.stage == "H":
            return unchanged("WAIT")
        return unchanged("FINL")
    if op not in ("P", "R"):
        return unchanged("OPER")
    if s.stage != "N" and key != s.ref:
        return unchanged("KEYS")

    if op == "P":
        if amount == 0:
            return unchanged("ZERO")
        if s.stage != "N":
            return unchanged("DUPE" if amount == s.face else "CLAS")
        if tier == "X":
            return unchanged("TIER")
        if rail == "Z":
            return unchanged("RAIL")
        if risk >= 87 or (rail == "I" and band >= 8):
            return unchanged("RISK")
        if amount > limit:
            return unchanged("CAPX")

        cost = max(7 if rail == "D" else 39, (amount * rate + 5000) // 10000)
        if tier == "G" and amount >= 100000:
            cost -= 3
        if rail == "I" and day % 7 == 0:
            cost += 13
        total = amount + cost
        if s.cash < total:
            return unchanged("FUND")
        if s.seq >= 9998:
            return unchanged("FULL")
        if fault == "L":
            return unchanged("LOCK")
        new_seq = s.seq + 1
        booked = s._replace(
            cash=s.cash - total, held=amount, income=s.income + cost,
            seq=new_seq, stage="H", ref=key, face=amount, fee=cost,
            book=day, version=new_seq,
        )
        return "BOOKD" + booked.encode()

    # R advances at most one of the receipt, close and checkpoint steps.
    if s.stage == "N":
        return unchanged("NONE")
    if s.stage == "H":
        if s.receipt == "N":
            if fault == "T":
                return unchanged("TIME")
            if fault == "V":
                return "DECLO" + s._replace(receipt="V").encode()
            paid = s._replace(receipt="S", paid=s.face, credit=s.credit + s.face)
            return "PAIDO" + paid.encode()

        if s.seq != s.version or s.seq >= 9999:
            return unchanged("RACE")
        if fault == "L":
            return unchanged("LOCK")
        closed = s._replace(
            seq=s.seq + 1, held=0, proof=s.ref, closed=day,
            stage=s.receipt, result=s.receipt,
        )
        if s.receipt == "V":
            reversed_state = closed._replace(
                cash=s.cash + s.face + s.fee, income=s.income - s.fee,
            )
            return "BACKD" + reversed_state.encode()
        return "DONED" + closed.encode()

    if s.mark != "N":
        return unchanged("SAME")
    if fault == "K":
        return unchanged("BUSY")
    return "SAVEK" + s._replace(mark=s.stage, cursor=s.ref).encode()
