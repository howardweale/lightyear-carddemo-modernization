# C2b measured PostgreSQL promotion | local review r1

The question for review is whether job 327 can reconcile its single durable endpoint effect after loss of the primary and promotion of its synchronous standby. Each variant uses a fresh three-node PostgreSQL 17.12 cluster, 1,000 synthetic jobs, 50 worker processes and the two independent B databases. The endpoint models calls, effects and invoices with synthetic units.

## What changes

The accepted C1 worker, scheduler, SQLite reference, B exports and offline reconciliation are included verbatim under `accepted_c1/`. The three accepted C2a control cells and their nine tamper checks are included verbatim under `accepted_c2a/`. ADAPTER.diff shows the two topology adapter changes against C2a: the socket volume is bind-backed so a hosted Linux reviewer can connect to all three socket-only containers, and max_connections is 180 for the two independent sessions per worker. Data directories remain distinct. The supervisor opens the writer route only at initial admission and after requalification. All container communication is over private Unix sockets. Each retained old primary stays offline.

At the after-effect barrier the scheduler and all 50 lanes are parked. The supervisor reads both ledgers and samples the current primary flush LSN **after** the effect. It checks named synchronous replication and matching prefixes, takes the spare offline, withdraws the writer route and kills the bound primary. It verifies broken sessions, old-primary refusal, identity and WAL eligibility before one promotion. With the spare absent it records an admission refusal and the unchanged workload prefix. After rejoin, the supervisor verifies lineage, named synchronous replication, a new synchronous marker and the replicated workload prefix. Only then can the scheduler reconnect. Job 327 alone reconciles before the remaining lanes resume.

Recovery time starts immediately before the primary SIGKILL request and ends when the target's fenced disposition and snapshot have been recorded. The limit is 300 seconds for each cell. Initial build, barrier setup and subsequent 1,000-job drain are outside this interval. The archived worker's separate drain limit still applies.

| Expected result | Normal | Lookup unavailable |
|---|---:|---:|
| Done / quarantined | 1,000 / 0 | 999 / 1 |
| Settled / held units | 60,000 / 0 | 59,940 / 100 |
| Job 327 calls / invoices / invoiced units | 1 / 1 / 60 | 1 / 1 / 60 |
| Job 327 settled / held | 60 / 0 | 0 / 100 |
| Control / endpoint logical digest prefixes | c5310e99 / 12b7dbd6 | cd30105b / cd1c3b64 |

Each cell must match the exact B result except its measured drain time. Both final node dumps independently join to the checked control/endpoint SQLite exports. Every paid/held prefix, replay, logical digest and per-job invoice is subject to the B checker. Fault evidence (signal, old route, identity, flush/replay, timeline, selected sender, spare and timestamps) is separate from outcome evidence (snapshots, four dumps per cell, exports and accounting). Each cell retains the old data directory or volume offline. The driver keeps all originals on refusal and stops.

## Reproduction by an ordinary reviewer

Use an ordinary Linux x86-64 account, Python 3.12, a fresh short owner-only local path, and the three pinned wheels in accepted_c1/accepted_b/accepted_a/requirements.lock. Run the following in Bash from the packet root. Set SQLZIP and BZIP to the exact archived original ZIPs, WHEELS to their separate offline wheel directory, and PGBIN to the PostgreSQL 17.12 binaries including postgres, pg_ctl, initdb, pg_basebackup, pg_dump, pg_isready and psql. Keep libpq environment variables unset. Do not point the drill at an existing cluster. Each backend needs its own fresh work directory.

```bash
W=$(mktemp -d /tmp/c2b.XXXXXXXX) && chmod 700 "$W" && python3.12 -m venv "$W/venv"
"$W/venv/bin/python" -m pip --isolated install --no-index --only-binary=:all: --require-hashes --find-links "$WHEELS" -r accepted_c1/accepted_b/accepted_a/requirements.lock
"$W/venv/bin/python" -B -u review.py --bindir "$PGBIN" "$SQLZIP" "$BZIP" "$W/run"
```

For the Docker path use the same offline environment and command below in place of the native invocation. Use a disposable local Engine on Linux with the pinned amd64 image already present. Only the synthetic socket directory is bind-backed. The prior B and SQLite artifacts are required in both modes.

```bash
"$W/venv/bin/python" -B -u review.py --docker "$SQLZIP" "$BZIP" "$W/run"
```

Record the digest printed on the terminal's final `C2b-evidence.zip` line. Independently hash the ZIP, then use that recorded digest as DIGEST. The offline readback and mutations need only the standard library.

```bash
sha256sum "$W/run/C2b-evidence.zip"
python3.12 -B readback.py "$W/run/C2b-evidence.zip" "$DIGEST"
python3.12 -B reject_edits.py "$W/run/C2b-evidence.zip" "$DIGEST"
```

Expected outputs are two per-cell reconciliations and `10 altered C2b evidence cases refused`. The mutations exercise the old-primary fence, stale WAL, spare outage, restored replication, timeline, route, generation, recovery deadline, degraded prefix and offsetting per-invoice edits. The checksum inventory and offline readback are reproducible consistency checks. Fault timings and host observations come from the drill and its server logs.

## Evidence status and staging

STATIC-VALIDATION.txt records the local checks performed. C2b native measurements, Docker measurements and the tamper outcomes await execution. C2a's separately accepted native run is the topology baseline. Single-host disposable storage, synthetic invoices and supervised promotion limit the conclusions to this drill.

The combined CI proposal stages SQLite artifact 15560677173 and B artifact 15623823685 by exact identity, length and SHA-256 before either drill. Stage before **8 December, 17:50 Pacific**. The retained original SQLite ZIP is 1,338,359 bytes, fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6. The retained B ZIP is 2,225,004 bytes, f43989c96507b43abe5eb2eb7cb17c099c79ff433c9706c39f1d8c4e2b786666. If the deadline passes, the fallback for separate review is to stage those archived ZIPs unchanged, recheck both sizes and digests on the runner, and retain their original artifact/run identity sidecars. New downloads or recompressed databases cannot substitute for those bytes.
