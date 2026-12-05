"""Verify retained evidence offline. Network retrieval belongs to the independent reviewer."""
from datetime import datetime, timedelta, timezone
import hashlib
from pathlib import Path
import re
import subprocess
import tempfile

from asn1crypto import tsp
from opentimestamps.core.notary import BitcoinBlockHeaderAttestation, PendingAttestation
from opentimestamps.core.op import OpSHA256
from opentimestamps.core.serialize import BytesDeserializationContext
from opentimestamps.core.timestamp import DetachedTimestampFile

from .schema import digest, fields, require


def archive(raw, live, replay, observation, source_url, cutoff):
    fields(observation, ("live_url", "replay_url", "live_status", "replay_status",
                         "live_redirects", "replay_redirects"))
    require(observation["live_url"] == source_url and observation["live_status"] == 200 and
            observation["replay_status"] == 200 and observation["live_redirects"] == [] and
            observation["replay_redirects"] == [], "anonymous-original-fetch")
    match = re.fullmatch(r"https://web\.archive\.org/web/([0-9]{14})id_/" + re.escape(source_url),
                         observation["replay_url"])
    require(match and live == replay == raw, "archive-payload")
    when = datetime.strptime(match[1], "%Y%m%d%H%M%S").replace(tzinfo=timezone.utc)
    # The replay URL has second precision. Use the end of that second.
    require(when.timestamp() + 1 <= cutoff, "archive-late")
    return observation["replay_url"]


def timestamp(raw, query, response, roots, policy, cutoff, *, max_accuracy_seconds=None):
    require(digest(roots) == policy["ca_file_sha256"], "tsa-root-pin")
    req = tsp.TimeStampReq.load(query, strict=True)
    rep = tsp.TimeStampResp.load(response, strict=True)
    require(rep["status"]["status"].native in ("granted", "granted_with_mods"), "tsa-status")
    signed = rep["time_stamp_token"]["content"]
    info = signed["encap_content_info"]["content"].parsed
    require(isinstance(info, tsp.TSTInfo), "tsa-content")
    for obj in (req, info):
        imprint = obj["message_imprint"]
        require(imprint["hash_algorithm"]["algorithm"].native == "sha256" and
                imprint["hashed_message"].native == hashlib.sha256(raw).digest(), "tsa-imprint")
    require(req["nonce"].native is not None and req["nonce"].native == info["nonce"].native and
            info["policy"].dotted == policy["oid"], "tsa-nonce-policy")
    signers = signed["signer_infos"]
    require(len(signers) == 1 and signers[0]["sid"].name == "issuer_and_serial_number", "tsa-signer")
    sid = signers[0]["sid"].chosen
    matching = [item.chosen for item in signed["certificates"] if item.name == "certificate"
                and item.chosen.serial_number == sid["serial_number"].native
                and item.chosen.issuer.dump() == sid["issuer"].dump()]
    require(len(matching) == 1 and digest(matching[0].dump()) == policy["leaf_der_sha256"], "tsa-leaf")
    uncertainty = info["accuracy"].native
    if uncertainty:
        sec, ms, us = (uncertainty[k] or 0 for k in ("seconds", "millis", "micros"))
        require(sec >= 0 and 0 <= ms <= 999 and 0 <= us <= 999, "tsa-accuracy")
        delta = timedelta(seconds=sec, milliseconds=ms, microseconds=us)
    else:
        # Only an independently qualified upper bound under this exact policy OID.
        bound = policy["absent_accuracy_bound_seconds"]
        require(type(bound) is int and bound > 0, "tsa-accuracy-unknown")
        delta = timedelta(seconds=bound)
    if max_accuracy_seconds is not None:
        require(uncertainty and timedelta(0) < delta <= timedelta(seconds=max_accuracy_seconds),
                "signed-accuracy-range")
    if max_accuracy_seconds is not None:
        # Reject rather than truncate fractional seconds beyond datetime precision.
        require(re.fullmatch(rb"[0-9]{14}(?:\.[0-9]{1,6})?Z", info["gen_time"].contents),
                "tsa-time-precision")
    instant = info["gen_time"].native
    require(instant + delta < datetime.fromtimestamp(cutoff, timezone.utc), "tsa-late")
    # Pass the same verified bytes to OpenSSL. No URLs, lookups or token issuance.
    with tempfile.TemporaryDirectory() as td:
        path = Path(td)
        for name, data in (("req", query), ("resp", response), ("ca", roots)):
            (path / name).write_bytes(data)
        subprocess.run(["openssl", "ts", "-verify", "-in", "resp", "-queryfile", "req",
                        "-CAfile", "ca", "-attime", str(int(instant.timestamp()))],
                       cwd=path, check=True, stdin=subprocess.DEVNULL, capture_output=True)
    return instant.isoformat()


def ots_status(raw, proof, trusted_blocks, calendars, final):
    detached = DetachedTimestampFile.deserialize(BytesDeserializationContext(proof))
    require(isinstance(detached.file_hash_op, OpSHA256) and
            detached.file_digest == hashlib.sha256(raw).digest(), "ots-imprint")
    pending = False
    for merkle_root, attestation in detached.timestamp.all_attestations():
        if isinstance(attestation, PendingAttestation) and attestation.uri in calendars:
            pending = True
        if isinstance(attestation, BitcoinBlockHeaderAttestation):
            # Header supplied by the reviewer from their independently validated chain.
            header = trusted_blocks.get(str(attestation.height))
            if header is not None:
                header = bytes.fromhex(header)
                require(len(header) == 80 and header[36:68] == merkle_root, "ots-merkle-root")
                return "bitcoin-verified"
    require(not final and pending, "ots-unconfirmed")
    return "calendar-pending"
