"""Build the standalone judge package from one exact commit.

The package holds the judge and what it needs to run, and none of the code that
writes programs. It is read from Git, not the working folder, so the same commit
always gives the same bytes. The build stops if the judge could reach a project
module that is neither packed nor listed here as left out.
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
from lightyear_judge.portable import archive  # noqa: E402

JUDGE = "src/lightyear_judge/"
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


def choose(entries):
    """Pick the packed files, and stop if a named file has moved or is not a plain file."""
    missing = [name for name in (*NAMED, *LEFT_OUT) if name not in entries]
    if missing:
        raise ValueError("The package list is out of date: " + ", ".join(missing))
    chosen = {
        name: entry for name, entry in entries.items()
        if name in NAMED
        or name.startswith("spec/mainframe/")
        or name.endswith(".py") and name not in LEFT_OUT
        and name.startswith((JUDGE, "src/lightyear_mainframe/"))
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
    """Yield every name one file imports, including imports inside functions."""
    package = path.removeprefix("src/").split("/")[:-1]
    for node in ast.walk(ast.parse(source, path)):
        if isinstance(node, ast.Import):
            yield from (alias.name for alias in node.names)
        elif isinstance(node, ast.ImportFrom):
            base = package[:len(package) - node.level + 1] if node.level else []
            base = ".".join([*base, *filter(None, [node.module])])
            yield base
            yield from (base + "." + alias.name for alias in node.names)


def unmet(files, known):
    """List each (importer, import) the judge can reach that the package lacks."""
    sources = {module(path): path for path in files if path.endswith(".py")}
    pending = [name for name in sources if name.split(".")[0] == "lightyear_judge"]
    seen, result = set(pending), set()
    while pending:
        name = pending.pop()
        for target in imports(sources[name], files[sources[name]]):
            top = target.split(".")[0]
            if target in sources:
                if target not in seen:
                    seen.add(target)
                    pending.append(target)
            elif target in known:
                result.add((name, target))
            elif top not in known and top not in sys.stdlib_module_names:
                result.add((name, top))
    return result


def check_imports(files, known):
    """Stop on an import nobody listed, and on a listed one that no longer exists."""
    found = {pair for pair in unmet(files, known) if pair[1] != "cryptography"}
    if found != set(ABSENT):
        raise ValueError("Unlisted imports: %s; listed but gone: %s" % (
            sorted(found - set(ABSENT)), sorted(set(ABSENT) - found)))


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
    return archive(files)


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
