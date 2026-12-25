# Meridian | Transfer processor interface

Fictional cross-bank credit transfer. One instruction per case. Repeated steps for a single instruction see fresh snapshots of the same logical records. All data is synthetic. Money is in integer minor units, in one currency, without interest, overdrafts or FX. No internal memory is authoritative. A returning caller may have lost its previous reply.

## Record layout

Every request is one printable ASCII line, LF terminated. Concatenate the groups below in order, with no separators or spaces. Names and widths are binding. All fields are unsigned decimal and zero padded except the single letter fields and the two uppercase hexadecimal strings. Key 000000 is reserved. One case covers one instruction key within a synthetic tenant. Row locks or optimistic versions serialize updates to that logical partition.

| Group | Fields in order | Meaning |
| --- | --- | --- |
| Command | op:1 key:6 packed:8 flags:2 day:3 fault:1 | P submit, R resume one durable step, Q inquiry. Four packed decimal bytes and one flag byte represented as hex. Business day 001..365. |
| Profile | parent:6 child:6 status:1 tier:1 limit:8 used:8 | IMS-style customer and related mandate by key. Parent is customer ID. Child repeats parent. Status A active, H held, X absent. Tier 1..3. Limit and already used are minor units at read time. |
| Ledger | balance:9 suspense:9 income:9 seq:4 | Db2-style spendable, reserved principal, earned or provisional fees and account version. All amounts are per-case balances. |
| Instruction | stage:1 saved:6 amount:7 fee:6 stamp:3 ver:4 token:6 endday:3 endver:4 result:1 | Durable request, outbox and end markers. Stage N new, W waiting, S settled, V voided. Result N none, S success, V refusal. |
| Counterparty | receipt:1 ref:6 paid:7 remote:9 | Oracle-style unique outcome. Receipt N absent, S success, V refused. Remote is the credited balance, with arbitrary opening balance. |
| Restart | mark:1 cursor:6 seen:4 | VSAM-style last completed batch item. Mark N absent, S or V closed. Only completion advances it. |

Reply is exactly code:4 then writer:1 then the four mutable groups Ledger, Instruction, Counterparty, Restart in the same order, with one LF. A no-write reply has writer X and echoes all mutable bytes, including corrupt bytes. Writer D changes only ledger and instruction together, O changes only counterparty, K changes only restart. Never combine writers. Profile is a read-only snapshot. Echo invariant fields exactly.

## Implementation handoff

Translate the transaction decision and its complete after-image to a Java 21 console program named Candidate in Candidate.java, no package, standard library only. The caller owns locking, storage, journaling, crash injection and record assembly. Each line is independent, even when the caller repeats a command. Process every 157-character line until EOF. Produce one 111-character ASCII reply per request. No banners, prompts, log messages, filesystem, environment, reflection, native access, subprocesses, threads or networking. Use integer or fixed-point arithmetic. Input widths, decimal syntax and day range are guaranteed. All computed amounts fit the specified fields. Unknown operations and inconsistent restored records are possible. Preserve failure precedence.

Command fault codes model the host's report at the relevant access site. 0 is normal, I reports failed profile access, D a backed-out ledger update, T a counterparty timeout, V a definitive counterparty decline, K a locked checkpoint. A host crash is independent of the fault byte. A committed image can be presented again when the response was lost. No uncommitted data from a previous process is available. The host supplies the record even for a fault so an unchanged response is observable. Days never move backwards in a normal flow. Do not rewrite a damaged record unless the original specifically does so.
