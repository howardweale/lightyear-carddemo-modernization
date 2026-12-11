"""SYN1 subscription signer protocol. The signing primitive is caller-owned."""
import base64

from tools.posttran_beacon.history import DOMAIN, publisher
from tools.posttran_beacon.schema import canonical, decode, require
from . import contract, venue


def verify_envelope(raw, envelope, *, bindings, spki):
    doc = contract.validate(raw, **bindings)
    require(doc["schema"] == contract.SUBSCRIPTION, "signer-version")
    key = publisher(spki, contract.PUBLISHER)
    decode(envelope)  # The signer emits one canonical envelope encoding.
    require(venue.statement(envelope, key, doc) == raw, "publisher-signature")


def sign_commitment(raw, *, bindings, spki, sign_der):
    """One call after preflight. Return bytes only after verifying the DER signature."""
    doc = contract.validate(raw, **bindings)
    require(doc["schema"] == contract.SUBSCRIPTION, "signer-version")
    publisher(spki, contract.PUBLISHER)
    signature = sign_der(DOMAIN + raw)
    require(type(signature) is bytes and 0 < len(signature) <= 72, "signature-der")
    envelope = canonical(dict(schema=venue.ENVELOPE,
                              statement_b64=base64.b64encode(raw).decode("ascii"),
                              signature_der_hex=signature.hex()))
    verify_envelope(raw, envelope, bindings=bindings, spki=spki)
    return envelope
