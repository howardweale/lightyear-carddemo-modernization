"""Call the reviewed offline Go verifier on a runtime-qualified immutable binary path."""
import json
import re
import subprocess

from .schema import digest, fields, pin, require


def derive(binary, expected_sha, chain, commitment, round_id, pulse):
    pin(expected_sha)
    pin(commitment)
    require(binary.is_absolute() and digest(binary.read_bytes()) == expected_sha, "adapter-pin")
    fields(chain, ("hash","public_key","genesis","period","scheme"))
    require(isinstance(pulse, dict) and set(pulse) in ({"round","signature"}, {"round","signature","randomness"})
            and type(pulse["round"]) is int and pulse["round"] == round_id, "exact-pulse")
    request = {"Chain":{"Hash":chain["hash"], "PublicKey":chain["public_key"], "Genesis":chain["genesis"],
                         "Period":chain["period"], "Scheme":chain["scheme"]},
               "Round":round_id, "Commitment":commitment, "Pulse":pulse}
    data = json.dumps(request, separators=(",",":"), allow_nan=False).encode("ascii")
    require(len(data) <= 8192, "pulse-size")
    child = subprocess.run([str(binary)], input=data, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
                           env={"LC_ALL":"C"}, timeout=10)
    require(child.returncode == 0 and re.fullmatch(rb"[0-9a-f]{64}\n", child.stdout), "pulse-signature")
    return bytes.fromhex(child.stdout.decode("ascii"))
