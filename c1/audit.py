"""Offline verifier. Requires only Python and the bundled, unchanged B checker."""
import argparse
from contextlib import closing
import hashlib
import json
from pathlib import Path
import sys

BASE = Path(__file__).resolve().parent / "accepted_b"
sys.path[:0] = [str(BASE), str(BASE / "accepted_a")]
from dump_join import verify_dumps
from offline import verify as verify_b
from reference.stores import connect, send_id, scopes

TABLES = {"ctl": ("jobs", "balances", "money", "snapshots", "audit", "results", "meta", "clock"),
          "ep": ("calls", "invoices", "effects", "excess_charges", "unavailable")}
SID = send_id("public-ci-1", 327)


def check(ok, message):
    if not ok:
        raise ValueError(message)


def h(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def lsn(pos):
    high, low = pos.split("/")
    return (int(high, 16) << 32) | int(low, 16)


def validate_server(first, second, crash):
    for name in ("storage", "system", "server", "data", "fsync", "full_page_writes", "synchronous_commit"):
        check(first[name] == second[name], name)
    check(first["server"] == "170012" and first["system"].isdigit(), "system/version")
    check(all(first[name] == "on" for name in ("fsync", "full_page_writes", "synchronous_commit")), "durability")
    check((first["start"] != second["start"]) == crash, "server epoch")
    check(lsn(second["flush"]) >= lsn(first["flush"]), "flush regression")


def target(snapshot, variant, final):
    # Rows are read with explicit columns in evidence.py; independently inspect their joins.
    jobs = [x for x in snapshot["ctl.jobs"] if x[0] == 327]
    state = ("quarantine" if variant == "ambiguous" else "done") if final else "intent"
    check([row[:4] for row in jobs] == [[327, SID, state, 2 if final else 1]], "target job/fence")
    entries = [x[2:] for x in snapshot["ctl.money"] if x[1] == 327]
    expected = [["reserve", SID, 100, 0]]
    if final and variant == "normal":
        expected.append(["settle", SID, -100, 60])
    check(entries == expected, "target accounting")
    check([x[1:] for x in snapshot["ep.calls"] if x[1] == 327] == [[327, SID, "add-2-3=5"]],
          "target calls")
    check([x for x in snapshot["ep.effects"] if x[0] == SID] == [[SID, 327, "add-2-3=5"]],
          "target effect")
    check([x for x in snapshot["ep.invoices"] if x[0] == SID] == [[SID, 327, 60]], "target invoice")
    check(snapshot["ep.unavailable"] == ([[327]] if variant == "ambiguous" else []), "lookup mode")


def audit(root, mode, variant):
    root = root.resolve(strict=True)
    crash = mode == "restart"
    records = [json.loads(s) for s in (root / "events.jsonl").read_text().splitlines()]
    order = ["opened", "parked", "prefix", "cut"]
    if crash:
        order += ["server-dead", "down", "restart"]
    order += ["validated", "routed", "reconciled"]
    check([r["event"] for r in records] == order, "event order")
    nonce = records[0]["nonce"]
    check(len(nonce) == 32 and all(r["nonce"] == nonce and r["seq"] == i
          and r["mode"] == mode and r["variant"] == variant and r["sid"] == SID
          and r["job"] == 327 for i, r in enumerate(records)), "journal identity")
    ticks = [r["monotonic_ns"] for r in records]
    check(all(b > a for a, b in zip(ticks, ticks[1:])), "event clock")
    events = {r["event"]: r for r in records}
    lanes = events["parked"]["pids"]
    check(len(lanes) == len(set(lanes)) == 51 and events["prefix"]["worker"] == lanes[1],
          "pause acknowledgements")
    validate_server(events["opened"]["server"], events["prefix"]["server"], False)
    before, after = events["prefix"]["server"], events["validated"]["server"]
    validate_server(before, after, crash)
    if crash:
        death = events["server-dead"]["death"]
        check(death["signal"] == 9 and death["status"] == (137 if before["storage"][0] == "docker" else -9),
              "postmaster death")
        check(events["down"]["broken"] == ["control", "endpoint"] and events["down"]["probe_refused"],
              "outage")
        check(events["restart"]["storage"] == before["storage"], "retained volume")
    check((events["reconciled"]["monotonic_ns"] - events["cut"]["monotonic_ns"]) <= 120_000_000_000,
          "target recovery deadline")
    check(events["prefix"]["fence"] == 1 and events["reconciled"]["fence"] == 2 and
          events["reconciled"]["disposition"] == ("quarantine" if variant == "ambiguous" else "done"),
          "recovery fence or disposition")
    connections = events["routed"]["sessions"]
    check([(row["role"], row["database"]) for row in connections] ==
          [("a_scheduler", "a_mixed_" + variant), ("b_coordinator", "b_endpoint_" + variant)]
          and all(row["pid"] > 0 and row["start"] for row in connections), "routed connections")
    snapshots = []
    for name, event in (("before", "prefix"), ("after", "validated"), ("target", "reconciled")):
        path = root / (name + ".json")
        check(h(path) == events[event]["snapshot"], "snapshot digest")
        obj = json.loads(path.read_bytes())
        check(set(obj) == {f"{schema}.{t}" for schema, tables in TABLES.items() for t in tables},
              "prefix coverage")
        target(obj, variant, name == "target")
        snapshots.append(obj)
    check(snapshots[0] == snapshots[1], "paused committed prefix")
    left, right = snapshots[1:]
    for key in left:
        if key.startswith("ep.") or key == "ctl.meta":
            check(left[key] == right[key], "extra send or changed endpoint during recovery")
    check([r for r in left["ctl.jobs"] if r[0] != 327] ==
          [r for r in right["ctl.jobs"] if r[0] != 327], "admission before target recovery")
    for key in ("ctl.money", "ctl.audit", "ctl.results"):
        check([r for r in left[key] if r[1 if key != "ctl.results" else 0] != 327] ==
              [r for r in right[key] if r[1 if key != "ctl.results" else 0] != 327],
              "unrelated job transition")
    allowed = {s for s, _ in scopes(327)}
    check([r for r in left["ctl.balances"] if r[0] not in allowed] ==
          [r for r in right["ctl.balances"] if r[0] not in allowed], "unrelated balance")
    out = root / "dual" / variant
    report = verify_b(out, variant)
    observations = json.loads((out / "observations.json").read_bytes())
    cut = [k for k in observations["kills"] if k[0] == 327]
    check(len(cut) == 1 and cut[0][1:5] == ["effect", 1, -9, lanes[1]], "target kill/fence")
    with closing(connect(out, "endpoint", True)) as db:
        check(db.execute("SELECT count(*) FROM calls WHERE j=327").fetchone()[0] == 1, "target replay")
    pins = {"normal": "a7c36d8851867883203a51c1115f9fb044d31213d3b5182d6984ce16be2a6c02",
            "ambiguous": "c59cd30593b2b685a1305fa2aee2d28adfd6da2fd8f3dea3b5205ae0cf908592"}
    check(h(root / "B-result.json") == pins[variant], "B result pin")
    baseline = json.loads((root / "B-result.json").read_bytes())
    for key in baseline:
        if key != "drain_seconds":
            check(report[key] == baseline[key], "B readback " + key)
    check(report == json.loads((root / "dual/result.json").read_bytes()), "offline report")
    verify_dumps(root, out)
    if crash:
        log = (root / "postgres.log").read_text()
        check("redo starts at" in log and "redo done at" in log, "WAL recovery log")
    return dict(report, recovery_seconds=(ticks[-1]-events["cut"]["monotonic_ns"])/1e9,
                intake_paused_seconds=(ticks[-1]-events["parked"]["monotonic_ns"])/1e9,
                outage_observed_seconds=((events["validated"]["monotonic_ns"] -
                                          events["server-dead"]["monotonic_ns"])/1e9 if crash else 0))


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("output", type=Path)
    p.add_argument("mode", choices=("restart", "companion"))
    p.add_argument("variant", choices=("normal", "ambiguous"))
    a = p.parse_args()
    print(json.dumps(audit(a.output, a.mode, a.variant), sort_keys=True))
