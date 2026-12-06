"""Uninstalled Factory-Tower adapter for the POSTTRAN beacon mandate.

Only a trusted local service adapter supplies Installation and publication
observations. There is deliberately no HTTP route or provider client here.
"""
from datetime import datetime, timezone

from lightyear_control_tower.beacon_entitlement import ISSUED, refuse_legacy_authority
from lightyear_control_tower.verification import verify_journal
from lightyear_factory.tower_authority import configured_authority
from tools.posttran_beacon.audit import audit
from tools.posttran_beacon.history import publisher, signed_statement
from tools.posttran_beacon.mandate import mandate, tower_freeze
from tools.posttran_beacon.schema import (
    FREEZE_V3, PLAN_V3, canonical, digest, fields, pin, require,
)

HELD = "posttran_beacon_pair_reserved_v1"
CLOSED = "posttran_beacon_arm_closed_v1"
MACHINE = {"id": "posttran-beacon-authority", "kind": "service"}
ARMS = ("graph-on", "graph-off")


def authority_pin(install, public_key):
    """Stable designation digest. Journal heads advance; the verifier key is pinned."""
    return digest(canonical({"schema": "posttran-mandate-authority/1", "scope": "factory",
                             "purpose": install.purpose, "role": install.role,
                             "human_actor": install.actor_id, "publisher_spki": install.publisher_sha256,
                             "tower_key_pem": digest(public_key), "client": install.client_sha256}))


def grant(install, envelope, authority):
    """Installation-owned policy, designation, preflight and observer only."""
    require(install.role == "campaign-authorizer" and install.scope == "factory"
            and install.purpose == "posttran-beacon-pair", "publisher-role")
    require(isinstance(install.actor_id, str) and bool(install.actor_id)
            and install.pins["tower_authority"] == authority_pin(install, authority.public_key),
            "authority-designation")
    key = publisher(install.spki, install.publisher_sha256)
    signed = signed_statement(envelope, key)
    require(signed is not None and signed[0] == PLAN_V3, "mandate-signature")
    raw = signed[1]
    doc, _ = mandate(raw)
    require(doc["pins"] == install.pins and doc["chain"] == install.chain
            and doc["venue_id"] == install.venue_id, "installation-policy")
    commitment = digest(raw)
    args = install.reservation_audit_inputs(commitment)
    require(args.phase == "reservation" and args.plan_sha256 == commitment
            and args.policy_sha256 == install.pins["venue_policy"], "audit-input")
    venue = audit(args)
    require(venue["files"]["COMMITMENT.json"]["sha256"] == commitment, "publication")
    # These are startup-supplied local verifiers, never flags in the request.
    # The retirement barrier must fence every old launch capability before this
    # installation may act. A clean directory cannot establish that property.
    migration = install.verify_exclusive_entitlement(doc["funding"])
    rates = install.verify_current_flex_and_rate_caps(doc["spend"])
    pin(install.client_sha256)
    pin(migration)
    pin(rates)
    operations = {arm: digest(canonical(["posttran-beacon-arm/1", commitment, arm]))
                  for arm in ARMS}
    return doc, {"schema": "posttran-mandated-spend/1", "funding": doc["funding"],
                 "pair": doc["pair"], "commitment": commitment,
                 "issuer": install.publisher_sha256, "human_actor": install.actor_id, "spend": doc["spend"],
                 "dispatch": doc["dispatch"], "operations": operations,
                 "client": install.client_sha256, "migration": migration,
                 "rate_basis": rates}


def machine_events(events, kind, pair):
    rows = [event for event in events if event["kind"] == kind
            and event["payload"].get("pair") == pair]
    require(all(e["actor"] == MACHINE and e.get("session_id") is None for e in rows),
            "machine-event-origin")
    return rows


def governing():
    authority = configured_authority()
    require(authority is not None and authority.signed_only, "governing-authority")
    return authority


def clock_window(doc):
    now = datetime.now(timezone.utc).timestamp()
    require(doc["launch_not_before"] <= now < doc["launch_before"], "admission-window")


def locked_head(service, db, authority):
    require(service.scope == "factory" and service.public_key == authority.public_key,
            "governing-service")
    events = service.events(db)
    require(events and events[-1]["content_sha256"] == authority.head, "head-changed")
    return events


def issue(service, install, envelope):
    authority = governing()
    doc, expected = grant(install, envelope, authority)
    with service.transaction() as db:
        events = locked_head(service, db, authority)
        clock_window(doc)
        refuse_legacy_authority(events)
        require(not machine_events(events, ISSUED, doc["pair"]), "already-issued")
        event = service.append(db, ISSUED, expected, dict(MACHINE))
        journal = service.sign({"record_type": "tower-journal-export/1", "scope": "factory",
                                "events": [*events, event], "journal_head_sha256": event["content_sha256"]})
    return {"schema": "posttran-mandated-spend-proof/1", "event": event["content_sha256"],
            "journal": journal}


def verify_spend(proof, authority, expected):
    fields(proof, ("schema", "event", "journal"))
    require(proof["schema"] == "posttran-mandated-spend-proof/1", "proof-schema")
    events = verify_journal(proof["journal"], authority.public_key, scope="factory",
                            expected_head=authority.head)
    issued = machine_events(events, ISSUED, expected["pair"])
    require(len(issued) == 1 and issued[0]["content_sha256"] == proof["event"]
            and canonical(issued[0]["payload"]) == canonical(expected), "spend-binding")
    return issued[0]


def reserve(service, install, envelope, proof):
    # Independently refreshed deployment trust and backfill at the issued head.
    # Never bootstrap this from proof["journal"]["journal_head_sha256"].
    authority = governing()
    doc, expected = grant(install, envelope, authority)
    issued = verify_spend(proof, authority, expected)
    with service.transaction() as db:
        events = locked_head(service, db, authority)
        clock_window(doc)
        refuse_legacy_authority(events)
        require(not machine_events(events, HELD, doc["pair"]), "entitlement-consumed")
        return service.append(db, HELD, {
            "pair": doc["pair"], "issue": issued["content_sha256"],
            "operations": expected["operations"], "holds": doc["spend"]["arm_holds_micro_usd"],
        }, dict(MACHINE))


def project_freeze(raw, journal):
    """Derive every published byte from the original Tower events at a trusted head."""
    doc, _ = mandate(raw)
    require(doc["schema"] == PLAN_V3, "freeze-version")
    authority = governing()
    events = verify_journal(journal, authority.public_key, scope="factory", expected_head=authority.head)
    issued = machine_events(events, ISSUED, doc["pair"])
    held = machine_events(events, HELD, doc["pair"])
    closed = machine_events(events, CLOSED, doc["pair"])
    require(len(issued) == len(held) == 1 and len(closed) == 2, "closure-count")
    issue, hold = issued[0], held[0]
    require(issue["payload"]["commitment"] == digest(raw) and
            hold["payload"]["issue"] == issue["content_sha256"] and
            issue["sequence"] < hold["sequence"] and
            hold["payload"]["holds"] == doc["spend"]["arm_holds_micro_usd"] and
            hold["payload"]["operations"] == issue["payload"]["operations"], "closure-issue")
    arms, proofs, times = {}, {}, []
    for event in closed:
        payload = event["payload"]
        fields(payload, ("pair", "arm", "reservation", "result", "settled_micro_usd",
                         "further_sends_possible", "key_process_reaped"))
        arm = payload["arm"]
        require(arm in ARMS and arm not in arms and event["sequence"] > hold["sequence"]
                and payload["reservation"] == hold["content_sha256"]
                and payload["result"]["operation"] == hold["payload"]["operations"][arm]
                and payload["further_sends_possible"] is False and payload["key_process_reaped"] is True
                and type(payload["settled_micro_usd"]) is int
                and 0 <= payload["settled_micro_usd"] <= hold["payload"]["holds"][arm], "arm-closure")
        when = datetime.fromisoformat(event["occurred_at"])
        require(when.utcoffset() is not None, "terminal-zone")
        require(doc["launch_not_before"] <= when.timestamp() < doc["freeze_before"], "arm-time")
        times.append(int(when.timestamp()))
        arms[arm], proofs[arm] = payload["result"], event["content_sha256"]
    frozen = canonical({"schema": FREEZE_V3, "pair": doc["pair"], "funding": doc["funding"],
                        "commitment_sha256": digest(raw), "dispatch": doc["dispatch"],
                        "spend_proof": issue["content_sha256"], "closure_proofs": proofs,
                        "tower_closure": digest(canonical(proofs)), "arms": arms,
                        "terminal_utc_second": max(times)})
    tower_freeze(frozen, raw)
    return frozen
