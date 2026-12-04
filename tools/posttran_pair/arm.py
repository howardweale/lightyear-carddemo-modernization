"""Attended arm sequencing; all ports belong to the operator supervisor, never the worker."""
from tools.posttran_pair.protocol import CAPS, HEX, fresh, hold, issue, publication_order, require, sha


def proposed(row, action, pair, arm, expected):
    require(row["action"] == action and row["arm"] == arm and row["operation"] == pair.operation and
            row["bindings"] == expected, "proposal-changed")
    return row


def run(position, supervisor):
    require(position in ("first","second"), "position")
    pair = supervisor.verify_pair()  # real publication readback, funding, caller, qualification and window
    order = publication_order(pair.publication_bytes, pair.publication_digest)
    arm = order[0 if position == "first" else 1]
    supervisor.report(f"{position.upper()} {arm} {pair.operation}")
    if position == "second":
        supervisor.verify_first_closure(order[0])
    supervisor.verify_inputs(arm)
    supervisor.verify_tier_and_rates()
    # Enforce configuration even before the first stateful arm step.
    from tools.posttran_pair.spend import authenticate, pair_plan
    plan = pair_plan(pair.id, pair.publication_bytes, pair.publication, pair.client)
    def check_tower():
        return authenticate(plan, pair.spend_contract, pair.staged_proof,
                            authority_required=pair.authority_required)
    proof_event = check_tower()
    # Exclusive arm directory established against pair + position, before any decision or send.
    root = supervisor.open_new_arm(arm)
    draft = supervisor.prepare(arm)
    binds = supervisor.review_bindings(draft)
    require(binds["asset"] == pair.publication_digest and all(HEX.fullmatch(v) for v in binds.values()),
            "publication-join")
    row = proposed(supervisor.decision("issue-seal-preflight"), "issue-seal-preflight", pair, arm, binds)
    issue(root, row, row["action"], confirm=supervisor.confirm, report=supervisor.report)
    approval = draft.approval_bytes
    require(sha(approval) == binds["approval"], "issued-approval")
    fresh(root, "APPROVAL.json", approval)
    expected = tuple(binds[k] for k in ("binding","intent","approval"))
    require(supervisor.seal(root) == expected, "seal-readback")
    ready = supervisor.preflight(root)
    require(ready.joins == expected, "preflight-readback")
    balance = supervisor.arm_balance(arm)
    require(balance.reservable == sum(map(hold, CAPS)) == 37664000 and
            balance.pair_reserved <= 75328000, "reservation")
    binds = {**binds, "preflight":ready.digest, "balance":balance.digest}
    launch = proposed(supervisor.decision("launch"), "launch", pair, arm, binds)
    issue(root, launch, "launch", confirm=supervisor.confirm, report=supervisor.report)
    supervisor.verify_fresh_at_claim(launch, ready)
    require(check_tower() == proof_event, "spend-proof-changed")
    supervisor.claim_once(arm, ready)
    # Supervisor owns single-use budget ledger, provider child, candidate isolation and closure.
    # Exception must escape this frame, including ambiguous send/close. No retry loop.
    return supervisor.measure_and_close(arm, root)


def qualify(supervisor):
    supervisor.require_dummy_namespace()
    supervisor.verify_inputs("graph-on")
    supervisor.verify_inputs("graph-off")
    supervisor.require_sandbox_and_no_routes()
    combined = 0
    for arm in ("graph-on","graph-off"):
        ledger = supervisor.measure_public_fake(arm)
        require(len(ledger) == 12, "slot-count")
        for slot, row in enumerate(ledger):
            require(row["slot"] == slot and row["hold"] == hold(CAPS[slot]) and
                    row["pipe_counts"] == row["pipe_generations"] == 1 and row["external_sends"] == 0,
                    "offline-slot")
        subtotal = sum(row["hold"] for row in ledger)
        require(subtotal == 37664000, "offline-arm")
        combined += subtotal
    require(combined == 75328000, "offline-pair")
    supervisor.verify_no_routes_through_cleanup()
    return combined
