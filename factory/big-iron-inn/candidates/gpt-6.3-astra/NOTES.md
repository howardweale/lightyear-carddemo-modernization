# Stage 1 translation

`inn.Main` serves the line protocol. `Session` runs BV00 and owns the current
transaction and terminal. A new `CheckIn` holds the BV04 context on entry from
the menu. F3 from BV04 discards that context. F3 from BV00 ends the session.
The seven other valid selections return to a blank selection with the literal
message `NOT IN THIS STAGE`.

## Terminal and context

- Each session has its own last sent values and a separate 24 by 80 terminal
  buffer. TYPE edits only that buffer. I preserve ASCII case and spaces, with
  no terminal uppercase translation. Field coordinates include the one-column
  adjustment for the BMS attribute.
- RECEIVE reads every FSET input, including protected ones. Both programs
  replace underscores and nulls with spaces. Only menu Enter and check-in
  Enter and F10 perform RECEIVE. Other keys discard pending edits when they
  redisplay the saved values or leave the screen.
- Both maps assign every variable output on every send, including blanks.
  Rebuilding the same fixed text and overlaying those outputs therefore
  gives the DATAONLY result as well as the ERASE result. The protocol exposes
  protection and cursor placement but omits color and intensity.
- The ready mode and the confirmation flag are independent. F12 in confirmation
  leaves both inputs open with the cursor on the room. The next F12 clears
  the display. A room error also leaves the reservation editable. In entry
  state an empty room requests a proposal. In confirmation an empty room
  triggers the required-field check.
- F10 compares the numeric room with the saved proposal before checking for
  night audit. A changed room must pass validation and be confirmed again.
  With an unchanged room, audit state `R` keeps confirmation active and shows
  BI004E. There is no batch process or file administration request in this
  protocol. I treat all seven loaded files as enabled with their normal CSD
  access and assume no separate BIVJCLOS hold.

## Data and edits

- The in-memory rows use the canonical ASCII layout. The control key is
  implicitly 1. Other keys are the leading fields, including both parts of
  the folio key. Input is already in key order and check-in changes no keys,
  so the tables preserve that order. Filtering rooms by their exact type
  gives the BIROMP1 browse order within that type.
- OPEN has no business-date override. I keep the supplied fixed-width decimal
  representations, including signs, and all padding. Stage 1 does no arithmetic
  on those fields. This avoids rounding or changing an untouched field on
  unload. DUMP writes each committed row followed by LF, including the last.
- Stored dates use the Gregorian calendar and the Enterprise COBOL range
  1601 through 9999. Zero displays as spaces. A zero or invalid control date
  ends the session through BIVE00. The reservation display inserts dashes
  directly. Nights use the difference in day numbers, with the magnitude's
  last two digits and a suppressed leading zero for PIC Z9. Valid stays have
  two real dates. I use day number zero for an undefined stay date.
- Guest names trim spaces at both ends of each part and truncate the joined
  name at 46 characters. Message formatting uses the 20 BIVCMSGS entries
  called here. Values replace placeholders in encounter order, lose trailing
  spaces and have a 20-character limit. The routine's 100-character output
  moves into a 79-character screen field.

## Locking, rollback and audit

All terminals share one Store. Every row starts with a zero change count.
The saved display is a snapshot, so a different terminal's update only
appears on a fresh read. No update locks survive a request.

F10 takes the reservation object's monitor, rereads its data and checks the
booking and arrival date. It then takes the room object's monitor and tests
the room rules before comparing both saved counts. A competing check-in of
the same reservation therefore produces BI401E. If another reservation took
the room, BI406E names the original room and the refreshed list proposes the
next one without entering confirmation.

Rollback uses deferred writes. Failed checks and technical errors leave the
shared records, counters and audit list untouched. Exiting the synchronized
blocks releases the locks before a new proposal. With both locks held,
`Store.commit` builds the two replacement images and the audit entry. It
appends the entry and installs both images with non-throwing assignments
under the same store monitor used by DUMP. Requests run serially. Each
rewrite advances its counter modulo 10,000,000.

The reservation changes only at columns 34 through 37 (status I and room).
The room changes only at columns 10 through 16 (occupying reservation).
Each commit keeps one 80-character BIVCAUD entry in memory with business
date, BV04, F04, K, RSV, the seven-digit reservation key padded to ten, the
session letter padded to four and 47 spaces. Neither the audit list nor the
counts go into the seven files.

## Technical errors and verification

I use CICS NOTFND (RESP 13, RESP2 80) for a missing required control, guest
or room type record. Invalid business dates leave both response codes at
zero. I assume successful rollback and terminal output. The protocol cannot
inject region failures or abend codes. SEND TEXT begins at row 1, column 2.
I treat the BIVE00 buffer as contiguous, preserving its own leading space
on each 80-byte row. Ended screens report cursor 1 1.

I reviewed all Java sources by hand, including the key paths and interleaved
terminal cases. Static comparisons checked ASCII and delimiters, BMS labels
and field positions, message literals, file keys, field offsets, update spans
and audit width against the supplied files. No Java compiler was available,
so compilation and runtime behavior remain unverified.

## Source license

Copyright (c) Giovanni Pellicciotta

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
