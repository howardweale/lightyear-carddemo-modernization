"""Hosted acquisition. Publish only precomputed public query responses."""
import base64
import hashlib
import json
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import zlib

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SOURCE = HERE / "source"


def verify():
    if not __debug__ or not sys.flags.isolated:
        raise RuntimeError("requires isolated interpreter with assertions")
    pins = json.loads((HERE / "pins.json").read_bytes())
    for name, expected in pins.items():
        path = ROOT / name
        assert path.resolve().is_relative_to(ROOT) and not path.is_symlink()
        assert hashlib.sha256(path.read_bytes()).hexdigest() == expected, name
    observed = {str(p.relative_to(ROOT)) for p in HERE.rglob("*")
                if p.is_file() and p != HERE / "pins.json"}
    prefix = str(HERE.relative_to(ROOT)) + "/"
    assert observed == {k for k in pins if k.startswith(prefix)}
    sys.path[:0] = [str(HERE), str(ROOT / "src")]
    return pins


def execute(exe, records):
    data = "".join(record + "\n" for record in records).encode("ascii")
    reply = subprocess.run([exe], cwd=SOURCE, input=data, stdout=subprocess.PIPE,
                           check=True, timeout=60).stdout
    assert len(reply) == len(records) * 90 and reply.endswith(b"\n")
    rows = reply[:-1].decode("ascii").split("\n")
    assert len(rows) == len(records) and all(len(r) == 89 and r.isalnum() for r in rows)
    return rows


def acquire(directory):
    from prism import extract
    from retrieval import Catalog, confirm
    files = {p.name: p.read_bytes() for p in sorted(SOURCE.iterdir()) if p.name != "run.cob"}
    assert len(files) == 46 and "bw.cpy" in files
    graph, rules = extract(files)
    probes = json.loads((HERE / "visible.json").read_bytes())
    records = [p["input"] for p in probes]
    builds, runs = [], []
    for i in range(2):
        exe = Path(directory) / ("breakwater" + str(i))
        units = sorted(k for k in files if k.endswith(".cob"))
        if i:
            units.reverse()
        subprocess.run(["cobc", "-free", "-x", "-o", exe, "run.cob", *units],
                       cwd=SOURCE, check=True, timeout=120)
        builds.append(exe)
        runs.append(execute(exe, records))
    rows = confirm(files, graph, probes, runs)
    return Catalog(files, graph, rows), graph, rules, builds


def prove(catalog, graph, rules):
    from prism import parse_unit
    from retrieval import CAP, QUESTION, TOPICS, Refused, confirm, digest, encode
    from trace import controls
    pkg = catalog.pkg
    assert len(rules) == 45 and len(graph["nodes"]) == 46 + 36
    assert len(pkg.closure("ajust.cob", writers=False)) == 19
    direct = set(pkg.closure("settle.cob", writers=False))
    full = set(catalog.core)
    assert len(direct) == 25 and len(full) == 28
    assert full - direct == {"pband.cob", "prate.cob", "pcap.cob"}
    assert set(pkg.request(QUESTION)) == full
    assert set(pkg.request("writers bw-limit")) == {"pcap.cob"}
    assert set(pkg.request("writers bw-band")) == {"pband.cob"}
    assert set(pkg.request("writers bw-rate")) == {"prate.cob"}
    assert all(k not in full for k in catalog.units if k.startswith("a"))
    assert {a["id"] for a in graph["nodes"] if a["kind"] == "source"} == set(catalog.files)
    status = set()
    for file in full - {"bw.cpy"}:
        from trace import OUTPUT
        status.update(OUTPUT.findall(catalog.files[file].decode()))
    assert len(status - {"CONT"}) == 36
    histories = {"A": [" ".join(sorted(full - {"bw.cpy"}))],
                 "B": [QUESTION], "C": ["all", "contracts all"], "D": ["all"]}
    sizes = {}
    for arm, queries in histories.items():
        payload, log = catalog.exchange(arm, queries)
        assert catalog.verify_delivery(arm, queries, log) == payload
        assert payload.keys() & catalog.units == (full - {"bw.cpy"} if arm in "AB" else catalog.units)
        sizes[arm] = log[-1]["cumulative_bytes"]
    assert sizes["A"] < sizes["B"] <= CAP < sizes["D"] < sizes["C"]
    five = ["all"] + ["contracts " + topic for topic in TOPICS]
    packet, log = catalog.exchange("C", five)
    assert packet == catalog.exchange("C", histories["C"])[0]
    negatives = []
    def reject(label, fn):
        try:
            fn()
        except Refused:
            negatives.append(label)
            return
        raise RuntimeError(label)
    reject("sixth", lambda: catalog.exchange("C", five + ["settlement"]))
    reject("over-budget", lambda: catalog.exchange("A", [" ".join(sorted(catalog.units))]))
    reject("outside-source", lambda: catalog.exchange("A", ["run.cob"]))
    reject("outside-question", lambda: catalog.exchange("B", ["settlement final"]))
    reject("read-only-field", lambda: catalog.exchange("B", ["writers bw-key"]))
    assert "bw-key" not in pkg.writers and all(pkg.writers.values())
    reject("no-contract-right", lambda: catalog.exchange("B", ["contracts all"]))
    reject("no-program-right", lambda: catalog.exchange("D", ["settlement"]))
    reject("partial-contracts", lambda: catalog.verify_delivery("C", five[:-1], log[:-1]))
    reject("altered-receipt", lambda: catalog.verify_delivery("C", five, log[::-1]))
    reject("unknown-target", lambda: list(parse_unit("call dynamic-name using bw-block")))
    reject("other-write", lambda: list(parse_unit("initialize bw-cash")))
    probes = json.loads((HERE / "visible.json").read_bytes())
    expected = [p["expect"] for p in probes]
    reject("repeat-disagrees", lambda: confirm(catalog.files, graph, probes,
                                             [expected, expected[::-1]]))
    probes[0]["line"] = 1
    reject("false-anchor", lambda: confirm(catalog.files, graph, probes, [expected, expected]))
    saved = catalog.index.rows[0]["entry"]
    catalog.index.rows[0]["entry"] = "changed"
    reject("mutated-index", lambda: catalog.spectrum("posting"))
    catalog.index.rows[0]["entry"] = saved
    _, delivered = catalog.exchange("B", ["settlement"])
    denied = dict(request="contracts all", refused="contract-rights")
    assert catalog.verify_attempts("B", [denied, *delivered]) == catalog.materialize("B", QUESTION)
    reject("sixth-after-denials", lambda: catalog.verify_attempts("B", [denied]*5 + delivered))
    reject("fake-denial", lambda: catalog.verify_attempts("B", [dict(denied, refused="other"), *delivered]))
    assert len(negatives) == 16
    return dict(negatives=negatives, structural_controls=controls(catalog), example_bytes=sizes)


def export(catalog):
    """One query per key. Transfer only requested entries, in isolated builder folders."""
    from retrieval import TOPICS, digest, encode
    answers = {}
    for key in ["settlement", *sorted(catalog.units),
                *("writers " + f for f in sorted(catalog.pkg.writers))]:
        # Each program or field is available subject to the cumulative selection cap.
        batch = catalog.materialize("C", key)
        answers[key] = {k: v.decode("ascii") for k, v in batch.items() if k.endswith(".json")}
    for topic in TOPICS:
        batch = catalog.materialize("C", "contracts " + topic)
        answers["contracts " + topic] = {k: v.decode("ascii") for k, v in batch.items()}
    answers["all"] = {"paths.json": catalog.materialize("C", "all")["paths.json"].decode("ascii")}
    public = encode(dict(pins=catalog.pkg.files, aids=answers, projection=catalog.pkg.graph_digest,
                         index=catalog.snapshot))
    stream = base64.b64encode(zlib.compress(public, 9)).decode("ascii")
    assert len(stream) < 96000
    chunks = [stream[i:i+1200] for i in range(0, len(stream), 1200)]
    for i, chunk in enumerate(chunks):
        print("BW_PAGE", i, chunk)
    return dict(pages=len(chunks), size=len(public), sha256=digest(public), entries=len(answers))


if __name__ == "__main__":
    pins = verify()
    with TemporaryDirectory() as directory:
        catalog, graph, rules, _ = acquire(directory)
        receipt = prove(catalog, graph, rules)
        bundle = export(catalog)
        print("BW_COMPLETE", json.dumps(dict(receipt, pins=len(pins), stats=graph["statistics"],
              projection=catalog.pkg.graph_digest, index=catalog.snapshot, observations=16,
              executables=2, business_units=len(rules), required=len(catalog.core)-1,
              public=bundle), sort_keys=True))
