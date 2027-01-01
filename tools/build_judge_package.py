"""Build the standalone judge package from one exact commit.

The package holds the judge and only the project code it uses. Everything is read from
Git, and the build stops unless this script is the one in the chosen commit, so the
same commit always gives the same bytes. It also stops if the judge could reach a
project module that is neither packed nor listed here as left out.
"""

import argparse
import ast
from hashlib import sha256
import json
from pathlib import Path
import subprocess
import sys
import tomllib

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "src"))
from lightyear_judge import portable  # noqa: E402

JUDGE = "src/lightyear_judge/"
# The judge starts here. Everything packed must be reachable from these.
STARTS = ("lightyear_judge", "lightyear_judge.cli", "lightyear_judge.worker")
# The project code this build runs, so it must match the chosen commit too.
BUILDERS = {
    "tools/build_judge_package.py": Path(__file__),
    "src/lightyear_judge/__init__.py": Path(portable.__file__).with_name("__init__.py"),
    "src/lightyear_judge/portable.py": Path(portable.__file__),
}
# Graph context and settlement review are separate tools; new judge files are packed.
LEFT_OUT = tuple(JUDGE + name + ".py" for name in (
    "graph_cli", "graph_projection", "portable",
    "settlement", "settlement_archive", "settlement_io", "settlement_report",
))
NAMED = (
    *("src/lightyear_control_tower/" + name + ".py" for name in (
        "__init__", "carddemo_policy", "decisions", "fileio", "kinds",
        "requests", "status_export", "verification", "verify_status",
    )),
    *("src/lightyear_toolkit/" + name + ".py" for name in (
        "__init__", "graph_approval", "workspace",
    )),
    # The rest of the mainframe package makes altered programs for testing. The judge
    # never uses it.
    *("src/lightyear_mainframe/" + name + ".py" for name in (
        "__init__", "records", "source", "zos_bindings", "zos_bridge",
        "zos_compare", "zos_evidence", "zos_intake", "zos_logs",
    )),
    *("src/lightyear_common/" + name + ".py" for name in ("__init__", "io", "trust")),
    "src/lightyear_common/canonical_json.py",
    *("src/carddemo_oracle/" + name + ".py" for name in ("__init__", "compare", "records")),
    "THIRD_PARTY_NOTICES.md",
    "LICENSES/Apache-2.0.txt",
    "LICENSES/AWS-CardDemo-NOTICE.txt",
)
# Imports the judge can name but does not need to grade a program, with the reason.
ABSENT = {
    ("lightyear_judge.cli", "lightyear_judge.graph_cli"): "graph commands",
    ("lightyear_judge.cli", "lightyear_business_rules.cli"): "business-rule commands",
    ("lightyear_control_tower.decisions", "lightyear_workflow.cloudbank_extensions"):
        "CloudBank decisions",
    ("lightyear_control_tower.decisions", "jwt"): "Control Tower sign-in",
    ("lightyear_control_tower.verification", "lightyear_control_tower.proposals"):
        "decisions that need an independent proposer",
    ("lightyear_control_tower.verification", "lightyear_control_tower.factory_policy"):
        "factory decisions",
    ("lightyear_toolkit.workspace", "lightyear_control_tower.catalogue"):
        "the agent toolkit's lane lookup",
}
# Ways to load or run code by name, which an import statement would not show.
LOADERS = {
    "__import__", "import_module", "module_from_spec", "exec_module", "load_module",
    "resolve_name", "run_module", "run_path", "spec_from_file_location", "exec", "eval",
}
LOADER_MODULES = {
    "code", "codeop", "importlib", "marshal", "pickle", "pkgutil", "pydoc", "runpy",
    "shelve", "zipimport",
}
# The one import of a loader that is allowed: it only asks whether a part is present.
MAY_ASK = ("src/lightyear_judge/cli.py", "from importlib.util import find_spec")
README = """# Lightyear judge

The judge runs a Java program on private test data in a locked-down space, compares
the results with the recorded mainframe results, and signs what it found. This
package grades one program: the CardDemo interest calculation (INTCALC).

It needs Linux, Python 3.11 or later, Java 17 or later and bubblewrap. As an
administrator, unpack it in a folder that only root can change, then run:

    sha256sum --check --strict SHA256SUMS
    python3 -m venv /opt/lightyear-judge-venv
    /opt/lightyear-judge-venv/bin/pip install -e .

Keep the unpacked folder: the judge runs from it. `PACKAGE.json` names the exact
source commit and what was left out.

The third-party notices cover the CardDemo material only. No licence is granted for
Lightyear's own code.
"""


def git(root, *args, stdin=None):
    """Run one Git command and return its raw output."""
    return subprocess.run(["git", "-C", str(root), *args], input=stdin,
                          stdout=subprocess.PIPE, check=True).stdout


def tracked(root, commit):
    """Map every path in one commit to its file mode and object id."""
    result = {}
    for row in git(root, "ls-tree", "-r", "-z", "--full-tree", commit).split(b"\0"):
        if row:
            meta, name = row.split(b"\t", 1)
            mode, _, blob = meta.decode("ascii").split()
            result[name.decode("utf-8")] = (mode, blob)
    return result


def contents(root, entries):
    """Read the committed bytes of each entry, whatever the working folder holds."""
    names = sorted(entries)
    wanted = "".join(entries[name][1] + "\n" for name in names).encode("ascii")
    raw = git(root, "cat-file", "--batch", stdin=wanted)
    files, position = {}, 0
    for name in names:
        start = raw.index(b"\n", position) + 1
        blob, kind, size = raw[position:start].decode("ascii").split()
        if (blob, kind) != (entries[name][1], "blob"):
            raise ValueError("Git returned a different object for " + name)
        position = start + int(size) + 1
        files[name] = raw[start:position - 1]
    return files


def check_builders(root, entries):
    """Stop unless the project code this build runs is the code in the commit."""
    for name, path in BUILDERS.items():
        ours = path.read_bytes().replace(b"\r\n", b"\n")
        if name not in entries or contents(root, {name: entries[name]})[name] != ours:
            raise ValueError("Check out the commit you want to pack: it has a different " + name)


def choose(entries):
    """Pick the packed files, and stop if a named file has moved or is not a plain file."""
    missing = [name for name in (*NAMED, *LEFT_OUT) if name not in entries]
    if missing:
        raise ValueError("The package list is out of date: " + ", ".join(missing))
    chosen = {
        name: entry for name, entry in entries.items()
        if name in NAMED
        or name.startswith("spec/mainframe/")
        or name.startswith(JUDGE) and name.endswith(".py") and name not in LEFT_OUT
    }
    odd = [name for name, (mode, _) in chosen.items() if mode not in {"100644", "100755"}]
    if odd:
        raise ValueError("Only plain files can be packed: " + ", ".join(odd))
    return chosen


def module(path):
    """Turn a source path into the name Python imports it by."""
    parts = path.removeprefix("src/").removesuffix(".py").split("/")
    return ".".join(parts[:-1] if parts[-1] == "__init__" else parts)


def imports(path, source):
    """Yield every name one file imports, and whether it has to be a module.

    `from a import b` may name a value in a, so only a has to be one. Imports inside
    functions count, and so does loading code by a fixed name. Any other use of a loader
    stops the build, because nobody could tell from the file what it brings in.
    """
    package = path.removeprefix("src/").split("/")[:-1]
    nodes, plain = list(ast.walk(ast.parse(source, path))), set()
    for node in nodes:
        if (isinstance(node, ast.Call) and used_name(node.func) in {"__import__", "import_module"}
                and len(node.args) == 1 and not node.keywords
                and isinstance(node.args[0], ast.Constant) and isinstance(node.args[0].value, str)
                and not node.args[0].value.startswith(".")):
            plain.add(id(node.func))
            yield node.args[0].value, True
    for node in nodes:
        if used_name(node) in LOADERS and id(node) not in plain or (
                isinstance(node, ast.alias) and node.asname
                and node.name.split(".")[-1] in LOADERS):
            raise ValueError("Can't tell what %s loads" % path)
        if isinstance(node, ast.Import):
            yield from ((alias.name, True) for alias in node.names)
        elif isinstance(node, ast.ImportFrom) and (path, ast.unparse(node)) != MAY_ASK:
            base = package[:len(package) - node.level + 1] if node.level else []
            base = ".".join([*base, *filter(None, [node.module])])
            yield base, True
            yield from ((base + "." + alias.name, False) for alias in node.names)


def used_name(node):
    """Return the last part of a name such as `importlib.import_module`, if it is one."""
    return node.id if isinstance(node, ast.Name) else getattr(node, "attr", None)


def follow(files, known):
    """Follow the judge's imports: the modules it can reach, and what the package lacks.

    Importing a.b also runs the start-up file of a, so that is followed as well.
    """
    sources = {module(path): path for path in files if path.endswith(".py")}
    pending = [name for name in STARTS if name in sources]
    seen, result = set(pending), set()
    while pending:
        name = pending.pop()
        path = sources[name]
        for target, certain in imports(path, files[path]):
            parts = target.split(".")
            top = parts[0]
            if top in LOADER_MODULES:
                raise ValueError("%s imports a loader: %s" % (path, target))
            chain = {".".join(parts[:count + 1]) for count in range(len(parts))}
            new = (chain & set(sources)) - seen
            seen |= new
            pending.extend(new)
            if target in sources:
                result |= {(name, parent) for parent in (chain & known) - set(sources)}
            elif target in known or certain and top in known:
                result.add((name, target))
            elif top not in known and top not in sys.stdlib_module_names:
                result.add((name, top))
    return seen, result


def check_imports(files, known):
    """Stop on an unlisted import, a listed one that is gone, or a file never used."""
    seen, missing = follow(files, known)
    found = {pair for pair in missing if pair[1] != "cryptography"}
    if found != set(ABSENT):
        raise ValueError("Unlisted imports: %s; listed but gone: %s" % (
            sorted(found - set(ABSENT)), sorted(set(ABSENT) - found)))
    spare = {module(path) for path in files if path.endswith(".py")} - seen
    if spare:
        raise ValueError("The judge never uses: " + ", ".join(sorted(spare)))


def project(settings):
    """Write the package's own install settings from the repository's."""
    version = settings["project"]["version"]
    needs = [item for item in settings["project"]["optional-dependencies"]["verify"]
             if item.startswith("cryptography")]
    return version, f"""[build-system]
requires = ["setuptools>=68"]
build-backend = "setuptools.build_meta"

[project]
name = "lightyear-judge"
version = {json.dumps(version)}
description = "Runs a rewritten program on private test data and signs the result"
requires-python = {json.dumps(settings["project"]["requires-python"])}
dependencies = {json.dumps(needs)}

[project.scripts]
lightyear-judge = "lightyear_judge.cli:main"
lightyear-verify = "lightyear_judge.cli:main"

[tool.setuptools.packages.find]
where = ["src"]
"""


def build(root=ROOT, commit="HEAD"):
    """Return the package bytes for one commit."""
    commit = git(root, "rev-parse", "--verify", "--end-of-options",
                 commit + "^{commit}").decode("ascii").strip()
    entries = tracked(root, commit)
    check_builders(root, entries)
    files = contents(root, choose(entries))
    if any(b"\r" in raw for name, raw in files.items() if name.endswith(".py")):
        raise ValueError("Python source must use LF line endings")
    check_imports(files, {module(name) for name in entries
                          if name.startswith("src/") and name.endswith(".py")})
    settings = contents(root, {"pyproject.toml": entries["pyproject.toml"]})["pyproject.toml"]
    version, text = project(tomllib.loads(settings.decode("utf-8")))
    record = {
        "schema": "lightyear-judge-package/1",
        "source_commit": commit,
        "version": version,
        "left_out": sorted(set(ABSENT.values())),
    }
    files["pyproject.toml"] = text.encode("utf-8")
    files["README.md"] = README.encode("utf-8")
    files["PACKAGE.json"] = (json.dumps(record, indent=2, sort_keys=True) + "\n").encode("utf-8")
    return portable.archive(files)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", type=Path)
    parser.add_argument("--commit", default="HEAD")
    args = parser.parse_args()
    payload = build(commit=args.commit)
    with args.destination.open("xb") as output:
        output.write(payload)
    print(sha256(payload).hexdigest())


if __name__ == "__main__":
    main()
