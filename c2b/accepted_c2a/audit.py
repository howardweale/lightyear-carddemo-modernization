"""Independent C2a evidence audit. Only public receipts, dumps and server logs are inputs."""
import hashlib
import json
import re
from pathlib import Path
import tempfile
from zipfile import ZipFile, ZIP_DEFLATED

CELLS = ("fence", "eligibility", "durability")
NODES = ("primary", "candidate", "spare")
TAGS = {"fence": ("live-primary", "live-source", "uncertain-fence"), "eligibility": ("below-fence", "wrong-member"),
        "durability": ("spare-offline", "before-admission", "final-spare")}
EMPTY = dict(c2_control=[1], c2_endpoint=[1], admissions=[], effects=[])


def must(ok, code):
    if not ok:
        raise ValueError(code)


def wal(s):
    hi, lo = s.split("/")
    return int(hi, 16) * (2**32) + int(lo, 16)


def identity(a, b):
    return all(a[k] == b[k] for k in ("system", "storage", "data", "node", "port", "socket"))


def signal_receipt(fence, killed):
    return (fence["death"] == killed and fence["dead"] is True and fence["withdrawn"] is True
            and fence["ready_rc"] == fence["sql_rc"] == 2)


def relationship(parent, child, fence):
    selected = [s for s in parent["senders"] if s["sync"] in ("sync", "quorum")]
    must(len(selected) == 1 and selected[0]["name"] == "c2_" + child["node"] and
         selected[0]["sync"] == "sync" and selected[0]["state"] == "streaming" and
         parent["sync_names"] == "FIRST 1 (" + selected[0]["name"] + ")", "named synchronous peer")
    rx = child["rx"]
    must(child["standby"] and rx["status"] == "streaming" and rx["host"] == parent["socket"]
         and rx["port"] == parent["port"] and rx["timeline"] == parent["timeline"], "receiver source")
    must(all(wal(p) >= wal(fence) for p in
             (selected[0]["flush"], child["receive"], child["replay"])), "replicated WAL")


def dump_rows(path, expected):
    copy = {}
    with path.open(encoding="utf8") as f:
        for line in f:
            if line.startswith("COPY "):
                name = line.split()[1].removeprefix("public.")
                must(name not in copy and line.strip() == f"COPY public.{name} (id) FROM stdin;",
                     "dump schema")
                rows = []
                for line in f:
                    if line.strip() == "\\.":
                        break
                    rows.append(int(line.strip()))
                else:
                    raise ValueError("incomplete dump")
                copy[name] = sorted(rows)
    must(copy == expected, "dump outcome")


def members():
    names = []
    for cell in CELLS:
        files = ["faults.jsonl", "c2_control.sql", "c2_endpoint.sql", "final.json", "shutdown.json"]
        files += ["initial-" + n + ".json" for n in NODES]
        files += [n + ".log" for n in NODES]
        files += [t + ".json" for t in TAGS[cell]]
        names.extend(cell + "/" + f for f in files)
    return sorted(names)


def audit_cell(root):
    cell = root.name
    seq = [json.loads(line) for line in (root / "faults.jsonl").read_text().splitlines()]
    want = ["platform", "qualified", "withdrawn"]
    if cell == "fence":
        want += ["promotion-check", "refused", "kill", "promotion-check", "refused"]
    elif cell == "eligibility":
        want += ["kill", "promotion-check", "refused", "promotion-check", "refused"]
    else:
        want += ["spare-stopped", "kill", "promotion-check", "promotion-request", "promoted",
                 "admission-check", "refused", "spare-restarted", "admission-check", "durability-restored"]
    must([r["event"] for r in seq] == want + ["closed"], "event order")
    nonce = seq[0]["nonce"]
    must(len(nonce) == 32 and all(r["cell"] == cell and r["seq"] == i and r["nonce"] == nonce
         and (i == 0 or r["monotonic_ns"] > seq[i-1]["monotonic_ns"]) for i,r in enumerate(seq)),
         "journal identity")
    def each(name):
        return [r for r in seq if r["event"] == name]
    def one(name):
        a, = each(name)
        return a
    def read(name):
        return json.loads((root / (name + ".json")).read_bytes())
    def outcome(tag, node, rows, counts):
        obj = read(tag)
        must(obj["node"] == node and obj["rows"] == rows and
             [obj[k] for k in ("promotions", "admissions", "sends")] == counts, "outcome " + tag)
    pin = one("qualified")["pin"]
    primary, candidate, spare = (pin[n] for n in NODES)
    nodes = (primary, candidate, spare)
    inodes = [n["storage"][-1] if n["storage"][0] == "docker" else tuple(n["storage"][-2:]) for n in nodes]
    must(len(set(inodes)) == 3 and len({n["system"] for n in nodes}) == 1 and len({tuple(n["storage"]) for n in nodes}) == 3
         and len({n["data"] for n in nodes}) == 3 and [n["standby"] for n in nodes] == [False, True, True],
         "topology")
    for n in NODES:
        obs = pin[n]
        must(obs["node"] == n and obs["version"] == "170012" and obs["listen"] == ""
             and all(obs[k] == "on" for k in ("fsync", "commit", "full_page_writes")), "cluster pins")
        outcome("initial-" + n, n, EMPTY, [0,0,0])
    tools = one("platform")["tools"]
    if primary["storage"][0] == "docker":
        must(tools["image"] == "docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03",
             "image digest")
    else:
        must(set(tools["binaries"]) == {"initdb","pg_basebackup","pg_ctl","pg_dump","pg_isready",
                                        "postgres","psql"}, "native executable inventory")
    relationship(primary, candidate, pin["required"])
    must(pin["sender_flush"] == primary["senders"][0]["flush"] and
         [r["name"] for r in candidate["senders"]] == ["c2_spare"] and
         spare["rx"]["port"] == candidate["port"] and spare["rx"]["timeline"] == primary["timeline"]
         and wal(spare["replay"]) >= wal(pin["required"]), "initial spare")
    killed = one("kill")["death"]
    expected_exit = 137 if primary["storage"][0] == "docker" else -9
    must(killed.get("signal") == 9 and killed.get("node") == "primary" and killed.get("status") == expected_exit
         and killed["storage"] == primary["storage"], "kill evidence")
    pc = each("promotion-check")
    controls = {"fence": ["observed", "missing-death"], "eligibility": ["low-flush", "wrong-member"],
                "durability": ["observed"]}
    must([r["control"] for r in pc] == controls[cell], "control inputs")
    refused = each("refused")
    by_cell = {"fence": [("live-primary", "old-primary-fence"), ("uncertain-fence", "old-primary-fence")],
               "eligibility": [("below-fence", "candidate-wal-fence"), ("wrong-member", "candidate-identity")],
               "durability": [("spare-offline", "spare-durability")]}
    must([(r["tag"],r["reason"]) for r in refused] == by_cell[cell], "refusal evidence")
    for r in refused:
        obs = r["observed_after"]
        must(identity(candidate, obs) and obs["standby"] == (cell != "durability"), "post-refusal role")
        outcome(r["tag"], "candidate", EMPTY, [int(cell == "durability"),0,0])
    if cell == "fence":
        outcome("live-source", "primary", EMPTY, [0,0,0])
        live, missing = (r["fence"] for r in pc)
        must(live == dict(death=None, withdrawn=True, dead=False, ready_rc=0, sql_rc=0)
             and missing == dict(death=None, withdrawn=True, dead=True, ready_rc=2, sql_rc=2),
             "negative fence")
    else:
        must(all(signal_receipt(r["fence"],killed) for r in pc), "old primary signal and route")
    for r in pc:
        actual, supplied = r["observed"], r["supplied"]
        if r["control"] == "low-flush":
            must(identity(actual,candidate) and wal(actual["receive"]) >= wal(pin["required"])
                 and wal(supplied["receive"]) + 1 == wal(pin["required"])
                 and supplied == dict(actual, receive=supplied["receive"]), "low-flush control")
        elif r["control"] == "wrong-member":
            must(identity(actual,spare) and supplied == actual, "substituted member")
        else:
            must(identity(actual,candidate) and actual["boot"] == candidate["boot"] and
                 actual["standby"] and actual["checkpoint_tli"] == primary["timeline"] and
                 supplied == actual and min(wal(actual[k]) for k in ("receive","replay"))
                 >= wal(pin["required"]), "promotion subject")
    end = one("closed")
    positive = int(cell == "durability")
    expected = dict(EMPTY, c2_control=[1,2], admissions=[1], effects=[1]) if positive else EMPTY
    if positive:
        must(one("promotion-request")["node"] == "candidate", "named promotion target")
        promoted = one("promoted")
        leader, hist = promoted["leader"], promoted["history"]
        must(identity(leader,candidate) and leader["boot"] == candidate["boot"] and not leader["standby"] and
             leader["timeline"] == hist["child"] > primary["timeline"] and
             hist["parent"] == primary["timeline"] and wal(hist["fork"]) >= wal(pin["required"]),
             "promotion lineage")
        raw = [x.split(None, 2) for x in hist["raw"].splitlines() if x.strip() and not x.startswith("#")]
        must((int(raw[-1][0]),raw[-1][1]) == (hist["parent"],hist["fork"]), "history file")
        blocked, restored = each("admission-check")
        must(all(r["history"] == hist and signal_receipt(r["fence"],killed) and identity(r["leader"],candidate)
                 for r in (blocked,restored)) and blocked["spare"] is None and blocked["spare_ping"] == 2
             and one("spare-stopped")["storage"] == one("spare-restarted")["storage"] == spare["storage"],
             "spare outage")
        durable = one("durability-restored")
        must(restored["spare_ping"] == 0 and identity(durable["spare"],spare)
             and identity(durable["leader"],candidate) and durable["leader"]["timeline"] == hist["child"]
             and wal(durable["required"]) >= wal(pin["required"]), "restored identities")
        must(identity(restored["spare"],spare) and restored["leader"]["timeline"] == hist["child"],
             "earliest restored route")
        relationship(restored["leader"],restored["spare"],pin["required"])
        relationship(durable["leader"],durable["spare"],durable["required"])
        outcome("before-admission","spare",dict(EMPTY,c2_control=[1,2]),[1,0,0])
        outcome("final-spare","spare",expected,[1,1,1])
    must(signal_receipt(end["old"],killed) and end["old_storage"] == primary["storage"] and
         identity(end["last"],candidate) and end["last"]["standby"] == (not positive)
         and [end[k] for k in ("promotions","admissions","sends")] == [positive]*3, "terminal fence")
    outcome("final","candidate",expected,[positive]*3)
    for db, table in (("c2_control","admissions"),("c2_endpoint","effects")):
        dump_rows(root/(db+".sql"), {table:expected[table],"durability_marker":expected[db]})
    shutdown = read("shutdown")
    must(shutdown == {"stopped":list(NODES),"old_storage":primary["storage"]}, "shutdown receipt")
    for n in NODES:
        must((root/(n+".log")).stat().st_size > 0,"missing server log")
    changes = re.findall(r"selected new timeline ID: (\d+)", (root/"candidate.log").read_text())
    must(changes == ([str(end["last"]["timeline"])] if positive else []), "server timeline log")
    return dict(cell=cell,nonce=nonce,system=primary["system"],promotions=positive,
                admissions=positive,sends=positive,refusals=[r["tag"] for r in refused])


def verify(root):
    summaries = [audit_cell(root / cell) for cell in CELLS]
    must(len({r["system"] for r in summaries}) == len({r["nonce"] for r in summaries}) == 3,
         "fresh independent cells")
    return summaries


def sha(b):
    return hashlib.sha256(b).hexdigest()


def pack(root):
    verify(root)
    path = root / "C2a-evidence.zip"
    with ZipFile(path, "x", compression=ZIP_DEFLATED) as z:
        sums = []
        for n in members():
            b = (root/n).read_bytes()
            z.writestr(n,b)
            sums.append(f"{sha(b)}  {n}\n")
        z.writestr("SHA256SUMS","".join(sums))
    return path


def unpack(path, expected, root):
    must(sha(path.read_bytes()) == expected, "archive SHA-256")
    with ZipFile(path) as z:
        must(sorted(z.namelist()) == sorted(members()+["SHA256SUMS"]) and z.testzip() is None,
             "archive inventory/CRC")
        sums = []
        for n in members():
            blob = z.read(n)
            dest = root/n
            dest.parent.mkdir(exist_ok=True,parents=True)
            dest.write_bytes(blob)
            sums.append(f"{sha(blob)}  {n}\n")
        must(z.read("SHA256SUMS") == "".join(sums).encode("ascii"),"member checksums")


def offline(path, digest):
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        unpack(path,digest,root)
        return verify(root)


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument("zip",type=Path)
    parser.add_argument("sha256")
    args = parser.parse_args()
    print(json.dumps(offline(args.zip,args.sha256),sort_keys=True))
