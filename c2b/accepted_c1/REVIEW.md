# C1 PostgreSQL server crash and restart

**Local code review Â· 2 December 2026.** This packet implements the C1 portion of plan MANIFEST `760c092eee68066b7c5da0aeea1d461cc03b1b19c7a9f61782575938fc7e897e`. The decision requested is review of the code and its two reproduction paths. Runtime results for C1 are pending.

## What to review

1. Start with `DRIVER.diff`. It gives the complete changes against B's two drivers. Every file under `accepted_b/` is a byte copy. The worker's effect, lookup, settlement, quarantine and stale-generation logic comes from B. The scheduler and 50 workers acknowledge a pause. Only job 327 is dispatched. Its assigned worker reports the existing after-effect barrier before it can record ACK. The parent retains that worker until it verifies durable continuity, then performs B's original worker kill, fencing and recovery. The other 49 lanes receive their first assignments in this wave only after the target is reconciled.
2. `cluster.py` creates a fresh PostgreSQL 17.12 server for each cell. Plain Linux uses initdb, pg_ctl, a private Unix socket, an owned PGDATA, a PID file joined to the expected executable and a pidfd. The reviewing process adopts the daemonized postmaster and records its SIGKILL wait status. It reaps the observed backend children before deliberately restarting on the same directory. Docker uses the pinned image, one labelled volume, an isolated container with restart disabled and observed PostgreSQL PID 1. It checks container exit 137 and the OOM flag. Each backend retains its data after shutdown.
3. `monitor.py` journals each step outside PGDATA. It captures all 13 application tables at the pause, after validation and after target recovery, including the sequenced monetary events and all four budget scopes. It joins the native system identifier, data location, durability settings, postmaster epochs, WAL flush positions and fresh control/endpoint sessions. Two old application sessions must fail and a fresh probe must fail while the server is down. Privileged observations stay in the supervisor. Worker recovery uses only B's tenant-scoped sessions.
4. `controls.py` isolates the uncommitted multi-table transaction and the identity-mismatch refusals from the workload. The rollback test observes both sides of the visibility boundary before SIGKILL. Recovery must retain both committed markers and discard both uncommitted inserts. The identity control changes the expected storage identity and system identifier separately at the same admission gate used by the workload. A callback instrumented with a database insert must remain uncalled in both cases.
5. `audit.py`, `dump_join.py` and `evidence_archive.py` form the independent, standard-library evidence reader. They reuse the accepted B checker on each pair of SQLite exports, compare native dump rows to the exports, and join the two baseline result files to their archived digests. The reader also checks the fixed event sequence, source of the kill, prefix equality, fence, target accounting and clocks. `reject_edits.py` makes seven deliberate changes in a temporary copy.

## Expected matrix

Each workload cell has 1,000 jobs, 50 workers, B's scheduler and 50 worker deaths, 10 fenced late results, 100 duplicate deliveries and 100 duplicate invoices rejected. The seed is `public-ci-1`. Job 327 has one initial call, one 60-unit invoice and zero replays in every cell.

| Server action | Lookup for 327 | Done / quarantined | Settled / held | Job 327 paid / held |
|---|---|---:|---:|---:|
| Matched pause, server stays up | Available | 1,000 / 0 | 60,000 / 0 | 60 / 0 |
| One SIGKILL and restart | Available | 1,000 / 0 | 60,000 / 0 | 60 / 0 |
| Matched pause, server stays up | Unavailable | 999 / 1 | 59,940 / 100 | 0 / 100 |
| One SIGKILL and restart | Unavailable | 999 / 1 | 59,940 / 100 | 0 / 100 |

Every cell must match both B logical hashes and all checked ledger prefixes. The server-fault clock runs from injection through validated routing and target disposition, with a 120-second ceiling. B's independent 600-second drain clock starts at the last worker replacement. The journal permits direct inspection of the observed down interval and the longer intake pause. The rollback control contributes a third server death in a separate fresh instance. An expectation in this table is a pass criterion, not a C1 measurement.

## Reproducing on plain Linux

Use a disposable x86-64 Linux environment as an ordinary user with PostgreSQL **17.12**, Python **3.12**, Linux pidfd support and `/proc`. The native path records SHA-256s for the installed postgres, pg_ctl, initdb and pg_dump. The Docker path additionally pins the full linux/amd64 image digest. The native and container executable bytes may differ. Stage the three wheels from B's accepted lock, the two original evidence ZIPs, and this packet before starting. The harness uses local Unix sockets. Choose a fresh short absolute output path. A full matrix retains six separate clusters/volumes plus their reports; reserve several GiB on a disposable review machine.

From the extracted packet directory, set `SQLITE_ZIP` to the original `public-kill-evidence.zip`, `B_ZIP` to `public-pg17-increment-b.zip`, `WHEELS` to the three-wheel directory and `C1_BIN` to the local 17.12 binary directory. Use a fresh owner-only working parent, for example `WORK=$(mktemp -d /tmp/c1.XXXXXXXX)`. The accepted hashes are in `review.py`. Unset ambient `PG*` connection settings. Each command below is separate.

```bash
sha256sum --check SHA256SUMS
python3.12 -m venv "$WORK/venv"
"$WORK/venv/bin/python" -m pip --isolated install --no-index --only-binary=:all: --require-hashes --find-links "$WHEELS" -r accepted_b/accepted_a/requirements.lock
"$WORK/venv/bin/python" -B review.py --bindir "$C1_BIN" "$SQLITE_ZIP" "$B_ZIP" "$WORK/native"
"$WORK/venv/bin/python" -B reject_edits.py "$WORK/native/restart-normal"
```

For the container reproduction, use a fresh output and an already-staged image on a disposable local Engine. Its exact child digest is `c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03`. The runner checks the local digest and uses `--pull=never`.

```bash
"$WORK/venv/bin/python" -B review.py --docker "$SQLITE_ZIP" "$B_ZIP" "$WORK/docker"
"$WORK/venv/bin/python" -B reject_edits.py "$WORK/docker/restart-normal"
```

A successful matrix prints six retained cell names followed by `C1 evidence ZIP SHA-256 <digest>`. The negative readback prints `7 altered evidence cases refused`. An exception stops subsequent cells. Partial evidence can identify an incomplete cell. Preserve the original output folder and the relevant cluster, volume and logs, including partial evidence. Every new invocation requires a fresh folder.

To audit on another machine, take the exact `C1-evidence.zip`, its independently conveyed SHA-256 and this packet. Run `python3.12 -B evidence_archive.py C1-evidence.zip "$EXPECTED_SHA256"`. The offline reader checks the ZIP inventory, CRCs, per-member hashes, both controls and every measured cell. The ZIP contains public observations, dumps, exports and logs. The raw data directories remain with the reviewer. This is replayable synthetic evidence; SHA-256 binds bytes and an external reviewer must establish who produced the archive.

## Verification status and limits

Static byte joins, compilation and lint are in STATIC-VALIDATION.txt. The server lifecycle, negative cases, timing limits, monetary outcomes and offline re-audit still need measurement on Linux. This drill tests an application ACK gap after an endpoint commit and server-process death with intact storage. Power loss, disk corruption, a lost PostgreSQL COMMIT response, standby promotion and simultaneous failure of independent clusters remain outside its evidence. C2 remains a separate decision.
