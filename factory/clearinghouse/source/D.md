# D family caller guide

Use an open account, the configured business day, a mode and a serial.
Set unused fields to zero. Adjustments require the original merchant
and account even when the account is restricted.

## Requests

- RF takes a new slot, a posted capture reference and positive cents.
  Use 00 for a standard refund, 01 for cancellation of the entire
  remaining balance without an open claim, or 02 for a defect.
  Multiple partial refunds are permitted.
- DS takes a new slot, a posted capture reference and positive cents.
  Use 00 for service, 01 for a duplicate charge in full, or 02 for a
  defect. An open claim or merchant award blocks a repeat of that reason.
  Policy and merchant category can restrict concurrent claims.
- RV takes an open dispute reference. Code 01 reimburses the account
  and 02 releases the reservation to the merchant. Both close the
  entire dispute. A late merchant response leaves only 01 available.
- ST takes the account alone with code 00 for all history, 01 for today,
  02 for the last seven days or 03 for the last thirty days including today.

RF and DS require available merchant payable and unreturned, undisputed
principal. Filing windows run from posting and depend on capture policy,
category and reason. Merchant response time runs from dispute opening.

## Results

DRFD confirms a refund, DOPN an open dispute, DCRD an account award
and DREL a merchant award. Each reports one item, principal, zero fees
and the change in available funds. The audit gives unreturned, undisputed
capture principal in cents after the action. A rejection reports the prior
amount if verified, otherwise zero.

DSTT counts transaction creations and terminal events, including either
side of a transfer. Base is signed principal movement in available funds.
Fees include reservations and are negative for releases or reversals.
Net is the change in available funds. The audit gives the largest decline
in cents from an earlier available balance within the period, including
the opening balance.

Rejections include DARG invalid fields, DOPT invalid code, DACC missing
account, DMRC missing merchant, DUSE occupied slot, DREF invalid reference,
DOWN ownership mismatch, DPOS unposted capture and DONE closed dispute.
DAMT means insufficient principal or payable, DFUL requires a full amount,
DCON signals conflicting claims, DTIM an expired filing window, DLAT a
late merchant response and DLED inconsistent records or balances.

Mode N commits successful changes (C). Mode F undoes an otherwise valid
change (KUND, U) and retains attempted operation figures and audit.
Statements (S) and rejections (E) remain unchanged in F. Mode R is for
posting recovery only. During interrupted posting only ST is available
in this family.
