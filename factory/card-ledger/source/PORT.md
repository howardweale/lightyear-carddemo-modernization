# Harbor | Source crosswalk

Changed for Harbor from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
Licensed under the Apache License, Version 2.0. See the accompanying LICENSE and NOTICE.

Harbor is a single-process Linux adaptation of selected CardDemo programs, records and maps.
The paths below are relative to the upstream `app/` directory.

| CardDemo source | Harbor files | Adaptation |
| --- | --- | --- |
| `cbl/COTRN00C.cbl` | `browse.cob` | Ordered start, read-next, first and last keys and lookahead become a forward two-row account browse. |
| `cbl/COTRN01C.cbl` | `detail.cob`, `screen.cob` | Selection transfer, keyed detail, clear and return use a carried account and page. |
| `cbl/COTRN02C.cbl` | `lookup.cob`, `charge.cob`, `journal.cob` | Key checks precede sale data checks. Client IDs replace generated IDs. Duplicate writes fail across accounts. |
| `cbl/COBIL00C.cbl` | `payment.cob`, `journal.cob` | Read for update, check the outstanding balance and record a payment. Enter permits a partial payment. |
| `cbl/CBTRN02C.cbl` | `posting.cob`, `settle.cob`, `unit.cob` | A recoverable queue supports card lookup, limit checks, rejects, category totals and account updates. |
| `cbl/CBTRN03C.cbl` | `report.cob` | Day filtering, detail and totals become an account reconciliation with three posted items per report page. |
| `cpy/CVACT01Y.cpy`, `cpy/CVACT02Y.cpy`, `cpy/CVACT03Y.cpy` | `books.cpy`, `lookup.cob` | Reduced account, card and cross-reference records use two-digit keys and plan limits. |
| `cpy/CVTRA05Y.cpy`, `cpy/CVTRA06Y.cpy` | `books.cpy` | History and daily changes retain keyed amounts, classification and business days in place of timestamps. |
| `bms/COTRN02.bms`, `bms/COBIL00.bms` | `main.cob`, `harbor.cpy`, `screen.cob`, `reply.cob` | Map inputs, cursor and protected fields become a fixed line exchange. |

The plans set distinct card caps, account limits and fee rates. Sale size and the business day affect fees.
Harbor keeps the current balance separate from settled activity. Posting can reject an authorized purchase
when key order changes the credit available. The desk uses a single day and omits cardholder, merchant,
expiry, security and sign-on fields.

The shared area models one conversation. In-memory tables stand in for indexed files, category balances and
the posting queue. A forced failure rolls back one staged update. Checkpoints last for this process only.
There is no terminal emulation, concurrency, crash persistence, external sort or live payment service.

## Linux build

From this directory, use GnuCOBOL 3.1.2 in free format with the default dialect. Link all programs in one invocation.

```
cobc -free -x -o desk main.cob browse.cob charge.cob detail.cob journal.cob lookup.cob payment.cob posting.cob reply.cob report.cob screen.cob settle.cob unit.cob
```

The executable reads standard input and writes standard output. See `TASK.md` for the line protocol.
