# Prism workload validation

Use two diagnostics to ask different questions. Do the old and new applications preserve the same effect after a crash? Do the complete outputs agree for a particular input and snapshot? Choose the comparison rules before collecting any results.

These tools produce local diagnostic reports. The existing Prism receipt, offline replay and Control Tower release checks remain separate. The supplied examples use synthetic data, SQLite applications and a controlled receiver. Native database access, live payment delivery, production scale and customer qualification need independent evidence.

## 1. Interrupt a transaction and count the receiver's actual writes

A sender can debit an account once and still pay the recipient twice. An acknowledgement shows what the sender heard. Only the recipient's own records show what it applied.

```text
                 Sender                 Controller               Receiver
Stage            open transaction  <--- request
                                        observe write lock
Commit           durable update    ---> outbound message
                                        check lock released
Delivery                                forward once       --->  persist arrival
                                                                 apply or deduplicate
Reply            final reply       ---> request reply
Recovery                                stop or finish
                                        read both stores independently
                 fresh process     <--- same request and identifier
                                        read both stores again
```

The controller inserts one interruption per trial at the boundary below. It also measures an uninterrupted control. It repeats all four cases for each side. The worker receives only the request for its current phase.

| First attempt | Local state after first attempt | Durable effects at receiver | After one exact retry |
| --- | --- | --- | --- |
| Normal reply | Posted | 1 | Posted once, 1 effect |
| Stop with write transaction open | Opening | 0 | Posted once, 1 effect |
| Stop after commit, before forwarding | Posted | 0 | Posted once, 1 effect |
| Stop after receiver delivery, before reply | Posted | 1 | Posted once, 1 effect |

A retry may deliver the same message twice in total. The receiver must retain two attempts and one application in that case. An omitted recovery, a second application, a change of recipient or one cent of drift must surface. A self-exit or an early reply cannot count as a witnessed cut. The controller requires a POSIX stop followed by a kill, or the matching Windows forced-exit code, plus a silent end of the reply channel.

### Adapter contract

Call `lightyear_execution.effect_probe.probe(plan, plan_sha256, provision)` from the operator process. Hold the SHA-256 of the canonical plan separately. Use the `digest` function from `lightyear_common.settlement` for this API. The plan contains the following fields.

* `command` contains the request, including a stable `id`. `effect` contains the same `id` and a `data` object with all agreed business fields. The command, data and reply are nonempty flat objects of strings, integers or booleans, with up to 64 fields and 8 KiB apiece. Use short ASCII labels for keys and identifiers.
* `opening` and `posted` identify distinct expected local images by digest. `first` and `repeat` identify the two expected reply objects by digest. Freeze the logical projection and include every field that matters.
* `builds` maps `legacy` and `target` to the measured `binary`, `decoder` and `configuration` digests. Use different artifacts. Keep measurement and custody outside both senders.

`provision(side)` returns a context manager for a fresh pair of stores. It must clean up on every exit and must propagate failures. Adapters must bound their own waits and report incomplete reads as errors, never empty evidence. Use separate access controls and physical stores. Unique labels alone cannot demonstrate isolation.

| Trusted operator action | Required return or behavior |
| --- | --- |
| `stores()` | Two distinct stable IDs for the sender and receiver |
| `start()` | A new `ProcessWorker` on the same local store, with fresh process and writer IDs |
| `transaction_open()` | Independently observe the sender's active transaction before commit and its absence afterwards |
| `deliver(event)` | Forward the actual outbound event and wait for durable receiver processing under a deadline |
| `local_read()` | Store ID, fresh reader ID and digest of the full local projection from a new connection |
| `remote_read()` | Store ID, fresh reader ID, complete ordered arrivals and durable applications for the isolated trial, each list capped at 64 entries |
| `finish(worker)` | Close input, check clean termination and no trailing output under a deadline, then return true |

Use the ticketed protocol in [the process controller](../src/lightyear_execution/settlement_process.py). Open returns `ready`, stage returns `staged`, commit returns a list of outbound messages and reply returns the business result. This profile expects one message, with no further message also permissible on a retry after delivery. The operator controls the only delivery channel. Never give the sender access to the receiver log.

The [synthetic worker](../tests/prism_effect_fixture.py) and [operator fixture](../tests/test_decision_console_effect_probe.py) illustrate the protocol. The two modes share a test script and use synthetic identity labels. One updates a balance and one inserts a debit. A second application process keeps a separate SQLite file. The fixture tests local process death. It cannot establish host loss, a real bank's behavior, physical security boundaries, asynchronous delivery outside the observation window or an arbitrary number of retries.

## 2. Compare complete ordered exports

```text
Legacy output ---> trusted extractor ---> sorted records --+
                                                           +--> merge --> counts by field
Target output ---> trusted extractor ---> sorted records --+            + missing / extra keys
             independent totals and inventory ------------+            + evidence gaps
```

A profile specifies how to represent a record. The same merge reads every supplied key and field. For example, a warehouse can compare a part number, bin and stock level without any payment concepts.

| Profile | Key in the export | Include in the mapping review |
| --- | --- | --- |
| db2 | Unique canonical row identity | Composite keys, nulls, scale, encoding, timestamps and full large objects |
| ims | `ims_path` of root through current segment | Segment type, parentage, repeating siblings and any meaningful sequence |
| ksds | Full binary primary key | Record bytes, alternate keys and required access paths as separate outputs |
| esds | Eight-byte big-endian ordinal starting at one with no gaps per export | All records in the agreed order |
| rrds | Eight-byte big-endian, positive relative record number | Position, gaps and occupied slots |
| generic | Any unique nonempty byte key | Explicit identity and business field order |

The extractor owns decoding and ordering. Include leading zeros, packed decimal sign and code page rules where relevant. Never silently discard duplicates. If the source permits them, agree on a stable occurrence identity. Where meaningful, include original bytes as a field. Compare sequence and access-path results explicitly when needed. A sorted snapshot alone cannot demonstrate locking, transaction ordering, index navigation or restart behavior.

### Prepare the pilot

1. Select a bounded, representative workload and a common logical cutoff. Freeze inputs, executable identities, layouts, decoders, sort rules and expected volume. Keep credentials, data and extracts within the operator's controlled environment. Use disposable replicas for crash tests.
2. Put UTF-8 `plan.json` in a private, empty folder. Hold its exact byte digest independently before extraction. Use lowercase SHA-256 hex throughout. The snapshot digest identifies the inputs and cutoff. The two distinct environment digests identify the measured systems, builds and configurations. Each distinct schema digest covers dataset identity, both mappings, the business key and field order.
3. Export from each consistent snapshot. Obtain each side's record count independently at that cutoff, outside the export loop. Check completeness of the dataset list against the job inventory. Stage a fresh path for every attempt. Keep incomplete files quarantined.
4. Assemble `inventory.json` from the two capture records in plan order. Keep the inventory digest with an independent custodian. Close the directory to writes. Use trusted parent directories and local regular files only. Digest comparison cannot authenticate whoever supplied both the evidence and the expected digests.
5. Compare the complete exports with the two independently held digests. Record peak memory, disk requirements, capture and sort time, comparison time, counts and any gaps. Repeat at representative size and at the maximum expected volume. Measure the elapsed time against the business window. Preserve all initial results privately.

The following Python sketch uses symbolic digest variables. For each side, `run` is a unique capture identity distinct from both environments. A trusted extractor supplies an iterator of ordered pairs such as `(b"part5", [b"bin3", b"125"])`. The customer controls the inventory and count sources.

```python
from lightyear_judge.export_probe import capture

plan = dict(format="prism-exports/1", snapshot=snapshot_digest,
            environments=dict(legacy=legacy_digest, target=target_digest),
            datasets=[dict(profile="generic", schema=mapping_digest,
                           fields=2, min_rows=1000000, min_bytes=0)])
# Store the plan and freeze its exact file digest before calling capture.
entry = capture(folder, plan_digest, side, run, 0, ordered_rows, independent_count)
side_record = dict(run=run, environment=plan["environments"][side],
                   snapshot=plan["snapshot"], files=[entry])
# Collect both side records before freezing the inventory.
inventory = dict(plan=plan_digest, legacy=legacy_record, target=target_record)
```

Each file entry contains `rows`, `control_total`, `bytes` and `sha256`. Each side must reconcile its own counts. The two sides can differ. The legacy row and byte floors measure the sample size, excluding the header from the byte floor. At least one dataset must require a positive row count. Metadata is limited to 1 MiB per file, 256 dataset pairs and 1,024 fields per dataset. Use separate, independently inventoried plans for additional partitions and reconcile all partitions before claiming coverage.

### Binary layout and results

Use `legacy-000.prx`, `target-000.prx` and subsequent zero-based positions. All lengths are unsigned big-endian. The 71-byte header contains ASCII PRX1, the 32-byte plan digest, side byte 0 or 1, 32-byte run identity and two-byte dataset index.

Each record contains a four-byte key length, 1 to 65,535 key bytes and the fixed number of fields. Each field starts with an eight-byte size. All ones means null and zero means empty. Otherwise supply exactly that many bytes. IMS keys contain 1 to 256 components, each a two-byte length followed by that many nonempty bytes. Sort by the complete encoded key in strictly increasing byte order.

The capture helper consumes one ordinary row at a time. For very large fields, use the same header and framing with a streaming extractor. The comparator reads at most 64 KiB per field chunk, with two current keys and per-field counters. It needs no full-table index. File sizes and counts must fit a nonnegative 63-bit range. Actual capacity requires measurement.

```text
python -m lightyear_judge.export_probe FOLDER PLAN_SHA256 INVENTORY_SHA256
```

Exit 0 means all supplied pairs match and the volume floors hold. Exit 1 reports differences. Exit 2 means the comparison is incomplete or the volume is insufficient. A gap takes precedence. Completed pairs keep their counts even if a later pair fails. Only a fully consumed pair with matching inventory contributes counts. Missing and extra keys count separately from changed rows. Field counts use zero-based schema order. Keep reports private since even totals and digests may be sensitive.

## Pilot decision

Require the operator to plant a one-field change, an omitted row, a moved child, a missing export and a duplicate external effect in disposable copies. Require each control to surface in the expected category. Investigate every gap and difference before making a handoff decision. The operator must validate capture independence, workload representativeness, real volumes and genuine receiver access separately. No diagnostic result grants release authority.
