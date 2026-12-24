# Clearinghouse translation

Translate the supplied COBOL application into a single Java 21 source file
`Candidate.java` with public class `Candidate`, no package and only the
standard library. Match the application's observable behavior for all valid
input streams, including business rejections, audit values, injected failures
and recovery. The supplied application defines the detailed rules and their
order. Use only standard input and standard output. Use no external programs,
services, files, clock, randomness or data from other runs.

## Input

Each scenario starts in a fresh process. Lines are printable ASCII with LF.
There are at most 220 requests per scenario across all restarts. Each request
has 25 characters without separators. Numeric fields are zero-padded decimal.

| Positions | Field | Range |
|---|---|---|
| 1-2 | operation | two uppercase letters |
| 3-4 | account | 00 or 01..08 |
| 5-6 | merchant | 00 or 01..06 |
| 7-8 | slot | 00 or 01..40 |
| 9-10 | reference | 00 or 01..40 |
| 11-16 | amount in cents | 000000..400000 |
| 17-19 | business day | 001..360 |
| 20-21 | code | 00..99 |
| 22 | mode | N normal, F injected failure, R recovery |
| 23-25 | audit serial | 001..999, may repeat |

The first request of a scenario is CF with starting day, policy and limit. Later
configurations may change policy and limit. DY requests the next business
date, which may skip dates. Other requests normally use the current day.
There is no date wrap. Accounts and merchants may be absent.

The following are the normal arguments in addition to day, mode and serial.
Unused fields are zero. An option is an operation-specific code with 00 as
the default. Syntactically valid requests may violate business rules.

| Op | Purpose and arguments |
|---|---|
| CF | configure, amount 020000..300000, policy code 01..04 |
| OA | open account, account, amount 010000..300000, tier code 01..04 |
| OM | open merchant, merchant, zero amount, category code 01..04 |
| QA / QM / QT | inspect account / merchant / slot respectively |
| ZZ | invalid operation |
| LD / WD | load / withdraw, account, new slot, amount, option |
| TR | transfer, sending account, new slot, amount, receiving account in code |
| LK | change restriction, account, code 00 clear, 01 outbound, 02 frozen |
| AU | authorize, account, merchant, new slot, amount, option |
| CA | capture, account, merchant, new slot, authorization reference, amount, option |
| VO | release balance, account, merchant, authorization reference |
| EX | sweep expired holds |
| BP | post queue, slot identifies interruption point in F only, R resumes |
| RJ | reject queued capture, account, merchant, capture reference, option |
| RC | reconcile, merchant, option |
| DY | close day, new date in day |
| RF / DS | refund / open dispute, account, merchant, new slot, posted capture reference, amount, option |
| RV | resolve, account, merchant, dispute reference, code 01 account or 02 merchant |
| ST | statement, account, option |

## Output

Write one response immediately for every request. Each response has 41 fields
in the following order with a single ASCII vertical bar between fields, no
leading or trailing delimiter, exactly 249 printable characters plus LF.
No spaces or embedded delimiters. All numbers are decimal with leading zeros.
Signed fields include a mandatory leading + or - within the width, + for zero.
All monetary values are integer cents. Text codes are uppercase.

| # | Field | Width |
|---|---|---|
| 1 | result | 4 |
| 2 | echoed operation | 2 |
| 3 | echoed serial | 3 |
| 4 | disposition (E rejected, S unchanged, C committed, U undone, I interrupted) | 1 |
| 5 | current policy | 2 |
| 6 | current business day | 3 |
| 7 | current limit | 6 |
| 8 | account key | 2 |
| 9 | tier | 2 |
| 10 | restriction | 2 |
| 11 | available | 10 |
| 12 | held | 10 |
| 13 | daily purchase spend | 10 |
| 14 | merchant key | 2 |
| 15 | category | 2 |
| 16 | merchant book | 10 |
| 17 | merchant payable | 10 |
| 18 | pending principal for merchant | 10 |
| 19 | transaction key | 2 |
| 20 | transaction kind | 2 |
| 21 | transaction state | 2 |
| 22 | parent reference | 2 |
| 23 | original principal | 6 |
| 24 | original fee | 6 |
| 25 | remaining hold principal | 6 |
| 26 | remaining reserved fee | 6 |
| 27 | principal returned on capture | 6 |
| 28 | principal disputed and open on capture | 6 |
| 29 | expiration day | 3 |
| 30 | terminal event day | 3 |
| 31 | settlement ordinal | 2 |
| 32 | interrupted posting slot | 2 |
| 33 | pending capture count | 2 |
| 34 | posted capture count | 2 |
| 35 | operation count | 3 |
| 36 | operation base, signed | 12 |
| 37 | operation fees, signed | 12 |
| 38 | operation net, signed | 12 |
| 39 | operation audit | 9 |
| 40 | durable commit count | 3 |
| 41 | durable state summary | 9 |

Book and transaction fields reflect the resulting state. Operation fields may
describe attempted changes. Select slot if nonzero, otherwise reference. Use
explicit account and merchant keys where supplied, filling missing keys from
the selected transaction when present. Retain selected keys even for missing
rows. Represent absent row data, including absent kind and state, with zeros.

## Process controls

Control lines are separate from requests. A lone period ends the process
silently. A lone ! writes one nonempty printable ASCII snapshot line with LF
and exits. A new process may receive @ immediately followed by that snapshot
on its first line. Restore silently and continue. Each implementation uses
its own private snapshot format. A candidate receives only its own snapshots.
All later responses, including summaries and recovery, must match uninterrupted
execution through any number of restarts. Emit no prompts or diagnostics.
