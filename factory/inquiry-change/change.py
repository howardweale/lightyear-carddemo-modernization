"""Prepare an updated SSC1 regression suite and one synthetic conversation."""

import json
import sys
from pathlib import Path


# SSMAPC1 detail fields share column 50. Each entry gives row, width and source.
DETAILS = {
    "ENT1FNA": (5, 10, "FIRSTNAME"),
    "ENT1LNA": (6, 20, "LASTNAME"),
    "ENT1DOB": (7, 10, "DATEOFBIRTH"),
    "ENT1HNM": (8, 20, "HOUSENAME"),
    "ENT1HNO": (9, 4, "HOUSENUMBER"),
    "ENT1HPC": (10, 8, "POSTCODE"),
    "ENT1HP1": (11, 20, "PHONEHOME"),
    "ENT1HP2": (12, 20, "PHONEMOBILE"),
    "ENT1HMO": (13, 27, "EMAILADDRESS"),
}


def line(*cells):
    return "\t".join(cells) + "\n"


def blank_details(frame):
    cells = frame.removesuffix("\n").split("\t")
    remaining = set(DETAILS)
    for i in range(2, len(cells)):
        label = cells[i].partition(":")[0]
        if label in DETAILS:
            remaining.remove(label)
            prefix, data = cells[i].rsplit(":", 1)
            width = DETAILS[label][1]
            if len(data) != 2 * width:
                raise ValueError("Unexpected detail field width")
            cells[i] = prefix + ":" + "20" * width
    if remaining:
        raise ValueError("Incomplete inquiry frame")
    return line(*cells)


def revise(case):
    # Determine missing keys from this case's seeds, independently of the display.
    customers = set()
    events = []
    for record in case["stdin"].splitlines():
        kind, action, key, *_ = record.split("\t")
        if kind == "ROW" and action == "CUSTOMER":
            customers.add(int(key))
        elif kind == "KEY":
            events.append((action, key))
        else:
            raise ValueError("Unexpected input record")

    frames = case["stdout"].splitlines(keepends=True)
    updated = []
    for (action, key), frame in zip(events, frames, strict=True):
        if action == "LOOKUP" and int(key) not in customers:
            frame = blank_details(frame)
        updated.append(frame)
    return case | {"stdout": "".join(updated)}


def field(label, row, column, width, access, text):
    data = text[:width].ljust(width).encode("ascii").hex()
    return f"{label}:{row}:{column}:{width}:{access}:{data}"


def display(number=None, customer=None):
    opening = number is None
    message = "" if opening or customer is not None else "No data was returned."
    fields = [
        field("ENT1CNO", 4, 50, 10, "E", "0000000000" if opening else f"{number:010d}"),
        field("ENT1OPT", 22, 24, 1, "E", "" if opening else "1"),
        field("ERRFLD", 24, 8, 40, "P", message),
    ]
    for label, (row, width, column) in DETAILS.items():
        text = "" if customer is None else customer[column]
        fields.append(field(label, row, 50, width, "E", text))
    return line("SSMAPC1", "ENT1CNO", *sorted(fields))


def synthetic_case():
    first = {
        "FIRSTNAME": "Alpha", "LASTNAME": "Sample-One", "DATEOFBIRTH": "1992-02-29",
        "HOUSENAME": "Mock Quay", "HOUSENUMBER": "17X", "POSTCODE": "zz1 0AA",
        "PHONEMOBILE": "+0-000-0041", "PHONEHOME": "(000) 000-0141",
        "EMAILADDRESS": "alpha.long.fixture@example.invalid",
    }
    second = {
        "FIRSTNAME": "Beta", "LASTNAME": "Sample-Two", "DATEOFBIRTH": "1985-10-11",
        "HOUSENAME": "", "HOUSENUMBER": "002B", "POSTCODE": "XX2 0bb",
        "PHONEMOBILE": "+0-000-0043", "PHONEHOME": "", "EMAILADDRESS": "b@example.invalid",
    }
    inputs = []
    for number, row in ((62041, first), (62043, second)):
        columns = [cell for pair in row.items() for cell in pair]
        inputs.append(line("ROW", "CUSTOMER", str(number), *columns))

    inputs.append(line("KEY", "OPEN", ""))
    frames = [display()]
    traces = [line("IO", "0", "")]
    # Specify each expected result directly, including both kinds of repeat miss.
    for number, result in (
        (62041, first), (62042, None), (62042, None), (62044, None),
        (62043, second), (62042, None), (62041, first),
    ):
        inputs.append(line("KEY", "LOOKUP", f"{number:010d}"))
        frames.append(display(number, result))
        traces.append(line("IO", "0", f"SELECT/CUSTOMER/{number}"))

    inputs.append(line("KEY", "PF3", ""))
    frames.append(line("END", "-", field("TEXT", 1, 1, 24, "P", "Transaction ended")))
    traces.append(line("IO", "0", ""))
    return {
        "id": "m_repeat",
        "requirement": "M_NO_DATA",
        "stdin": "".join(inputs),
        "stdout": "".join(frames),
        "stderr": "".join(traces),
    }


def main(source, destination):
    original = json.loads(source.read_text(encoding="utf-8"))
    cases = [revise(case) for case in original]
    extra = synthetic_case()
    if any(case["id"] == extra["id"] for case in cases):
        raise ValueError("Duplicate maintenance case ID")
    cases.append(extra)
    output = (json.dumps(cases, ensure_ascii=True, indent=2) + "\n").encode("utf-8")
    if len(output) > 8 * 1024 * 1024:
        raise ValueError("Suite exceeds 8 MiB")
    destination.write_bytes(output)


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
