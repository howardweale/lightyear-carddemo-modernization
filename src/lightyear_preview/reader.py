"""GET-only, in-memory reader for explicitly scoped synthetic examples."""
from __future__ import annotations

import math
import re
import secrets
import time
from dataclasses import dataclass, field
from threading import RLock

from .pilots import walkthrough
from .projection import HISTORIES, registry_for, summarize
from .registry import EXAMPLES, FIELDS, REGISTRY, SCOPES, Campaign, Observation, dependencies

SCHEMA = "tower.read/1.5"
BASE = {"schema", "selection_generation", "request_sequence"}
SCOPE = {*FIELDS, "registry_revision", "reader"}
PAIR = {"navigation_id", "snapshot_id"}
PARENTS = {"campaigns": set(), "runs": {"objective", "target"},
           "attempts": {"objective", "target", "campaign", "run"},
           "evidence": {"objective", "target", "campaign", "run", "attempt"}}
REASONS = {400: "invalid", 401: "session", 403: "forbidden", 404: "unavailable",
           409: "stale", 503: "index_error"}


class Refusal(Exception):
    def __init__(self, code, reason=None):
        super().__init__(code)
        self.code = code
        self.reason = reason or REASONS[code]


@dataclass(frozen=True)
class Access:
    tenant: str
    actor: str
    epoch: str
    policy: str
    scopes: frozenset
    expires: float
    inspect: bool = True


@dataclass(frozen=True)
class Feed:
    position: int
    projected: int
    heartbeat: float
    revision: str
    rows: tuple[Campaign, ...]


@dataclass
class View:
    owner: Access
    scope: tuple
    revision: str
    rows: tuple[Campaign, ...]
    snapshot: str
    deadline: float
    expires_at: int
    as_of: int
    position: int
    cursors: dict = field(default_factory=dict)


def number(value):
    return bool(re.fullmatch(r"[1-9][0-9]{0,14}", value))


def opaque():
    return secrets.token_urlsafe(24)


def synthetic_feed():
    # Each request reads the immutable in-process fixture directly, without a replica.
    return Feed(1, 1, time.monotonic(), "examples-1", EXAMPLES)


def _identifier(value):
    return isinstance(value, str) and re.fullmatch(r"[A-Za-z0-9_./-]{1,100}", value)


def _validate(rows):
    campaigns, attempts, numbers = set(), set(), set()
    for c in rows:
        if (not isinstance(c, Campaign) or type(c.observations) is not tuple
                or type(c.sequence) is not int or c.sequence < 0
                or not all(map(_identifier, (c.campaign, c.objective, c.target)))):
            raise Refusal(503)
        key = (c.scope, c.campaign)
        if c.scope not in SCOPES or key in campaigns:
            raise Refusal(503)
        binding = ("demo", c.scope, SCOPES[c.scope].reader, c.objective, c.target)
        if HISTORIES.get(c.campaign) != binding:
            raise Refusal(503)
        campaigns.add(key)
        for a in c.observations:
            if (not isinstance(a, Observation) or type(a.sequence) is not int or a.sequence < 0
                    or not _identifier(a.run) or not _identifier(a.attempt)):
                raise Refusal(503)
            item = (key, a.run, a.attempt)
            if (type(a.missing) is not tuple or type(a.differences) is not tuple
                    or type(a.observed) is not int or type(a.required) is not int
                    or not 0 < a.required < 2**53
                    or item in attempts or (key, a.sequence) in numbers
                    or not 0 <= a.observed <= a.required
                    or a.required - a.observed != len(set(a.missing))
                    or len(a.missing) != len(set(a.missing))):
                raise Refusal(503)
            for side in (a.original_missing, a.candidate_missing, a.missing, a.differences):
                if (type(side) is not tuple or not all(map(_identifier, side))
                        or len(side) != len(set(side))):
                    raise Refusal(503)
            # A paired checkpoint needs both observations of the very same field.
            absent = set(a.original_missing) | set(a.candidate_missing)
            if absent != (set(a.missing) if SCOPES[c.scope].reader == "paired" else set()):
                raise Refusal(503)
            if len(a.differences) > a.observed or set(a.missing).intersection(a.differences):
                raise Refusal(503)
            attempts.add(item)
            numbers.add((key, a.sequence))


class Reader:
    """One isolated synthetic session. Callers supply current access on every read."""

    def __init__(self, access, feed=synthetic_feed, clock=time.monotonic):
        self.access = access
        self.feed = feed
        self.clock = clock
        self.lock = RLock()
        self.latest = None
        self.views = {}
        self.owners = {}
        self.current_owner = None
        self.context = None

    def _rotate(self, user):
        # One synthetic reader process serves one current sign-in. Invalidate on
        # every observed change, even if the same account is later restored.
        with self.lock:
            if user != self.current_owner:
                self.current_owner = user
                self.context = opaque() if user else None
                self.views.clear()
                self.owners.clear()

    def authorize(self, epoch):
        try:
            user = self.access()
        except Exception:
            self._rotate(None)
            raise Refusal(401) from None
        if (not isinstance(user, Access) or not all((user.actor, user.tenant, user.epoch, user.policy))
                or type(user.inspect) is not bool or type(user.scopes) is not frozenset
                or type(user.expires) not in (float, int) or not math.isfinite(user.expires)
                or user.expires <= self.clock()):
            self._rotate(None)
            raise Refusal(401)
        self._rotate(user)
        if user.epoch != epoch:
            raise Refusal(401)
        return user

    def _expire(self, now, user):
        for nav, view in list(self.views.items()):
            if view.deadline <= now or view.owner != user:
                del self.views[nav]
        # Retain only opaque ownership through session expiry to distinguish stale IDs.
        for token, (prior, expiry) in list(self.owners.items()):
            if expiry <= now or prior != user:
                del self.owners[token]
        if len(self.owners) > 8192:
            raise Refusal(503)

    def _visible(self, resource, q, user, registry):
        if resource not in {*PARENTS, "summary", "catalog"}:
            raise Refusal(404)
        scope = tuple(q.get(k) for k in FIELDS)
        if resource != "catalog" and all(scope):
            if scope not in registry:
                raise Refusal(404)
            if resource == "evidence" and not user.inspect:
                raise Refusal(403)
            if "reader" in q and q["reader"] != SCOPES[scope].reader:
                raise Refusal(404)
        for k in PAIR | {"cursor"}:
            if k in q and self.owners.get(q[k], (None,))[0] != user:
                raise Refusal(404)
        view = self.views.get(q.get("navigation_id"))
        if (view and view.owner == user and view.scope == scope and view.snapshot == q.get("snapshot_id")
                and resource in {"runs", "attempts", "evidence"}):
            # Only resolve supplied child identifiers in this authorized, pinned history.
            parents = [c for c in view.rows if all(not q.get(k) or getattr(c, k) == q[k]
                       for k in ("objective", "target", "campaign"))]
            if not parents and any(q.get(k) for k in ("objective", "target", "campaign")):
                raise Refusal(404)
            if q.get("run") or q.get("attempt"):
                if not any(all(not q.get(k) or getattr(a, k) == q[k] for k in ("run", "attempt"))
                           for c in parents for a in c.observations):
                    raise Refusal(404)
        return scope

    @staticmethod
    def _shape(resource, q):
        required, optional = BASE.copy(), set()
        if resource != "catalog":
            required |= SCOPE
        if resource in PARENTS:
            required |= PARENTS[resource]
            if resource == "campaigns" and "start" in q:
                required.add("start")
                if q["start"] != "1":
                    raise Refusal(400)
            else:
                required |= PAIR
                if resource != "evidence":
                    optional.add("cursor")
            if resource == "runs":
                optional.add("campaign")
        if (not required <= q.keys() <= required | optional or q["schema"] != SCHEMA
                or not all(number(q[k]) for k in BASE - {"schema"})
                or any(not re.fullmatch(r"[A-Za-z0-9_./-]{1,100}", v) for v in q.values())):
            raise Refusal(400)

    def read(self, resource, pairs, epoch, *, valid_request=True):
        with self.lock:
            user = self.authorize(epoch)
            context = self.context
        try:
            return self._read(resource, pairs, user, valid_request)
        finally:
            if self.authorize(epoch) != user or context != self.context:
                raise Refusal(403)

    def _read(self, resource, pairs, user, valid_request):
        with self.lock:
            if self.authorize(user.epoch) != user:
                raise Refusal(403)
            now = self.clock()
            self._expire(now, user)
            q = dict(pairs)
            registry = registry_for(user)
            scope = self._visible(resource, q, user, registry)
            if not valid_request or len(q) != len(pairs):
                raise Refusal(400)
            self._shape(resource, q)
            view = None
            filters = tuple(q.get(k) for k in ("objective", "target", "campaign", "run", "attempt"))
            start = 0
            if "navigation_id" in q:
                view = self.views.get(q["navigation_id"])
                if (not view or view.snapshot != q["snapshot_id"] or view.owner != user
                        or view.scope != scope or view.revision != q["registry_revision"]):
                    raise Refusal(409)
                if "cursor" in q:
                    position = view.cursors.get(q["cursor"])
                    if not position or position[0] != (resource, filters):
                        raise Refusal(409)
                    start = position[1]
            try:
                feed = self.feed()
            except Exception:
                # A feed timeout is distinct from a disconnected HTTP client.
                raise Refusal(503) from None
            if (not isinstance(feed, Feed) or type(feed.position) is not int
                    or type(feed.projected) is not int or min(feed.position, feed.projected) < 0
                    or type(feed.heartbeat) not in (int, float) or not math.isfinite(feed.heartbeat)
                    or not _identifier(feed.revision) or type(feed.rows) is not tuple):
                raise Refusal(503)
            if resource != "catalog" and feed.revision != q["registry_revision"]:
                raise Refusal(409)
            if feed.position != feed.projected or not 0 <= self.clock() - feed.heartbeat < 30:
                raise Refusal(503, "stale")
            if self.latest and (feed.position < self.latest.position or
                                (feed.position == self.latest.position and
                                 (feed.rows != self.latest.rows or feed.revision != self.latest.revision))):
                raise Refusal(503)
            try:
                _validate(feed.rows)
            except (TypeError, AttributeError, ValueError):
                raise Refusal(503) from None
            self.latest = feed
            current = tuple(c for c in feed.rows if c.scope == scope)
            result = {k: q[k] for k in BASE}
            result.update(resource=resource, read_context=self.context,
                          filters={k: q[k] for k in q if k not in BASE | SCOPE | PAIR},
                          registry_revision=feed.revision, index_state="healthy", status="ok",
                          reason="synthetic", allowed_actions=["inspect"] if user.inspect else [], scope={},
                          source_position=feed.position, newer_available=False,
                          as_of=int(time.time() * 1000))
            if resource == "catalog":
                result["items"] = [dict(zip(FIELDS, w.scope), name=w.name, title=w.title,
                                        reader=w.reader) for w in REGISTRY if w.scope in registry]
                if not result["items"]:
                    result["status"] = "empty"
            else:
                result["scope"] = {k: q[k] for k in SCOPE}
                if resource == "summary":
                    w = SCOPES[scope]
                    result.update(question=w.question, blocker=w.blocker,
                                  inventory=summarize(registry[scope], current),
                                  checklist=dependencies(w, registry))
                    pilot = walkthrough(user, w, registry[scope])
                    if pilot is not None:
                        result["pilot"] = pilot
                else:
                    if view is None:
                        if len(self.views) >= 128:
                            raise Refusal(503)
                        nav = opaque()
                        ttl = min(300, user.expires - now)
                        view = View(user, scope, feed.revision, current, opaque(), now + ttl,
                                    result["as_of"] + int(ttl * 1000), result["as_of"], feed.position)
                        self.views[nav] = view
                        for token in (nav, view.snapshot):
                            self.owners[token] = (user, user.expires)
                    else:
                        nav = q["navigation_id"]
                    result.update(navigation_id=nav, snapshot_id=view.snapshot,
                                  as_of=view.as_of, expires_at=view.expires_at, snapshot_position=view.position,
                                  newer_available=current != view.rows)
                    self._page(result, view, resource, filters, start)
            end = self.clock()
            if view:
                if end >= view.deadline:
                    raise Refusal(409)
                result["remaining_ms"] = int((view.deadline - end) * 1000)
            if not 0 <= end - feed.heartbeat < 30:
                raise Refusal(503, "stale")
            result.update(age_ms=int((end - feed.heartbeat) * 1000),
                          session_ms=int((user.expires - end) * 1000))
            return result

    def _page(self, result, view, resource, filters, start):
        key = "evidence" if resource == "evidence" else resource[:-1]
        rows = sorted(_items(view.rows, resource, filters),
                      key=lambda r: (-r["sequence"], r[key], r.get("campaign", "")))
        page = rows[start:start + 100]
        end = start + len(page)
        cursor = None
        if end < len(rows):
            dest = ((resource, filters), end)
            cursor = next((key for key, item in view.cursors.items() if item == dest), None)
            if cursor is None:
                cursor = opaque()
                view.cursors[cursor] = dest
                self.owners[cursor] = (view.owner, view.owner.expires)
        result.update(items=page, total=len(rows), returned=len(page), limit=100,
                      truncated=cursor is not None, next_cursor=cursor,
                      status="ok" if page else "empty")


def _items(campaigns, resource, filters):
    objective, target, campaign, run, attempt = filters
    if resource == "campaigns":
        return [{"campaign": c.campaign, "sequence": c.sequence,
                 "objective": c.objective, "target": c.target} for c in campaigns]
    selected = [c for c in campaigns if (c.objective, c.target) == (objective, target)
                and (campaign is None or c.campaign == campaign)]
    if not selected:
        raise Refusal(404)
    if resource == "runs":
        groups = {}
        for c in selected:
            for a in c.observations:
                groups.setdefault((c.campaign, a.run), []).append(a)
        # Registration order and unresolved observations survive a clean retry.
        return [dict(run=key, campaign=parent, sequence=min(a.sequence for a in rows),
                     status=_history_status(rows)) for (parent, key), rows in groups.items()]
    candidates = [a for a in selected[0].observations if a.run == run]
    if not candidates:
        raise Refusal(404)
    if resource == "attempts":
        return [dict(attempt=a.attempt, sequence=a.sequence, status=_history_status([a])) for a in candidates]
    for a in candidates:
        if a.attempt == attempt:
            reader = SCOPES[selected[0].scope].reader
            counts = {}
            if reader == "paired":
                counts = dict(original=a.required - len(a.original_missing),
                              candidate=a.required - len(a.candidate_missing), paired=a.observed,
                              original_missing=list(a.original_missing), candidate_missing=list(a.candidate_missing))
            return [dict(evidence=a.attempt, sequence=a.sequence, status=a.status, observed=a.observed,
                         required=a.required, missing=list(a.missing), differences=list(a.differences),
                         source="Synthetic fixture", reader=reader, **counts)]
    raise Refusal(404)


def _history_status(rows):
    gap = any(a.missing for a in rows)
    different = any(a.differences for a in rows)
    if gap:
        return "Gap · Different" if different else "Gap"
    return "Different" if different else "Illustrative match"
