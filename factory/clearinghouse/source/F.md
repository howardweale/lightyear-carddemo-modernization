# Funding and wallet transfers

Use the configured business day and an open account. Supply mode and serial
on every request. Merchant and reference must be zero. No operation in this
family is available during a settlement interruption.

## Requests

LD, WD and TR require an unused slot and a positive principal in cents.
Successful entries are final (OK). Daily limits apply to initiated items,
loads, outgoing funds, incoming funds and transfers between the same accounts.

- LD credits the account after fees. The credit must be positive.
  Code 00 selects standard service and 01 selects express service.
- WD withdraws principal. Code 00 selects standard service and 01 selects
  express service. Available funds must cover principal and fee.
- TR sends principal to a distinct open account identified by code 01..08.
  The sender must have principal and fee available. The recipient receives
  the full principal. Same-day transfers in both directions share a limit
  on returned principal.
- LK uses zero slot and amount. Code 00 clears restrictions. Code 01 blocks
  withdrawals, outgoing transfers and new authorizations. Code 02 also blocks
  loads and incoming transfers. LK remains available under either restriction.

## Results

Mode N commits changes (C). Success codes are FLOD for LD, FWDR for WD,
FXFR for TR and FLCK for LK. FSAM (S) means the restriction already applied.
Rejections (E) leave all accounts and slots unchanged.

Mode F follows normal validation. The kernel undoes a successful change and
returns KUND (U), retaining the attempted operation fields. Rejections and
unchanged restrictions keep their normal results. Mode R is reserved for
settlement recovery and is invalid for this family.

The count is one per change. Base and fees are positive magnitudes or zero.
Net is the signed change in available funds on the primary account. The
operation audit reports today's gross loaded cents for LD and today's
combined withdrawal and sent transfer principal in cents for WD and TR.
These totals include the current change, even on undo. For LK the audit
counts LD, WD and TR initiated by the account today, including on FSAM.
Rejected operations report zero for all five fields.

## Rejection codes

- FARG invalid or unused fields, FOPT unsupported code, FAMT invalid amount,
  FKEY invalid slot, FDUP occupied slot.
- FACC invalid or missing account, FREC invalid or missing recipient,
  FSLF same account, FBLK restricted primary account, FFRZ frozen recipient.
- FOPS daily item count, FLIM load limit, FOUT outgoing limit,
  FRCV transfer receipt limit, FINC combined incoming limit,
  FPRL directional pair limit, FREV returned principal limit.
- FBAL insufficient available funds, FNET no positive load credit,
  FRNG balance out of range, FFEE invalid fee terms.
- FLED inconsistent daily history, FCHK inconsistent transfer booking.
