"""Read a single operator-pinned summary. Never mount a judge or builder root."""
from .decisions import digest, verify_envelope
from .requests import confined, read_json


def view(service):
    policy = service._authority().get("settlement")
    if policy is None:
        return {"available": False}
    data = read_json(confined(service.root, "evidence/settlement-review.json"))
    if digest(data) != policy["sha256"]:
        raise ValueError("Review changed")
    receipt = data["receipt"]
    key = policy["public_key_pem"].encode("ascii")
    from cryptography.hazmat.primitives import serialization
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
    judge = serialization.load_pem_public_key(key)
    if (not isinstance(judge, Ed25519PublicKey)
            or judge == serialization.load_pem_public_key(service.public_key)
            or data["schema"] != "settlement-review/1" or receipt["schema"] != "prism-settlement/1"
            or not verify_envelope(receipt, key)
            or receipt["bindings"] != data["bindings"] or data["bindings"]["scope"] != service.scope
            or receipt["verdict"] not in ("equivalent", "divergent", "indeterminate")):
        raise ValueError("Untrusted settlement evidence")
    gate = data["gate"]
    ready = (gate["complete"] is True and not gate["gaps"] and gate["obligations"] > 0
             and data["steps"] and data["paths"] and receipt["steps"] > 0
             and not receipt["differences"] and receipt["verdict"] == "equivalent")
    return dict(available=True, ready=bool(ready), gate=gate, paths=data["paths"], steps=data["steps"], pairs=data["pairs"],
                bindings=data["bindings"], graph=data["graph_sha256"], digest=policy["sha256"],
                prism=dict(verdict=receipt["verdict"], steps=receipt["steps"],
                           differences=len(receipt["differences"]), controls=receipt["controls"],
                           receipt=receipt["content_sha256"]))
