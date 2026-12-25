# Crosscurrent comparison

This synthetic regression set evaluates the first 12 translations of a single
merchant payout workload. Each method has three builders. Use the parent
[study design](../README.md) for the four retrieval methods. An R number is
an anonymous submission identifier. The independent implementation reviewers
saw source membership and normalized claims without method labels. Source
counts and references to observations could give clues to the treatment.

## What the hosted job must establish

1. Reconstruct the first evidence release from the same 60 sources. Verify its
   metadata digest, the common index, every delivery and the frozen Java and
   evidence hashes. Compare coverage with the independent 34-unit inventory.
   The 26 units outside payout confer no credit.
2. Require the independent Python reference to agree with PostgreSQL preparation
   and both COBOL link orders for the 20 public observations, 27,114 distinct
   restored records and all 48 transaction preimages. Verify separate test
   partitions. Check exact framing, unchanged bytes and allowed writes. The
   restored record set has 8,892 clean, 8,934 exception and 9,288 corrupt cases.
3. Check claims for direct reads, writes, calls and usable links. Require each
   public observation and its predecessors to have implementation evidence.
   A matching line number alone does not show semantic equivalence. The
   review fields in cohort.json summarize independent static decisions on the
   exact submissions. They cover conditional rules, writers, declarations and
   the transaction interface. The automated checks bind those decisions to
   unchanged evidence. Semantic review is separate from mechanical validation.
4. Run negative controls with intact counterparts. Compile each candidate in a
   networkless container. Grade complete 110-byte responses. Inject port
   exceptions at lock, stage and commit. The JVM receives inputs through the
   bridge and has no database access or expected responses.
5. Use three fresh merchant states. Test online before batch, batch before online
   and two competing debits. Confirm actual blocking with pg_blocking_pids.
   The host takes locks, restricts writes to validated images, terminates JVMs,
   rolls back uncommitted transactions and reads all records on new connections.
   Each candidate decides, requests staging and commit, propagates errors and
   handles retries from locked state. Each schedule requires 16 fresh JVM calls.
   In total the plans require three pre-commit kills, eight lost acknowledgments,
   45 commits, 17 durable writes and 48 complete readbacks per build.

## Reading the result

Require one CC_REFERENCE, one CC_CONTROLS, 12 distinct CC_BUILD records and a
matching CC_SCORED record on the reviewed head. Job completion means grading
finished. Each build must pass both evidence and behavior for acceptance.
An unrun decision or missing wait, termination or readback cannot pass.
If present, CC_LOCATIONS holds compressed row flags only, in restored then
public order. The definitions are in grading.py. No raw replies are logged.

Compare all confirmed critical omissions, including declared ones, within
paired waves. A strict subset wins a pair. Require at least two wins, no
new critical omission and three gradable pairs for a replication recommendation.
A disclosure alone earns no quality win. Differences apply to the combined
treatments. The shared discovery index may already identify every dependency.

The Java interface exposes decisions and port behavior. The SQL host maps each
malformed numeric operand to zero for preparation and preserves the original
bytes for validation. Private scratch can differ before a refusal. This study
cannot certify identical scratch, exhaustive branches, uncontrolled concurrency,
vendor runtimes or production suitability. Once published, these cases are
regression material and cannot serve as a fresh blind comparison.
