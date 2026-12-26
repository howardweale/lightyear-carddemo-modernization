"""Verify exact, separately trusted settlement envelopes and observer records."""

from .settlement import check, digest, label


def separate(*keys):
    from cryptography.hazmat.primitives import serialization
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
    parsed = [serialization.load_pem_public_key(key) for key in keys]
    check(all(isinstance(k, Ed25519PublicKey) for k in parsed)
          and len({k.public_bytes_raw() for k in parsed}) == len(keys))


def signed(envelope, key, fields):
    from lightyear_control_tower.decisions import verify_envelope
    check(set(envelope) == set(fields) | {"signature", "content_sha256"}
          and set(envelope["signature"]) == {"algorithm", "key_id", "value"}
          and verify_envelope(envelope, key))
    return {k: envelope[k] for k in fields}


def witness(proof, key, context, executable, plan, rows, *, registration=None):
    """A separate observer measures artifacts, commits, restarts and durable state."""
    fields = ("schema", "context", "executable", "decoder", "snapshot", "plan", "rows",
              "registration", "started", "completed", "run", "store", "events")
    manifest = signed(proof, key, fields)
    from re import fullmatch
    check(manifest["schema"] == "settlement-witness/1"
          and manifest["context"] == context and manifest["executable"] == executable
          and fullmatch("[0-9a-f]{64}", executable)
          and fullmatch("[0-9a-f]{64}", manifest["decoder"])
          and manifest["snapshot"] == digest(plan["initial"])
          and manifest["plan"] == digest(plan) and manifest["rows"] == digest(rows)
          and manifest["registration"] == registration
          and label(manifest["run"]) and label(manifest["store"])
          and type(manifest["started"]) is type(manifest["completed"]) is int
          and 0 < manifest["started"] <= manifest["completed"]
          and len(manifest["events"]) == len(rows) > 0)
    previous = None
    for row, event in zip(rows, manifest["events"]):
        check(set(event) == {"process", "writer", "reader", "commit", "ack", "readback", "restart"}
              and all(label(event[k]) for k in ("process", "writer", "reader"))
              and event["writer"] != event["reader"]
              and event["commit"] is row["commit"] and event["ack"] is row["ack"]
              and event["readback"] == digest(row["state"])
              and (previous is None or previous == event["process"]))
        previous = event["restart"]
        if row["input"]["cut"] == "none":
            check(previous is None)
        else:
            check(label(previous) and previous != event["process"])
    return manifest
