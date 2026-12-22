# Factory control plane for parallel attested workers

**Design for review.** Howard approves a bounded plan for a set of jobs. The orchestrator dispatches its eligible jobs to at most N attested workers and records what happened. A separate verifier issues the verdict against the exact candidate and evidence. This branch includes a synthetic prototype with one public fixture, a local scheduler and a fake worker transport.

## Ownership

| Component | Responsibility |
|---|---|
| Control Tower | Show the proposed work, pins, requested capacity, verdicts and outstanding decisions. Capture Howard’s decision through the existing approval surface and display receipts by digest. |
| Admission and scheduler | Verify the original approval, its scope and expiry against the immutable plan. Admit only declared dependencies, permitted worker classes, data visibility and resource budgets. Select ready jobs in stable dependency/priority/job-ID order. |
| Dispatcher and workers | Reserve a slot and record a dispatch intent atomically. Deliver a fixed operation and content-addressed inputs. Each worker checks its assignment, presents fresh identity evidence and runs in a separate workspace with only its assigned public inputs. |
| Attestation verifier and verdict gate | Independently validate worker evidence against the trust policy named in the plan. Verify immutable outputs, cleanup evidence and every required gate result. Only the designated verdict issuer can produce the final gate receipt. |
| Journal and reconciler | Append decisions, claims, heartbeats, dispatch outcomes and receipt references. Recover state from the journal, reconcile ambiguous delivery and retain every attempt. Tower reads a projection of these events. |

The scheduling unit is one job from a plan Howard permits to proceed. The existing FactoryOrchestrator owns an individual work order’s internal workflow. A future adapter could invoke that workflow inside a worker permitted by that plan. WorkOrder supplies scope and bounds; GateRunner supplies deterministic checks. The proposed scheduler treats their reviewed interfaces as dependencies. Control Tower keeps its existing authority boundary. [Factory orchestrator](../src/lightyear_factory/orchestrator.py) · [Work orders](../src/lightyear_factory/contracts.py) · [Gates](../src/lightyear_factory/gates.py) · [Tower scope](control-tower-factory-scope.md) · [Cloud runner lifecycle](cloud-runner-design.md)

## Records and authority

Store canonical versioned records by SHA-256. The journal assigns a monotonically increasing sequence per run and records the previous event digest. Give the approval verifier, journal writer, worker and verdict issuer distinct identities and write permissions. Evidence blobs are immutable. Workers can append attempt evidence only under their own assignment. Keep secrets, machine paths and raw operator material out of public events.

| Record | Required bindings |
|---|---|
| Plan and job | Run ID, source commit/tree, work-order hash, fixed job IDs/dependencies, input hashes and lengths, allowed outputs, visibility, runtime and verifier pins, required gates, deadlines, per-job provider-spend caps, global N, run provider-spend cap and resource limits. Reject cycles, unknown dependencies and conflicting output ownership. |
| Decision | Original Howard decision reference/digest, authenticated issuer and scope, plan hash, permitted actions, attempt limits, inclusive start and exclusive expiry. Recheck at claim and dispatch. A Tower display state carries no execution authority. |
| Attempt | Run/job ID, unique attempt ID and fencing token, decision hash, slot and budget reservation, dispatch key, challenge nonce, lease deadline, worker identity and immutable input manifest. |
| Attestation | Issuer and trust-policy version, measured worker/runtime identity, challenge, attempt and fencing token, input manifest, evidence time/expiry and authenticated evidence. Reject stale challenges, replay, wrong measurements and mismatched scope. A self-reported digest alone cannot establish worker identity. |
| Result and verdict | Original attempt, hashes and lengths of outputs, closure/cleanup and termination evidence. Gate receipts bind source, policy, exact output, attestation and required checks. The run receipt names every required job and attempt selected under the plan covered by Howard’s decision. |

The deployment choice for attestation roots, issuer revocation and evidence retention needs a separate review before real workers can register. A fixture issuer would be trusted only by the synthetic profile. Decisions for private data, keys, operator actions, spend or merging code remain separately scoped.

## Held-out data and the verdict boundary

Only the verdict side holds hidden or held-out cases, inputs, answers and per-case outcomes. They never enter **any worker or model context**, including planner, builder, analysis or repair. This applies to prompts, retrieval, tool results, environment variables, mounts, caches, feedback, logs, exception messages and retries. Workers receive an explicit allowlist of reviewed public objects, verified by digest before dispatch. A caller-supplied visibility label cannot admit arbitrary bytes. The verdict side receives the selected immutable candidate through a one-way handoff. Only the aggregate verdict and its public receipt reference permitted by Howard’s decision may leave that side; neither feeds a repair round. The scheduler and Tower see only that permitted disclosure. A missing or ambiguous classification blocks admission.

## Provider spend is a hard admission limit

Howard’s decision binds a **per-job cap and a per-run cap** in integer microdollars, the allowed roles and providers, pinned prices, request bounds and permitted attempts. Default provider authority is zero. Price every proposed send at its conservative maximum, including allowed output and any chargeable counting call. An unknown price, unbounded request or missing authority stops before send.

Atomically reserve the worst-case cost against **both** balances. At each scope the invariant is settled charges plus outstanding reservations at or below the cap in Howard’s decision. Two workers cannot each spend the same remainder. Before each send, debit its maximum from the attempt’s reserved envelope and persist a unique send intent. Unused reservations return only after a definitive no-send or verified final accounting and closure. On an uncertain send or non-final bill, retain the maximum liability. At an exhausted cap, stop further chargeable dispatches and sends for that scope. A retry, lease expiry, new worker or scheduler restart cannot reset a balance. Exceeding the reservation or losing trustworthy accounting blocks the affected job and run for Howard. Tower displays reserved, settled and remaining amounts separately.

For example, under a run cap of 10 units with 8 reserved by A, B cannot reserve 5 even if B has 5 left in its job budget. A job that already incurred 10 under a cap of 19 cannot reserve another 10 when Howard permits a replacement. The prototype uses synthetic units and an immutable fixture quote. It has no provider client.

## State transitions and concurrency

Planned state transitions for a run plan are **proposed → approved → active → closed**. Rejection or expiry before dispatch leaves it closed without work. Once active, unresolved resource ownership or an ambiguous external action keeps it in **reconciliation required** until evidence accounts for the attempt.

A job moves through **waiting → ready → reserved → attested → running → verifying → passed or failed**. Missing authority blocks reservation. Rejecting attestation ends the attempt before work starts. Dependents become ready only after their named predecessor verdicts pass. Independent jobs may run concurrently. A failed required job prevents an overall pass.

In one transaction, compare the expected job state, check capacity and aggregate limits, reserve resources, and persist the attempt and outbox entry. The worker accepts a dispatch key once. A duplicate delivery returns the existing acknowledgement. A stale fencing token cannot replace newer evidence. Keep a slot charged until termination and cleanup are evidenced, including after a lease or heartbeat expires. This prevents replacement workers from taking the active pool above N.

For example, with N=2 and independent jobs A and B feeding C, A and B may run together. If B loses its heartbeat, keep B’s slot reserved and C waiting. A’s pass is retained. C may start only once B has a valid pass and its outputs match the dependency pins.

## Failures and review criteria

- **Definitive pre-dispatch failure.** Record the reason. A new attempt requires a rule in the original decision that covers that failure, enough time and budget, and evidence that no side effect occurred. The default retry allowance is zero.
- **Ambiguous acknowledgement, worker loss or cancellation.** Stop new work for that job. Reconcile using the original dispatch key and resource identity. Do not infer that an expired lease stopped execution. Uncertain execution or cleanup blocks replacement and final acceptance. Preserve consumed claims.
- **Execution or gate failure.** Retain the failed attempt and gate evidence. Repeating or replacing it requires the applicable exact decision. Missing evidence, changed inputs, incomplete shards or a failed gate cannot be converted into a pass by aggregation.
- **Restart.** Reconstruct reservations and outbox state before dispatch resumes. A current plan revision or a new worker identity cannot silently inherit an earlier approval. Each transition uses a compare-and-set on the previous state and records its cause.

For implementation review, demonstrate N+1 competing claims against N slots, duplicate deliveries, replayed attestations, a crash after send but before acknowledgement, late results from a fenced worker, approval expiry, cleanup failure, and a missing mandatory verdict. Use public fixtures with deterministic receipts. Acceptance requires at most N live or unaccounted-for reservations, exactly one result per job that counts toward the verdict, recoverable audit history, and zero real dispatches or spend during these tests.

## Synthetic prototype in this branch

The [fixture pool](../src/lightyear_factory/synthetic_worker_pool.py) uses one SQLite file for the plan, claims, fences and simulated accounting, and a second for the fake worker inbox. A write transaction reserves a slot and both budgets before dispatch. The inbox records one synthetic execution per challenge. A committed send intent survives a dispatcher crash; reconciliation reads the existing receipt without sending again. Fencing writes a durable stop marker at the fake endpoint before releasing the slot. A late delivery cannot start new work against that marker. The worker accepts only the digest of one embedded public fixture. Its result and witness are synthetic.

The [tests](../tests/test_synthetic_worker_pool.py) exercise three simultaneous claims for two slots, simultaneous duplicate deliveries, replayed attestations, a child process exiting after delivery and before scheduler acknowledgement, and an old result arriving while a replacement is running. They also exercise uncertain delivery, crossing either spend cap, exact cap equality, zero budget and rejection of an unlisted input digest.

This scope covers the dispatch protocol only. Real attestation, Howard’s decision verification, provider settlement, the Tower projection and an independently issued verdict remain design work. An attempt marked finished by the prototype records only a fixture result. The prototype has no integration with Stage 2 or any live transport.
