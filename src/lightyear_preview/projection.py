"""Synthetic registry. Resolve identities before applying the reader's visibility."""
from __future__ import annotations

from dataclasses import dataclass

from .registry import REGISTRY, SCOPES


@dataclass(frozen=True)
class Service:
    tenant: str
    scope: tuple[str, str, str]
    service: str
    root: str
    repository: str
    release: str
    configuration: str


# Labels are deliberately reused. None of these bindings is a path or a live revision.
_ROOTS = (
    ("carddemo", "interest", "ledger"),
    ("idempiere", "orders", "invoice"),
    ("cloudbank", "accounts", "ledger"),
    ("retail", "pricing", "checkout"),
    ("logistics-demo", "stock", "reservations"),
    ("apac", "stock", "report"),
)
SERVICES = tuple(
    Service("demo", w.scope, name, estate + "-" + name, "example-" + estate,
            "sample-1", "local-" + name)
    for w, (estate, *names) in zip(REGISTRY, _ROOTS)
    for name in names
    if w.estate == estate
)
LINKS = tuple((s.tenant, s.scope, s.root) for s in SERVICES)

# This registry is independent of the feed. A name or matching reader alone
# cannot move an existing campaign to a different workload.
HISTORIES = {
    "rounding": ("demo", ("carddemo", "cards", "interest"), "paired", "cycle", "demo"),
    "invoice": ("demo", ("idempiere", "orders", "invoice"), "erp", "retry", "demo"),
    "scale": ("demo", ("cloudbank", "accounts", "decimal"), "paired", "decimals", "demo"),
    "pending-sample": ("demo", ("cloudbank", "accounts", "decimal"), "paired", "decimals", "demo"),
    "race-01": ("demo", ("logistics-demo", "stock", "reserve-last-unit"), "rule", "last-unit", "wh-east"),
}


def resolve(services, links, tenant, allowed):
    """Partition distinct tenant roots into known and quarantined, then restrict visibility.

    Duplicate links do not add services. Even an unauthorized conflicting assignment
    prevents a root from acquiring an inferred owner. Never expose the rejected set.
    """
    by_root, by_name, claims = {}, {}, {}
    for row in services:
        if row.tenant == tenant:
            by_root.setdefault(row.root, set()).add(row)
            by_name.setdefault((row.scope, row.service), set()).add(row.root)
    for owner, scope, root in links:
        if owner == tenant:
            claims.setdefault(root, set()).add(scope)
    held = set()
    visible = {}
    for root in by_root.keys() | claims.keys():
        rows = by_root.get(root, set())
        if len(rows) != 1:
            held.add(root)
            continue
        row, = rows
        if (row.scope not in SCOPES or claims.get(root) != {row.scope}
                or len(by_name[row.scope, row.service]) != 1
                or not all((root, row.service, row.repository, row.release, row.configuration))):
            held.add(root)
        elif row.scope in allowed:
            visible.setdefault(row.scope, []).append(row)
    return {scope: tuple(sorted(items, key=lambda s: s.service))
            for scope, items in visible.items()}, held


def registry_for(user):
    # The demo tenant alone owns the sample catalog. No implicit fallback.
    visible, _ = resolve(SERVICES, LINKS, user.tenant, user.scopes)
    return visible


def summarize(services, campaigns):
    attempts = sum(len(c.observations) for c in campaigns)
    runs = {(c.campaign, a.run) for c in campaigns for a in c.observations}
    return dict(services=[s.service for s in services], campaigns=len(campaigns),
                runs=len(runs), attempts=attempts, source="Synthetic registry")
