"""Calibration of reference validation, kept outside the package selector."""
from lightyear_knowledge_graph.model import graph_hash
from packets import digest, require
from prism import select

ENTRIES = ("N46183", "N82517")


def package(files, layout):
    graph, selected, paths = select(files, layout, "PAYOUT", ENTRIES)
    require(graph["content_sha256"] == graph_hash(graph), "graph identity")
    sources = {**files, "cc.cpy": layout}
    require(graph["sources"] == [
        dict(id=k, path=k, sha256=digest(v)) for k, v in sorted(sources.items())], "provenance")
    require(selected == sorted(set(selected)) == sorted(paths) and all(paths.values()), "paths")
    for edge in graph["edges"]:
        require(edge["evidence"], "unsourced edge")
        for loc in edge["evidence"]:
            require(loc["path"] == loc["source_id"] == edge["source"] and
                    1 <= loc["line_start"] <= loc["line_end"] <= len(sources[loc["path"]].splitlines()),
                    "invalid evidence span")
    return graph, selected, paths


def check_contract(graph):
    # Public, manually reviewed examples of dispatch and posting. No inference
    # about overall selection completeness is made from these controls.
    edges = graph["edges"]
    routes = {(e["properties"]["key"], e["target"]) for e in edges
              if e["source"] == "N13862.csv" and e["relation"] == "MAPS_TO"}
    fallback = [e["target"] for e in edges
                if e["source"] == "N74026.ctl" and e["relation"] == "DEFAULTS_TO"]
    require(routes == {("A", "N27619.sql"), ("B", "N89305.sql")} and
            fallback == ["N27619.sql"], "wrong binding")
    paid = {e["target"] for e in edges if e["relation"] == "WRITES" and e["source"] == "N47836.cob"}
    require(paid == {"cc-held", "cc-pool", "cc-paid", "cc-state", "cc-writer", "cc-status"},
            "wrong writer")


def reference_controls(files, layout, original):
    twin = package(dict(reversed(list(files.items()))), layout)
    require(original == twin, "non-deterministic selector")
    check_contract(twin[0])
    seeds = [
        ("missing target", "N46183.cob", b'"N94785"', b'"N00000"', "Unresolved unit"),
        ("indirect target", "N13862.csv", b"B,banded", b"B,unbound", "Unbound route"),
        ("invalid write", "N47836.cob", b"to cc-paid", b"to cc-unknown", "Unknown elementary field"),
        ("wrong route", "N13862.csv", b"B,banded", b"B,level", "wrong binding"),
        ("wrong writer", "N47836.cob", b"to cc-paid", b"to cc-free", "wrong writer"),
    ]
    checked = {}
    for name, file, before, after, expected in seeds:
        require(files[file].count(before) == 1, "ambiguous control")
        changed = {**files, file: files[file].replace(before, after)}
        try:
            check_contract(package(changed, layout)[0])
        except ValueError as error:
            require(str(error).endswith(expected), "unexpected stage " + name)
            checked[name] = expected
        else:
            raise AssertionError("accepted " + name)
    return checked
