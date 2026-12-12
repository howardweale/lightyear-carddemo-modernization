"""Reconstitute physical secondary indexes from the original primary records.

Berkeley DB sidecars are not flat COBOL records. The conversion uses COBOL
itself, with key offsets and widths taken from the qualified source model.
"""
from hashlib import sha256
import re

from .model import ModelError, canonical


def indexed_layouts(program):
    layouts = {}
    for selected in program["files"]:
        if "INDEXED" not in selected["text"]:
            continue
        fields = [f for f in program["fields"] if f["fd"] == selected["file"]]
        roots = [f for f in fields if f["parent"] is None]
        matches = list(re.finditer(r"(ALTERNATE )?RECORD KEY (?:IS )?([\w-]+)( WITH DUPLICATES)?", selected["text"]))
        if not roots or not matches:
            raise ModelError("unresolved-index-layout")
        width = max(f["size_max"] for f in roots)
        if any(f["size_min"] != f["size_max"] for f in roots):
            raise ModelError("variable-indexed-record-not-qualified")
        keys = []
        for match in matches:
            candidates = [f for f in fields if f["name"] == match[2]]
            if len(candidates) != 1:
                raise ModelError("index-key-not-unique")
            field = candidates[0]
            keys.append({"offset": field["offset_max"], "bytes": field["size_max"],
                         "alternate": bool(match[1]), "duplicates": bool(match[3])})
        layout = {"record_bytes": width, "keys": keys}
        layout["helper"] = "SPECTRUM-INDEX-" + sha256(canonical(layout)).hexdigest()[:12].upper()
        layouts["DD_" + selected["dd"]] = layout
    return layouts


def converter(layout, from_flat=False):
    width, keys = layout["record_bytes"], layout["keys"]
    lines = ["identification division.", "program-id. " + layout["helper"] + ".",
             "environment division.", "input-output section.", "file-control.",
             ("select index-input assign to GENINDEXIN organization sequential file status is in-status." if from_flat else
              "select index-input assign to GENINDEXIN organization indexed access mode sequential record key is IN-K-0 file status is in-status."),
             "select index-output assign to GENINDEXOUT organization indexed access mode dynamic",
             "record key is OUT-K-0"]
    for i, key in enumerate(keys[1:], 1):
        lines.append(f"alternate record key is OUT-K-{i}" + (" with duplicates" if key["duplicates"] else ""))
    lines += ["file status is out-status.",
              "select flat-output assign to GENFLAT organization sequential file status is flat-status.",
              "data division.", "file section.", "fd index-input.", f"01 IN-REC pic x({width})."]

    def view(prefix, index, key):
        lines.append(f"01 {prefix}-VIEW-{index}.")
        if key["offset"]:
            lines.append(f"05 filler pic x({key['offset']}).")
        lines.append(f"05 {prefix}-K-{index} pic x({key['bytes']}).")
        remaining = width - key["offset"] - key["bytes"]
        if remaining < 0:
            raise ModelError("index-key-outside-record")
        if remaining:
            lines.append(f"05 filler pic x({remaining}).")

    view("IN", 0, keys[0])
    lines += ["fd index-output.", f"01 OUT-REC pic x({width})."]
    for i, key in enumerate(keys):
        view("OUT", i, key)
    lines += ["fd flat-output.", f"01 FLAT-REC pic x({width}).", "working-storage section.",
              "01 in-status pic xx.", "01 out-status pic xx.", "01 flat-status pic xx.", "01 done-flag pic 9 value 0.",
              "procedure division.", "open input index-input",
              'if in-status not = "00" display "INDEX-INPUT-OPEN|" in-status move 16 to return-code goback end-if',
              "open output index-output flat-output",
              'if out-status not = "00" or flat-status not = "00" move 16 to return-code goback end-if',
              "perform until done-flag = 1", "read index-input" + ("" if from_flat else " next record"),
              "evaluate in-status", 'when "10" move 1 to done-flag', 'when "00"',
              "move IN-REC to OUT-REC FLAT-REC", "write OUT-REC",
              'if out-status not = "00" and out-status not = "02" move 16 to return-code goback end-if',
              "write FLAT-REC", 'if flat-status not = "00" move 16 to return-code goback end-if',
              "when other move 16 to return-code goback", "end-evaluate", "end-perform",
              "close index-input index-output flat-output", "move 0 to return-code", "goback."]
    return "\n".join(lines) + "\n"
