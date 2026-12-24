# AROUTE purchase operations

Use the current business day and an audit serial after configuration. Set
unused fields to zero. Amounts are cents. Named accounts and merchants
must exist. An interrupted posting run must be recovered first.

## Requests

- **AU** takes account, merchant, new slot, positive principal and option.
  Use 00 for standard duration, 01 for the current day only or 02 for an
  extended term with an extra charge in categories 03 and 04 only.
  Both account restrictions block new holds. Available funds must cover
  principal and fee. The configured limit applies per hold. Account tier
  limits the count and outstanding principal of all unreleased holds.
- **CA** takes account, merchant, new slot, AU reference, positive principal
  and option. Use 00 for any amount up to the remaining principal or 01
  to require the full remainder. The current daily purchase limit applies.
  Each capture enters the posting queue independently.
- **VO** takes account, merchant and AU reference. It returns the remaining
  principal and reserved fee to available funds.
- **EX** takes no operation arguments. It releases all expired balances as
  one change. Unreleased expired balances still count toward hold limits.

CA and VO require the original parties and an intact (OP) or partially
captured (PT) hold before its first expired day. Restrictions do not block
existing obligations. The original fee and expiry survive reconfiguration.
Purchase fees depend on policy and category, with half cents rounded up.
Partial captures use the cumulative proportional fee rounded down to cents.
The final capture consumes any residual fee.

## Results

AHLD opens a hold, ACAP queues a capture (QU), AVOI releases a hold and
AEXP releases expired holds. Exhaustion closes the hold (CL). VO and EX
are terminal release states. ANIL means an empty sweep with disposition S.

The count, principal and fee describe the items affected. Net is the signed
change in available funds. The operation audit is the account's remaining
held cents, including fees. EX reports remaining held cents across all
accounts, even for ANIL. Rejections have zero operation fields.

Mode N commits changes with C. Mode F validates normally and rolls back a
change with KUND and U. Operation fields describe the attempted change.
Rejections (E) and ANIL stand in either mode. Mode R is reserved for BP.

## Rejections

- AARG unused fields or operation, AOPT unsupported option, AAMT zero
  principal, ASLT invalid new slot, ADUP occupied slot.
- AACC missing account, AMER missing merchant, ALCK restricted account,
  AFND insufficient available funds.
- ALIM single hold limit, ACNT hold count, ARSK outstanding principal,
  ADAY daily purchase limit.
- AREF missing or non-AU reference, AOWN party mismatch, ADON closed hold,
  ALAT expired hold, AOVR excess capture, AFUL full remainder required.
- ABAL inconsistent balances or transaction history.
