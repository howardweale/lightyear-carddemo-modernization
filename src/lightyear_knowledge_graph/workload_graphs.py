"""Synthetic Discovery mappings. Only public summaries and source locators leave the lab."""
from __future__ import annotations

from .model import KnowledgeGraph, evidence
from .ontology import ontology_identity
from .validation import validate_graph


WORKLOAD = "modernization_workload"
RULE = "business_rule"
SCENARIO = "verification_scenario"
SPEC = "source_file"
CODE = "implementation"
SERVICE = "service"
STORE = "data_store"
CLIENT = "client"
LIBRARY = "software_dependency"
EVENT = "event"
CONTROL = "controller"


def _relation(label, purpose, *pairs, dependency=False):
    return dict(label=label, purpose=purpose, category="dependency" if dependency else "coverage",
                direction="source to target", evidence_policy="endpoint-or-edge",
                allowed_pairs=[list(pair) for pair in pairs])


# Edges used for change impact point from a consumer to its dependency.
RELATIONS = {
    "ENTRYPOINT": _relation("starts at", "First request in the workload.", (WORKLOAD, CLIENT)),
    "HAS_RULE": _relation("has rule", "Constraint on the workload.", (WORKLOAD, RULE)),
    "HAS_SCENARIO": _relation("has check", "Recorded synthetic checkpoint.", (WORKLOAD, SCENARIO)),
    "CALLS": _relation("calls", "Request to the downstream service.", (CLIENT, SERVICE),
                       (SERVICE, SERVICE), dependency=True),
    "DEPENDS_ON": _relation("uses", "Shared contract or required data.", (SERVICE, LIBRARY),
                            (SERVICE, STORE), (CONTROL, STORE), dependency=True),
    "ENFORCES": _relation("enforces", "Rule enforced by this component.", (SERVICE, RULE),
                          (LIBRARY, RULE), (CONTROL, RULE), dependency=True),
    "MEASURES": _relation("measures", "Limit observed by the caller.", (CLIENT, RULE), dependency=True),
    "INCLUDES": _relation("includes", "The inner budget must fit within the outer limit.",
                           (RULE, RULE), dependency=True),
    "DERIVED_FROM": _relation("defined in", "Document defining the rule.", (RULE, SPEC), dependency=True),
    "IMPLEMENTED_BY": _relation("implemented by", "Concrete code for this behavior.",
                                (RULE, CODE), (SERVICE, CODE), (CONTROL, CODE), dependency=True),
    "VERIFIED_BY": _relation("checked by", "Check exercising the linked behavior, including failures.",
                              (RULE, SCENARIO), (SERVICE, SCENARIO), (CONTROL, SCENARIO)),
    "TRANSFERS": _relation("transfers", "Controller changes the active writer.", (CONTROL, RULE), dependency=True),
    "EMITS": _relation("emits", "A successful hold writes an outbox event.", (STORE, EVENT)),
    "CONSUMES": _relation("consumes", "SQL reader depends on the event contract.", (SERVICE, EVENT), dependency=True),
    "PROJECTS": _relation("feeds", "A committed outbox supplies the projection.", (STORE, SERVICE)),
}
ONTOLOGY = dict(ontology_id="lightyear:synthetic-discovery", schema_version="1.0", relations=RELATIONS)
DEPENDENCIES = tuple(name for name, spec in RELATIONS.items() if spec["category"] == "dependency")


def _ref(path, first, last, symbol):
    return path, first, last, symbol


CHECKOUT = _ref("CheckoutApplication.java", 51, 94, "CheckoutApplication.checkout")
BUDGET = _ref("CheckoutApplication.java", 34, 34, "BUDGET")
PRICING = _ref("PricingApplication.java", 23, 29, "PricingApplication.quote")
CHARGE = _ref("Pricing.java", 14, 29, "Pricing.calculate / applyRate")
CONTRACT = _ref("Contract.java", 17, 31, "Contract.violation")
CLOCK = _ref("overlap.py", 104, 171, "on_time / read_response")
TIMING = _ref("TIMED.txt", 21, 29, "Caller acceptance")
ORDER = _ref("inventory.sql", 57, 84, "wh.reserve / operation key")
OWNER = _ref("inventory.sql", 66, 73, "wh.reserve / ownership lock")
LOGIN = _ref("transfer.py", 205, 208, "L2 and L3 login check in the disposable schema")
LEDGER = _ref("inventory.sql", 88, 108, "wh.reserve / stock, reservation and outbox")
HANDOFF = _ref("handover.sql", 15, 38, "wh.advance")
RECOVER = _ref("crash.py", 88, 112, "transact / reconcile committed owner")
DELIVER = _ref("inventory.sql", 135, 154, "wh.consume")


def _retail(add, connect):
    add("root", WORKLOAD, "Checkout and pricing", "Java migration", "Upgrade the pair and rehearse rollback.",
        [_ref("TIMED.txt", 7, 10, "Release combinations")], [2, 0], status="Rehearsed", scope="Synthetic")
    add("caller", CLIENT, "Caller", "POST /checkout", "Time the entire response, including connection setup.",
        [CLOCK], [2], clock="Monotonic", stop="Last framed byte")
    add("checkout", SERVICE, "Checkout", "Java 17 → 21", "Validate the order before requesting a single price.",
        [CHECKOUT, _ref("pom.xml", 8, 17, "Upgrade parent"), _ref("DEADLINE.txt", 14, 17, "Version pairs")],
        [2, 1, 0], endpoint="POST /checkout", spring_boot="2.7.18 → 3.5.0", upgrade="2.0.2",
        rollback="1.0.1", original="1.0.0 · stalls recorded")
    add("pricing", SERVICE, "Pricing", "POST /quote", "Compute a quote in the requested currency.",
        [PRICING, CHARGE], [2], upgrade="2.0.1", rollback="1.0.0", currencies="USD, EUR")
    add("deadline", RULE, "Caller deadline", "2.00 seconds", "The complete response must arrive within two seconds.",
        [TIMING, CLOCK], [2, 0], limit_ms=2000, inclusive=True, remaining_ms="≈193 at the slowest checkout")
    add("budget", RULE, "Pricing budget", "1.80 seconds", "Leave 200 ms for the rest of checkout. Headers alone do not stop the timer.",
        [BUDGET, CHECKOUT], [1], limit_ms=1800, expires="503 · PRICING_UNAVAILABLE")
    add("starter", LIBRARY, "Pricing starter", "Shared contract", "Both services validate identical order fields in the same order.",
        [CONTRACT, _ref("OrderBodyAdvice.java", 32, 42, "Bound oversized integers")], [2],
        artifact="pricing-starter", upgrade="2.0.1", rollback="1.0.0")
    add("validation", RULE, "Order validation", "HTTP 400", "Reject a bad SKU before checking quantity, tier and currency.",
        [CONTRACT], [2], quantity="1–1,000", sku="PEN, BAG, KIT", tier="BASIC, GOLD", invalid_order="No quote request")
    add("amount", RULE, "Discount and tax", "Exact cents", "Add discount rates, round once, then tax the discounted amount.",
        [CHARGE], [2], gold="5%", bulk="2.5% from 10 units", tax="USD 8.25% · EUR 20%", rounding="Half up")
    add("contract", SPEC, "Order and quote contract", "Specification", "Fixed order fields, error precedence and price calculation.",
        [_ref("contract.txt", 3, 5, "Public API contract")], [])
    add("timing", SPEC, "Deadline specification", "Acceptance", "Measure until body completion, before parsing JSON.",
        [TIMING, _ref("DEADLINE.txt", 24, 29, "Controller budget")], [])
    add("clock", CODE, "Caller timer", "Python", "An incomplete or late response fails the caller check.",
        [CLOCK], [2], unit="Nanoseconds")
    add("exchange", CODE, "Quote exchange", "Java", "Wait for the response body within the remaining budget. Cancel unfinished work.",
        [CHECKOUT, _ref("rollback/CheckoutApplication.java", 50, 91, "Rollback controller")], [1], retries=0)
    add("validate", CODE, "Contract.violation", "Java", "Check quantity using an arbitrary precision integer before conversion.",
        [CONTRACT], [2], field_type="BigInteger")
    add("calculate", CODE, "Pricing.calculate", "Java", "Compute gross, discount, subtotal and tax in whole cents.",
        [CHARGE], [2], rate_unit="Basis points")
    connect("caller", "CALLS", "checkout")
    connect("checkout", "CALLS", "pricing")
    connect("checkout", "ENFORCES", "budget")
    connect("caller", "MEASURES", "deadline")
    connect("deadline", "INCLUDES", "budget")
    connect("pricing", "DEPENDS_ON", "starter")
    connect("checkout", "DEPENDS_ON", "starter")
    connect("starter", "ENFORCES", "validation")
    connect("pricing", "ENFORCES", "amount")
    connect("checkout", "IMPLEMENTED_BY", "exchange")
    connect("pricing", "IMPLEMENTED_BY", "calculate")
    connect("checkout", "VERIFIED_BY", "check0", "check1", "check2")
    return {"deadline": ("timing", "clock", 2), "budget": ("timing", "exchange", 1),
            "validation": ("contract", "validate", 2), "amount": ("contract", "calculate", 2)}


def _logistics(add, connect):
    add("root", WORKLOAD, "Reserve the last unit", "Stock ownership", "Protect one stock promise across a writer handoff.",
        [_ref("SCOPE.txt", 4, 17, "Warehouse boundary")], [0, 1, 2], status="Rehearsed", scope="Synthetic")
    add("order", CLIENT, "Order", "Stable order key", "Retry a lost reply using the original operation key.",
        [ORDER], [0], warehouse="W1", sku="S1", available_at_start=1)
    add("writer", SERVICE, "Stock writer", "One active owner", "Check writer and epoch before replay or a fresh reservation.",
        [OWNER, LOGIN, _ref("writer.go", 13, 24, "Go proposed writer adapter")], [1, 0, 2],
        legacy="wh.legacy_order", proposed="wh.proposed_order", scope="Handoff fixtures")
    add("ledger", STORE, "Stock ledger", "PostgreSQL", "The decision, successful hold and outbox event commit together.",
        [LEDGER], [0, 2], database="PostgreSQL 16", tables="stock, operation, reservation, outbox")
    add("controller", CONTROL, "Controller", "Handoff recovery", "A new connection reads the persisted owner after losing the controller client.",
        [HANDOFF, _ref("recovery.sql", 4, 8, "wh.transfer_status"), RECOVER], [2, 1],
        before_commit="Resume once", after_commit="Keep the committed switch", database="Stayed up")
    add("version", RULE, "Owner version", "2 → 3", "After handoff, reject the old writer even with a saved order key.",
        [OWNER, LOGIN, HANDOFF], [1, 2], prior="legacy · 2", current="proposed · 3", denial="STALE")
    add("reader", SERVICE, "Outbox reader", "Applied once", "Poll the SQL outbox and reject duplicates. No broker was involved.",
        [_ref("reader.go", 38, 68, "Go reader"), DELIVER], [2, 0], transport="SQL", mode="One pass")
    add("key", RULE, "Order replay", "Idempotency", "Same operation and quantity return the recorded outcome. Changed quantity conflicts.",
        [ORDER], [0, 2], changed_quantity="CONFLICT", retry="New transport ID")
    add("capacity", RULE, "No overselling", "Stock limit", "Only reserve if enough units remain in the warehouse.",
        [LEDGER], [0], accepted="HELD", insufficient="REJECTED")
    add("dedup", RULE, "Duplicate delivery", "Event identity", "A repeated delivery must leave the projection unchanged.",
        [DELIVER], [2], outcome="applied → duplicate")
    add("event", EVENT, "InventoryHeld", "Outbox event", "A successful reservation emits a versioned stock snapshot.",
        [_ref("inventory.sql", 100, 108, "wh.outbox payload")], [2], identity="event_id", sequence="stock_version")
    add("handoff", SPEC, "Transfer contract", "Specification", "Wait for the prior operation, reconcile the ledger and advance exactly once.",
        [_ref("L2.txt", 3, 18, "Owner transfer")], [])
    add("contract", SPEC, "Reservation contract", "Specification", "One warehouse and one unit. Replay must preserve the first outcome.",
        [_ref("SCOPE.txt", 32, 47, "Race and replay")], [])
    add("reserve", CODE, "wh.reserve", "PostgreSQL", "Lock the owner, serialize by order, check the digest and update stock conditionally.",
        [ORDER, LOGIN, LEDGER], [0, 1], lock="Shared owner lock and per-order transaction lock")
    add("advance", CODE, "wh.advance", "PostgreSQL", "Acquire exclusive ownership, reconcile and change writer and version together.",
        [HANDOFF], [1, 2], lock="FOR UPDATE")
    add("consume", CODE, "wh.consume", "PostgreSQL", "Check the inbox and stock version before applying the next event.",
        [DELIVER], [2], tables="inbox, projection")
    connect("order", "CALLS", "writer")
    connect("writer", "DEPENDS_ON", "ledger")
    connect("controller", "TRANSFERS", "version")
    connect("writer", "ENFORCES", "version", "key", "capacity")
    connect("ledger", "PROJECTS", "reader")
    connect("ledger", "EMITS", "event")
    connect("reader", "CONSUMES", "event")
    connect("reader", "ENFORCES", "dedup")
    connect("controller", "DEPENDS_ON", "ledger")
    connect("controller", "IMPLEMENTED_BY", "advance")
    connect("controller", "VERIFIED_BY", "check2", "check1")
    connect("writer", "IMPLEMENTED_BY", "reserve")
    connect("writer", "VERIFIED_BY", "check0", "check1", "check2")
    return {"version": ("handoff", "advance", 1), "key": ("contract", "reserve", 0),
            "capacity": ("contract", "reserve", 0), "dedup": ("contract", "consume", 2)}


CATALOG = {
    "retail": dict(
        name="Retail", title="Checkout and pricing", question="Can we upgrade either service and still return the complete quote on time?",
        overview=["caller", "checkout", "pricing", "deadline", "budget", "starter"],
        records=[
            ("Original rollback", "Issue observed",
             "Checkout 1.0.0 stalled twice per reset. Some checkout 2.0.1 responses also exceeded the caller limit. Restoring the original checkout left this risk in place.",
             [["4","Original stalls"],["2","Clean resets"],["2.00 s","Caller limit"]], "checkout",
             [["Pricing first","The old checkout waited for the missing body."],["Checkout rollback","Restoring the original checkout exposed the stall again."]]),
            ("Final byte controls", "Expected responses",
             "A delayed final byte tests the difference between receiving headers and receiving a complete response. Both revised versions returned the expected results.",
             [["1.80 s","Pricing budget"],["10 of 10","Stalls returned 503"],["1,807.48 ms","Longest checkout"]], "budget",
             [["1.60 s delay","200 · Complete quote"],["1.95 s delay","503 · Pricing unavailable"],["3.30 s delay","503 · Pricing unavailable"]]),
            ("Timed rehearsal", "Checks matched",
             "The corrected checkout rolled back from 2.0.2 to 1.0.1 before pricing returned from 2.0.1 to 1.0.0. Both resets covered all four old and new combinations.",
             [["2,042","Checks matched"],["1,295","Checkout calls"],["0","Calls over 2 s"]], "pricing",
             [["Reset one","914 checks including both rollback steps"],["Reset two","914 checks on clean fixtures"],["Supplement","214 validation and fault checks"]]),
        ],
        tasks=[
            ("Qualify the common rollback",
             "Independently verify the corrected checkout 1.0.1 with pricing and starter 1.0.0. Keep the original failure visible.", "checkout"),
            ("Reconcile every caller",
             "Bind consumers, scheduled jobs and build dependencies to an owner before narrowing the scope.", "starter"),
            ("Prepare a fair comparison",
             "Give two eligible teams the same starting pair and independent acceptance tests. Freeze time and cost limits before assigning Lightyear.", "deadline"),
        ],
        conclusion="The corrected pair met the caller deadline in this rehearsal. The original checkout remains unsuitable for the tested stall. The proposed trial has no effort or savings result.",
    ),
    "logistics": dict(
        name="Logistics", title="Reserve the last unit", question="Can a writer hand over stock without losing or duplicating a reservation?",
        overview=["order", "writer", "ledger", "controller", "version", "reader"],
        records=[
            ("Last-unit race", "One reservation",
             "One hundred orders competed for one unit. Order 5 lost the first reply and recovered its original hold on retry. All 99 rejections stayed rejected.",
             [["100","Orders"],["1","Hold"],["99","Stable rejections"]], "order",
             [["Initial race","One hold committed before the reply was lost."],["Replay","All 100 orders retried without consuming a second unit."]]),
            ("Ownership transfer", "Old writer fenced",
             "The controller waited behind the existing write in both handoffs. The queued legacy request then waited for the switch and was rejected as stale.",
             [["2","Handoffs"],["56","Permission denials"],["0","Late legacy ledger writes"]], "version",
             [["Order 1 asks for one","Order 1 held the unit. Order 2 was rejected."],["Order 1 asks for two","Order 1 stayed rejected. Order 2 held the unit."]]),
            ("Controller crash", "Recovery verified",
             "The controller client was killed before or after commit. A fresh connection used the persisted owner to decide what to do. PostgreSQL stayed up.",
             [["4 of 4","Cases recovered"],["1 per case","Hold and event"],["0","Duplicate applications"]], "controller",
             [["Before commit · 2 cases","Ownership stayed at version 2. Recovery completed the transfer once."],["After commit · 2 cases","Version 3 was already committed. Recovery kept the existing switch."],["SQL redelivery","Each event was applied once. The next delivery was a duplicate."]]),
        ],
        tasks=[
            ("Map every stock writer",
             "Confirm who can write through legacy, administrative, import and scheduled paths.", "writer"),
            ("Define database recovery coverage",
             "Specify a separate database outage and restart exercise. These cases stopped only the controller client.", "controller"),
            ("Plan broker replay coverage",
             "Define producer, consumer and acknowledgement failures for a future broker test. Current evidence ends at SQL redelivery.", "reader"),
        ],
        conclusion="One reservation survived the race and each handoff case. Controller recovery used committed state. Database failure, Kafka recovery and live operations remain untested.",
    ),
}


CHECKS = {
    "retail": [
        _ref("DEADLINE.txt", 7, 10, "Historical observations"),
        _ref("supplement.py", 180, 205, "Delayed body and recovery controls"),
        _ref("overlap.py", 273, 314, "Caller checks and release pairings"),
    ],
    "logistics": [
        _ref("pilot.py", 151, 204, "Last unit and opposite-role replay"),
        _ref("transfer.py", 99, 155, "Interleaving and fencing"),
        _ref("crash.py", 70, 149, "Controller exit through SQL redelivery"),
    ],
}


def _location(key, ref):
    path, first, last, symbol = ref
    return dict(evidence(key, path, first, last, "curated-source-map", "asserted"), symbol=symbol)


def build_workload(key):
    """Use the common graph, identity and validation without changing the reference estate."""
    story = CATALOG[key]
    graph = KnowledgeGraph(f"discovery:{key}", [{"id": key, "name": story["title"]}],
                           ontology_identity(ONTOLOGY))
    ids = {}

    def add(slug, kind, name, caption, statement, refs, observations, **properties):
        props = dict(properties, statement=statement, caption=caption, visibility="shared",
                     customer_id=key, reference_fixture=True, checkpoints=observations)
        ids[slug] = graph.add_node(f"{kind}:{key}:{slug}", kind, name, properties=props,
                                   evidence_items=[_location(key, ref) for ref in refs])

    def connect(source, relation, *targets):
        for target in targets:
            src, dst = ids[source], ids[target]
            graph.add_edge(src, relation, dst, evidence_items=graph.nodes[src]["evidence"] +
                           graph.nodes[dst]["evidence"])

    for i, (title, status, description, stats, _, _) in enumerate(story["records"]):
        add(f"check{i}", SCENARIO, title, status, description, [CHECKS[key][i]], [i],
            results={label: value for value, label in stats})
    rules = {"retail": _retail, "logistics": _logistics}[key](add, connect)
    connect("root", "ENTRYPOINT", story["overview"][0])
    connect("root", "HAS_SCENARIO", "check0", "check1", "check2")
    for rule, (spec, implementation, scenario) in rules.items():
        connect("root", "HAS_RULE", rule)
        connect(rule, "DERIVED_FROM", spec)
        connect(rule, "IMPLEMENTED_BY", implementation)
        connect(rule, "VERIFIED_BY", f"check{scenario}")
    payload = graph.to_dict()
    if errors := validate_graph(payload, ONTOLOGY):
        raise ValueError(errors)
    return payload, ids
