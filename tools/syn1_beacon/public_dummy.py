"""Hosted public candidate exercise and offline evidence replay. No provider transport."""
import argparse
import ipaddress
import sys
import sqlite3
import json
from contextlib import closing
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import Mock, patch

from tools.posttran_beacon.evidence import timestamp
from tools.posttran_beacon.round_lock import derive_round_lock
from tools.posttran_beacon.schema import Refused, canonical, decode, digest, require
from . import contract, freeze, scoring, signer, test_harness, test_subscription_adapter
from .coordinator import Coordinator
from .fixtures import crash, historical_tsa, java_arms

GENESIS = 1692803367
STAMP = GENESIS - 1800
CHAIN = dict(hash=contract.QUICKNET, genesis=GENESIS, period=3, scheme="bls-unchained-g1-rfc9380",
             public_key="83cf0f2896adee7eb8b5f01fcad3912212c437e0073e911fb90022d3e760183c8c4b450b6a0a6c3ac6a5776a2d1064510d1fec758c921cc22b0e17e63aaf4bcb5ed66304de9cf809bd274ca73bab4af5a6e9c76a4bc09e76eae8991ef5ece45a")
PULSE = dict(round=1, signature="b55e7cb2d5c613ee0b2e28d6750aabbb78c39dcc96bd9d38c2c2e12198df95571de8e8e402a0cc48871c7089a2b3af4b")


def refused(label, callback):
    try:
        callback()
    except Refused as exc:
        require(str(exc) == label, "unexpected-refusal: "+str(exc))
        return label
    raise AssertionError("missing refusal: "+label)


def offline_guard():
    counts = {"external_attempts":0}
    def audit(event, args):
        if event == "socket.connect" and isinstance(args[1], tuple):
            host = args[1][0]
            if host == "localhost" or ipaddress.ip_address(host).is_loopback:
                return
            counts["external_attempts"] += 1
            raise RuntimeError("external-network-refused")
        if event == "urllib.Request":
            counts["external_attempts"] += 1
            raise RuntimeError("network-client-refused")
    sys.addaudithook(audit)
    return counts


def run(base, binary, out):
    counts = offline_guard()
    builds = decode((base/"BUILDS.json").read_bytes())
    require(builds["first"] == builds["second"], "build-replay")
    tsa = historical_tsa.PublicTSA(STAMP)
    fx = test_subscription_adapter.SubscriptionAdapterTests()
    def members(f):
        paths = dict(quicknet_native=binary, client_closure=base/"a/clients.zip",
                     go_toolchain=base/"a/go_toolchain.json", blst_native_closure=base/"a/blst_native_closure.json")
        result = {}
        for role, path in paths.items():
            data = path.read_bytes()
            require(builds["first"][path.name] == [len(data),digest(data)], "build-member")
            result[role] = {"bytes":len(data),"sha256":digest(data)}
        f.lock["native_verifier"] = result["quicknet_native"]["sha256"]
        f.doc["venue_policy"] = f.put({"tsa":tsa.policy})
        return result
    fx.fixture_members = members
    with patch.object(test_harness, "T", STAMP-22):
        try:
            fx.setUp()
            exercise(fx, tsa, binary, out, counts)
        finally:
            fx.doCleanups()


def exercise(fx, tsa, binary, out, counts):
    f = fx.f
    ledger = f.tmp/"coordinator.sqlite"
    def journal():
        # The fixture trust reader never adopts a head from the submitted export or RPC ack.
        uri = fx.service.database.resolve().as_uri()+"?mode=ro"
        with closing(sqlite3.connect(uri, uri=True)) as db:
            row = db.execute("SELECT envelope FROM events ORDER BY sequence DESC LIMIT 1").fetchone()
            fx.trust.head = json.loads(row[0])["content_sha256"]
        proof, _ = f.proof()
        return proof, fx.trust
    def coordinator():
        return Coordinator(ledger, fx.adapter, fx.env, journal)
    crashes = [crash.lose_ack(fx, ledger, phase, journal) for phase in ("issue","reserve")]
    arms = []
    def arm(name, operation, hold):
        f.hold = hold
        f.now = STAMP-2
        arms.append(name)
        original = java_arms.original(f, name)
        ack = fx.tls.deliver(fx.adapter, name, original)
        return ack

    publication = {}
    def publish(pair, data):
        require(pair not in publication, "second-freeze")
        publication[pair] = data
        raise ConnectionResetError("lost-freeze-ack")
    venue = SimpleNamespace(read=publication.get, publish=publish)
    try:
        coordinator().run(arm, venue)
    except ConnectionResetError as exc:
        require(str(exc) == "lost-freeze-ack", "wrong-fault")
    frozen = coordinator().run(arm, venue)
    kinds = [e["kind"] for e in fx.events()]
    require(arms == list(freeze.ARMS) and len(publication) == 1
            and kinds == ["fixture_genesis",freeze.ISSUE,freeze.HOLD,freeze.CLOSE,freeze.CLOSE], "once-only")
    query, response = tsa.token(frozen, STAMP)
    cutoff = f.doc["freeze_before"]
    def time_at(limit):
        return timestamp(frozen,query,response,tsa.roots,tsa.policy,limit,max_accuracy_seconds=1)
    when = time_at(cutoff)
    raw, _, number = derive_round_lock(dict(f.doc, chain=CHAIN), frozen, query, response, when)
    selector = canonical(dict(decode(raw), schema="syn1-round-lock/1"))
    require(number == 1, "historical-round")
    archive = dict(archived_freeze_sha256=digest(frozen), archived_selector_sha256=digest(selector),
                   archive_utc=STAMP+1)
    evidence = dict(archive, query=query, response=response, roots=tsa.roots)
    args = dict(policy_raw=f.store[f.doc["venue_policy"]], chain=CHAIN, round_evidence=evidence,
                trusted_archive_pin=digest(canonical(archive)), verifier=binary)
    def reveal(now, fetch):
        return scoring.reveal(f.ctx, *journal(), utc_seconds=lambda:now, read_pulse=fetch, **args)
    early = Mock(side_effect=AssertionError("early fetch"))
    stops = [refused("early-pulse", lambda:reveal(GENESIS-1, early)),
             refused("exact-pulse", lambda:reveal(GENESIS, lambda _:dict(PULSE, round=2))),
             refused("pulse-signature", lambda:reveal(GENESIS, lambda _:dict(PULSE, signature="00"*48))),
             refused("tsa-late", lambda:time_at(STAMP)), refused("tsa-late", lambda:time_at(STAMP+1))]
    for dispatch_time in (cutoff-1, cutoff, cutoff+1):
        late_query, late_response = tsa.token(frozen, dispatch_time)
        late = dict(args, round_evidence=dict(evidence, query=late_query, response=late_response))
        stops.append(refused("tsa-late", lambda:scoring.reveal(
            f.ctx, *journal(), utc_seconds=lambda:GENESIS, read_pulse=early, **late)))
    early.assert_not_called()
    require(time_at(STAMP+2) == when, "deadline-inside")
    request = reveal(GENESIS, lambda _:PULSE)
    result = java_arms.score(f, request)
    summary = scoring.read_score(request, result, digest(result), f.store.__getitem__)
    require(decode(summary)["joint"] == {"both":1,"off_only":1,"on_only":0,"neither":0}, "score")
    proof, trust = journal()
    bindings = dict(f.bindings)
    blobs = ("entitlement_raw","evaluator_raw")
    for key in blobs:
        bindings[key] = f.put(bindings[key])
    require(counts["external_attempts"] == 0, "external-attempt")
    with closing(sqlite3.connect(ledger.resolve().as_uri()+"?mode=ro", uri=True)) as db:
        require(db.execute("PRAGMA integrity_check").fetchone() == ("ok",), "effects-integrity")
        observed = dict(db.execute("SELECT name,output FROM effects WHERE pair=?", (f.doc["pair"],)))
    events = fx.events()
    expected = dict(issue=events[1]["content_sha256"], reserve=events[2]["content_sha256"],
                    off=events[3]["content_sha256"], on=events[4]["content_sha256"], freeze=digest(frozen))
    require(observed == expected, "effects-reconciliation")
    records = dict(transport="public-local-dummy", network=counts, bindings=bindings,
                   coordinator_db=f.put(ledger.read_bytes()), effects=observed, commitment=f.put(fx.raw), envelope=f.put(fx.env),
                   spki=f.put(fx.install.spki), lock=f.put(fx.lock_raw), review=fx.install.review_pin,
                   journal=f.put(proof), trusted_head=trust.head, tower_key=f.put(trust.public_key),
                   freeze=f.put(frozen), selector=f.put(selector), archive=f.put(archive), query=f.put(query),
                   response=f.put(response), roots=f.put(tsa.roots), request=f.put(request), result=f.put(result),
                   score=f.put(summary), crashes=crashes, refusals=stops, arms=arms)
    out.mkdir()
    (out/"objects").mkdir()
    for sha, data in f.store.items():
        require(digest(data) == sha, "object-name")
        (out/"objects"/sha).write_bytes(data)
    (out/"EVIDENCE.json").write_bytes(canonical(records))
    print("SYN1 PUBLIC DUMMY", digest(summary), "two coordinator process kills; local fixture venue")


def replay(binary, out, evidence_pin):
    raw = (out/"EVIDENCE.json").read_bytes()
    require(digest(raw) == evidence_pin, "review-anchor")
    m = decode(raw)
    def read(sha):
        from tools.posttran_beacon.schema import pin
        pin(sha)
        data = (out/"objects"/sha).read_bytes()
        require(digest(data) == sha, "object-name")
        return data
    bindings = dict(m["bindings"])
    for key in ("entitlement_raw","evaluator_raw"):
        bindings[key] = read(bindings[key])
    ctx = freeze.Context(read(m["commitment"]), bindings, read(m["lock"]), read, deployment_review=m["review"])
    # The known public fixture signer is never a production designation.
    from cryptography.hazmat.primitives import serialization
    from cryptography.hazmat.primitives.asymmetric import ec
    spki = ec.derive_private_key(17, ec.SECP256R1()).public_key().public_bytes(
        serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
    require(read(m["spki"]) == spki, "fixture-publisher")
    with patch.object(contract, "PUBLISHER", digest(spki)):
        signer.verify_envelope(read(m["commitment"]), read(m["envelope"]), bindings=bindings, spki=spki)
    trust = SimpleNamespace(public_key=read(m["tower_key"]), head=m["trusted_head"], signed_only=True)
    proof = decode(read(m["journal"]))
    require(freeze.project(ctx, proof, trust) == read(m["freeze"]), "freeze-replay")
    read(m["coordinator_db"])
    projection = decode(read(m["freeze"]))
    effects = dict(issue=projection["issue"], reserve=projection["reservation"], freeze=m["freeze"])
    effects.update({a:projection["arms"][a]["event"] for a in freeze.ARMS})
    require(m["effects"] == effects, "effects-replay")
    require([e["committed_event"] for e in m["crashes"]] == [effects["issue"],effects["reserve"]]
            and all(type(e["process_exit"]) is int and e["process_exit"] != 0 for e in m["crashes"]),
            "crash-readback")
    archive = decode(read(m["archive"]))
    require(digest(read(m["selector"])) == archive["archived_selector_sha256"], "selector-replay")
    args = dict(policy_raw=read(ctx.doc["venue_policy"]), chain=CHAIN, trusted_archive_pin=m["archive"],
                round_evidence=dict(archive, **{k:read(m[k]) for k in ("query","response","roots")}))
    request = scoring.scoring_request(ctx, proof, trust, **args, verifier=binary, pulse=PULSE)
    require(request == read(m["request"]), "request-replay")
    scored = decode(read(m["result"]))
    for i, row in enumerate(scored["rows"]):
        n = int(decode(request)["seed"][:4], 16)*2+i
        require(read(row["input"]) == str(n).encode()
                and read(row["reference_first"]) == read(row["reference_second"]) == str(2*n).encode(),
                "public-reference-replay")
        for arm in freeze.ARMS:
            read(row[arm]["digest"])
    result = scoring.read_score(request, read(m["result"]), m["result"], read)
    require(result == read(m["score"]), "score-replay")
    print("SYN1 OFFLINE REPLAY", digest(result))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["run","replay"])
    parser.add_argument("build", type=Path)
    parser.add_argument("evidence", type=Path)
    parser.add_argument("--evidence-sha256")
    args = parser.parse_args()
    import os
    binary = (args.build/"a"/("quicknet.exe" if os.name == "nt" else "quicknet")).resolve()
    if args.action == "run":
        run(args.build, binary, args.evidence)
    else:
        replay(binary, args.evidence, args.evidence_sha256)


if __name__ == "__main__":
    main()
