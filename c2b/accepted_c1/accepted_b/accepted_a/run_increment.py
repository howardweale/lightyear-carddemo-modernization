"""Run one reference or mixed variant in a fresh disposable PostgreSQL database."""
import argparse
import json
import os
from pathlib import Path

from evidence import SEED, compare, mixed_readback, unpack
from mixed_drill import exercise
from replay import replay


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["replay", "mixed"])
    parser.add_argument("variant", choices=["normal", "ambiguous"])
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    compare("fixture database", os.environ.get("PARITY_DATABASE"),
            f"a_{args.mode}_{args.variant}")
    target = args.output.resolve()
    target.mkdir(mode=0o700)
    reference = target / "reference"
    summaries = unpack(args.archive, reference)
    if args.mode == "replay":
        observed = replay(reference / args.variant)
    else:
        dest = target / args.variant
        exercise(dest, SEED, args.variant == "ambiguous")
        observed = mixed_readback(dest, reference / args.variant)
        for key, value in summaries[args.variant].items():
            if key != "drain_seconds":
                compare("mixed " + key, observed[key], value)
    anchor = json.loads(Path(__file__).with_name("REFERENCE.json").read_bytes())["variants"][args.variant]
    compare("checked-in logical projection", observed["logical_sha256"], anchor["logical_sha256"])
    if args.mode == "replay":
        for key in ("monetary_events", "snapshots"):
            compare(key, observed[key], anchor[key])
    report = {"reference": summaries[args.variant], "postgres_control": observed}
    data = json.dumps(report, sort_keys=True)
    with (target / "result.json").open("x", encoding="utf-8") as handle:
        handle.write(data + "\n")
    print(data)


if __name__ == "__main__":
    main()
