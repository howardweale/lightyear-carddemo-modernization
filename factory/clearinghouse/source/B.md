# Settlement

Use a configured service, the current business day except for DY, and a
serial. Zero all unused arguments. Modes N and F are available throughout.
R is exclusive to interrupted BP. Amounts below are in cents.

## Posting and rejection

BP takes no other arguments in N or R. N posts the queue in ascending slot
order (BPOS, or BEMP if empty). F requires a pending capture in slot.
BINT retains the postings before that slot and records the stop, even when
no item posted. Only inspections and BP recovery are available while
stopped. R resumes at the saved slot and clears the stop on success (BRES).
Count, principal, fees and merchant book increase cover only items posted by
this request. Audit is their principal captured before the current day.

RJ requires account, merchant and a pending capture reference belonging to
both. Code 00 accepts any such capture, 01 requires today's capture and 02
requires an earlier day. Code 03 rejects a duplicate and requires an earlier
pending or posted capture of the same amount on the same hold and date.
BREJ reports one item, its principal and fee, and the full wallet credit.
The credit applies even under a wallet restriction and leaves the hold
unchanged. Audit is the merchant's remaining pending principal.

## Reconciliation and close

RC requires an existing merchant. BREC reports count, principal and original
capture fees for the selected activity, with net and audit as follows.

- 00 covers lifetime postings. Net is book balance. Audit is payable.
- 01 covers today's postings. Net is sales less today's realized returns.
  Audit is sales from earlier capture dates.
- 02 covers pending captures. Net is potential wallet credit on rejection.
  Audit is principal pending from earlier days.
- 03 covers lifetime rejections. Net is wallet credit. Audit is principal
  rejected on its capture date.
- 04 covers open disputes with zero fees. Net is the negative amount withheld
  from payable. Audit is principal still open from earlier days.

DY requires a later day. BDAY reports the outgoing day's posting count,
principal, fees and sales less realized returns across all merchants.
Audit is pending principal carried forward. Holds and pending captures
survive close.

## Disposition and errors

C commits. S leaves state unchanged for RC and empty normal BP. I retains an
interruption. Successful RJ and DY in F return KUND with U, retaining the
attempted totals and audit only. E rejects without changes and with zero audit.

BARG indicates nonzero unused arguments, BOPT an unsupported option, BACC or BMER
an invalid or absent owner, and BSTP an invalid interruption slot.
BREF indicates a missing or noncapture reference, BOWN an owner mismatch,
BDON a settled capture, BAGE an ineligible date and BTWN no matching original.

Control discrepancies identify the affected records or balances with BQUE
(queue), BCHK (checkpoint), BORD (settlement history), BSRC (authorization
or capture), BADJ (adjustments), BLED (merchant) or BWAL (wallet).
