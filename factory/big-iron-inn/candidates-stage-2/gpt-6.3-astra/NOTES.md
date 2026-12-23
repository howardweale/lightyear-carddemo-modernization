# Stage 2 translation

The entry point is `inn.Main`. The Java sources are self-contained. They require Java 21 and its standard library. The application reads the seven files at OPEN and writes only at DUMP.

## How to follow the translation

- `Bivo00` through `Bivo08` contain the online programs. I used a local translation script to turn the supplied declarations, paragraphs, maps and message table into Java source. The script is unnecessary at build time and runtime. Paragraph names become Java method names and data names use underscores. Comments on assignments identify the corresponding level-88 conditions.
- `Cobol` implements the field operations used here. `Data` holds the shared copybook layouts. Each program invocation gets its own storage. Each position represents one COBOL byte, with ASCII for printable data. Fields, groups, redefinitions, table elements and reference modifications view that same storage. A group move copies the whole representation, including packed numbers. The generated offsets are zero-based. Subscripts and reference modifications are one-based.
- `Program.price` and `Program.edit` implement BIVR01 and BIVR02 using the caller's parameter areas. `Messages` contains the BIVCMSGS text. `Bive00` builds the technical report.
- `Store` handles the BIVB01 and BIVB05 record conversions. Its external column lists follow `layouts.json`. OPEN supplies control key 1 and the copied room and reservation key fields. DUMP uses only the external columns, in primary key order, with explicit signs on signed amounts and rates.

## Task and update boundaries

Each terminal keeps its display, next transaction and private COMMAREA. An XCTL replaces the program inside the current task, preserving the transaction ID. A normal RETURN commits any remaining work and saves the specified context for the next key. A RETURN without a transaction ends the session. I right-pad the one-character terminal ID to four characters in CICS fields.

`Cics` keeps a private set of pending record images and audit entries. READ UPDATE locks a file and primary key and remembers the record for REWRITE or DELETE. WRITE checks for a duplicate and locks the new key. A task reads its own changes. UNLOCK releases an unchanged record. SYNCPOINT publishes the pending changes to the base files, alternate paths and audit list together. Rollback discards pending work. Both release the task's locks. Requests are serialized, and the intermediate sweep sends occur outside the locked portion of each floor.

Counters are seven-digit fields in the internal records, zero on load and on insertion. The translated update paragraphs increment them with wraparound. The programs save the relevant observations in the terminal context and recheck them in source order, including any business checks that precede the conflict test. There is no lock across the user's confirmation interval. The audit list retains the exact 80-character BIVCAUD images at the source's WRITEQ TD points. A multi-file action can have a single audit entry. The sweep audits each rewritten room. Neither counters nor audit entries appear in DUMP.

BIVO08 saves a continuation at each progress send. The first send lists the waiting floors. Each floor then has a running send followed by a committed, completed send. WAIT resumes the same working storage. The initial floor list and progress denominator survive, while the room numbers on a floor are read after its running send. Previously committed floors survive a later rollback. The final summary returns READY.

## Interpretation choices

- BMS named fields use a 12-byte prefix and five bytes of metadata per field. Input and output share a storage view. The Java map positions already account for the attribute byte. All editable fields in these maps use FSET. A protected FSET field still participates in RECEIVE. Empty input is represented by nulls before the program's input cleanup. A zero output attribute keeps the previous attribute on DATAONLY and uses the physical default on ERASE. Color and highlighting have no protocol representation.
- SEND TEXT copies a continuous buffer starting at column 2, including the leading space in BIVE00's own first row. The last byte beyond the screen is clipped. For simulated command responses I use the CICS primary code with RESP2 zero where no secondary reason is supplied. An unexpected Java execution fault enters the technical handler as ASRA.
- The primary and alternate indexes compare fixed-width ASCII keys. The type/arrival path uses reservation number to order duplicates and returns DUPKEY when another identical alternate key follows. GTEQ positions on the first qualifying key for either direction. Generic starts use the specified prefix. HIGH-VALUES positions after the end. Each path has an independent browse position.
- MAIN temporary storage is shared by full queue name across programs and terminal lifetimes, outside record rollback. Items are one-based. WRITEQ without REWRITE appends and returns the new item number when requested. A short READQ target receives the prefix and LENGERR. Only DELETEQ removes the queue.
- Fresh alphanumeric storage starts with spaces and numeric storage with zero, followed by explicit VALUE assignments. INITIALIZE uses the category defaults. Numeric operations use exact decimal values, truncate to the receiving picture unless ROUNDED, and round half away from zero at each ROUNDED assignment. Edited signs follow the fixed or floating position of the picture. Dates use the Gregorian calendar with 1601-01-01 as integer day 1. Out-of-range integer date conversions return zero.
- I kept the programs' individual validation and browse rules. For example, the availability browse starts 14 days before arrival and the reservation availability check starts 13 days before arrival. The edit service accepts a point with digits on either side or both, subject to its digit limits.

## Verification

No Java compiler was available. I reviewed the Java source and used local static checks for paragraph references, method argument counts, balanced delimiters, ASCII, message identifiers, screen positions and symbolic offsets including repeated rows, and the field order and widths of all seven external layouts. I also traced the task transfers, confirmation checks, rollback and sweep continuations. Compilation and runtime protocol behavior remain unverified.
