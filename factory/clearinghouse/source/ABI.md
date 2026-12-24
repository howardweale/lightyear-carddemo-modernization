# Clearinghouse integration contract

Use the build and source conventions in BOUNDARY.md. Each routine takes
one parameter by reference. Put `COPY "shared.cpy".` in linkage and use
`procedure division using ch-area.` at the left margin. Return with GOBACK.
Use only your family's literal STATIC calls with the same ch-area and your
own prefix (F, A, B or D, lowercase in filenames). No other dependencies,
copybooks or persistent storage. The kernel owns dispatch, I/O and snapshots.

## Request and completion

The kernel initializes ch-area once, restores only ch-state if requested,
then initializes ch-work and ch-res before every request. ch-state is 4284
DISPLAY characters. INITIALIZE gives numeric zero and text spaces. ch-req
is the read-only 25-byte request in TASK.md order, q-op, q-ac, q-mc,
q-slot, q-ref, q-amt, q-day, q-code, q-mode, q-ser. ch-work is shared
across all calls within a request. Coordinate its use inside each family.

The kernel handles CF, OA, OM, QA, QM, QT and invalid operations. First CF
sets g-day, g-policy and g-limit. Reconfiguration changes only policy and
limit among the business fields. OA sets a-tier and a-free. OM sets m-cat.
Zero a-tier or m-cat means absent. Existing rows cannot be reopened.

Before domain dispatch the kernel requires configuration, q-day = g-day
(DY requires q-day > g-day), and mode N or F except BP recovery. While
b-stop is nonzero only BP in R and inspections QA/QM/QT/RC/ST in N or F
are allowed. BP in R requires b-stop nonzero. No implicit day changes.

Each route validates its own arguments per TASK.md, including zero unused
fields, positive q-amt for inserts, existence, ownership, duplicate slots
and legal source states. Options must support 00. Other option meanings, limits,
fees, decision order and audit calculations belong to each family.
Guard every subscript before use, including derived keys, q-code for TR
and parent links. Use separate nested tests so evaluation never depends
on short circuiting. Valid indices are 1..8, 1..6, 1..40 respectively.

Always return r-stat (four uppercase letters starting with your family
letter, K reserved to kernel) and r-flag. The kernel saves ch-state before
dispatch and applies these outcomes once per request.

| r-flag | Meaning and kernel action |
|---|---|
| E | Reject. Restore state and zero r-count, r-base, r-fees and r-net. |
| S | Successful read or no change. Restore state. |
| C | Commit one successful mutation. In F restore instead and emit KUND with flag U. |
| I | Only BP in F at a valid stop. Return BINT. Keep the prefix and checkpoint. |

Only the kernel emits U. F runs normal validation and mutation logic before
rollback except BP. Reads, rejections and empty sweeps never trigger undo.
Only retained C and I increment g-step, once, in the kernel after return.
No family changes g-step. All fields of ch-state, including audit and daily
data, roll back together. ch-res survives undo and interruption.

Populate r-count (items processed), r-base (principal), r-fees (fee),
r-net (signed change) and r-audit (nine-digit operation audit). Zero is
the initialized default for inapplicable fields. For a single change use
count one, positive magnitudes and the change to the primary a-free.
Use principal and fee of the new row on insert, remaining amounts on
release, capture amounts on posting or rejection and DS principal on RV.
For EX and BP aggregate affected items only, using total a-free change
for EX and m-book change for BP. RC, DY and ST define their own summary
totals. Each family owns its optional durable audit accumulator f-mark,
a-mark, b-mark or d-mark respectively. Keep audits in range.

The kernel selects keys after disposition as in TASK.md. It formats all
fields from ch-req, ch-state and ch-res. In output order after the keys,
account data are a-tier, a-lock, a-free, a-held, a-spend and merchant
data are m-cat, m-book, m-pay, m-pend. Transaction data are t-kind,
t-state, t-ref, t-amt, t-fee, t-left, t-res, t-back, t-open, t-exp,
t-end-day, t-ord. Fields 32..34 are b-stop, g-pend, g-post. Fields
35..39 are the five operation fields above. The kernel appends g-step
and its summary of all durable bytes.

## Durable records

All money is unsigned cents in state. Never underflow or truncate. t-row
is a single global slot space, free iff t-kind is spaces. Never reuse,
delete or renumber an occupied slot. On insert initialize the row, copy
q-op, q-day, q-ser, q-ac, q-mc, q-ref, q-code and q-amt to corresponding
t-kind, t-day, t-ser, t-ac, t-mc, t-ref, t-code and t-amt. Set t-seq to
g-step + 1, t-policy and t-limit to the current configuration and t-fee
to the original fee or zero. These creation fields are immutable. Serial
is descriptive only. t-ref points to the immediate parent slot. TR stores
the receiving account in t-code. Leave inapplicable fields initialized.

| t-kind | t-state | Parent |
|---|---|---|
| LD WD TR | OK final | none |
| AU | OP intact, PT partly used, CL exhausted, VO released, EX expired | none |
| CA | QU pending, PO posted, RJ rejected | AU |
| RF | OK final | CA |
| DS | OP open, AC awarded to account, MC awarded to merchant | CA |

On a transition to CL/VO/EX, PO/RJ or AC/MC stamp t-end-day, t-end-ser,
t-end-code from the acting request and t-end-step with g-step + 1.
Only PO/RJ get t-ord. Final-at-creation OK rows have no end stamp.
LK, VO, EX, BP, RJ, DY and RV create no rows. Only LD, WD, TR, AU, CA,
RF and DS insert. Reads never change any state.

## Integration checklists

### FROUTE

- LD credits a-free by principal less fee. WD and TR debit principal plus
  fee. TR credits the distinct recipient by principal. Write the OK row.
  Fees stay with the house. Never draw on a-held.
- Track daily principal in a-load (LD), a-out (WD and sent TR), a-in
  (received TR). Count initiated LD/WD/TR in a-ops for the sender or loader.
- LK sets a-lock. 00 is clear, 01 blocks WD, sending TR and new AU, 02
  also blocks LD and receiving TR. Existing obligations and compensating
  credits remain serviceable. LK itself is available under restriction.

### AROUTE

- AU checks a-lock, creates OP and moves principal plus fee from a-free
  to a-held. Store remaining principal in t-left, unconsumed fee in t-res,
  and first expired day in t-exp (may exceed 360). Only OP/PT contribute
  to a-held. a-spend is today's captured principal excluding rejected
  captures. Outstanding holds and fees never count as a-spend.
- CA consumes positive principal and its allocated reserved fee from
  t-left, t-res and a-held, leaving a-free unchanged. Exhaustion consumes
  all residual fee. Mark the AU PT or CL. Create QU with the consumed fee,
  increment g-pend and add principal to m-pend and a-spend. No capture on
  or after t-exp. Each CA is independent once created.
- VO before t-exp and EX at or after t-exp on OP/PT release both remaining
  amounts to a-free from a-held, zero both, and mark VO or EX. EX scans
  all slots ascending, one atomic mutation even in F, S if empty. No
  automatic sweep. No release operation affects prior captures.

### BROUTE

- The queue is exactly CA rows in QU, ascending slot. Prevalidate before
  changing state. BP in N posts all (S if empty). BP in F requires
  q-slot naming a pending item or E with no effects. Commit each earlier
  item completely, set b-stop to q-slot and return I before touching it,
  even for an empty prefix. BP in R starts at b-stop inclusive, posts the
  remaining queue once and clears b-stop. N and R require q-slot zero.
- Each PO or RJ removes principal from m-pend, decrements g-pend,
  increments lifetime b-ord and stores that ordinal in t-ord. Keep all
  creation data. PO increments lifetime g-post and daily m-items, adds
  principal to m-gross, m-book, m-pay and daily m-sales. No wallet change.
- RJ verifies the source AU and pending CA. Restore the CA principal and
  fee to a-free. Reverse a-spend by principal only for a same-day CA.
  Never reopen the hold. No merchant posted balance changes.
- RC is read-only. DY allows holds to age across days. On success DY
  initializes every a-daily and m-daily and moves q-day to g-day.
  Preserve restrictions, balances, open holds,
  history, ordinals and lifetime totals.

### DROUTE

- Use PO captures only. Preserve PO and g-post through all adjustments.
  t-back is realized principal returned, t-open is unresolved disputed
  principal on the CA. Their sum cannot exceed t-amt. Never return fees
  or adjust a-spend. Verify the parent chain and matching owners.
- m-book is posted principal less realized returns. m-pay is the portion
  still payable after reserving open disputes. RF creates OK and reduces
  m-pay. DS creates OP, adds principal to t-open and reduces m-pay only.
  Both draw only on undisputed, unreturned principal and available payable.
- RV closes DS in place for its full principal and reduces the CA t-open.
  MC restores m-pay. AC uses the existing reservation without another
  m-pay debit. For both RF and AC, credit a-free, reduce m-book and
  increase the CA t-back, lifetime m-back and daily m-returns by principal.
- ST is read-only. Include both sides of TR when selecting account history.
  Creation and terminal event steps survive serial reuse and restarts.
