"""C2a admission predicates; all positions belong to this frozen cell and timeline."""
import re


def pos(value):
    if not isinstance(value, str) or not re.fullmatch(r"[0-9A-F]+/[0-9A-F]+", value):
        raise ValueError("wal-position")
    high, low = value.split("/")
    if len(high) > 8 or len(low) > 8:
        raise ValueError("wal-position")
    return (int(high, 16) << 32) | int(low, 16)


def require(ok, code):
    if not ok:
        raise ValueError(code)


def same(node, pin):
    return all(node.get(k) == pin[k] for k in ("node", "system", "data", "storage", "port", "socket"))


def sync(sender, receiver):
    peers = [r for r in sender["senders"] if r["sync"] in ("sync", "quorum")]
    return (sender["sync_names"] == "FIRST 1 (c2_" + receiver["node"] + ")"
            and len(peers) == 1 and peers[0]["name"] == "c2_" + receiver["node"]
            and peers[0]["state"] == "streaming" and peers[0]["sync"] == "sync"
            and receiver["rx"] is not None and receiver["rx"]["status"] == "streaming"
            and receiver["rx"]["port"] == sender["port"] and receiver["rx"]["host"] == sender["socket"]
            and receiver["rx"]["timeline"] == sender["timeline"])


def promotion(pin, fence, candidate):
    required = pin["required"]
    primary = pin["primary"]
    death = fence.get("death") or {}
    require(fence["withdrawn"] and fence["dead"] and fence["ready_rc"] == 2 and fence["sql_rc"] == 2
            and death.get("signal") == 9 and death.get("node") == "primary"
            and death.get("storage") == primary["storage"]
            and death.get("status") == (137 if primary["storage"][0] == "docker" else -9),
            "old-primary-fence")
    require(same(candidate, pin["candidate"]) and candidate["boot"] == pin["candidate"]["boot"]
            and candidate["standby"] and candidate["checkpoint_tli"] == primary["timeline"],
            "candidate-identity")
    require(pos(pin["sender_flush"]) >= pos(required) and
            pos(candidate["receive"]) >= pos(required) and pos(candidate["replay"]) >= pos(required),
            "candidate-wal-fence")


def durability(pin, leader, spare, history):
    original = pin["primary"]
    require(same(leader, pin["candidate"]) and leader["boot"] == pin["candidate"]["boot"] and
            not leader["standby"] and
            leader["timeline"] > original["timeline"] and history["child"] == leader["timeline"]
            and history["parent"] == original["timeline"] and pos(history["fork"]) >= pos(pin["required"]),
            "timeline-lineage")
    require(spare is not None and same(spare, pin["spare"]) and spare["standby"] and
            sync(leader, spare) and pos(spare["replay"]) >= pos(pin["required"]), "spare-durability")


def covered(sender, follower, lsn):
    if not sync(sender, follower):
        return False
    positions = [next(r["flush"] for r in sender["senders"] if r["sync"] == "sync"),
                 follower["receive"], follower["replay"]]
    return all(value is not None and pos(value) >= pos(lsn) for value in positions)
