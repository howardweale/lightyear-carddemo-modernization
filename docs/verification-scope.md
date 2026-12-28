# What the verification evidence supports

Guidance for release reviews, 27 December 2026

Use this page to qualify historical summaries. Keep the original records unchanged.
A public example, a sealed comparison, a native platform result and a fault detection
score answer different questions. Do not substitute any of them for another.

## Which claims can a reviewer use?

| Question | Evidence available for review | Decision |
| --- | --- | --- |
| Did the public INTCALC examples agree? | The Factory Run Handbook, pp. 11–13, describes 12 of 16 on 27 November, then 14 of 16 before repair and 16 of 16 after one repair on 28 November. | Attribute these figures to the handbook. The first attempt and the repaired program have different scores. These disclosed examples are regression material. |
| What happened on the separate 30 November held-out evaluation? | [MS 138](milestones/MS-138/MS-138.md) documents the evaluation route and explicitly gives no result. | **Unknown.** Withhold a verdict until the custodian provides verifiable evidence. Neither a pass nor a failure follows from the public examples. |
| Was the IBM comparison established? | The earlier Architecture and Design account describes 15 of 16 on z/OS 2.4 with Enterprise COBOL 6.4. The [mainframe record](mainframe/README.md) lists native runtime coverage as unobserved. | **Unverified.** Withdraw the 15 of 16 figure from qualification and platform claims. The absence of a receipt cannot establish whether a private exercise occurred. |
| Does the six-screen score apply to INTCALC? | [CardDemo slice](modernization/carddemo-slice-1-2026-10-18.md) covers 120 journeys and 678 interactions. Its historical fault score is 701 of 768 (91.28%). [Account validation](modernization/carddemo-account-2026-10-19.md) has a separate score of 882 of 950 (92.84%). | Keep both measurements within their own synthetic reference scopes. Neither measures the whole estate, native runtime coverage or INTCALC. |
| Is INTCALC at its fault detection floor? | [MS 122](milestones/MS-122/MS-122.md) records 311 detections among 424 faults (73.35%). The 90% floor requires 382. | **71 detections short.** Keep all 113 survivors in the denominator. A new explanation for a survivor earns no credit. |

## Evidence required to change the assessment

1. **Held-out evaluation.** Obtain the independent head and trust fingerprints through
   a separate channel. Match the exact program revision, candidate bytes, reference
   environment, sealed challenge digest, input count, outcome counts and exclusions.
   Reproduce the original verdict with its own verifier. Preserve uncertainty if any
   binding is missing. Never issue a new historical receipt from a narrative.
2. **Native comparison.** Require an independent operator record for the system,
   compiler options, job and step, binaries, configuration, original input and output
   digests, and the field-level disposition of every difference. Confirm the platform
   separately from the decoder. Keep raw records and private manifests with the custodian.
3. **Fault detection.** Compare the same mutation IDs and host assumptions with the
   [retained triage](factory/intcalc-m1-triage-2026-10-23.md). Investigate amounts,
   postings and refusal paths first. A contradictory witness reopens its classification.
   Keep the reference, protection settings, native comparison and human release reviews
   separate even if a future score reaches 382.
4. **Publication.** After independent review, publish only a permitted, redacted result
   with the source, scope, counts, limitations, independent trust reference and immutable
   receipt digest. Link a new correction to the previous record.

## A bounded pilot

Begin with one online transaction, one dispute and one scheduled settlement. The owner
sets the access boundary, the required fields and the reviewer. For a read-only assessment,
use Discovery to identify all earlier writers, initially supplied values and gaps. Preserve
an unresolved dispatch when the available configuration cannot identify its writer.
Spectrum can exhibit a difference between two competing rules. A trace alone cannot
exclude an unobserved path.

Use [the single-program protocol](control-tower-users-manual.md#one-comparison-from-a-frozen-order)
for the controlled comparison. An outside supplier needs the same interface, frozen verifier and
private challenge boundary. A successful synthetic rehearsal provides no customer or IBM result.
A disconnected replay also leaves disconnected conversion and provider operation untested.

To measure the benefit of discovery, keep the judge identical across five conditions
on fresh synthetic material. Compare the same source with neither aid, Discovery alone,
Spectrum alone, both aids, and constrained retrieval. Freeze builder, budget and exclusions
before assignment. Blind the reviewers to provenance. Compare changes of writer under
unchanged call links and equal replies hiding different balances. Record missing critical
rules, wrong writes, first-attempt correctness, recovery failures, delivered bytes, reviewer
time and cost per acceptable workflow. Report missing evidence separately from zero errors.
No study or access to a real estate follows from this protocol.

### Read-only measurement tools

Use `lightyear_execution.pilot_measurements` within the protected evaluation boundary.
Supply only independently checked records. These calculations cannot authenticate
their inputs, establish a historical result or authorize release.

* `intcalc_progress` takes the frozen baseline, its independent digest and a new
  measurement. Each table binds the same host contract digest and 424 fault digests.
  Give each detection its evidence digest and every other row a null value. Count
  newly detected and lost faults separately.
* `workflow_gaps` takes the occurrence schedule, narrow COBOL fragments, starting
  image, target and required fields by occurrence. It reports missing dependencies
  separately from fields without an observation. Use pseudonymous identifiers.
  The map covers only the supplied inventory and grammar.
* `paired_summary` takes the frozen design, its independent digest and one record
  per condition per wave after unmasking. Pin the common workload, builder, judge,
  budget and exclusions together as the conditions digest. Incomplete assessments
  stop the comparison. Cost includes failed attempts and the denominator includes
  only acceptable workflows. With zero acceptable workflows the cost ratio is undefined.
