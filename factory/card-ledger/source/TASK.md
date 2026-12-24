# Harbor | Java 21 translation

Changed for Harbor from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
Licensed under the Apache License, Version 2.0.

Translate the supplied COBOL application into a standalone Java 21 program in `Candidate.java`.
Use a public class `Candidate` in the default package with a standard main method. Use only the Java standard library.
Match the COBOL output byte for byte for every session, including unsuccessful requests and all later effects.
The supplied programs and copybooks define the behavior, including validation order and arithmetic.

Read standard input and write standard output. Emit no prompts, diagnostics or extra lines. Use a fresh invocation
for each session. Keep all state in memory between requests, including across posting runs. Do not hardcode cases,
invoke the original program, use external data or services, or depend on files, time, environment settings,
native code, subprocesses, a terminal or a network.

## Input

Each fresh process handles an independent business day. All data are fictional. A session contains at most
70 actions and at most 20 accepted items. Each action occupies one 19-character ASCII line with no separators.
A final line containing only a period ends the session and receives no response.

| Positions | Field | Meaning |
| --- | --- | --- |
| 1 | Operation | One uppercase command letter |
| 2-3 | Account | Two digits |
| 4-5 | Card | Two digits |
| 6-7 | Transaction | Two digits |
| 8-13 | Amount | Six digits, 000000 through 250000 cents, including opening balances |
| 14 | Plan | R, G or B on setup and X thereafter |
| 15-17 | Business day | Three digits, 001 through 360, constant for the session |
| 18 | Mode | N normal, F force failure during an otherwise valid update, R recover a failed batch |
| 19 | Key | E Enter, C Clear, P exit |

All numeric positions contain digits. Identifiers range from 01 through 99. Use 00 for an unused identifier
or to request context where supported. An unused amount is 000000. Missing keys, duplicate IDs and rejected
operations are part of the behavior to preserve.

## Commands

Start with two to four S records in ascending, distinct account order. Each S associates one distinct card with
one account and supplies its opening balance, plan and business day. Use mode N and key E. Setup leaves no selection.

| Operation | Request |
| --- | --- |
| A | Select an account by account number. |
| K | Look up a card by card number and select its account. |
| T | Enter a purchase on a card with a client transaction ID and positive amount. |
| P | Make a bill payment against an account with a client transaction ID and amount. |
| L | Start an ascending two-row history browse for the account. An optional ID is an inclusive lower bound. |
| N | Advance the browse. |
| V | View a transaction by ID. ID 00 uses the carried transaction selection. |
| D | Post queued items across accounts in transaction key order. |
| H | Produce a reconciliation report for one account. |
| Z | Inspect persisted state by explicit account number. |
| X | Submit an invalid request. |

For account-scoped actions, an explicit account or card can resolve the pair. When both are supplied they must agree.
With neither supplied use the selected account, except that Z requires an account number and V can infer the owner
from a transaction if no account is selected. Changing the selected account resets its transaction and page selection.
S, D, H and Z leave the account selection alone on Enter. A successful list page selects its first row.

Use N for normal processing. F on T or P requests rollback of an otherwise valid update. D with F and a pending
transaction ID stops at that item. D with R resumes the failed run from the checkpoint. Clear resets transaction
and page selection. Exit returns from a detail map to an active browse or returns home and drops the selection.
Only the period ends input.

## Output

For each action write one ASCII line of 202 characters followed by LF. Separate the 13 fields with one ASCII
vertical bar each. There are no internal separators, embedded bars, labels or trailing delimiters. Within a field
the components below are contiguous in the given order. Parentheses give widths. Numeric fields are zero padded.
Money is in cents. A signed width of 8 includes a leading plus or minus and seven digits. Zero has a plus sign.
Absent numeric values are zero. A dash marks an absent plan, kind or item state.

| Field | Width | Contents |
| --- | ---: | --- |
| 1 | 4 | Result status |
| 2 | 4 | Logical map name |
| 3 | 2 | Cursor AC account, CD card, ID transaction, AM amount or -- none |
| 4 | 4 | Account, card, transaction and amount attributes, E editable or P protected |
| 5 | 1 | Suggested next transaction letter |
| 6 | 13 | Selected account (2), card (2), ID (2), page (2), first ID (2), last ID (2), more rows Y/N (1) |
| 7 | 2 | Access path (1) and update indicator (1) |
| 8 | 23 | Displayed account (2), card (2), plan (1), account limit (6), card cap (6), opening balance (6) |
| 9 | 36 | Signed current (8), signed booked (8), posted purchases (7), posted payments (7), posted fees (6) |
| 10 | 23 | ID (2), kind T/P (1), category (1), card (2), amount (6), fee (4), state (1), origin day (3), processing day (3) |
| 11 | 10 | Session counts and pointer, each (2), in order accepted, pending, head ID, posted, rejected |
| 12 | 11 | Run state (1), run number (2), last committed ID (2), stopped ID (2), posted in run (2), rejected in run (2) |
| 13 | 57 | Account reconciliation components listed below, zero outside a report |

Field 7 uses S setup, A account, K card, C context, I transaction, B browse, Q posting queue, H report or a dash for no access.
Its second character is U for update intent, W for a committed write, R for rollback or a dash for neither.
Item states are Q pending, P posted and L rejected at posting. Run states are I initial, F stopped and C complete.

Field 13 contains posted, pending and rejected counts (2 each), small purchases, large purchases and payments (7 each),
fees (6), then signed final report page net, signed posted net and signed pending net (8 each).
