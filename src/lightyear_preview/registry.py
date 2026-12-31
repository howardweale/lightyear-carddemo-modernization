"""Curated projections for the isolated operator demonstration. No estate imports."""
from dataclasses import dataclass


@dataclass(frozen=True)
class Workload:
    estate: str
    problem: str
    workload: str
    name: str
    title: str
    question: str
    blocker: str
    checklist: tuple[str, ...]
    reader: str

    @property
    def scope(self):
        return self.estate, self.problem, self.workload


REGISTRY = (
    Workload("carddemo", "cards", "interest", "CardDemo", "Interest calculation",
             "Does a changed calculation preserve every cent?",
             "Synthetic illustration only. No customer accounts.",
             ("Match balances and cycle totals", "Check rounding at a cent boundary",
              "Confirm that the next cycle starts cleanly"), "paired"),
    Workload("idempiere", "orders", "invoice", "iDempiere", "Order to invoice",
             "Does the invoice still match the order after a retry?",
             "Example only. No ERP connection.",
             ("Identify invoice lines", "Reconcile quantity and tax",
              "Look for a second invoice after retry"), "erp"),
    Workload("cloudbank", "accounts", "decimal", "CloudBank", "Decimal precision",
             "Which account amounts survive a database change?",
             "Selected fields only. No cloud environment.",
             ("Pin the column definition", "Compare scale and sign",
              "Keep unsupported conversions visible"), "paired"),
    Workload("retail", "pricing", "mixed-versions", "Retail", "Pricing and checkout",
             "Can pricing and checkout change independently?",
             "Wider rollout on hold. The example availability-legacy dependency has no confirmed owner or target.",
             ("Map callers and scheduled jobs", "Identify the owner and target runtime",
              "Exercise the four old and new combinations", "Check the full response deadline and rollback"), "paired"),
    Workload("logistics-demo", "stock", "reserve-last-unit", "Logistics", "The last unit",
             "Can the warehouse change owners without reserving the last unit twice?",
             "Writer inventory incomplete. Live stock transfer remains blocked.",
             ("Map PHP and Ruby writers", "Include imports, scheduled jobs and admin paths",
              "Inspect the independent shelf count", "Check a retry after lost acknowledgement"), "rule"),
    Workload("apac", "stock", "report-enquiry", "APAC Accounting", "COBOL stock enquiry",
             "Can a new service reproduce the original report and enquiry?",
             "Public PC COBOL. Partial source map. No trusted original run.",
             ("Confirm rights and the original runtime", "Resolve copybooks and file formats",
              "Compare duplicate rows, locks and file status", "Keep display changes separate"), "paired"),
)
FIELDS = ("estate", "problem", "workload")
SCOPES = {w.scope: w for w in REGISTRY}


def inventory(records, edges, allowed):
    """Reconcile distinct identities first. Project only edges with two visible ends."""
    roots = {}
    for identity, scope in records:
        roots.setdefault(identity, set()).add(scope)
    mapped = {}
    quarantine = set()
    for identity, scopes in roots.items():
        if len(scopes) != 1 or next(iter(scopes)) not in SCOPES:
            quarantine.add(identity)
        elif next(iter(scopes)) in allowed:
            mapped[identity] = next(iter(scopes))
    visible = {(a, b) for a, b in edges if a in mapped and mapped[a] == mapped.get(b)}
    return mapped, quarantine, visible


def dependencies(workload, allowed):
    """Reconcile the synthetic checklist graph, withholding ambiguous references."""
    rows = []
    edges = []
    for w in REGISTRY:
        root = w.workload
        rows.append((root, w.scope))
        for index, _ in enumerate(w.checklist):
            key = (root, index)
            rows.append((key, w.scope))
            edges.append((root, key))
    # A deliberately unresolved source must never become an implicit CardDemo item.
    rows.append(("unresolved", None))
    edges.append(("interest", "unresolved"))
    _, _, links = inventory(rows, edges, allowed)
    root = workload.workload
    return [step for i, step in enumerate(workload.checklist) if (root, (root, i)) in links]


@dataclass(frozen=True)
class Observation:
    run: str
    sequence: int
    attempt: str
    observed: int
    required: int
    missing: tuple[str, ...] = ()
    differences: tuple[str, ...] = ()
    original_missing: tuple[str, ...] = ()
    candidate_missing: tuple[str, ...] = ()

    @property
    def status(self):
        if self.missing:
            return "Gap"
        return "Different" if self.differences else "Illustrative match"


@dataclass(frozen=True)
class Campaign:
    scope: tuple[str, str, str]
    campaign: str
    objective: str
    target: str
    sequence: int
    observations: tuple[Observation, ...]


# Only hand-authored, redacted synthetic fields. No graph, journal or production reader.
EXAMPLES = (
    Campaign(REGISTRY[0].scope, "rounding", "cycle", "demo", 1,
             (Observation("run-003", 3, "attempt-1", 5, 5, differences=("interest_cents",)),)),
    Campaign(REGISTRY[1].scope, "invoice", "retry", "demo", 2,
             (Observation("run-008", 8, "attempt-1", 4, 4),)),
    Campaign(REGISTRY[2].scope, "scale", "decimals", "demo", 3,
             (Observation("run-010", 10, "attempt-1", 0, 4, ("scale", "sign", "zero", "negative_zero"),
                          original_missing=("scale", "sign", "zero", "negative_zero")),
              Observation("run-011", 11, "attempt-1", 3, 4, ("negative_zero",),
                          original_missing=("negative_zero",)))),
    Campaign(REGISTRY[2].scope, "pending-sample", "decimals", "demo", 5, ()),
    Campaign(REGISTRY[4].scope, "race-01", "last-unit", "wh-east", 4,
             (Observation("run-017", 17, "attempt-1", 99, 101, ("reply_99", "final_stock"), ("hold_status",)),
              Observation("run-017", 18, "attempt-2", 100, 101, ("final_stock",)))),
)
