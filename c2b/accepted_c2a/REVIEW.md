# C2a Â· PostgreSQL physical topology and admission controls

**Code review Â· 2 December 2026.** C2a ends at topology qualification. C2b starts after Howard reviews C2a. The numbers below are acceptance criteria for a future reviewer run. The packet contains source and static checks.

## Three fresh topology cells

Each cell bootstraps its own primary, candidate and spare on distinct PGDATA directories. Physical replication uses private Unix sockets on three different ports. On the original timeline, only `c2_candidate` is the primary's named synchronous standby. The spare receives a cascading stream from that candidate. This gives the spare a defined upstream for the promotion exercise. The first copies of both standbys come from `pg_basebackup -X stream` against the primary. The primary commits a marker in each of two independent databases after synchronous replication is active. The controller waits until the named sender reports remote flush, the candidate reports local receipt and replay, and the spare has replayed the recorded WAL fence. It reads both markers on all three nodes.

| Fresh cell | Intervention and required readback | Promotions / application admissions / synthetic sends |
|---|---|---:|
| Fence | Try while the old primary still accepts a SQL connection. Then SIGKILL it, demonstrate both probes refuse, and withhold the kill receipt from a second gate check. Both checks must refuse `old-primary-fence`. | 0 / 0 / 0 |
| Eligibility | After witnessed primary death, supply a candidate receive position one byte below the original WAL fence. Preserve the actual and supplied observations. Then nominate the real spare, which shares the system identifier but has a different node and data directory. Require `candidate-wal-fence` and `candidate-identity`, respectively. | 0 / 0 / 0 |
| Durability | Stop the spare, SIGKILL the primary, verify the fence and promote the named candidate once. Check the new timeline's history and fork position. Attempt admission with the spare still offline. Require `spare-durability` and empty application tables. | 1 / 0 / 0 at refusal |
| Same durability cell, after restoration | Restart the same spare on its retained directory. Require a streaming, named synchronous relationship on the new timeline. Commit a second marker in a separate qualification table and verify its flush, replay and actual row on the spare before opening the gate. Then admit and send one public sentinel, and read both stores on the spare. | 1 / 1 / 1 at close |

The below-fence position is an explicitly injected observation. The identified primary process really dies, the wrong member really is the spare, and the spare outage uses a stopped server. A synchronous primary can legitimately wait for the standby at commit time. Manufacturing real acknowledged data loss by disabling synchronous commit would change the property being tested.

Only qualification markers and sentinel IDs enter these two databases. The required zero is measured in application admissions, sends and changes to the two application tables across each refusal. PostgreSQL performs its own recovery and WAL writes. The post-promotion qualification transaction is kept separate from the application ledger.

## Source and evidence walk-through

- **platforms.py** defines the same operations for both backends. Native Linux uses initdb, pg_basebackup and pg_ctl. The supervisor verifies the owned primary PID, executable, PGDATA and process session, sends SIGKILL using a pidfd, and observes the child's signal exit. Docker uses the pinned linux/amd64 PostgreSQL image, three database containers with restart disabled, three distinct named data volumes, and a local tool container. All four use `--network=none`. PostgreSQL is PID 1 in each database container. The controller checks the exact container ID, mounts, signal exit 137 and OOM flag. On either backend the old primary remains offline, on its retained storage. The harness carries no rejoin or automatic failback path.
- **postgres.py** collects server-system identifiers, distinct data paths/storage identities, postmaster start times, durability settings, WAL positions, named replication peers, receiver ports and timelines. **contract.py** checks promotion eligibility and admission separately. A TCP listener is forbidden. Connection probes use the old Unix-socket route. A refused connection alone cannot satisfy the fence. PostgreSQL describes receiver `flushed_lsn` and `received_tli` separately from written WAL. [PostgreSQL 17 replication statistics](https://www.postgresql.org/docs/17/monitoring-stats.html#MONITORING-PG-STAT-WAL-RECEIVER-VIEW)
- **drill.py** records the actual and supplied observations at each decision. The per-cell `faults.jsonl` binds the run nonce, event order and clocks to the kill, route probes, qualification fence, role, promotion request, PostgreSQL timeline history and restored synchronous pair. The refusal snapshots and final readbacks name the database node and include actual rows and action counts. The two logical dumps, three server logs and terminal offline-storage check are separate evidence.
- **audit.py** reads the published file schema with the Python standard library. It independently checks the event matrix, signal receipt, refusal inputs, named peer, WAL inequalities, timeline and fork, candidate server-log timeline change, before/after rows, both dumps, action counts and all three stopped nodes. It also checks each independently initialized cell has its own system identifier. **reject_edits.py** makes nine semantic edits to scratch copies of evidence that already passed its digest and CRC checks. It exercises missing kill evidence, forged low-flush evidence, shared storage, event order, fork below the fence, a leaked admission while the spare is offline, an asynchronous spare, a missing replicated effect and a missing old-primary stop record.

## Reproduce on a disposable Linux reviewer machine

Use an ordinary user and Python 3.11 or later, with no external Python packages. The native path needs Linux pidfd support, /proc, and PostgreSQL **17.12** binaries from one distribution (including initdb, pg_basebackup, pg_ctl, postgres, pg_isready, psql and pg_dump). Record the independent packet MANIFEST SHA-256 and check it first. The native path hashes the installed executables. The Docker path checks the image child digest and platform; it requires the image to be staged beforehand. Choose a short fresh path on disposable storage. Allow room for nine retained clusters; budget several GiB. The named volumes, stopped containers, original PGDATAs and partial results remain available for review. Use a clean environment without PG-prefixed settings. Do not point either path at an existing database. No cloud, GPU, provider, verifier or operator-machine dependency exists.

From the extracted packet, verify `sha256sum -c SHA256SUMS`. Set shell variable `C2_BIN` to the local 17.12 binary directory. Create a private working parent and run one backend. These examples use distinct output names.

```bash
WORK=$(mktemp -d /tmp/c2a.XXXXXXXX)
python3 -B review.py --bindir "$C2_BIN" "$WORK/native"
```

For the pinned container path use `python3 -B review.py --docker "$WORK/docker"` with local image `docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03`. Node creation uses `--pull=never`.

A successful run prints a reconciled JSON summary for each cell, all three offline summaries, then `C2a-evidence.zip <sha256>`. An unexpected error stops the matrix at its first incomplete cell. Preserve that directory. A fresh run requires a fresh output path.

For independent audit, use the packet plus the original C2a evidence ZIP and the digest from the run. The example uses the native output and a separately supplied `EXPECTED_SHA256`; use the corresponding path for Docker.

```bash
python3 -B audit.py "$WORK/native/C2a-evidence.zip" "$EXPECTED_SHA256"
python3 -B reject_edits.py "$WORK/native/C2a-evidence.zip" "$EXPECTED_SHA256"
```

The audit must return three matching cell summaries. The tamper check must print `9 altered evidence cases refused`. Preserve the exact inner ZIP and digest. A future approved CI wrapper must also preserve the original outer artifact ZIP, artifact ID, size, digest, run/head and attempt.

## Staging and the C2b review gate

The C2a reviewer run creates its public markers locally and needs no SQLite ZIP. For a future C2a CI wrapper, stage the accepted **C1 artifact 15634401521, run 46930384111** as the provenance input. Check its outer SHA-256 and CRCs, then its original inner member and digest against BASE-JOINS.json. Its recorded live expiry is 9 December at 17:00:59 UTC. The preserved original supports a separately reviewed staging route after expiry. BASE-JOINS.json records the original plan, C1 packet, original SQLite and B archives, and both accepted C1 evidence ZIPs. All six hashes were re-read from the review queue during packaging.

For **C2b**, plan to reuse B's unchanged reference comparison, including the original SQLite archive. If both artifacts are live at staging, fetch SQLite **15560677173** from run **46790379339** and B **15623823685** from run **46916159580** by ID, size, run/head and SHA-256. The SQLite staging deadline is **8 December at 17:50 Pacific**. The original ZIPs already exist byte-for-byte in the review queue. If CI staging will fall after expiry, propose a separately reviewed public input-asset route for those exact ZIPs and verify the downloaded bytes against BASE-JOINS.json. No re-generation or hidden dependency on artifact retention is necessary. C1's inner ZIP contains C1 exports and readbacks; it does not contain the original SQLite ZIP that B's unpacker authenticates.

C2b's non-Docker path will reuse this native topology on 17.12 and add the after-effect barrier, both original ledgers, full 1,000-job normal/ambiguous runs, per-job invoices, budget prefixes, and all four accepted control/endpoint hashes. Keep the 300-second objective from injected primary death to validated target disposition separate from B's drain clock. Job 327's no-resend rule and the existing monetary/fencing checks remain the criteria. This packet contains no C2b measurements or implementation.

## Review limits

Static checks are recorded in STATIC-VALIDATION.txt. The first native and Docker runs, actual signal and WAL readbacks, nine tamper refusals and cross-backend behavior remain unmeasured for C2a. These single-host process/container cells cannot establish physical-machine fencing, power-loss recovery or protection against an administrator restarting the old primary out of band. Independent PostgreSQL recovery evidence, application outcomes and the externally anchored evidence ZIP are required for a runtime claim.
