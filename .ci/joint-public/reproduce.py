"""Operator-side public-only reproduction, run inside the reviewed linux/amd64 build image."""
import hashlib
import json
import os
from pathlib import Path
import subprocess

from lightyear_mainframe import legacy_twin as twin
from tools.legacy_twin import reproducible_build as a9

COMMIT = "e2dcf33c294b8517eedcdf7d920c8ec466d8a166"
ROOT = Path("/output")
CI = Path("/ci")
DIGESTS = {
    "prior-reproduction.json": "5877ef45221d4bf46088131c71009290f4d240cc4522d936a7bcfec45be479e4",
    "current-build-receipt.json": "b9390f7a2140f3deb0598fb64f738bc85d5cb2f7a562c08dcf5bdf04f5f7bf22",
    "fault-build-receipt.json": "e2bb7400a41f14f580ec5d3ba89469f28f1560ab86e06667351f4411606f18e3",
    "build-closure.json": "419994ad0d01ccf1be098ee5babfc5f783a73dfdd009fcc8df3a042e4c8efffc",
}


def digest(blob):
    return hashlib.sha256(blob).hexdigest()


def require(ok, name):
    if not ok:
        raise ValueError(name)


def read_ci():
    result = {}
    for name, expected in DIGESTS.items():
        data = (CI / name).read_bytes()
        require(digest(data) == expected, "ci-receipt-" + name)
        result[name] = json.loads(data)
    return result


def compare_posttran(mode, directory, expected):
    actual = twin.verify_build(directory)
    for field in ("driver_sha256", "flags", "cp037_keys", "fault_declaration", "coverage_instrumented"):
        require(actual[field] == expected[field], mode + "-" + field)
    # A9 builds both programs together; the focused CI receipt names only POSTTRAN.
    def five(receipt):
        return {key: value for key, value in receipt["files"].items() if key.startswith("POSTTRAN/bin/")}
    observed = five(actual)
    require(len(observed) == 5 and observed == five(expected), mode + "-binary-set")
    return observed


def compare_focused(ci, archive):
    original = compare_posttran("ordinary", archive / "ascii", ci["current-build-receipt.json"])
    closure = ci["build-closure.json"]
    require(original == closure["binary_sha256"], "build-closure-binaries")
    packages = subprocess.check_output(["dpkg-query", "-W", "-f=${binary:Package}\t${Version}\n"], text=True)
    require(packages.splitlines() == closure["packages"], "package-closure")
    for binary, expected in closure["shared_library_sha256"].items():
        paths = subprocess.check_output(["ldd", str(archive / "ascii" / binary)], text=True)
        libraries = {}
        for line in paths.splitlines():
            for term in line.split():
                if term.startswith("/"):
                    lib = Path(term)
                    libraries[lib.name] = digest(lib.read_bytes())
        require(libraries == expected, "runtime-library-" + Path(binary).name)
    instrumented = ROOT / "engineering-fault-build"
    twin.build(instrumented, jobs={"POSTTRAN"}, fault="554-rewrite-error")
    fault = compare_posttran("instrumented", instrumented, ci["fault-build-receipt.json"])
    return original, fault


def main():
    os.umask(0o077)
    ci = read_ci()
    archive = ROOT / "a9"
    a9.make(archive, "intel-public-operator", "operator-machine", COMMIT, a9.BASE_IMAGE)
    comparison = ROOT / "two-machine-comparison.json"
    report = a9.compare(CI / "prior-reproduction.json", archive / "reproduction.json", comparison)
    require(report["matched"] and report["binary_count"] == 20, "two-machine-scope")
    original, fault = compare_focused(ci, archive)
    receipt = dict(schema="posttran-operator-public-reproduction/1", commit=COMMIT,
                   tree="de3213a69dee288a9c1b8f77fc7bfafd42dffe45", ci_sha256=DIGESTS,
                   a9_comparison_sha256=digest(comparison.read_bytes()), a9_binaries=20,
                   ordinary_posttran=original, separate_engineering_posttran=fault,
                   qualification_credit=False, heldout_access=False)
    with (ROOT / "PUBLIC-REPRODUCTION.json").open("x", encoding="ascii", newline="\n") as f:
        json.dump(receipt, f, sort_keys=True, separators=(",", ":"))
        f.write("\n")
    print("A9 MATCH 20; POSTTRAN ORDINARY 5; ENGINEERING-ONLY 5; PUBLIC REVIEW REQUIRED")


if __name__ == "__main__":
    main()
