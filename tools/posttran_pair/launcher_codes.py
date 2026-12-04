"""Additional reviewed public refusals in the paired launcher."""
from tools.posttran_pair.cli import PUBLIC_CODES

LAUNCHER_CODES = PUBLIC_CODES | frozenset("""
arm arm-claim arm-order arm-state arm-unsettled artifact-content artifact-kind
artifact-provenance backfill-contract backfill-id backfill-join build-fault
built-in-sandbox-unavailable closed-export-unavailable closing-network-check count-shape
deadline decision-event default-route excluded-jar excluded-source exclusions-pin
existing-spend-decision export-readback first-closure fresh-signing
governing-authority-missing hard-limit head-advanced helper-pin hold-readback
initial-authority issued-approval kernel-deny-unproved lineage-depth lineage-join
lineage-producer lineage-scope local-tower-response monitor-deadline offline-arm
offline-pair offline-slot operator-control-pin pair-identity pair-plan pair-source
pair-spend-proof position preflight-readback private-implementation proof-expired
proof-join proof-pair proof-set proof-size proof-source proposal-changed provider-refusal
public-cases public-dd-join public-evaluator-pins public-leaf public-path public-pin
public-score public-stream-join publication-join real-publication rehearsal-pin
requires-macos reservation reviewed-contract route-change route-event sandbox-child
seal-readback sends serializer-root settlement signing-role six-dd-and-streams slot-count
slot-deadline-or-cap slot-sequence spend-event spend-proof-changed spend-review-due
static-ingress truncated-record unconfigured-proof unsigned-request untrusted-event
usable-route-or-unknown-interface wire-replay worker-code worker-deadline
worker-deadline-or-jar worker-output
""".split())
