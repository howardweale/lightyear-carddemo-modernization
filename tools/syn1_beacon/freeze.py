"""Uninstalled subscription receipt adapter. Authentication and storage are caller-owned.

The trusted Tower caller supplies the authenticated peer, never an actor from request JSON.
The audit owns its original bytes before delivery. No service or launch route is installed.
"""
from datetime import datetime

from lightyear_control_tower.verification import verify_journal
from tools.posttran_beacon.schema import canonical, decode, digest, fields, pin, require
from .contract import SUBSCRIPTION, validate
from .terminal import operation, record, retained, terminal

ISSUE = "syn1_subscription_issued_v1"
HOLD = "syn1_pair_allowances_reserved_v1"
CLOSE = "syn1_harness_terminal_v1"
ARMS = ("off", "on")


class Context:
    def __init__(self, raw, bindings, lock_raw, read, *, deployment_review=None):
        self.doc = validate(raw, **bindings)
        require(self.doc["schema"] == SUBSCRIPTION, "subscription-only")
        self.study = decode(bindings["evaluator_raw"])
        require(digest(lock_raw) == self.doc["execution_lock"], "execution-lock")
        self.lock = decode(lock_raw)
        self.deployment_review = deployment_review
        if deployment_review is not None:
            from .deployment import reviewed_harness
            self.lock = reviewed_harness(self.lock, deployment_review, read)
        fields(self.lock, ("schema", "tower_key", "authority", "writers", "route", "harness",
                           "visible_policy", "recipe", "scorer", "native_verifier", "model_setting"))
        require(self.lock["schema"] == "syn1-harness-lock/1", "lock-version")
        for k in ("tower_key", "route", "harness", "visible_policy", "recipe", "scorer", "native_verifier", "model_setting"):
            pin(self.lock[k])
        fields(self.lock["writers"], ARMS)
        ids = [self.lock["authority"], *self.lock["writers"].values()]
        require(all(type(i) is str and i.strip() for i in ids) and len(set(ids)) == 3, "writer-alias")
        self.read = read
        self.commitment = digest(raw)

    def issue_payload(self):
        # The future installation verifies both originals independently ahead of admission.
        route = record(self.read, self.lock["route"])
        fields(route, ("schema", "subscription_auth", "paid_overage_disabled", "auth_readback",
                       "account_readback", "valid_from", "valid_until"))
        require(route["schema"] == "syn1-subscription-route/1" and route["subscription_auth"] is True
                and route["paid_overage_disabled"] is True and type(route["valid_from"]) is int
                and type(route["valid_until"]) is int and route["valid_from"] <= self.doc["launch_not_before"]
                and route["valid_until"] >= self.doc["freeze_before"], "subscription-route")
        auth = record(self.read, route["auth_readback"])
        account = record(self.read, route["account_readback"])
        fields(auth, ("subscription", "authentication", "metered_fallback"))
        fields(account, ("subscription", "paid_extra", "valid_until"))
        pin(auth["subscription"])
        require(auth["authentication"] == "subscription" and auth["metered_fallback"] is False
                and account["subscription"] == auth["subscription"] and account["paid_extra"] is False
                and type(account["valid_until"]) is int and account["valid_until"] >= route["valid_until"],
                "subscription-evidence")
        return dict(pair=self.doc["pair"], entitlement=self.doc["entitlement"], commitment=self.commitment,
                    execution_lock=self.doc["execution_lock"], route=self.lock["route"])

    def reservation_payload(self, issue):
        return dict(pair=self.doc["pair"], issue=issue, allowances={"off": 1, "on": 1},
                    operations={arm: operation(self.doc, arm) for arm in ARMS})

    def relevant(self, events, kind):
        return [e for e in events if e["kind"] == kind and e["payload"].get("pair") == self.doc["pair"]]

    def reservation(self, events):
        issues, holds = (self.relevant(events, k) for k in (ISSUE, HOLD))
        require(len(issues) == len(holds) == 1, "reservation-count")
        issue, hold = issues[0], holds[0]
        for event in (issue, hold):
            require(event["actor"] == service_actor(self.lock["authority"]), "authority-origin")
        require(issue["sequence"] < hold["sequence"] and canonical(issue["payload"]) == canonical(self.issue_payload())
                and canonical(hold["payload"]) == canonical(self.reservation_payload(issue["content_sha256"])),
                "reservation-binding")
        first, last = (event_time(e) for e in (issue, hold))
        require(self.doc["launch_not_before"] <= first <= last < self.doc["launch_before"], "reservation-window")
        return hold

    def checked(self, raw, arm, hold):
        obj = decode(raw)
        expected = terminal(self.doc, self.study, self.lock, arm, hold["content_sha256"], obj["audit"], self.read)
        require(raw == expected, "original-terminal")
        run = record(self.read, record(self.read, obj["audit"])["run_record"])
        require(event_time(hold) <= run["start"], "launch-before-reservation")
        return obj, run


def event_time(event):
    dt = datetime.fromisoformat(event["occurred_at"])
    require(dt.utcoffset() is not None, "event-zone")
    return int(dt.timestamp())


def service_actor(name):
    return {"id": name, "kind": "service"}


def deliver(ctx, service, authenticated_peer, original):
    """Call only from the trusted audit-to-Tower adapter. Transaction covers lookup and append."""
    obj = decode(original)
    arm = obj["arm"]
    require(arm in ARMS and authenticated_peer == service_actor(ctx.lock["writers"][arm]), "terminal-writer")
    require(service.scope == "factory" and digest(service.public_key) == ctx.lock["tower_key"], "tower-key")
    sha = digest(original)
    require(retained(ctx.read, sha) == original, "original-store")
    with service.transaction() as db:
        events = service.events(db)
        hold = ctx.reservation(events)
        _, run = ctx.checked(original, arm, hold)
        payload = dict(pair=ctx.doc["pair"], arm=arm, original=sha)
        previous = [e for e in ctx.relevant(events, CLOSE) if e["payload"]["arm"] == arm]
        if previous:
            require(len(previous) == 1 and previous[0]["actor"] == authenticated_peer
                    and previous[0]["payload"] == payload, "terminal-conflict")
            return previous[0]["content_sha256"]
        event = service.append(db, CLOSE, payload, authenticated_peer)
        if ctx.deployment_review is not None:
            require(run["end"] <= event_time(event) < ctx.doc["freeze_before"], "closure-time")
        return event["content_sha256"]


def project(ctx, journal, authority):
    """authority is supplied independently, after configured Factory head/backfill verification."""
    require(authority.signed_only and digest(authority.public_key) == ctx.lock["tower_key"], "trusted-key")
    pin(authority.head)
    events = verify_journal(journal, authority.public_key, scope="factory", expected_head=authority.head)
    hold = ctx.reservation(events)
    arms, times = {}, []
    for event in ctx.relevant(events, CLOSE):
        payload = event["payload"]
        fields(payload, ("pair", "arm", "original"))
        arm = payload["arm"]
        require(arm in ARMS and arm not in arms and event["sequence"] > hold["sequence"], "terminal-count")
        require(event["actor"] == service_actor(ctx.lock["writers"][arm]), "terminal-writer")
        original = retained(ctx.read, payload["original"])
        obj, run = ctx.checked(original, arm, hold)
        t = event_time(event)
        require(run["end"] <= t < ctx.doc["freeze_before"], "closure-time")
        times.append(t)
        arms[arm] = {k: obj[k] for k in ("operation", "arm_definition", "disposition", "translation",
                                         "visible", "closure", "accounting")}
        arms[arm].update(original=payload["original"], event=event["content_sha256"])
    require(set(arms) == set(ARMS), "terminal-count")
    return canonical(dict(schema="syn1-pair-freeze/1", pair=ctx.doc["pair"], commitment_sha256=ctx.commitment,
                          issue=hold["payload"]["issue"], reservation=hold["content_sha256"], arms=arms,
                          terminal_utc_second=max(times)))
