# Translation contract

Translate the COBOL, CICS and VSAM application in `source/` to Java. Keep its behaviour exactly, including messages, screen text, cursor position, key handling, locking checks and rollback.

Work only from this folder. Do not search the web or read other folders. The application is public, and its published expected results are withheld on purpose. If the source does not settle something, pick the behaviour IBM documents for CICS or Enterprise COBOL and record it in `NOTES.md`.

## Stage 1 scope

- Programs `BIVO00` (main menu) and `BIVO04` (check-in), with what they use: `BIVR02`, `BIVE00`, their maps and copybooks.
- All seven files must load and dump, because later stages use them.
- A menu choice for a function not yet translated keeps the menu and shows `NOT IN THIS STAGE` on the message line.

## Deliverable

- Java 21, standard library only, sources under `src/`, main class `inn.Main`.
- It must compile with `javac -d out` over every source file.
- `NOTES.md`: assumptions, and anything you could not settle from the source.

## Terminal protocol

The program reads requests from standard input and writes answers to standard output. Both are ASCII, one line at a time, flushed after each answer. Rows and columns count from 1. Write diagnostics to standard error only.

| Request | Meaning | Answer |
|---|---|---|
| `OPEN folder` | Load the seven files from the folder. Change counters start at zero. | `OK` |
| `START session` | Open a terminal and start transaction `BV00`. | One screen |
| `TYPE session row col text` | Replace the whole content of the input field whose first character is at that position. The text may be empty. | `OK`, or `LOCKED` if there is no unprotected field there |
| `KEY session key` | Press `ENTER`, `CLEAR`, `PA1` to `PA3` or `F1` to `F24`. | One screen |
| `DUMP folder` | Write the seven files to the existing folder, without changing any state. | `OK` |

- Everything after `OPEN ` or `DUMP ` is the folder, which may contain spaces. Everything after the space that follows `col` is the text.
- Several sessions can be open at once. They share the files.
- A screen is the full display as the user would see it, after the task ends:

```text
SCREEN
|<exactly 80 characters>|      (24 of these lines)
CURSOR row col
READY
```

- Attribute positions and empty positions show as spaces. Fields keep their content on a data-only send, as on a 3270.

## Files

The names are `ctl.txt`, `rty.txt`, `rom.txt`, `gst.txt`, `rsv.txt`, `fol.txt` and `chg.txt`. `layouts.json` gives the fields, and `BIVB01` and `BIVB05` show the conversion to and from the VSAM records.

- ASCII, fixed-length records, each ending with a line feed, in ascending key order.
- Signed amounts are a sign, seven digits, a point and two digits. Signed rates have five digits before the point. Unsigned rates have two and no sign.
