# Notes on stage 1

The Java has not been compiled or run: there was no compiler here. It was checked by reading only.

## Where things are

| Source | Java (`src/inn/`) |
|---|---|
| Terminal protocol | `Main` |
| BIVO00 | `MenuProgram` |
| BIVO04 | `CheckInProgram` |
| Paragraphs both programs share | `OnlineProgram` |
| BIVR02, requests F and M | `EditServices` |
| BIVE00 | `ErrorProgram` |
| BIVCCOMM, BIVCERR | `Context`, `ErrorBlock` |
| Record copybooks, conversion from BIVB01 and BIVB05 | `Records` |
| VSAM files, path BIROMP1 | `VsamFile`, `Store` |
| Unit of work, locks, audit queue BVAU | `UnitOfWork` |
| Maps BI00A and BI04A, 3270 display, BMS | `ScreenMap`, `SymbolicMap`, `Attr`, `Terminal` |
| RETURN, XCTL, HANDLE ABEND | `Cics` |

## Updates, locks, rollback and audit

This design cannot be observed in this stage.

- **Change counters.** Each record has one. It starts at zero, rises by one at each rewrite and wraps from 9999999 to 0. The context area keeps the reservation and room counters seen at Enter, and F10 compares them.
- **Locks.** F10 reads the reservation, then the room, for update. Each lock belongs to the task's unit of work and ends at its commit or rollback. Requests run one at a time, so no task ever waits for a lock.
- **Rollback.** Records are immutable. A rewrite replaces the record and saves the old one, and a rollback puts the old ones back in reverse order.
- **Audit.** F10 writes one 80-byte BIVCAUD record inside the unit of work. A commit moves it to `Store.audit`; a rollback drops it. The copy to queue BVAL by BIVS00 is not translated.
- **Dump.** Every task ends with a commit or rollback before the next request is read, so `DUMP` sees committed data only.

## Consequences of the source worth knowing

- F10 rechecks the rules before the counters. In this stage check-in is the only update, so a second check-in gets `BI401E` or `BI406E`. `BI005E` and `BI010E` are translated but cannot occur yet.
- After `BI406E` at F10, the room field already shows the next free room, while the message names the room that was taken.
- F12 in the confirm state, and any key that is not active, restore the screen from the context area. Text typed since the last Enter or F10 is lost.
- Guest names are cut at 46 characters. The longest possible name needs 47.
- Nights show the last two digits only (`PIC Z9`).

## Choices the source or contract does not settle

1. **`NOT IN THIS STAGE`.** Shown without a message identifier, on a fresh menu sent with `ERASE`, as if the function had returned to the menu at once.
2. **Error screen layout.** BIVE00 sends 24 rows of 80 characters with `SEND TEXT`. I let the text run on from row 1, column 2 without word wrapping. Every row therefore appears one column further right than in the program's table, and the last character, a space, is dropped. Valid input files should never lead to this screen.
3. **Abends.** An unexpected Java exception takes the `HANDLE ABEND` route to BIVE00 with abend code `ASRA`. The stack trace goes to standard error.
4. **File states.** The files are always enabled, open and updatable, so `INQUIRE FILE` has no counterpart. The "updates on hold" path for NOTAUTH, INVREQ and DISABLED is translated but never taken. Failures of SEND, RECEIVE, RETURN, XCTL, SYNCPOINT and WRITEQ are not modelled.
5. **Empty input.** An empty field reaches the program as nulls, which it turns into spaces. MAPFAIL gives the same result, so it is not modelled separately.
6. **Letter case.** Typed letters keep their case (CICS default `UCTRAN(NO)`).
7. **Blank names.** `FUNCTION TRIM` of an all-space name gives an empty text, as in Enterprise COBOL.
8. **Negative zero.** An amount of `-0000000.00` is dumped with a plus sign, as the edited picture would do.
9. **Record order.** Files keep their input order. This avoids any difference between ASCII and EBCDIC key order, and no record is added or deleted in this stage.
10. **Messages.** `EditServices` holds only the messages these two programs use. An unknown identifier gives a blank line, as in BIVR02.
11. **Ended sessions.** `TYPE` on an ended session answers `LOCKED`, and `KEY` repeats the last screen with `ENDED`. `START` on an open session replaces it.
12. **Cursor after `SEND TEXT`.** Reported as row 1, column 1.
