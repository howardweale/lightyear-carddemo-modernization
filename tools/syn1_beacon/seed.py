"""Evaluator-facing exact-round adapter. The caller supplies the audited round lock."""
from hashlib import sha256

from tools.posttran_beacon import pulse_client
from tools.posttran_beacon.schema import require
from .contract import QUICKNET, SEED_LABEL


def verified_seed(binary, binary_sha256, chain, commitment_sha256, locked_round, pulse):
    require(chain["hash"] == QUICKNET, "syn1-chain")
    require(type(locked_round) is int and 0 < locked_round < 2**64, "syn1-round")
    # The immutable PR 2 binary verifies the exact round, BLS signature and optional
    # randomness. Only successful verification authorizes the SYN1 domain derivation.
    pulse_client.derive(binary, binary_sha256, chain, commitment_sha256, locked_round, pulse)
    randomness = sha256(bytes.fromhex(pulse["signature"])).digest()
    return sha256(SEED_LABEL.encode("ascii") + bytes.fromhex(commitment_sha256)
                  + bytes.fromhex(QUICKNET) + locked_round.to_bytes(8, "big") + randomness).digest()
