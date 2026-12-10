"""Offline pre-launch venue audit for one independently designated SYN1 entitlement."""
import base64
import json
import re
from pathlib import Path

from cryptography.exceptions import InvalidSignature
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec

from tools.posttran_beacon.evidence import archive, ots_status, timestamp
from tools.posttran_beacon.history import DOMAIN, History, publisher
from tools.posttran_beacon.schema import canonical, decode, digest, fields, integer, require
from .contract import GENESIS, PUBLISHER, SCHEMA, VENUE, validate

ENVELOPE = "syn1-beacon-signed/1"


def statement(blob, key, doc):
    try:
        env = json.loads(blob)
        if not isinstance(env, dict):
            return None
        raw = base64.b64decode(env["statement_b64"], validate=True)
        key.verify(bytes.fromhex(env["signature_der_hex"]), DOMAIN + raw, ec.ECDSA(hashes.SHA256()))
    except (InvalidSignature, ValueError, KeyError, TypeError, UnicodeError):
        return None
    obj = json.loads(raw)
    if not isinstance(obj, dict):
        return None
    if obj.get("pair") != doc["pair"] and obj.get("entitlement") != doc["entitlement"]:
        return None
    require(env.get("schema") == ENVELOPE and canonical(obj) == raw, "signed-envelope")
    fields(env, ("schema", "statement_b64", "signature_der_hex"))
    require(obj.get("schema") == SCHEMA and obj.get("pair") == doc["pair"] and
            obj.get("entitlement") == doc["entitlement"], "signed-alias")
    return raw


def history(repo, doc, raw, key, prior, tip, external, genesis=GENESIS):
    for oid in (genesis, prior, tip):
        require(re.fullmatch("[0-9a-f]{40}", oid), "commit-id")
    require(repo.git("rev-parse", "refs/heads/main").decode().strip() == tip, "venue-tip")
    require(repo.git("rev-parse", "--is-shallow-repository").strip() == b"false", "shallow-history")
    grafts = repo.git("rev-parse", "--path-format=absolute", "--git-path", "info/grafts")
    require(not Path(grafts.decode().strip()).exists(), "grafted-history")
    rows = [row.split() for row in repo.git("rev-list", "--parents", "--topo-order",
                                            "--reverse", tip).decode().splitlines()]
    require([r[0] for r in rows if len(r) == 1] == [genesis] and
            any(r[0] == prior for r in rows), "venue-ancestry")
    prefix = "pairs/" + doc["pair"] + "/"
    seen, trees = set(), {}
    for commit, *parents in rows:
        entries = repo.entries(commit)
        scoped = {p: oid for p, oid in entries.items() if p.startswith(prefix)}
        require(all(trees[p].items() <= scoped.items() for p in parents), "pair-path-replaced")
        trees[commit] = scoped
        for oid in set(entries.values()) - seen:
            require(statement(repo.blob(oid), key, doc) in (None, raw), "duplicate-commitment")
            seen.add(oid)
    for blob in external:
        require(statement(blob, key, doc) in (None, raw), "duplicate-commitment")
    path = prefix + "COMMITMENT.json"
    require(path in trees[tip] and path + ".signed.json" in trees[tip], "published-path")
    require(repo.blob(trees[tip][path]) == raw and
            statement(repo.blob(trees[tip][path + ".signed.json"]), key, doc) == raw, "published-bytes")
    return path


def audit(raw, *, bindings, repo_path, spki, policy_raw, observations_raw,
          observations_pin, files, external=()):
    """Independent reviewer supplies the observation pin and the entitlement/designation pins."""
    doc = validate(raw, **bindings)
    require(digest(policy_raw) == doc["venue_policy"] and
            digest(observations_raw) == observations_pin, "review-pins")
    policy, obs = decode(policy_raw), decode(observations_raw)
    require(policy["repository"] == obs["repository"] == VENUE and
            policy["repository_id"] == obs["repository_id"] and
            policy["branch"] == obs["branch"] == "main" and policy["genesis"] == GENESIS and
            policy["publisher_spki_sha256"] == PUBLISHER, "venue-identity")
    integer(policy["repository_id"])
    require(all(obs[k] is True for k in ("anonymous", "protected", "force_push_blocked",
                                         "deletion_blocked", "admins_enforced")), "venue-protection")
    path = history(History(repo_path), doc, raw, publisher(spki, PUBLISHER),
                   obs["previously_retained_tip"], obs["tip"], external)
    record = obs["files"]["COMMITMENT.json"]
    require(record["tsa_status_at_issuance"] == "verified-good" and
            record["live_body_sha256"] == record["wayback_body_sha256"] == digest(raw) and
            record["ots_proof_sha256"] == digest(files["ots"]), "independent-readback")
    cutoff = doc["launch_not_before"]
    url = "https://raw.githubusercontent.com/" + VENUE + "/main/" + path
    replay = archive(raw, files["live"], files["replay"], record["http"], url, cutoff)
    when = timestamp(raw, files["query"], files["response"], files["roots"],
                     policy["tsa"], cutoff, max_accuracy_seconds=1)
    ots = ots_status(raw, files["ots"], obs["bitcoin_headers"], policy["calendars"], False)
    return {"commitment": digest(raw), "wayback": replay, "tsa_utc": when, "ots": ots}
