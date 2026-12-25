"""Separate actual delivery, structural evidence, masked review and execution."""
from copy import deepcopy
import json
from pathlib import Path

from packets import digest, require

HERE = Path(__file__).resolve().parent
TRUTH = "11152dca9e5079b3f999a1fb369e33ddb35ebaccd43f47c048f0b400ce9f1bfb"


def replay(broker, history):
    files = broker.verify(history["arm"], history["commands"], history["receipt"])
    return delivery(files, history)


def delivery(files, history):
    require(files.keys() == history["delivered"].keys(), "unauthorized delivery")
    require({k: digest(v) for k, v in files.items()} == history["delivered"], "packet digest")
    return files


def span(pair, end):
    return (type(pair) is list and len(pair) == 2 and all(type(i) is int for i in pair)
            and 1 <= pair[0] <= pair[1] <= end)


def label(s):
    return isinstance(s, str) and bool(s.strip())


def link_ok(link, lines, height=None):
    return (set(link) == ({"rule", "java"} if height is None else {"source", "java", "rule"})
            and label(link["rule"]) and span(link["java"], lines)
            and (height is None or span(link["source"], height)))


def confirmed(public, links, rejected):
    hits, supported = set(), set()
    for v in public:
        name, line = v["anchor"]
        if any(a <= line <= b for a, b in links.get(Path(name).stem, [])):
            hits.add(v["id"])
            if v["id"] not in rejected and supported.issuperset(v["prefix"]):
                supported.add(v["id"])
    return hits, supported


def assess(truth, public, files, java, claims, reviewed, verdict):
    required = truth["required"]
    sources = {Path(n).stem: raw for n, raw in files.items() if n.startswith("N")}
    units = claims["units"]
    lines = len(java.splitlines())
    assert set(claims) == {"units", "port", "gaps", "assumptions"}
    gaps = claims["gaps"] + claims["assumptions"]
    missed = sorted(required.keys() - sources.keys())
    callees = {k for unit in required.values() for k in unit["calls"]}
    indirect = {r["target"] for r in truth["routes"]}
    invalid = set(units) - sources.keys()
    if not claims["port"] or not all(link_ok(x, lines) for x in claims["port"]):
        invalid.add("port")
    if any(set(g) != {"id", "missing", "condition", "consequence"} or
           not all(map(label, g.values())) for g in gaps):
        invalid.add("declarations")
    links = {}
    targets = {"reads": set(), "writes": set(), "calls": set()}
    missing = {k: [] for k in targets}
    extra = {k: [] for k in targets}
    for k, spec in required.items():
        claim = units.get(k, {})
        if set(claim) != {"reads", "writes", "calls", "links"}:
            invalid.add(k)
        for key in targets:
            found = claim.get(key, []) if k in sources else []
            if found != sorted(set(found)):
                invalid.add(k)
            want = set(spec[key])
            targets[key].update((k, field) for field in want)
            missing[key].extend(k + "/" + field for field in sorted(want - set(found)))
            extra[key].extend(k + "/" + field for field in sorted(set(found) - want))
        ranges = claim.get("links", [])
        size = len(sources.get(k, b"").splitlines())
        if not ranges or not all(link_ok(r, lines, size) for r in ranges):
            invalid.add(k)
        else:
            links[k] = [r["source"] for r in ranges]
    assert [len(t) for t in targets.values()] == [201, 73, 29]
    # The independent verdict covers these exact claims, not arbitrary prose
    # attached to another rule. In-bounds coordinates alone cannot confer proof.
    unsupported = [k for k in required if units.get(k, {}).get("links") !=
                   reviewed["units"].get(k, {}).get("links")] + verdict["unsupported"]
    hits, supported = confirmed(public, links, verdict["observations"])
    ids = {v["id"] for v in public}
    writers = sorted(set(missing["writes"]) | set(verdict["writers"]))
    dependencies = sorted((callees | indirect).intersection(missed))
    undeclared = [k for k in dependencies if not any(k in g["id"] or k in g["missing"] for g in gaps)]
    ok = (not any([missed, invalid, writers, unsupported, verdict["open"]])
          and not any(missing.values()) and not any(extra.values()) and supported == ids
          and claims == reviewed and verdict["complete"] and verdict["safe"])
    return dict(clear=ok, retrieved=len(required)-len(missed), omitted=missed,
                missing_calls=sorted(callees.intersection(missed)),
                missing_routes=sorted(indirect.intersection(missed)), undeclared=undeclared,
                excluded=len(sources.keys()-required.keys()), linked=len(links),
                invalid=sorted(invalid), missing=missing, extra=extra, writers=writers,
                unsupported=unsupported, site_hits=len(hits), confirmed=len(supported),
                unlinked=sorted(ids-supported), gaps=len(claims["gaps"]),
                assumptions=len(claims["assumptions"]), outstanding=verdict["open"],
                static_clear=verdict["complete"])


def controls(broker, history, truth, public, files, java, reviewed, verdict):
    check = lambda f, c: assess(truth, public, f, java, c, reviewed, verdict)
    assert check(files, reviewed)["clear"] and replay(broker, history) == files
    for code in ("packet digest", "unauthorized delivery", "receipt drift"):
        bad = deepcopy(history)
        altered = files.copy()
        if code == "packet digest":
            key = "N61638.cob"
            altered[key] = b"!" + files[key][1:]
        elif code == "unauthorized delivery":
            altered["N83524.ctl"] = broker.sources["N83524.ctl"]
        else:
            bad["receipt"]["attempts"][0]["total"] += 1
        try:
            if code == "receipt drift":
                replay(broker, bad)
            else:
                delivery(altered, bad)
        except ValueError as exc:
            assert str(exc) == code
        else:
            raise AssertionError(code)
    corrupt = deepcopy(reviewed)
    corrupt["units"]["N61638"]["writes"].remove("cc-free")
    result = check(files, corrupt)
    assert not result["clear"] and result["writers"] == ["N61638/cc-free"]
    corrupt = deepcopy(reviewed)
    corrupt["units"]["N61638"]["links"][0]["rule"] = "Credit the merchant for a new hold."
    result = check(files, corrupt)
    assert not result["clear"] and result["unsupported"] == ["N61638"]
    reduced = files.copy()
    del reduced["N61638.cob"]
    for other in (False, True):
        if other:
            reduced["N01578.cob"] = broker.sources["N01578.cob"]
        result = check(reduced, reviewed)
        assert not result["clear"] and result["undeclared"] == ["N61638"]
    corrupt = deepcopy(reviewed)
    entry = corrupt["units"]["N24651"]
    entry["links"] = [x for x in entry["links"] if not x["source"][0] <= 19 <= x["source"][1]]
    result = check(files, corrupt)
    assert not result["clear"] and result["unlinked"] == ["V20"] and result["site_hits"] == 19
    return dict(replay=3, structural=5)


def cohort(broker, public):
    raw = (HERE / "reference.json").read_bytes()
    assert digest(raw) == TRUTH
    truth = json.loads(raw)
    assert len(truth["required"]) == 34 and len(truth["layout"]) == 43
    assert len(truth["routes"]) == 5 and len(truth["excluded"]) == 26
    roster = json.loads((HERE / "cohort.json").read_bytes())
    assert sorted(roster) == [f"R{i:02}" for i in range(1, 13)]
    assert len({x["java"] for x in roster.values()}) == 12
    outcomes, methods = {}, []
    for node, row in sorted(roster.items()):
        assert row["review"]["safe"] is True
        def load(name, key):
            data = (HERE / node / name).read_bytes()
            assert digest(data) == row[key] and data.isascii()
            return data
        java = load("Candidate.java", "java")
        evidence = load("evidence.json", "evidence")
        history = json.loads(load("delivery.json", "delivery"))
        files = replay(broker, history)
        methods.append(history["arm"])
        claims = json.loads(evidence)
        result = assess(truth, public, files, java, claims, json.loads(evidence), row["review"])
        outcomes[node] = dict(result, requests=len(history["receipt"]["attempts"]),
                              size=sum(map(len, files.values())))
        if node == "R01":
            checks = controls(broker, history, truth, public, files, java, claims, row["review"])
    assert sorted(methods) == list("AAABBBCCCDDD")
    return outcomes, checks
