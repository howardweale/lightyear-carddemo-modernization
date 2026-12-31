"""Check that a builder accounted for every file in the source it was given.

The builder lists the files it used. Every other file needs a written reason from a
named person who is not the builder. Anything left unexplained makes the check
incomplete, and the judge will not set up a sealed test from an incomplete check.

This proves that no file was overlooked. It does not prove that a file listed as used
was read with care, or that a reason is a good one.
"""

import argparse
from hashlib import sha256
import json
from pathlib import Path

STATEMENT = {"schema", "builder", "used", "left_out"}
REASON = {"sha256", "reason", "approved_by"}


def inventory(folder):
    """List every file in the source folder with its hash; links are refused."""
    folder, result = Path(folder), {}
    for path in sorted(folder.rglob("*")):
        if path.is_symlink():
            raise ValueError("source-link-refused")
        if path.is_file():
            result[path.relative_to(folder).as_posix()] = sha256(path.read_bytes()).hexdigest()
    if not result:
        raise ValueError("source-folder-empty")
    return result


def read(path):
    """Read a JSON file; a repeated key could hide a file, so it is refused."""
    def unique(pairs):
        result = dict(pairs)
        if len(result) != len(pairs):
            raise ValueError("source-json-repeated-key")
        return result

    return json.loads(Path(path).read_bytes(), object_pairs_hook=unique)


def same_person(first, second):
    """Compare two names, ignoring case and spacing."""
    return first.casefold().split() == second.casefold().split()


def validate(statement):
    """Refuse a statement with missing, extra or wrongly typed parts."""
    def text(*values):
        return all(isinstance(value, str) for value in values)

    if (
        not isinstance(statement, dict)
        or set(statement) != STATEMENT
        or statement["schema"] != "source-use-statement/1"
        or not text(statement["builder"]) or not statement["builder"].strip()
        or not isinstance(statement["used"], dict) or not text(*statement["used"].values())
        or not isinstance(statement["left_out"], dict)
        or not all(isinstance(entry, dict) and set(entry) == REASON and text(*entry.values())
                   for entry in statement["left_out"].values())
    ):
        raise ValueError("source-statement-invalid")


def clues(graph, paths):
    """Say what the graph knows about each file: the data it writes and who calls it."""
    names = {node["id"]: node["name"] for node in graph["nodes"]}
    homes = {node["id"]: node.get("properties", {}).get("path") for node in graph["nodes"]}
    found = {path: {"writes": set(), "called_by": set()} for path in paths}
    for edge in graph["edges"]:
        callee = homes.get(edge["target"])
        for origin in {item.get("path") for item in edge.get("evidence", [])}:
            if edge["relation"] == "WRITES" and origin in found:
                found[origin]["writes"].add(names.get(edge["target"], edge["target"]))
            if edge["relation"] == "CALLS" and callee in found and origin != callee:
                found[callee]["called_by"].add(origin)
    return {path: {kind: sorted(values) for kind, values in entry.items()}
            for path, entry in found.items()}


def find_problems(files, statement):
    """Group every file that is not properly accounted for by what is wrong with it."""
    used, left_out = statement["used"], statement["left_out"]
    claims = [*used.items(), *((path, entry["sha256"]) for path, entry in left_out.items())]
    named = {path for path, _ in claims}
    return {
        "unexplained": sorted(set(files) - named),
        "not_in_source": sorted(named - set(files)),
        "different_version": sorted({path for path, value in claims
                                     if path in files and files[path] != value}),
        "listed_twice": sorted(set(used) & set(left_out)),
        "reason_or_name_missing": sorted(
            path for path, entry in left_out.items()
            if not entry["reason"].strip() or not entry["approved_by"].strip()),
        "excused_by_builder": sorted(
            path for path, entry in left_out.items()
            if same_person(entry["approved_by"], statement["builder"])),
    }


def check(files, statement, graph=None):
    """Compare the source files with the builder's statement.

    A graph adds clues about unexplained files and lists those that write data first.
    It never explains a file, so an incomplete graph cannot hide one.
    """
    validate(statement)
    problems = find_problems(files, statement)
    result = {
        "schema": "source-check/1",
        "status": "incomplete" if any(problems.values()) else "complete",
        "builder": statement["builder"],
        "source": files,
        "used": len(statement["used"]),
        "left_out": [
            {"path": path, "reason": entry["reason"], "approved_by": entry["approved_by"]}
            for path, entry in sorted(statement["left_out"].items())
        ],
    }
    if graph is not None and problems["unexplained"]:
        known = clues(graph, problems["unexplained"])
        problems["unexplained"].sort(key=lambda path: (not known[path]["writes"], path))
        result["clues"] = known
    result["problems"] = {kind: paths for kind, paths in problems.items() if paths}
    return result


def check_paths(source, statement, graph=None):
    """Run the check on a source folder, a statement file and an optional graph file."""
    result = check(inventory(source), read(statement), read(graph) if graph else None)
    return {**result, "statement_sha256": sha256(Path(statement).read_bytes()).hexdigest()}


def require_complete(config):
    """Return a task's settings with its finished source check, or refuse the task.

    Practice tasks on public fixtures may skip it. A task that names one must pass it.
    """
    if config.get("source_check") is None:
        if config.get("fixture") is True:
            return config
        raise ValueError("source-check-required")
    result = check_paths(**config["source_check"])
    if result["status"] != "complete":
        raise ValueError("source-check-incomplete")
    return {**config, "source_check": result}


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--statement", type=Path, required=True)
    parser.add_argument("--graph", type=Path)
    args = parser.parse_args(argv)
    result = check_paths(args.source, args.statement, args.graph)
    shown = {key: value for key, value in result.items() if key != "source"}
    print(json.dumps({**shown, "files": len(result["source"])}, indent=2, sort_keys=True))
    return 0 if result["status"] == "complete" else 1


if __name__ == "__main__":
    raise SystemExit(main())
