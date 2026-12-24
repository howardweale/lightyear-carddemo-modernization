# Notes on the stage 2 translation

## State of the work

- All nine online programs are translated in full, with `BIVR01`, `BIVR02`, the error screen of `BIVE00`, and the load and dump of the seven files.
- **Nothing has been compiled or run.** No Java compiler was available. Every class was checked by reading it, the program classes and maps next to their COBOL and BMS sources. The first compile and the first test run are still to be done.

## Where things are

All classes are in `src/inn/`.

| Class | Source | Content |
|---|---|---|
| `Main` | contract | Request loop and answers |
| `Terminal`, `ScreenMap`, `MapData`, `Attr` | BMS maps, `BIVCATTR` | 3270 display, maps, symbolic maps, attribute bits |
| `Task`, `Program`, `CommArea` | CICS, `BIVCCOMM` | One CICS task, what the programs share, the context area |
| `Region`, `Ksds`, `Rec` | `BIVB01`, `BIVB05`, record copybooks | Files, paths, queues, audit log, load and dump |
| `UnitOfWork` | CICS | Locks, undo steps, audit records, commit and rollback |
| `Cobol`, `Edit`, `Pricing`, `Messages`, `Rooms` | `BIVR01`, `BIVR02`, `BIVCMSGS` | Pictures, dates, rounding, amounts, prices, messages, room counts |
| `MainMenu` | `BIVO00` | Menu |
| `Availability` | `BIVO01` | Room availability |
| `Reservation` | `BIVO02` | New, change, cancel, inquire |
| `ReservationList` | `BIVO03` | Reservation list |
| `CheckIn` | `BIVO04` | Check-in |
| `Folio` | `BIVO05` | Folio and check-out |
| `GuestMaintenance` | `BIVO06` | Guests |
| `RoomMaintenance` | `BIVO07` | Rooms and room types |
| `Sweep` | `BIVO08` | Housekeeping sweep |
| `ErrorHandler`, `ErrorBlock` | `BIVE00`, `BIVCERR` | Technical error screen |

## Design: counters, locking, rollback and audit

**Files.** `Region` holds each file as a sorted map by primary key. The alternate index paths are further sorted maps that every write keeps up to date. A read gives the program a copy, so a record changes only through `write`, `rewrite` or `delete`.

**Change counters.**
- Every record has a counter. `OPEN` sets all of them to zero, and `DUMP` leaves them out.
- Each `rewrite` that raises the counter in COBOL raises it here. 9999999 wraps to 0.
- At Enter, the counter seen goes into the context area of the terminal. F10 reads the record again and compares.
- A different counter gives `BI005E` with the current data. A record that is gone gives `BI010E`.

**Locks.**
- `readForUpdate` locks the record for the unit of work until commit or rollback. `unlock` gives up a record that was not changed.
- A rewrite or delete without the lock is a program error and throws an exception.
- Two tasks can never compete for a lock. Requests run one at a time, and no task holds a lock when it stops at a `BUSY` screen. So there is no waiting and no deadlock handling. If it did happen, the task would fail with an exception.

**Commit and rollback.**
- Changes go to the files at once, each with an undo step. A rollback runs the undo steps in reverse order.
- `SYNCPOINT` and the end of a task commit. A failure rolls back before the error screen is shown.
- The sweep commits after each floor and before it sends the screen for that floor. A `DUMP` at a `BUSY` screen therefore shows exactly the floors done so far.

**Audit.** Each update adds one 80-character record in the layout of the source. It waits in the unit of work, reaches `Region.auditLog` at commit, and is dropped by a rollback. No request shows the log.

**Tasks with more than one screen.** Each task runs in its own daemon thread, and the request loop waits for it. At a send that is not the last, the task stops and hands control back. `WAIT` lets it go on. Only one thread runs at any time.

## Assumptions and choices

### Left out because the contract rules it out

- Files are always open for update. The paths for files held by `BIVJCLOS` (`NOTAUTH`, `INVREQ`, `DISABLED`) and the `INQUIRE FILE` check of the menu are not there.
- `BI004E` still appears when the control record says that the night audit is running (state `R`).

### Terminal and BMS

- `CLEAR` empties the display before the program runs. The programs then answer with `ERASE`, as they do for every key they do not use.
- A received field loses its nulls. An empty field arrives as low values, which the programs turn into spaces.
- `RECEIVE MAP` gives `MAPFAIL` when no field of the map has its modified-data tag on. The programs treat this as empty input.
- The first field with length -1 gets the cursor. No program sets more than one.
- `SEND TEXT` starts at row 1, column 2, as the contract says. The error screen of `BIVE00` is one text of 1920 characters, so all its rows are one column further right than in its working storage. The last character does not fit and is a space.
- Input and output bytes are read and written one to one, so any byte in a file survives a load and dump. Folder names are taken as UTF-8.

### COBOL

- `FUNCTION TRIM` of a field with only spaces gives an empty text.
- A result too large for its field loses its high-order digits, as without `ON SIZE ERROR`.
- `ROUNDED` rounds halves away from zero.
- Keys sort in ASCII order. EBCDIC sorts digits after letters. For codes that mix them, only charge codes could differ, so charge codes are dumped in the order of the input file. No function changes them.

### CICS

- **F7 in `BIVO03`:** `STARTBR` positions on the record at or after the key, and the first `READPREV` returns that record. Real CICS can answer `NOTFND` to such a `READPREV` when the exact key no longer exists. The translation follows what the program is written to do. It matters only when another terminal removes or moves the record at the edge of the page.
- **Duplicate keys on `BIRSVP3`** (type and arrival) come in order of reservation number. No result depends on this order.
- **The queue `BIVQ` plus terminal** is used by `BIVO03` and `BIVO05`. It stays until a program deletes it, also when its terminal ends. Each of the two deletes it when it starts, so neither reads items of the other. If it did happen, the item would count as missing.
- **An unexpected Java exception** counts as an abend with code `ASRA`. The unit of work is rolled back and the error screen ends the session. The stack trace goes to standard error.
- **RESP2** on the error screen is 80 for a missing record and 150 for a duplicate one.

### Behaviour of the source kept on purpose

These look odd, but the statements of the source produce them:

- In `BIVO05`, Enter with a wrong reservation number sets the page number to zero while the old page stays on the screen. After that, F7 gives `BI014W` and F8 counts from page 1.
- In `BIVO05`, `BI505I` takes its line number from the last line shown after the posting, because displaying the page overwrites the field with the new number.
- In `BIVO07`, a refused delete clears all fields below the key, so they are not taken for typed input at the next Enter.
