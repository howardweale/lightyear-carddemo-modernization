# Stage 3 translation

The entry point is `inn.Main`. Each of the nine online programs, five jobs, two services and the technical error program has its own Java class. I used a temporary translation script to carry the declarations and procedure paragraphs into Java. The delivered Java is self-contained. It requires Java 21 and the standard library. It reads no source files or metadata at run time.

The `p_` methods correspond to the original paragraphs, with underscores in place of hyphens. The statements retain the order of source checks, including the checks repeated on confirmation. Conditions declared at level 88 are expanded at their use sites. The two sort procedure sections in BIVB03 use an in-memory list of released records ordered by arrival, type and reservation number.

## Storage and arithmetic

- `Cobol.Field` is a view into a program's working storage. Its arguments give the zero-based offset, storage length, picture descriptor and table stride. Subscripts and reference modifications use one-based positions. The internal characters represent logical bytes. A group copy preserves the underlying display, packed and binary fields, including fields visible through another definition of the same storage.
- I used spaces for fresh text fields and zero for fresh numeric fields, then applied explicit values. INITIALIZE restores the corresponding default range. Each online entry and each job has fresh working storage. The two called services reuse their own working storage within that program activation and copy their linkage areas in and out.
- Arithmetic uses decimal values. A receiving picture controls scale, sign and width. ROUNDED uses nearest with ties away from zero. Other assignments discard excess fractional digits toward zero. Overflow without an explicit check retains the low-order digits. BIVR01 rounds the surcharge, discount and tax at the individual source steps. The stored sign of zero is positive on external output.
- Calendar day 1 is Monday, 1601-01-01. The calendar test accepts valid Gregorian dates through 9999-12-31. A missing stored date displays as spaces in the edit service. For unchecked conversions I used zero for an unparseable date and extended the day count arithmetically for offsets outside the validation range.
- COBOL text comparison pads the shorter operand with spaces and uses ASCII order. TRIM removes spaces. ALPHABETIC and ALPHABETIC-UPPER include space, with additional restrictions applied by the calling paragraphs. The seed text class uses the source's explicit punctuation list.

## Files, concurrency and audit

`Store` owns seven ordered primary indexes and four alternate indexes. The values are immutable internal record images. `Formats` maps the external records to the copybook layouts and back. OPEN supplies control key 1, fills the duplicate path fields, and starts all change counters at zero. OPEN performs no seed validation. DUMP sees only committed images and omits the internal fields.

A counter lives in its record's seven-digit packed field. Programs save counters in the COMMAREA and compare them where the source does so. They also set initial counts, increment and wrap them explicitly. This preserves the source's different handling of insertions, changes, deletions, failed confirmations and intervening batch rewrites. For example, BIVO04 rechecks the stay and room rules before comparing the two saved counters.

An online task has a `Store.Unit`. READ UPDATE reserves a primary key and supplies the current record for that file. UNLOCK releases an unchanged reservation. A rewrite or deletion consumes the current update position. Changed keys stay locked until the unit ends. Other terminals see the committed indexes. The updating task can also read its pending changes. SYNCPOINT commits the changes and the queued 80-byte BIVCAUD images together. ROLLBACK discards both. Both operations release locks. A normal task return commits the remaining unit. The in-memory audit list follows the actual WRITEQ TD calls, including one per rewritten room in the sweep. The audit writer and job control are outside the translation.

Batch writes go directly to the same committed indexes, including counter changes. A failed job leaves earlier writes intact. In particular, the restart phase and key for BJ02 come from the control record that was actually rewritten. The program's separate handling of a repeated folio key is preserved.

## Terminal and CICS choices

- A terminal owns the display, next transaction and COMMAREA. The four-byte terminal ID is the session letter padded on the right. XCTL retains the current transaction ID and unit of work. RETURN TRANSID sets the ID for the next key.
- The symbolic map has a 12-byte prefix. Each named field has a signed halfword length, attribute, color, highlight and contents. Map positions in `Maps` already point to the first data character. Fixed literals include assembler continuations. Color and highlighting have no visible protocol representation.
- Typed text replaces the cell contents. RECEIVE fills the unused tail with nulls. It returns modified fields and all fields tagged FSET, even if protected. CLEAR erases the terminal and the attention keys supply no data. On DATAONLY a null attribute leaves the current attribute unchanged. All-null contents leave the previous contents in place. A length of -1 overrides the initial cursor.
- SEND TEXT places the first source byte at row 1 column 2 and continues across rows, clipping at the end of the display. This also counts the leading blank in BIVE00's own 80-column buffer.
- The housekeeping progress sends suspend the Java virtual thread inside SEND. A semaphore hands control back to the request driver until WAIT. No two request handlers operate on the store concurrently. The sweep counts floors up front, fetches that floor's rooms after the in-progress send, and commits before showing Done. No record lock spans a progress wait.
- Main-storage queues belong to the store and are keyed by their full queue names. They survive terminal shutdown and are independent of recoverable file writes. Items are one-based. A write without REWRITE appends and returns the assigned item number when requested. A short read buffer gives LENGERR. BIVO03 and BIVO05 share the BIVQ name for the same terminal.
- GTEQ positions at the first qualifying key. The initial forward or backward read returns that position. HIGH-VALUES starts beyond the end for a backward read. Generic positioning uses the supplied prefix. Equal type/arrival keys are ordered by reservation number, with DUPKEY or batch status 02 when another equal path key follows.
- The region is enabled and available between jobs. I assumed normal terminal, queue and audit capacity. For missing keyed records I used RESP 13 and RESP2 80, and for duplicate primary inserts RESP 14 and RESP2 150. Other secondary responses default to zero. The error handler uses the block passed by the failing paragraph. An unexpected Java runtime fault takes the no-COMMAREA abend path with ASRA.

## Batch files and review

I modeled empty clusters as opening successfully and returning end of file on the first sequential read. An absent optional BIPARM opens with status 05 and reads as end of file. Fixed-width input is read before consuming the line feed, so malformed seed contents reach BJ01. Sequential outputs are created on OPEN OUTPUT. Reports have an explicit control character plus 80 print positions. No sort work files are written.

No Java compiler was available. I reviewed the Java and used local static checks for paragraph coverage, field and method references, call signatures, record sizes, map positions and list strides, signed cursor lengths, message widths and identifier coverage. All 692 source paragraphs in scope have corresponding methods. The ten physical maps and 122 messages are included. Compilation and execution against the external scenarios remain unverified.

The translated application is derived from the supplied Big Iron Inn source, copyright (c) Giovanni Pellicciotta, under the MIT license in `LICENSE.md`.
