"""One hosted evidence check. The scorer reuses acquire() without public exports."""
import base64
from hashlib import sha256
import json
import os
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
from time import monotonic_ns
import zlib

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SHARED = {
    ".github/workflows/shared-ledger.yml", "tools/legacy_twin/install-pinned.sh",
    "src/lightyear_spectrum/__init__.py", "src/lightyear_spectrum/core.py",
    "src/lightyear_spectrum/retrieval.py", "src/lightyear_knowledge_graph/__init__.py",
    "src/lightyear_knowledge_graph/model.py",
}


def verify():
    if not __debug__ or not sys.flags.isolated or not sys.dont_write_bytecode:
        raise RuntimeError("isolated Python required")
    if (os.environ.get("GITHUB_ACTIONS"), os.environ.get("RUNNER_ENVIRONMENT"),
        os.environ.get("GITHUB_EVENT_NAME"), os.environ.get("GITHUB_REF"),
        os.environ.get("GITHUB_RUN_ATTEMPT")) != (
            "true", "github-hosted", "push", "refs/heads/orca/shared-ledger-01", "1"):
        raise RuntimeError("hosted first push attempt required")
    manifest = HERE / "pins.json"
    local = set()
    for p in HERE.rglob("*"):
        if p.is_symlink():
            raise ValueError("link in release")
        if p.is_file() and p != manifest:
            local.add(p.relative_to(ROOT).as_posix())
    raw = manifest.read_bytes()
    pins = json.loads(raw)
    if set(pins) != local | SHARED:
        raise ValueError("release inventory")
    for name, expected in pins.items():
        path = ROOT / name
        if path.resolve() != path or sha256(path.read_bytes()).hexdigest() != expected:
            raise ValueError("release hash " + name)
    sys.path[:0] = [str(HERE), str(ROOT / "src")]
    return sha256(raw).hexdigest()


def acquire(folder, db):
    import legacy
    from observations import observe
    from packet_controls import controls
    from packets import Packets, digest, encode, inventory, require
    from reference_checks import package, reference_controls

    durations = {}

    def timed(label, fn, *args):
        start = monotonic_ns()
        result = fn(*args)
        durations[label] = monotonic_ns() - start
        return result

    sources = {p.name: p.read_bytes() for p in sorted(legacy.UNITS.iterdir())}
    layout = (HERE / "cc.cpy").read_bytes()
    public = (HERE / "visible.json").read_bytes()
    require(len(sources) == 60 and sum(map(len, sources.values())) == 35482, "unit census")
    ids, guides = timed("index", inventory, sources, layout)
    graph, selected, paths = timed("selector", package, sources, layout)
    calibration = timed("reference_controls", reference_controls, sources, layout, (graph, selected, paths))
    packet_checks = timed("broker_controls", controls)
    binaries = timed("compile_pair", legacy.build_pair, folder)
    prep = timed("install_schedule", legacy.Preparation, db)
    observations = timed("observation", observe, prep, binaries, sources, layout, public)
    broker = timed("packet_encoding", Packets, sources, ids, selected, paths, observations)
    extras = {**guides, "paths.json": broker.paths, "contracts.json": broker.contracts}
    common = {**guides, **{n: (HERE / n).read_bytes() for n in ["TASK.md", "cc.cpy", "Port.java"]}}
    defaults = {}
    for arm, command in [("B", "PAYOUT"), ("C", "ALL PATHS CONTRACTS"), ("D", "ALL")]:
        commands = [command, "STOP"]
        files, receipt = broker.replay(arm, commands)
        require(broker.verify(arm, commands, receipt) == files == broker.fixed(arm), "fixed delivery")
        defaults[arm] = dict(files=len(files), bytes=sum(map(len, files.values())))
    require(defaults["B"]["bytes"] == broker.b_size and broker.b_size <= broker.cap, "budget")
    require(set(broker.fixed("C")) - set(broker.fixed("D")) == {"paths.json", "contracts.json"}
            and broker.fixed("D") == sources, "complete sources")
    metadata = dict(
        units=len(sources), selected=selected, graph=graph["content_sha256"], stats=graph["statistics"],
        common_bytes=sum(map(len, common.values())), common={n: digest(v) for n, v in common.items()},
        supplements={n: [len(v), digest(v)] for n, v in extras.items()},
        cap=broker.cap, defaults=defaults, public_steps=len(observations["observations"]),
        public_replays=2, reference_controls=calibration, broker_controls=packet_checks,
        observation_controls=["wrong-branch", "disagreement", "stale", "missing-prefix", "live-scope"],
    )
    return broker, prep, binaries, extras, graph, metadata, durations


def export(name, data):
    # Chunk only the public, allowlisted bytes. A consumer must reassemble in order
    # and verify both digest and length before using any output.
    blob = base64.b64encode(zlib.compress(data, 9)).decode("ascii")
    print("CC_FILE", name, len(data), sha256(data).hexdigest(), (len(blob)+2199)//2200)
    for n, offset in enumerate(range(0, len(blob), 2200)):
        print("CC_PART", name, n, blob[offset:offset+2200])


def main():
    start = monotonic_ns()
    pins = verify()
    from contextlib import closing
    import legacy
    from packets import digest, encode
    with TemporaryDirectory() as folder, legacy.cluster() as (root, pg):
        with closing(legacy.connect(root)) as db:
            _, _, _, extras, graph, meta, timing = acquire(folder, db)
    for name in ("inventory.json", "index.json", "paths.json", "contracts.json"):
        export(name, extras[name])
    export("graph.json", encode(graph))
    export("evidence.json", encode(meta))
    print("CC_COMPLETE", encode(dict(head=os.environ["GITHUB_SHA"], pins=pins, postgres=pg,
                                    evidence=digest(encode(meta)), durations_ns=timing,
                                    wall_ns=monotonic_ns()-start)).decode("ascii").strip())


if __name__ == "__main__":
    main()
