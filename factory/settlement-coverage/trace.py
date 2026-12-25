"""Mandatory structural evidence review, independent of behavioral scoring."""
import re
from collections import defaultdict

from lightyear_spectrum.core import digest, encode

# Only a simple, single-line Java subset is accepted for evidence markers.
TAG = re.compile(r"(?P<code>.+?)\s*// @rule (?P<units>[A-Z][A-Z0-9]*(?: [A-Z][A-Z0-9]*)*)\s*$")
OUTPUT = re.compile(r'^\s*move "([A-Z]{4})" to bw-status\.?\s*$', re.M)
LITERAL = re.compile(r'''"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|//''')


def split_comment(line):
    for token in LITERAL.finditer(line):
        if token[0] == "//":
            return token.start()
    return -1


def review(catalog, delivered, java, report):
    """Caller supplies only receipt-verified packet bytes, never a builder inventory."""
    gaps = set()
    links = defaultdict(list)
    symbols = {p[:-4].upper(): p for p in catalog.core if p.endswith(".cob")}
    calls = catalog.pkg.closure("settle.cob", writers=False)
    files = {f for f, data in delivered.items()
             if f in catalog.units and digest(data) == catalog.pkg.files[f]}
    expected = {}
    sources = {}
    for unit, file in symbols.items():
        expected[unit] = {b for rel, b in catalog.pkg.edges[file] if rel == "WRITES"}
        sources[unit] = set(OUTPUT.findall(catalog.files[file].decode("ascii"))) - {"CONT"}
        if file not in files:
            gaps.add(("unretrieved-call" if file in calls else "unretrieved-writer", unit))
    # Reject ambiguous lexical contexts instead of linking comments to comments.
    if any(t in java for t in ('/*', '*/', '"""', '\\u')) or not java.isascii():
        gaps.add(("unclear-java", "source"))
    else:
        for n, raw in enumerate(java.splitlines(), 1):
            cut = split_comment(raw)
            if cut < 0 or "@rule" not in raw[cut:]:
                continue
            match = TAG.fullmatch(raw)
            code = raw[:cut].strip()
            if (not match or match["code"].strip() != code or
                    not re.search(r"[A-Za-z_$]", code) or
                    not re.search(r"[=(;]", code) or
                    re.match(r"(?:import|package|class|interface|enum)\b", code)):
                gaps.add(("unusable-link", str(n)))
                continue
            for unit in match["units"].split():
                if unit not in symbols or symbols[unit] not in files:
                    gaps.add(("unsupported-link", unit))
                    continue
                links[unit].append((n, code))
    if (not isinstance(report, dict) or set(report) != {"examined", "inferred", "risks"}
            or not isinstance(report["examined"], dict)
            or any(not isinstance(report[k], list) for k in ("inferred", "risks"))):
        gaps.add(("invalid-report", "schema"))
        report = {"examined": {}, "inferred": [], "risks": []}
    seen = report["examined"]
    for entry in seen:
        if entry not in symbols or symbols[entry] not in files:
            gaps.add(("unsupported-review", entry))
    for key in ("inferred", "risks"):
        for i, value in enumerate(report[key]):
            # Keep explanations in the reviewed report. Never print untrusted prose.
            gaps.add((key, str(i)))
    locations = {}
    for unit, path in sorted(symbols.items()):
        stated = seen.get(unit)
        if not isinstance(stated, list) or any(type(x) is not str for x in stated):
            gaps.add(("unexamined", unit))
            stated = []
        if len(set(stated)) != len(stated) or set(stated) - expected[unit]:
            gaps.add(("incorrect-write-set", unit))
        for field in sorted(expected[unit]):
            if path not in files or field not in stated:
                gaps.add(("unexamined-writer", unit + "/" + field))
        if not links[unit]:
            gaps.add(("unsupported-rule", unit))
        for code in sources[unit]:
            found = [n for n, line in links[unit] if f'"{code}"' in LITERAL.findall(line)]
            if not found:
                gaps.add(("unlinked-status", unit + "/" + code))
            locations[unit, code] = found
    claims = {}
    for row in catalog.index.rows:
        key = row["claim_id"]
        file, line = catalog.anchors[key]
        unit = file[:-4].upper()
        status = row["claim"][:4]
        hits = locations.get((unit, status), [])
        if not hits or file not in files or unit not in seen:
            gaps.add(("unlinked-spectrum", key))
        else:
            claims[key] = dict(source=[file, line], java=hits)
    return dict(structural_clear=not gaps, risks=sorted(gaps), verified_source=len(files & set(catalog.core)),
                required=len(symbols), spectrum=claims, marked_lines={u: [n for n, _ in v]
                for u, v in sorted(links.items())}, report_digest=digest(encode(report)),
                java_digest=digest(java.encode()))


def controls(catalog):
    """The positive fixture tests links only. It never runs as a translation."""
    from copy import deepcopy
    seen = {}
    fragments = []
    for file in sorted(catalog.core):
        if file.endswith(".cob"):
            sym = file[:-4].upper()
            seen[sym] = sorted({b for rel, b in catalog.pkg.edges[file] if rel == "WRITES"})
            codes = OUTPUT.findall(catalog.files[file].decode("ascii"))
            for code in codes or ["LINK_ONLY"]:
                fragments.append(f'    check("{code}"); // @rule {sym}')
    source = "\n".join(fragments)
    report = dict(examined=seen, inferred=[], risks=[])
    data, _ = catalog.exchange("B", ["settlement"])
    def check(want, packet=data, text=source, submission=report):
        actual = review(catalog, packet, text, submission)
        assert actual["structural_clear"] == (not want)
        assert set(want) <= {r[0] for r in actual["risks"]}
    check([])
    check(["unretrieved-call", "unsupported-link", "unlinked-spectrum"],
          {k: v for k, v in data.items() if k != "sbook.cob"})
    check(["unretrieved-writer", "unexamined-writer"], dict(data, **{"pcap.cob": b"changed"}))
    check(["unlinked-status", "unlinked-spectrum"], text=source.replace('"BOOK"', '"XXXX"'))
    check(["unsupported-rule"], text=source.replace("// @rule PBAND", "// intentionally absent"))
    check(["unclear-java"], text="/*" + source + "*/")
    check(["invalid-report"], submission=None)
    check(["inferred", "risks"], submission=dict(report, inferred=["unverified"], risks=["gap"]))
    missing = deepcopy(report)
    missing["examined"]["PBAND"] = []
    check(["unexamined-writer"], submission=missing)
    return 9
