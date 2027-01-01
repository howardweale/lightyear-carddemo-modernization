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
import os
from pathlib import Path
import stat
import unicodedata

from lightyear_common.canonical_json import canonical_digest

STATEMENT = {"schema", "builder", "used", "left_out"}
REASON = {"sha256", "reason", "approved_by"}
# The two public INTCALC runs in tests/mainframe/fixtures/arrival-rehearsal, each by the
# fingerprint of its files. Only a practice task on exactly these may skip the check.
PRACTICE = {
    "dc79f55d31f6364bd9621255b3dbb2f8adc82f21607c851b74f5ef9374ff451a",
    "b396457d7942d822924c907155f4a0f15a91e95c9fa2a76204e71d7227ea128a",
}
BLANK_LETTERS = "\u115f\u1160"  # Unicode calls these letters, but they show nothing.
# Characters that reorder the text around them, so a name could be shown as another one.
REORDERING = {"LRE", "RLE", "LRO", "RLO", "PDF", "LRI", "RLI", "FSI", "PDI"}
JSON_LIMIT = 32 * 1024 * 1024
NAME_LIMIT, REASON_LIMIT = 200, 2000


def is_link(path):
    """Say whether a path is a link, or on Windows a junction, which counts as a folder."""
    return path.is_symlink() or getattr(path, "is_junction", bool)()


def list_files(folder, kind):
    """List every file under a folder with its hash, or stop with a short reason.

    A link, a special file or anything that can't be read stops it. Skipping one would
    hide it from everything that relies on the list.
    """
    folder, result = Path(folder), {}
    pending = [folder]
    try:
        if is_link(folder):
            raise ValueError(kind + "-link-refused")
        while pending:
            for path in pending.pop().iterdir():
                mode = path.lstat().st_mode
                if is_link(path):
                    raise ValueError(kind + "-link-refused")
                if stat.S_ISDIR(mode):
                    pending.append(path)
                elif stat.S_ISREG(mode):
                    name = path.relative_to(folder).as_posix()
                    result[name] = sha256(path.read_bytes()).hexdigest()
                else:
                    raise ValueError(kind + "-special-file-refused")
    except OSError as error:
        raise ValueError(kind + "-unreadable") from error
    return dict(sorted(result.items()))


def inventory(folder):
    """List every file in the source folder with its hash; an empty folder is refused."""
    result = list_files(folder, "source")
    if not result:
        raise ValueError("source-folder-empty")
    return result


def files_sha256(files):
    """Give one hash for a whole list of files."""
    return canonical_digest(files)


def is_practice(test_files):
    """Say whether a task's test data is only the public practice runs, unchanged."""
    runs = {}
    for path, value in test_files.items():
        run, _, name = path.partition("/")
        runs.setdefault(run, {})[name] = value
    return bool(runs) and all(files_sha256(files) in PRACTICE for files in runs.values())


def read(path):
    """Read a JSON file and the hash of the same bytes.

    A repeated key could hide a file, so it is refused. So is anything but a plain file
    of a reasonable size, because the builder writes the statement. The opened file is
    the one that is checked, and opening never waits.
    """
    def unique(pairs):
        result = dict(pairs)
        if len(result) != len(pairs):
            raise ValueError("source-json-repeated-key")
        return result

    if is_link(Path(path)):
        raise ValueError("source-json-not-a-file")
    flags = os.O_RDONLY
    for name in ("O_BINARY", "O_NOFOLLOW", "O_NONBLOCK"):
        flags |= getattr(os, name, 0)
    try:
        opened = os.open(path, flags)
    except OSError as error:
        raise ValueError("source-json-unreadable") from error
    if not stat.S_ISREG(os.fstat(opened).st_mode):
        os.close(opened)
        raise ValueError("source-json-not-a-file")
    with os.fdopen(opened, "rb") as stream:
        raw = stream.read(JSON_LIMIT + 1)
    if len(raw) > JSON_LIMIT:
        raise ValueError("source-json-too-large")
    return json.loads(raw, object_pairs_hook=unique), sha256(raw).hexdigest()


def letters(text):
    """Keep only the letters and digits a reader would see, without case or accents.

    Text that reorders itself on screen counts as having none.
    """
    if any(unicodedata.bidirectional(char) in REORDERING for char in text):
        return ""
    plain = unicodedata.normalize("NFKD", text).casefold()
    return "".join(char for char in plain if char.isalnum() and char not in BLANK_LETTERS)


def validate(statement):
    """Refuse a statement with missing, extra or wrongly typed parts."""
    def text(*values, limit=REASON_LIMIT):
        return all(isinstance(value, str) and len(value) <= limit for value in values)

    if (
        not isinstance(statement, dict)
        or set(statement) != STATEMENT
        or statement["schema"] != "source-use-statement/1"
        or not text(statement["builder"], limit=NAME_LIMIT) or not letters(statement["builder"])
        or not isinstance(statement["used"], dict) or not text(*statement["used"].values())
        or not isinstance(statement["left_out"], dict)
        or not all(isinstance(entry, dict) and set(entry) == REASON and text(*entry.values())
                   and text(entry["approved_by"], limit=NAME_LIMIT)
                   for entry in statement["left_out"].values())
    ):
        raise ValueError("source-statement-invalid")


def clues(graph, paths):
    """Say what the graph knows about each file: the data it writes and who calls it.

    `in_graph` is false for a file the graph has no entry for. Its empty lists then mean
    that nothing is known, not that nobody calls it.
    """
    names = {node["id"]: node["name"] for node in graph["nodes"]}
    # Some graphs give a program's file as a property and others only as evidence.
    homes = {node["id"]: node.get("properties", {}).get("path")
             or next((item.get("path") for item in node.get("evidence", [])), None)
             for node in graph["nodes"]}
    found = {path: {"writes": set(), "called_by": set()} for path in paths}
    for edge in graph["edges"]:
        callee = homes.get(edge["target"])
        for origin in {item.get("path") for item in edge.get("evidence", [])}:
            if edge["relation"] == "WRITES" and origin in found:
                found[origin]["writes"].add(names.get(edge["target"], edge["target"]))
            if edge["relation"] == "CALLS" and callee in found and origin != callee:
                found[callee]["called_by"].add(origin)
    known = set(homes.values())
    return {path: {"in_graph": path in known,
                   **{kind: sorted(values) for kind, values in entry.items()}}
            for path, entry in found.items()}


def find_problems(files, statement):
    """Group every file that is not properly accounted for by what is wrong with it."""
    used, left_out = statement["used"], statement["left_out"]
    claims = [*used.items(), *((path, entry["sha256"]) for path, entry in left_out.items())]
    named = {path for path, _ in claims}
    builder = letters(statement["builder"])
    return {
        "unexplained": sorted(set(files) - named),
        "not_in_source": sorted(named - set(files)),
        "different_version": sorted({path for path, value in claims
                                     if path in files and files[path] != value}),
        "listed_twice": sorted(set(used) & set(left_out)),
        "reason_or_name_missing": sorted(
            path for path, entry in left_out.items()
            if not letters(entry["reason"]) or not letters(entry["approved_by"])),
        "excused_by_builder": sorted(
            path for path, entry in left_out.items()
            if letters(entry["approved_by"]) == builder),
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
        "source_sha256": files_sha256(files),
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
    claims, claims_sha256 = read(statement)
    result = check(inventory(source), claims, read(graph)[0] if graph else None)
    return {**result, "statement_sha256": claims_sha256}


def require_complete(config, test_files):
    """Return a task's settings with its finished source check, or refuse the task.

    A practice task may skip it only when its test data is exactly the public practice
    runs. A task that names a source check must pass it, on the source that was approved.
    """
    if config.get("source_check") is None:
        if config.get("fixture") is True and is_practice(test_files):
            return config
        raise ValueError("source-check-required")
    settings = dict(config["source_check"])
    approved = settings.pop("approved_sha256", None)
    result = check_paths(**settings)
    if result["source_sha256"] != approved:
        raise ValueError("source-not-the-approved-one")
    if result["status"] != "complete":
        raise ValueError("source-check-incomplete")
    return {**config, "source_check": result}


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--statement", type=Path,
                        help="leave out to print only the fingerprint of the source")
    parser.add_argument("--graph", type=Path)
    args = parser.parse_args(argv)
    if args.statement is None:
        files = inventory(args.source)
        print(json.dumps({"files": len(files), "source_sha256": files_sha256(files)}, indent=2))
        return 0
    result = check_paths(args.source, args.statement, args.graph)
    shown = {key: value for key, value in result.items() if key != "source"}
    print(json.dumps({**shown, "files": len(result["source"])}, indent=2, sort_keys=True))
    return 0 if result["status"] == "complete" else 1


if __name__ == "__main__":
    raise SystemExit(main())
