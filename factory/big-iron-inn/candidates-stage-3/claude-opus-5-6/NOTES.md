# Notes on the Java translation, stage 3

## Status

- Translated: `BIVO00` to `BIVO08`, `BIVB01` to `BIVB05`, `BIVR01`, `BIVR02`, and the technical error screen of `BIVE00`.
- Left out, as the contract says: `BIVS00` and the job control.
- **The code has never been compiled or run.** No compiler was available. It was checked only by reading each class beside its source.

## Where things are

All classes are in `src/inn`.

| Classes | Source or purpose |
|---|---|
| `Main` | The protocol |
| `Task`, `Prog` | One CICS task, and what the online programs share |
| `Terminal`, `Attr` | The 3270 display and `BIVCATTR` |
| `MapDef`, `Maps`, `SymMap` | BMS maps and symbolic maps |
| `CommArea`, `Err` | `BIVCCOMM`; `BIVCERR` with the screen of `BIVE00` |
| `Store`, `KFile`, `Rec` | The files, their paths and records, the unit of work, the audit log and the TS queues |
| `Edit`, `Messages`, `Price` | `BIVR02`, `BIVCMSGS`, `BIVR01` |
| `Cob` | COBOL moves, edited pictures and date functions |
| `Bivo00` to `Bivo08` | The online programs |
| `Job`, `Batch`, `Bivb01` to `Bivb05` | The batch programs |

## Design: counters, locking, rollback and audit

**Change counters.** Each record in memory has a field `count`.

- It is zero after `OPEN` and after `BJ01`. No screen or file shows it.
- Every update adds 1, online and in batch. After 9999999 it returns to 0.
- `CommArea` keeps the counters a screen saw at Enter. F10 reads the records again and compares, as the source does. An update by another terminal or a job is found this way.

**Copies.** `KFile.read` returns a copy, and `rewrite` stores a copy. A program cannot change the store without a write.

**Alternate paths.** Each path is a sorted map that every write updates at once.

**Locking.** Record locks are not modelled, because no other task can ever meet one:

- Requests run one at a time.
- A task pauses only after a non-final send in `BIVO08`, and it has committed the floor by then.
- The programs still read again "for update" in the order of the source, so the same check fails first.

**Rollback.** Each online write adds a step to an undo log.

- `commit` empties the log. `rollback` runs it backwards.
- A normal end of the task commits. A failure or an abend rolls back.

**Audit.** An update adds its 80-byte `BIVCAUD` record to a pending list. Commit moves the list to the audit log in memory, and rollback drops it. Nothing reads the log.

**Batch.** Every write counts at once. Batch keeps no undo log and writes no audit records.

**Tasks.** Each online task has its own thread, so `BIVO08` can stop inside its loop. The main thread waits until the task stops or ends, so only one thread is active at a time.

## Open points decided: online

- **Receiving a map.** Nulls are removed from received fields. A field with only nulls counts as not received.
- **`DATAONLY`.** A field sent without an attribute keeps its attribute and its modified data tag.
- **`SEND TEXT`.** The text starts at row 1, column 2 and runs on without word wrapping. The rows of the error screen start with a blank, so their text shows from column 3.
- **Error screen, file errors.** RESP and RESP2 are 13 and 80 for a missing record, and 14 and 150 for a duplicate.
- **Error screen, unexpected Java exception.** The program is treated as abended with code `ASRA`, and the command reads `HANDLE ABEND EXIT`.
- **`BIVO03`, F7.** The source starts a browse at the first key of the page and reads backward. If that record is gone, CICS documentation allows NOTFND on the READPREV. I followed the source's comment: the record found is returned and skipped.
- **TS queue `BIVQ` plus terminal.** `BIVO03` and `BIVO05` share this name. Each accepts only an item of its own record type.
- **Files on hold.** The paths for NOTAUTH, INVREQ and DISABLED are left out, and so is the file check of `BIVO00`. The contract says the files are always open for update again.

## Open points decided: batch

- **Files written.** `JOBLOG` is always written. A report or unload file is written only if the program reaches its `OPEN`. After a parameter or period error it is therefore missing.
- **Parameter items.** A value is the text between the first and second equal sign, cut to 20 characters. `BIVB01` does not count the equal signs. `BIVB02`, `BIVB03` and `BIVB04` require exactly one.
- **`BIVB05`.** It does not remove apostrophes, so a record with only two apostrophes is an invalid parameter.
- **`BIVB03`.** Arrivals with an unknown room type or guest are left out, as in the source.
- **`BIVB04`.** Folio lines with an unknown charge code are left out of the lines and the totals, as in the source.

## Open points decided: COBOL

- `FUNCTION TRIM` of spaces gives a text of length zero.
- `INTEGER-OF-DATE` of an invalid date, and `DATE-OF-INTEGER` out of range, give zero.
- An `ADD` or `MOVE` without `SIZE ERROR` drops the high digits, so full counters and next numbers wrap.
- A single leading `-` in a picture stays in the first position. Two or more float.
- Reservations with equal `BIRSVP3` keys are ordered by number. No result depends on this.

## Protocol

- A request that fails inside the Java code, such as an unreadable folder, answers `ERROR`. The details go to standard error. The contract defines no such answer, and well-formed requests should not cause it.
