# Prism settlement comparison

**Purpose** — Compare two to four replacement artifacts against one legacy business process under a fixed set of synthetic conditions. Show differences, unanswered questions and the tested scope per replacement. A diagnostic cannot grant release authority. Keep the existing [individual receipt and Control Tower process](control-tower-users-manual.md) for formal decisions.

## What a reviewer should look for

Suppose a merchant has $40.00, receives $100.00, and places $20.01 on hold. The batch can pay out $119.99 before fees. For this synthetic example the original truncates a 0.5% fee to 59 cents. A replacement that rounds to 60 cents sends the merchant one cent less. Both replies might say OK. Compare the fee, amount sent, cumulative payment and retained balance. A missing balance observation leaves a gap even when reply fields match.

| Report term | Meaning | Next action |
| --- | --- | --- |
| Equivalent | All required case comparisons for this artifact match under the profile. | Check whether the profile covers the intended use. |
| Divergent | At least one recorded field differs and the case set has no gaps. | Inspect the step and field in private evidence. Trace later effects back to the first change. |
| Indeterminate | Evidence or a required control is incomplete. Some differences may already be known. | Preserve the first attempt. Inspect the reason and the known differences. |
| Refused | The shared contract, reference, inventory, trust inputs or document framing cannot support this comparison. | Check custody before attempting another assessment. |

## Specification

The new commands operate separately from the existing portable verifier. They never load a replacement from a file. The operator provides isolated hosts to the existing verification interface. Keep host supervision, capture and business decisions separate. The operator must obtain trusted public keys and all three fingerprints independently of the submitted evidence.

1. **Contract.** Freeze the context, calibration expectations, ordered artifact and decoder identifiers, initial image and commands. Preserve the canonical contract digest outside the capture folder. A different artifact, order, configuration, or seed requires a new contract.
2. **Reference.** Check the judge against known results, including changed and absent fields. Observe the original alone on a clean store per case. Check the original observation proofs and scenario preconditions. Deposit the complete reference digest with an independent reviewer before evaluating any replacement.
3. **Comparison.** Use separate hosts, stores, decoders and run identities. Restore each store and compare repeated independent reads at rest, before dispatch, after each step or restart and at the end. Obtain a fresh legacy observation for every pairing. The existing judge compares records and verifies observer evidence. Preserve unavailable attempts as explicit null cells.
4. **Custody.** Retain the exact ordered receipt digest inventory separately. Its canonical digest is the third fingerprint. The inventory binds the contract, reference, judge and observer. Retain the private evidence securely. Never reconstruct an expected fingerprint from the package under review.
5. **Replay.** Rebuild the entire schedule. Verify each receipt using the existing verifier. Require the observed legacy rows to equal the frozen reference. Verify the observer’s signature on each side, then index its run and store identifiers independently. Even a proof with inconsistent rows or events can expose a collision. Only a fully validated proof can count toward a match. Flag all affected cells when run or store identifiers collide. If a pinned bundle cannot be checked, isolation across the matrix remains unconfirmed. Require both starts strictly later than the last reference completion on a common trusted clock. A tie leaves order unresolved. A final comparison may have both known differences and incomplete evidence.
6. **Report.** Show the artifact digest, case counts, steps, controlled field paths and gap reasons. Keep raw account data out of the report. A report is a derived view. Recompute it from the underlying evidence for a consequential handoff.

### Fixed profile

Each new business command within a case has a distinct request ID. The same synthetic IDs recur across isolated cases. Every interrupted command is immediately followed by its exact retry with the cut removed. All cases start from the same eight-field image. Each full journey contains all three entry points.

| Journey | Cases | Steps |
| --- | ---: | ---: |
| Payment then dispute then sweep, plus dispute then payment then sweep | 2 | 6 |
| Either order with an interruption before commit on one of three entries, then retry | 6 | 24 |
| Either order with an interruption after commit and before acknowledgment, then retry | 6 | 24 |
| Payment first with a one-cent decrease or increase to payment | 2 | 6 |
| A second payment and sweep on the same ledger, with the hold released or resized | 2 | 12 |
| **Per replacement** | **18** | **72** |

A pre-commit cut requires an unchanged image. A post-commit cut requires the committed image without a reply. The reference retry must restore the uninterrupted state, and a retry after rollback must also reproduce the ordinary reply. The observed payment, hold and sweep must change their relevant fields. A sweep must advance the checkpoint in the synthetic example. Choose amounts that cross a fee boundary. A suite of inert transactions cannot establish these behaviors.

Count each case once per replacement. Matched, divergent and indeterminate case counts must sum to 18. Repeated changes to the same field are separate observations and may have one root cause. An individual receipt may reproduce even when a cross-case check creates a gap. Retain that receipt outcome separately. For a drifting legacy run, the report also shows differences between a fully replayed replacement and the frozen original. These counts may overlap with the receipt differences. Never add them together. Check recovery against the frozen uninterrupted journey even when a replacement failed on that journey. Controls stay outside the case counts. No pooling or ranking by partial results.

**Partial evidence.** If replacement capture stops early, the private wrapper can retain the structurally complete steps as a prefix alongside the original bundle. The judge’s signature covers the receipt inside the bundle. The prefix stays outside that receipt. A structurally complete final observation that violates the planned cut is retained with its actual commit flag, acknowledgment, reply and state. Compare each to the frozen step. On a reported rollback also flag fields changed from the prior image. A complete replacement capture without usable attestation also supplies only warnings against the frozen original. The inventory binds this prefix to its replacement, case and receipt. The report compares the prefix with the original reference and labels any early discrepancies unverified. They contribute zero verified steps and zero verified differences. The entire case remains indeterminate. Give the individual verifier the inner bundle alone. Loss or alteration of a prefix cannot upgrade the outcome.

## Operator interface

Work in an environment where you have permission to handle the evidence. Use Python 3.11 or later with the Control Tower dependencies. Invoke the JSON commands through the Lightyear package. Use private files and retain stdout as UTF-8. A fingerprint here is SHA-256 over the existing canonical JSON encoding, independent of file whitespace.

```text
python -m lightyear_judge.settlement_compare freeze seed.json
python -m lightyear_judge.settlement_compare preview records.json
python -m lightyear_judge.settlement_compare audit contract.json reference.json inventory.json evidence.json judge.pem observer.pem CONTRACT_SHA256 REFERENCE_SHA256 INVENTORY_SHA256 --html
```

The freeze command prints the contract and writes the first fingerprint to stderr. Preview accepts only a plan and the two record lists under `plan`, `legacy` and `replacement`. It checks a single case without signatures. The audit command returns JSON by default or a self-contained HTML report. Exit 0 means matching diagnostic results, 1 means differences without gaps, and 2 means gaps or refusal. On refusal stdout is empty. These statuses do not change the existing individual replay command, where zero means the receipt reproduced.

Use the hosted synthetic example in `tests/test_decision_console_matrix.py` as a concrete fixture. The hosted test plan compares a column update, an event journal and a separate transactional adapter against the same legacy reference. These examples test independent implementation paths. They do not establish third-party production support. The seed document contains exactly these objects.

- `common` holds scope, lowercase 40-character source revision and 64-character lowercase hex digests for configuration, legacy_binary and legacy_decoder.
- `builders` lists two to four replacements in report order. Each candidate digest must differ from all other candidates and the original binary. Each replacement_decoder digest must differ from all other decoders, including the original. Use lowercase 64-character hex for both.
- `seed` contains initial and steps in the settlement transport format. The initial image has merchant, balance, frozen, paid, fee, revision, checkpoint and receipt. Use integers from 0 through 10¹² inclusive for initial numeric fields and command amounts, with money in cents. Each command has entry, id, amount and cut. Provide online for at least two cents, dispute for at least one cent and sweep for zero, in that order, with cut set to none. Initial balance must cover both the initial frozen amount and the dispute individually. Choose a dispute different from the initial hold so reference qualification observes a change. Use distinct command IDs, all different from the initial receipt. Scope, merchant, receipt and IDs use 1 to 80 ASCII letters, digits, periods, underscores or hyphens.

The operator API in `lightyear_judge.settlement_matrix` includes the following stages. Intervening custody decisions are mandatory for the handoff. Keep private signing services outside any candidate environment.

```python
reference = observe_reference(contract, contract_pin, legacy_host, observer_public)
# Pause for the independent reference fingerprint.
evidence, inventory = collect(contract, contract_pin, adapters, judge, observer_public,
                              reference=reference, reference_pin=reference_pin)
# Pause for the independently retained inventory fingerprint.
report = audit(contract, contract_pin, inventory, inventory_pin, evidence,
               judge_public, observer_public, reference=reference, reference_pin=reference_pin)
```

The legacy factory takes a zero-based case index. The paired factory takes a zero-based builder and case index and returns the two trusted host adapters in legacy then replacement order. A wrong revision, configuration or reused adapter is marked host-mismatch. A factory outage is marked missing-capture. Each adapter exposes revision and configuration, restore, execute, restart, attestation and the two observation methods below. Map storage outages to an I/O error. Never silently fill missing fields.

- `mark_snapshot(token)` commits an observation marker on a separate connection after restore and after each command or restart. Use a dedicated table outside the business image in an isolated test database only.
- `measured_read()` returns the observed token and image in one fresh read-only transaction without receiving the expected token. Require two identical reads including the current marker. A repeated stale snapshot cannot show a new marker. This collection guard relies on a trusted adapter. The historical receipt authenticates the observed business rows and does not independently attest to this extra guard.

Use immutable local evidence files in a trusted directory. The CLI limits JSON to 8 MiB per file, UTF-8, nesting depth 16, integers from −2⁶³ through 2⁶³ − 1 inclusive, and 1,024 bytes per string. Duplicate keys, floats and abbreviated options are invalid. Each public key file is limited to 64 KiB. An inventory entry pairs a receipt digest with an optional partial observation digest. An absent receipt allows only a null supplemental entry or the host-mismatch marker.

## Limitations

These are serial synthetic transactions with simulated interruption points. A new connection does not prove a forced process death. Neither a fresh label nor a matching digest establishes physical isolation. A reported writer is a reply field. End-state observations alone cannot identify every physical writer, hidden compensation or external message. The profile does not establish native mainframe behavior, live customer performance, concurrent locking or complete system equivalence. Human acceptance and release checks remain separate.
