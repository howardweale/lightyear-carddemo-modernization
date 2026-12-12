"""Stage CLI. Incomplete milestones are never presented as confirmed builds."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import sys
import uuid

from .model import ModelError, build_model, source_files, write_json
from .targets import build_targets
from .claims import build_claims
from .coverage import catalog_coverage
from .kit import load_kit
from .package import assemble, qualified_runs
from .probes import build_probes
from .run import Harness, POSTGRES, TOOLCHAIN


def read_json(path):
    return json.loads(Path(path).read_bytes())


def build(args):
    out = Path(args.out).resolve()
    if out.exists() and any(out.iterdir()):
        raise ModelError("output-directory-must-be-empty")
    kit = load_kit(args.kit)
    profile = json.loads(kit["REFERENCE-BUILD-PROFILE.json"])
    if sha256(Path(args.source).read_bytes()).hexdigest() != profile["source_archive_sha256"]:
        raise ModelError("source-archive-profile-pin-mismatch")
    files = source_files(args.source)
    audit = Path.cwd() / "work" / ("spectrum-gen-" + uuid.uuid4().hex)
    acquisition = Harness(audit / "acquisition", files, kit, {"programs": []})
    files = acquisition.acquire_copybooks()
    model = build_model(files, kit)
    write_json(out / "model.json", model)
    targets = build_targets(read_json(out / "model.json"))
    write_json(out / "targets.json", targets)
    probes = build_probes(read_json(out / "model.json"), read_json(out / "targets.json"), kit, args.seed)
    write_json(out / "probes.json", probes)
    harness = Harness(audit / "runtime", files, kit, read_json(out / "model.json"))
    raw = harness.run(read_json(out / "probes.json"))
    write_json(audit / "raw-runs.json", raw)
    write_json(audit / "cleanup.json", {"containers_removed": acquisition.removed + harness.removed})
    runs = qualified_runs(raw, audit / "runtime")
    write_json(out / "runs.json", runs)
    claims = build_claims(files, model, targets, probes, read_json(out / "runs.json"), audit / "runtime")
    write_json(out / "claims.json", claims)
    # Each stage consumes its predecessor's serialized artifact. The package
    # repeats admission verification before copying qualified evidence.
    result = assemble(out, files, read_json(out / "model.json"), read_json(out / "targets.json"),
                      read_json(out / "probes.json"), read_json(out / "runs.json"), audit / "runtime")
    print(json.dumps({"output": str(out), "audit": str(audit), **{k: v for k, v in result.items() if k != "hashes"}}))
    return 0 if result["trace_accepted"] and result["catalog_accepted"] else 2


def main(argv=None):
    parser = argparse.ArgumentParser(prog="spectrum-gen")
    commands = parser.add_subparsers(dest="command", required=True)
    model = commands.add_parser("model", help="write M1 source model and target inventory")
    model.add_argument("--source", required=True)
    model.add_argument("--kit")
    model.add_argument("--out", required=True)
    command = commands.add_parser("build", help="run all six deterministic acquisition stages")
    command.add_argument("--source", required=True)
    command.add_argument("--kit", required=True)
    command.add_argument("--out", required=True)
    command.add_argument("--seed", type=int, default=0)
    coverage = commands.add_parser("coverage", help="recompute C1-C4 from source and catalog")
    coverage.add_argument("--source", required=True)
    coverage.add_argument("--catalog", required=True)
    coverage.add_argument("--kit")
    coverage.add_argument("--out")
    args = parser.parse_args(argv)
    try:
        if args.command == "build":
            return build(args)
        files = source_files(args.source)
        kit = load_kit(args.kit) if args.kit else None
        if args.command == "coverage":
            # Platform copybooks are carried in the catalog package's model
            # inventory, but coverage never trusts cached denominators. Load
            # only pinned, explicitly supplied includes if the source needs it.
            audit = Path.cwd() / "work" / ("spectrum-gen-coverage-" + uuid.uuid4().hex)
            platform_kit = kit or {"REFERENCE-BUILD-PROFILE.json": json.dumps({"toolchain_image_id": TOOLCHAIN, "postgres_image_id": POSTGRES}).encode()}
            files = Harness(audit, files, platform_kit, {"programs": []}).acquire_copybooks()
            result = catalog_coverage(files, read_json(args.catalog))
            if args.out:
                write_json(args.out, result)
            print(json.dumps(result, sort_keys=True))
            return 0 if result["accepted"] else 2
        audit = Path.cwd() / "work" / ("spectrum-gen-model-" + uuid.uuid4().hex)
        platform_kit = kit or {"REFERENCE-BUILD-PROFILE.json": json.dumps({"toolchain_image_id": TOOLCHAIN, "postgres_image_id": POSTGRES}).encode()}
        files = Harness(audit, files, platform_kit, {"programs": []}).acquire_copybooks()
        value = build_model(files, kit)
        out = Path(args.out)
        write_json(out / "model.json", value)
        write_json(out / "targets.json", build_targets(value))
    except (ModelError, OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 2
    return 0
