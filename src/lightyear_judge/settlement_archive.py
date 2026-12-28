"""Offline custody and recovery. No HTTP route, deployment or network access."""
from hashlib import sha256
from pathlib import Path
import time

from lightyear_common.settlement import check, digest
from lightyear_common.settlement_proof import separate, signed
from lightyear_control_tower.decisions import canonical
from lightyear_control_tower.requests import MAX_BYTES, read_json
from lightyear_control_tower.settlement import fingerprint, inspect
from lightyear_control_tower.status_export import atomic_new
from lightyear_control_tower.verification import verify_journal
from .settlement import replay
from .settlement_io import read_bounded, strict_json


def archive(destination, custodian, bundle, report, journal, policy, history, verifier_build):
    """Write a new private copy. Supply the returned pin to the second custodian separately."""
    value = custodian.sign(dict(schema="settlement-custody/1", created=int(time.time()),
                                verifier=sha256(verifier_build).hexdigest(), history=history,
                                policy=policy, journal=journal, report=report, bundle=bundle))
    check(len(canonical(value)) <= MAX_BYTES)
    atomic_new(destination, value)
    return digest(value)


def recover(path, pin, custodian_key, tower_key, policy, head, history_pin, verifier_build):
    """Historical evidence only. Never substitute this for a fresh release check."""
    raw = read_bounded(path, MAX_BYTES)
    check(sha256(raw).hexdigest() == pin)
    data = strict_json(raw)
    check(digest(data) == pin)
    signed(data, custodian_key, ("schema", "created", "verifier", "history", "policy",
                                "journal", "report", "bundle"))
    check(data["schema"] == "settlement-custody/1" and data["policy"] == policy
          and digest(data["history"]) == history_pin and fingerprint(head)
          and sha256(verifier_build).hexdigest() == data["verifier"])
    keys = [policy[k].encode("ascii") for k in ("public_key_pem", "witness_key_pem", "review_key_pem")]
    separate(custodian_key, tower_key, *keys)
    bindings = policy["bindings"]
    verify_journal(data["journal"], tower_key, scope=bindings["scope"], expected_head=head)
    inspect(data["report"], policy, tower_key, bindings["scope"], data["created"])
    check(data["report"]["receipt"] == data["bundle"]["receipt"])
    return replay(data["bundle"], bindings, keys[0], keys[1])


def export_events(folder, journal, tower_key, scope, head, custodian):
    """Create a gap-free, signed, value-free outbox for a separate collector."""
    separate(custodian.public_key, tower_key)
    check(fingerprint(head))
    events = verify_journal(journal, tower_key, scope=scope, expected_head=head)
    directory = Path(folder) / digest([scope, sha256(tower_key).hexdigest()])
    for e in events:
        entry = custodian.sign(dict(schema="tower-audit/1", stream=directory.name,
                                    sequence=e["sequence"], kind=e["kind"], time=e["occurred_at"],
                                    event=e["content_sha256"], previous=e["previous_sha256"]))
        path = directory / f'{e["sequence"]:012d}.json'
        if path.exists():
            check(not path.is_symlink() and digest(read_json(path)) == digest(entry))
        else:
            atomic_new(path, entry)
    return len(events)
