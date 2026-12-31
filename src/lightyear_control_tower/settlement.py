"""Strict projection and independent settlement release check. No execution routes."""
from datetime import datetime
from hashlib import sha256
import re
import time

from lightyear_common.settlement import check, label
from lightyear_common.settlement_proof import signed, separate
from .decisions import digest, DecisionConflict
from .requests import confined, file_version, identifier, read_json
from .verification import verify_decision

ENTRIES = {"online", "dispute", "sweep"}
KIND = "settlement-acceptance"
FIELDS = ("schema", "bindings", "inventory", "captured", "receipt", "steps", "paths", "pairs",
          "gate", "graph_sha256", "evidence_sha256", "version", "issued_at", "expires_at")
STATE = {"balance", "frozen", "paid", "fee", "revision", "checkpoint", "receipt"}


class SettlementConflict(DecisionConflict):
    pass


def fingerprint(value):
    return isinstance(value, str) and re.fullmatch("[a-f0-9]{64}", value)


def structural(data):
    gate = data["gate"]
    check(set(gate) == {"complete", "gaps", "obligations"} and type(gate["complete"]) is bool
          and type(gate["obligations"]) is int and isinstance(gate["gaps"], list)
          and gate["obligations"] >= len(gate["gaps"]) and gate["complete"] == (not gate["gaps"]))
    for gap in gate["gaps"]:
        check(set(gap) == {"risk", "id"} and re.fullmatch("[A-Za-z0-9._/-]{1,255}", gap["id"]))
        r = gap["risk"]
        if r is not None:
            check(set(r) == {"owner", "consequence"} and r["owner"] in {"Review", "Operations", "Engineering"}
                  and r["consequence"] in {"Wrong payment", "Duplicate", "Missing evidence"})
    paths = data["paths"]
    check(len({p["id"] for p in paths}) == len(paths))
    for p in paths:
        check(set(p) == {"entry", "id", "line", "reason", "disposition", "reads", "writes", "unused", "observed"}
              and p["entry"] in ENTRIES and label(p["id"]) and type(p["line"]) is int and p["line"] > 0
              and p["disposition"] in {"included", "excluded", "unresolved"}
              and re.fullmatch("[a-zA-Z0-9_. -]{1,180}", p["reason"])
              and all(isinstance(p[k], list) and all(map(label, p[k]))
                      for k in ("reads", "writes", "unused", "observed")))
    steps = {s["id"]: s for s in data["steps"]}
    check(len(steps) == len(data["steps"]))
    for s in steps.values():
        check(set(s) == {"id", "entry", "commit", "ack", "changes", "predecessor"}
              and s["entry"] in ENTRIES and fingerprint(s["id"]) and fingerprint(s["predecessor"])
              and type(s["commit"]) is type(s["ack"]) is bool and isinstance(s["changes"], list)
              and set(s["changes"]) <= STATE and (s["commit"] or not s["changes"]))
    covered = set()
    for p in data["pairs"]:
        check(set(p) == {"branches", "winner", "prediction", "registration", "measure"}
              and len(p["branches"]) == 2 and fingerprint(p["prediction"]) and fingerprint(p["registration"])
              and (p["winner"] is None or label(p["winner"])) and label(p["measure"]))
        a, b = p["branches"]
        check(a and len(a) == len(b) and a != b and steps[a[0]]["predecessor"] == steps[b[0]]["predecessor"])
        for branch in (a, b):
            check(len(set(branch)) == len(branch) and {steps[i]["entry"] for i in branch} == ENTRIES
                  and all(steps[y]["predecessor"] == x for x, y in zip(branch, branch[1:])))
            covered.update(branch)
    included = [p for p in paths if p["disposition"] == "included"]
    return (gate["complete"] and bool(data["pairs"]) and all(p["winner"] for p in data["pairs"])
            and covered == set(steps) and {p["entry"] for p in included} == ENTRIES
            and any(p["writes"] for p in included) and not any(p["disposition"] == "unresolved" for p in paths)
            and gate["obligations"] >= 1 + len(steps) + sum(1 + len(p["writes"]) for p in included))


def _audit_status(policy, data, keys, now):
    """An offline auditor can attest to reproduction. This never grants a release."""
    if "offline" not in policy:
        return "not attested here"
    a = policy["offline"]
    check(set(a) == {"public_key_pem", "order", "verifier", "python", "cryptography", "attestation"}
          and fingerprint(a["order"]) and fingerprint(a["verifier"])
          and re.fullmatch(r"3\.(?:1[1-9]|[2-9]\d)\.\d+", a["python"])
          and re.fullmatch(r"46\.\d+\.\d+", a["cryptography"]))
    auditor = a["public_key_pem"].encode("ascii")
    separate(auditor, *keys)
    proof = signed(a["attestation"], auditor, ("schema", "review", "at", "result"))
    check(proof["schema"] == "settlement-audit/1" and proof["review"] == digest(data)
          and type(proof["at"]) is int and data["issued_at"] <= proof["at"] <= now)
    r = data["receipt"]
    expected = dict(schema="prism-audit/1", replay="reproduced", order=a["order"],
                    verifier=a["verifier"], receipt=r["content_sha256"], verdict=r["verdict"],
                    steps=r["steps"], differences=len(r["differences"]), python=a["python"],
                    cryptography=a["cryptography"], release_authorized=False)
    check(digest(proof["result"]) == digest(expected))
    return "auditor confirmed"


def inspect(data, policy, tower_key, scope, now):
    judge, observer, reviewer = [policy[k].encode("ascii") for k in
                                ("public_key_pem", "witness_key_pem", "review_key_pem")]
    separate(judge, observer, reviewer, tower_key)
    check(digest(data) == policy["sha256"])
    signed(data, reviewer, FIELDS)
    receipt = data["receipt"]
    signed(receipt, judge, ("schema", "bindings", "controls", "record_sha256", "witness_key_sha256",
                            "verdict", "steps", "differences"))
    b = data["bindings"]
    check(data["schema"] == "settlement-review/2" and receipt["schema"] == "prism-settlement/3"
          and receipt["witness_key_sha256"] == sha256(observer).hexdigest()
          and receipt["bindings"] == b == policy["bindings"] and b["scope"] == scope
          and set(b) == {"scope", "source", "candidate", "configuration", "challenge",
                         "legacy_binary", "legacy_decoder", "replacement_decoder"}
          and all(fingerprint(b[k]) for k in ("legacy_binary", "legacy_decoder", "replacement_decoder"))
          and b["legacy_decoder"] != b["replacement_decoder"]
          and re.fullmatch("[a-f0-9]{40}", b["source"])
          and data["version"] == policy["version"] and type(data["version"]) is int and data["version"] > 0
          and data["inventory"] == policy["inventory"] and receipt["controls"] == policy["controls"]
          and all(fingerprint(h) for h in (b["configuration"], b["candidate"], b["challenge"], data["inventory"],
                                          data["graph_sha256"], data["evidence_sha256"], receipt["controls"],
                                          receipt["record_sha256"]))
          and all(type(data[k]) is int for k in ("captured", "issued_at", "expires_at"))
          and 0 <= data["captured"] <= data["issued_at"] <= now < data["expires_at"] <= data["issued_at"] + 86400
          and receipt["verdict"] in {"equivalent", "divergent", "indeterminate"}
          and isinstance(receipt["differences"], list) and type(receipt["steps"]) is int)
    ready = (structural(data) and data["captured"] > 0 and receipt["steps"] > 0
             and not receipt["differences"] and receipt["verdict"] == "equivalent")
    audit_status = _audit_status(policy, data, (judge, observer, reviewer, tower_key), now)
    return dict(available=True, ready=bool(ready), replay=audit_status,
                gate=data["gate"], paths=data["paths"], steps=data["steps"],
                pairs=data["pairs"], version=data["version"], issued_at=data["issued_at"],
                expires_at=data["expires_at"],
                bindings=b, graph=data["graph_sha256"], digest=policy["sha256"],
                prism=dict(verdict=receipt["verdict"], steps=receipt["steps"],
                           differences=len(receipt["differences"]), controls=receipt["controls"],
                           witness=receipt["witness_key_sha256"], receipt=receipt["content_sha256"]))


def decisions(events):
    return [e for e in events if e["kind"] == "tower_decision" and e["payload"]["kind"] == KIND]


def review_versions(service, item_id):
    # Match the confined paths used by the inbox and projection. Metadata is
    # checked only within a single decision, never as a substitute for hashes.
    request = f"work/control-tower/requests/{service.scope}/{identifier(item_id)}.json"
    return (file_version(service.authority_path),
            file_version(confined(service.root, request, internal=True)),
            file_version(confined(service.root, "evidence/settlement-review.json")))


def prepare_acceptance(service, item, events):
    """Validate the pinned report and request before the writer transaction."""
    if item["evidence"] != {"settlement_report": "evidence/settlement-review.json"}:
        raise SettlementConflict("Settlement evidence incomplete or changed")
    versions = review_versions(service, item["id"])
    policy = service._authority().get("settlement")
    # The same report digest can appear in policies with different trust roots.
    # Validate against this exact snapshot and bind the entire policy at append.
    policy_digest = digest(policy)
    report = _view_for_policy(service, events, policy)
    if (report.get("ready") is not True or item["bound"]["settlement_report"] != report["digest"]
            or not policy or policy["sha256"] != report["digest"]
            or service.inbox.item(item["id"]) != item or review_versions(service, item["id"]) != versions):
        raise SettlementConflict("Settlement evidence incomplete or changed")

    def confirm():
        # The caller has already required the exact same verified event log.
        if (digest(service._authority().get("settlement")) != policy_digest
                or review_versions(service, item["id"]) != versions
                or not report["issued_at"] <= time.time() < report["expires_at"]):
            raise SettlementConflict("Settlement evidence incomplete or changed")
        return report["prism"]["receipt"]

    validation = {"receipt": report["prism"]["receipt"], "review": report["digest"],
                  "version": report["version"]}
    return validation, confirm


def view(service, events=None):
    return _view_for_policy(service, events, service._authority().get("settlement"))


def _operator(event, events, scope):
    p, actor, sid = event["payload"], event["actor"], event["session_id"]
    check(p["schema"] == "tower-decision/1" and p["kind_version"] == 1
          and p["channel"] == "control-tower" and p["scope"] == scope
          and p["outcome"] in {"accepted", "rejected"}
          and actor == p["actor"] and actor["kind"] == "human"
          and isinstance(actor["id"], str) and 0 < len(actor["id"]) <= 200
          and label(sid) and sid == p["session_id"] and isinstance(p["roles_held"], list)
          and "qualification-approver" in p["roles_held"])
    prior = events[:event["sequence"] - 1]
    roles = next((e["payload"]["roles"] for e in reversed(prior)
                  if e["kind"] == "roles_assigned" and e["payload"].get("scope") == scope
                  and e["payload"].get("actor_id") == actor["id"]), [])
    check(isinstance(roles, list) and set(p["roles_held"]) <= set(roles))
    session = [e for e in prior if e["session_id"] == sid and e["kind"] in {"session_started", "session_ended"}]
    check(len(session) == 1 and session[0]["kind"] == "session_started")
    start = session[0]
    check(start["actor"] == actor and start["payload"]["scope"] == scope
          and start["payload"]["authentication"] == p["authentication"]
          and datetime.fromisoformat(start["occurred_at"]) <= datetime.fromisoformat(event["occurred_at"])
          < datetime.fromisoformat(start["payload"]["expires_at"]))
    return actor["id"]


def _view_for_policy(service, events, policy):
    if policy is None:
        return {"available": False}
    try:
        data = read_json(confined(service.root, "evidence/settlement-review.json"))
        report = inspect(data, policy, service.public_key, service.scope, time.time())
        if events is None:
            with service.connect() as db:
                events = service.verified_events(db)
        history = decisions(events)
        prior = [e["payload"]["validation"] for e in history if e["payload"]["outcome"] == "accepted"]
        if prior:
            last = prior[-1]
            check(report["version"] > last["version"] or (
                report["version"] == last["version"] and report["digest"] == last["review"]
                and history[-1]["payload"]["outcome"] == "accepted"))
        # Project only a decision about this exact review. A verified signature on a
        # report cannot tell us whether a separate auditor reproduced its receipt.
        match = next((e for e in reversed(history)
                      if e["payload"]["bound"]["settlement_report"] == report["digest"]), None)
        decision, operator = "pending", None
        if match:
            operator = _operator(match, events, service.scope)
            payload = match["payload"]
            if payload.get("outcome") == "accepted":
                check(payload.get("validation") == dict(review=report["digest"],
                      receipt=report["prism"]["receipt"], version=report["version"]))
                decision = "accepted"
            else:
                decision = "not accepted"
        report["audit"] = dict(replay=report.pop("replay"), decision=decision, operator=operator,
                               release="separate check required")
        return report
    except (KeyError, IndexError, AttributeError, TypeError, ValueError, OSError):
        raise ValueError("Untrusted settlement evidence") from None


def require_release(proof, trusted_key, scope, fresh_head, policy, report, request, candidate, configuration):
    """Call immediately before handoff with independent current policy, head and artifact bytes."""
    check(fingerprint(fresh_head))
    v = inspect(report, policy, trusted_key, scope, time.time())
    check(v["ready"] and sha256(candidate).hexdigest() == v["bindings"]["candidate"]
          and sha256(configuration).hexdigest() == v["bindings"]["configuration"])
    check(request["scope"] == scope and request["kind"] == KIND
          and request["bound"] == {"settlement_report": v["digest"]})
    bound = dict(request["bound"], request=digest(request))
    if request.get("proposal_sha256"):
        bound["proposal"] = request["proposal_sha256"]
    decision = verify_decision(proof, trusted_key, KIND, bound,
                               expected_head=fresh_head, scope=scope, outcomes={"accepted"})
    latest = decisions(proof["journal"]["events"])[-1]
    _operator(latest, proof["journal"]["events"], scope)
    check(latest["content_sha256"] == proof["decision_sha256"]
          and decision["validation"] == {"version": v["version"], "receipt": v["prism"]["receipt"],
                                         "review": v["digest"]})
    return decision
