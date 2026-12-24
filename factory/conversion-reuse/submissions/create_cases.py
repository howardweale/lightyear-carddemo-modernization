"""Deterministic, synthetic inquiry transcripts. No source or fixture files needed."""

import json
import re
import sys
from datetime import date, timedelta
from pathlib import Path
from typing import NamedTuple


def fixed(text, width):
    assert text.isascii() and text.isprintable() and len(text) <= width
    return text.ljust(width)


def line(*parts):
    assert all(part.isascii() and part.isprintable() for part in parts)
    return "\t".join(parts) + "\n"


def frame(name, cursor, layout, editable, values):
    assert cursor == "-" or cursor in layout
    assert editable <= layout.keys() and values.keys() <= layout.keys()
    fields = []
    for label, (row, column, width) in sorted(layout.items()):
        assert 1 <= row <= 24 and 1 <= column <= 81 - width and width >= 1
        data = fixed(values.get(label, ""), width).encode("ascii").hex()
        flag = "E" if label in editable else "P"
        fields.append(f"{label}:{row}:{column}:{width}:{flag}:{data}")
    return line(name, cursor, *fields)


class Transcript:
    def __init__(self, case_id, requirement):
        self.case_id = case_id
        self.requirement = requirement
        self.inputs = []
        self.frames = []
        self.traces = []
        self.seen = set()
        self.ended = False

    def seed(self, kind, resource, key, *payload):
        assert not self.frames and (resource, key) not in self.seen
        self.seen.add((resource, key))
        self.inputs.append(line(kind, resource, key, *payload))

    def raw(self, resource, key, record):
        assert len(record) == {"BICTL": 40, "BIGST": 208, "BIRSVP1": 96}[resource]
        self.seed("RAW", resource, key, record.hex())

    def event(self, key, text, result, *reads):
        assert not self.ended and (key == "OPEN") == (not self.frames)
        assert key == "LOOKUP" or text == ""
        self.inputs.append(line("KEY", key, text))
        self.frames.append(result)
        self.traces.append(line("IO", "0", ",".join(reads)))
        self.ended = key == "PF3"

    def finish(self):
        assert self.frames
        for stream in (self.frames, self.traces):
            assert all(s.endswith("\n") and s.count("\n") == 1 for s in stream)
        assert len(self.frames) == len(self.traces)
        return {
            "id": self.case_id,
            "requirement": self.requirement,
            "stdin": "".join(self.inputs),
            "stdout": "".join(self.frames),
            "stderr": "".join(self.traces),
        }


# BI06A. The guest attributes change as a group.
HOTEL = {
    "HDDATE": (1, 70, 10),
    "ACTION": (4, 20, 1),
    "GUESTNO": (5, 20, 6),
    "GLAST": (7, 20, 25),
    "GFIRST": (8, 20, 20),
    "ADDR1": (9, 20, 30),
    "ADDR2": (10, 20, 30),
    "CITY": (11, 20, 20),
    "POSTAL": (11, 63, 10),
    "COUNTRY": (12, 20, 2),
    "PHONE": (13, 20, 16),
    "EMAIL": (14, 20, 40),
    "LOYALTY": (15, 20, 1),
    "OPENBK": (17, 20, 3),
    "TOTALBK": (17, 58, 3),
    "MSGLINE": (23, 1, 79),
}
GUEST_FIELDS = (
    "GLAST", "GFIRST", "ADDR1", "ADDR2", "CITY",
    "POSTAL", "COUNTRY", "PHONE", "EMAIL", "LOYALTY",
)
GUEST_WIDTHS = (25, 20, 30, 30, 20, 10, 2, 16, 40, 1)
KEY_FIELDS = {"ACTION", "GUESTNO"}
ENTRY = KEY_FIELDS.union(GUEST_FIELDS)
CONTROL_READ = "READ/BICTL/1"
MESSAGES = {
    "BI009E": "This field must not be empty.",
    "BI025E": "Enter a number in this field.",
    "BI012E": "Guest number not found.",
    "BI615I": "Guest shown.",
}


def ymd(day):
    return day.isoformat().replace("-", "")


def seed_hotel(case, day, guests):
    # Control key, date, two next numbers, idle state, phase, last key,
    # unsigned packed change count and filler.
    control = "1" + ymd(day) + "7000001" + "999999" + " " + "0" + "0000000"
    case.raw("BICTL", "1", control.encode("ascii") + bytes.fromhex("0012345f") + b" " * 5)
    serial = 1000000
    for number, (details, states) in guests.items():
        key = f"{number:06d}"
        assert 1 <= number <= 999999 and len(states) <= 999
        body = "".join(fixed(v, w) for v, w in zip(details, GUEST_WIDTHS, strict=True))
        record = (key + body).encode("ascii") + bytes.fromhex("0000017f") + b" " * 4
        case.raw("BIGST", key, record)
        for index, state in enumerate(states):
            assert state in "BIOCN"
            serial += 1
            res = f"{serial:07d}"
            offset = index + 1 if state == "B" else 0 if state == "I" else -index - 3
            start = day + timedelta(days=offset)
            arrival = ymd(start)
            departure = ymd(start + timedelta(days=2))
            booked = ymd(min(day, start) - timedelta(days=5))
            alternate = key + arrival + res
            room = "107" if state in "IO" else "000"
            head = res + "STD" + arrival + alternate + departure + "2" + state + room
            # Signed rate (7 digits), discount, signed deposit (9 digits).
            money = bytes.fromhex("0012345c") + b"00" + bytes.fromhex("000000000c")
            tail = "00000000" + booked + "001" + "N"
            record = (head.encode("ascii") + money + tail.encode("ascii")
                      + bytes.fromhex("0000001f") + b" " * 9)
            assert record[18:39] == alternate.encode("ascii") and record[48] == ord(state)
            case.raw("BIRSVP1", alternate, record)


class GuestQuery(NamedTuple):
    typed: str
    code: str
    number: int | None = None
    counts: tuple[int, int] | None = None


def hit(typed, number, opened, total):
    return GuestQuery(typed, "BI615I", number, (opened, total))


def miss(typed, number):
    return GuestQuery(typed, "BI012E", number)


def invalid(typed):
    return GuestQuery(typed, "BI025E")


def blank(typed):
    return GuestQuery(typed, "BI009E")


def hotel_case(case_id, requirement, business_date, guests, queries):
    case = Transcript(case_id, requirement)
    seed_hotel(case, date.fromisoformat(business_date), guests)
    first = frame("BI06A", "ACTION", HOTEL, ENTRY, {"HDDATE": business_date})
    case.event("OPEN", "", first, CONTROL_READ)
    for q in queries:
        echo = fixed(q.typed, 6).replace("_", " ")
        token = echo.strip(" ")
        reads = [CONTROL_READ]
        if q.number is None:
            assert not token.isdigit()
            assert q.code == ("BI025E" if token else "BI009E")
        else:
            assert token.isdigit() and int(token) == q.number
            echo = f"{q.number:06d}"
            reads.append("READ/BIGST/" + echo)
            assert q.code == ("BI615I" if q.number in guests else "BI012E")
        values = {
            "HDDATE": business_date, "ACTION": "I", "GUESTNO": echo,
            "MSGLINE": q.code + " " + MESSAGES[q.code],
        }
        editable, cursor = ENTRY, "GUESTNO"
        if q.counts is not None:
            details, states = guests[q.number]
            assert q.counts == (states.count("B") + states.count("I"), len(states))
            values.update(zip(GUEST_FIELDS, details, strict=True))
            values["OPENBK"], values["TOTALBK"] = (f"{n:3d}" for n in q.counts)
            reads.append("SCAN/BIRSVP1/" + echo)
            editable, cursor = KEY_FIELDS, "ACTION"
        result = frame("BI06A", cursor, HOTEL, editable, values)
        case.event("LOOKUP", q.typed, result, *reads)
    return case.finish()


def development():
    small = ("Testling", "Q", "4 Mock Mews", "", "Null Bay",
             "00004", "QZ", "", "", "N")
    rich = ("D'Example-Sim", "Lo  Fi", "9  Fixture Way", "Suite #B-5", "Echo-on-Null",
            "QA0 0ZZ", "XZ", "(000) 000-0109", "Lo_Fi+test@example.invalid", "S")
    wide = ("Last" + "a" * 20 + "Z", "First" + "b" * 14 + "Y",
            "1" * 29 + "X", "2" * 29 + "W", "C" * 19 + "V", "ab12 34pQr",
            "QZ", "+0(000) 000-0101", "M" * 24 + "@example.invalid", "G")
    assert tuple(map(len, wide)) == GUEST_WIDTHS
    return [
        hotel_case("d_open", "D_OPEN", "2024-02-29", {}, []),
        hotel_case("d_blank", "D_EMPTY", "2029-01-02", {}, [
            blank(""), blank("      "), blank("__ _"), blank("______"),
        ]),
        hotel_case("d_bad", "D_INVALID", "2031-11-09", {7: (small, "")}, [
            invalid(" 1x2 "), invalid("2 3"), invalid("1_2"), invalid("  +7"),
            invalid("-3"), invalid("03.0"), invalid("a~?!Z9"), invalid("_a_7_"),
        ]),
        hotel_case("d_absent", "D_MISS", "2030-12-31", {85: (rich, "B")}, [
            miss("0", 0), miss("000000", 0), miss("  86 ", 86),
            miss("999999", 999999), miss("86", 86),
        ]),
        hotel_case("d_none", "D_DETAIL", "2032-02-29", {4: (small, "")}, [
            hit("4", 4, 0, 0),
        ]),
        hotel_case("d_edges", "D_PARSE", "2028-05-04", {42: (rich, "IO")}, [
            hit("__42__", 42, 1, 2), hit("   42", 42, 1, 2),
            hit("000042", 42, 1, 2), hit("42_  ", 42, 1, 2),
            hit("0042", 42, 1, 2), hit("0042", 42, 1, 2),
        ]),
        hotel_case("d_full", "D_WIDTH", "2035-10-01", {999998: (wide, "B")}, [
            hit("999998", 999998, 1, 1), hit("999998", 999998, 1, 1),
        ]),
        hotel_case("d_status", "D_STATUS", "2033-04-15", {
            50002: (small, "OCN"), 50001: (rich, "CBNOI"), 50003: (wide, "I"),
            50000: (small, "B"), 50004: (rich, "BI"),
        }, [
            hit("050001", 50001, 2, 5), hit("50002", 50002, 0, 3),
            hit("50003", 50003, 1, 1), hit("50000", 50000, 1, 1),
            hit("50004", 50004, 2, 2),
        ]),
        hotel_case("d_digits", "D_COUNTS", "2036-09-30", {
            97: (wide, "B" * 9 + "C"), 98: (small, "I" + "B" * 9 + "N" * 89),
            99: (rich, "O" * 90 + "B" * 10),
        }, [
            hit("97", 97, 9, 10), hit("98", 98, 10, 99), hit("99", 99, 10, 100),
        ]),
        hotel_case("d_max", "D_LIMIT", "2030-03-01", {612345: (rich, "B" * 999)}, [
            hit("612345", 612345, 999, 999),
        ]),
        hotel_case("d_switch", "D_STATE", "2027-06-07", {
            7: (wide, "BOIC"), 12: (small, ""),
        }, [
            hit("7", 7, 2, 4), invalid("7_7"), miss("19", 19), hit("12", 12, 0, 0),
            blank(""), hit("007", 7, 2, 4), hit("12", 12, 0, 0), hit("7", 7, 2, 4),
            miss(" 19", 19), hit("_7_", 7, 2, 4),
        ]),
    ]


# SSMAPC1. SQL list order differs from the order of the two phone fields.
INSURANCE = {
    "ENT1CNO": (4, 50, 10),
    "ENT1FNA": (5, 50, 10),
    "ENT1LNA": (6, 50, 20),
    "ENT1DOB": (7, 50, 10),
    "ENT1HNM": (8, 50, 20),
    "ENT1HNO": (9, 50, 4),
    "ENT1HPC": (10, 50, 8),
    "ENT1HP1": (11, 50, 20),
    "ENT1HP2": (12, 50, 20),
    "ENT1HMO": (13, 50, 27),
    "ENT1OPT": (22, 24, 1),
    "ERRFLD": (24, 8, 40),
}
FSET = set(INSURANCE) - {"ERRFLD"}
HOSTS = {
    "FIRSTNAME": 10, "LASTNAME": 20, "DATEOFBIRTH": 10,
    "HOUSENAME": 20, "HOUSENUMBER": 4, "POSTCODE": 8,
    "PHONEMOBILE": 20, "PHONEHOME": 20, "EMAILADDRESS": 100,
}
MOVES = {
    "ENT1FNA": "FIRSTNAME", "ENT1LNA": "LASTNAME", "ENT1DOB": "DATEOFBIRTH",
    "ENT1HNM": "HOUSENAME", "ENT1HNO": "HOUSENUMBER", "ENT1HPC": "POSTCODE",
    "ENT1HP1": "PHONEHOME", "ENT1HP2": "PHONEMOBILE", "ENT1HMO": "EMAILADDRESS",
}


def customer_display(data):
    return frame("SSMAPC1", "ENT1CNO", INSURANCE, FSET, data)


def insurance_case(case_id, requirement, records, actions):
    case = Transcript(case_id, requirement)
    rows = {}
    for number, fields in records.items():
        assert 1 <= number <= 999999999
        row = dict(zip(HOSTS, fields, strict=True))
        assert len(row["DATEOFBIRTH"]) == 10
        for col, text in row.items():
            assert len(text) <= HOSTS[col]
        cells = [part for pair in row.items() for part in pair]
        case.seed("ROW", "CUSTOMER", str(number), *cells)
        rows[number] = row

    screen = {"ENT1CNO": "0000000000"}
    case.event("OPEN", "", customer_display(screen))
    for action in actions:
        if action == "PF3":
            end = frame("END", "-", {"TEXT": (1, 1, 24)}, set(),
                        {"TEXT": "Transaction ended"})
            case.event("PF3", "", end)
        elif action == "CLEAR":
            screen = {}
            case.event("CLEAR", "", customer_display(screen))
        else:
            assert isinstance(action, int) and 1 <= action <= 999999999
            typed = f"{action:010d}"
            # RECEIVE restores editable text, including prior customer details.
            screen = {k: v for k, v in screen.items() if k in FSET}
            screen.update(ENT1CNO=typed, ENT1OPT="1")
            row = rows.get(action)
            status = 100 if row is None else 0
            rc = {0: "00", 100: "01"}[status]
            if rc == "00":
                for target, col in MOVES.items():
                    host = fixed(row[col][:HOSTS[col]], HOSTS[col])
                    screen[target] = host[:INSURANCE[target][2]]
            else:
                # ERROR-OUT sends before initializing the working areas.
                screen["ERRFLD"] = "No data was returned."
            case.event("LOOKUP", typed, customer_display(screen), f"SELECT/CUSTOMER/{action}")
    return case.finish()


def transfer():
    # Tuple values follow LGICDB01 SELECT order (mobile first).
    standard = (" Qa-fi", "Test  O'Unit", "1988-02-29", " Mock Lodge", "07b", "qz1 0xY",
                "+0-000-0022", "(000) 000-0011", "Case_A+1@example.invalid")
    sparse = ("Z", "Sim", "2001-01-09", "", "1", "X0", " ", "", "")
    full = ("F" * 9 + "x", "L" * 19 + "y", "1976-12-31", "H" * 19 + "z", "0Az9",
            "xy9 0AbC", "+0-" + "0" * 16 + "2", "(0)" + "0" * 16 + "1",
            "max." + "A" * 22 + "ZY" + "a" * 36 + "@" + "b" * 19 + ".example.invalid")
    assert tuple(map(len, full)) == tuple(HOSTS.values())
    mail = {
        26: standard[:-1] + ("a" * 10 + "@example.invalid",),
        27: standard[:-1] + ("b" * 11 + "@example.invalid",),
        28: standard[:-1] + ("c" * 12 + "@example.invalid",),
    }
    assert all(len(row[-1]) == n for n, row in mail.items())
    return [
        insurance_case("t_first", "T_OPEN", {}, ["PF3"]),
        insurance_case("t_clear", "T_CLEAR", {}, ["CLEAR", "CLEAR", "PF3"]),
        insurance_case("t_min", "T_SELECT", {1: standard}, [1, "PF3"]),
        insurance_case("t_absent", "T_MISS", {}, [1, 999999999, 999999999, "PF3"]),
        insurance_case("t_width", "T_WIDTH", {999999999: full}, [999999999, "PF3"]),
        insurance_case("t_mail", "T_CUT", mail, [26, 27, 28, 26, "PF3"]),
        insurance_case("t_empty", "T_REPLACE", {800: full, 801: sparse},
                       [800, 801, 801, 800, "PF3"]),
        insurance_case("t_recover", "T_RECOVER", {120: standard},
                       [12, 120, 120, "PF3"]),
        insurance_case("t_hold", "T_RETAIN", {13: full, 14: standard},
                       [13, 15, 15, 16, 14, 15, "PF3"]),
        insurance_case("t_reset", "T_RESET", {51: standard, 52: full},
                       [51, "CLEAR", 53, 52, 53, "CLEAR", 53, "PF3"]),
        insurance_case("t_mixed", "T_MIXED", {5: sparse, 50: full, 500: standard},
                       [55, 5, 55, 50, 500, 55, 56, 5, "CLEAR", 50, 56, "PF3"]),
        insurance_case("t_ids", "T_KEY", {10: full, 1: sparse, 100000001: standard},
                       [1, 10, 100000001, 1, 10, "PF3"]),
    ]


def main(directory):
    suites = {"development": development(), "transfer": transfer()}
    seen = set()
    for name, cases in suites.items():
        for case in cases:
            assert case["id"] not in seen
            seen.add(case["id"])
            for key in ("id", "requirement"):
                assert re.fullmatch(r"[A-Za-z0-9_-]+", case[key])
        document = json.dumps(cases, ensure_ascii=True, indent=2) + "\n"
        (directory / (name + ".json")).write_bytes(document.encode("utf-8"))


if __name__ == "__main__":
    main(Path(sys.argv[1]))
