# Translation contract

Translate part of the COBOL, CICS and VSAM application in `source/` to Java. Keep its behaviour exactly.

Work only from this folder. Do not search the web or read other folders. The application is public, and its published expected results are withheld on purpose.

**When the source does not settle something,** use what you know of CICS, BMS and Enterprise COBOL, and record the choice in `NOTES.md`. This contract wins over the source where they differ. The source wins over your general knowledge. Its statements win over its comments.

## Stage 3 scope

- Translate all nine online programs in full: the menu `BIVO00` and the functions `BIVO01` to `BIVO08`.
- Translate all five batch programs in full: `BIVB01` to `BIVB05`.
- Translate what they call: the pricing routine `BIVR01`, the edit services `BIVR02`, and from `BIVE00` the technical error screen.
- Leave out the audit writer `BIVS00` and the job control. The job streams in `source/jcl` show which files each program gets.
- Keep change counters, locking, rollback and the audit record of each update in memory. No screen or file shows a counter. It matters where a program compares the counter it saved with the record's, because another terminal or a job may have changed the record since. Describe your design in `NOTES.md`.

## Deliverable

```text
src/inn/Main.java   and any other classes under src/
NOTES.md            assumptions, and anything the source does not settle
```

- Java 21, standard library only, ASCII source.
- Compiled with `javac -d out` over every `.java` file, and started with `java -cp out inn.Main`.
- The program gets no arguments, network or repository. It can write only to folders named in `DUMP` and `JOB` requests.

## Protocol

Requests arrive on standard input and answers go to standard output, one ASCII line each, ending with a line feed. Flush after every answer. Send diagnostics to standard error only. When standard input closes, end with status 0 and no more output.

| Request | Meaning | Answer |
|---|---|---|
| `OPEN folder` | Take the seven files as the store. Sent once, first. Every change counter starts at zero. | `OK` |
| `START session` | Open a new terminal and run `BV00` with no COMMAREA. | One screen |
| `TYPE session row col text` | Fill an input field. | `OK` or `LOCKED` |
| `KEY session key` | Press `ENTER`, `CLEAR`, `PA1` to `PA3` or `F1` to `F24`. | One screen |
| `WAIT session` | Let a `BUSY` task run on to its next send. | One screen |
| `JOB name folder` | Run one batch job, `BJ01` to `BJ05`, to its end. | `RC n`, the return code |
| `DUMP folder` | Write the committed state of the seven files to an existing empty folder. Changes nothing. | `OK` |

- `session` is one capital letter. Use it as the terminal ID. Requests are always well formed.
- Everything after `OPEN `, `DUMP ` or the job name is the folder. It may contain spaces.
- Requests run one at a time, but several terminals can be open. They share the files, and each keeps its own context area.
- A temporary storage queue is kept until a program deletes it, even after its terminal is gone. Programs that use the same queue name share the queue.

### Typing

- `row` and `col` give the first character of a field, counting from 1. A BMS `POS` is the attribute byte, so the first character is one column to its right.
- Terminals send text exactly as typed. Only the programs change its case.
- The text replaces the whole field and is never longer than it. Positions after the text become nulls. One space separates `col` from the text, and any more belong to the text. An empty text, which still has that space, empties the field.
- A field sent with `FSET` returns its current contents at every key that sends data, typed or not, protected or not.
- Answer `LOCKED` and change nothing if no unprotected field starts there at that moment. Protection follows the attributes the program last sent, not only the map.
- Typing changes the terminal only. The program sees it at the next key that sends data. `CLEAR` and `PA1` to `PA3` send none.

### Screens

A screen is the whole display after the task ends:

```text
SCREEN
|<exactly 80 characters>|      (24 of these lines)
CURSOR row col
READY
```

- Show attribute bytes, nulls, fields with a non-display attribute and unused positions as spaces.
- A send with `ERASE` starts from an empty display. A send with `DATAONLY` keeps the fixed text, and keeps any field whose symbolic map value is nulls. It overwrites every field that has a value, and spaces are a value.
- A length of -1 in the symbolic map puts the cursor on the first character of that field.
- When a task returns without a next transaction, the last line is `ENDED` instead of `READY`. Any cursor position is then accepted. The terminal is gone, and `START` may open it again. `SEND TEXT` starts its text at row 1, column 2.

### Tasks that send more than one screen

The task stops directly after each send except its last:

- That screen ends with `BUSY` instead of `READY`. Any cursor position is then accepted.
- `WAIT` continues the task. It is the only request sent for a `BUSY` session, and it is sent only then.
- `DUMP` and requests for other terminals can come before the `WAIT`. They see what the task has committed so far.

## Batch jobs

`BJ01` runs `BIVB01`, and so on to `BJ05`. A job works on the same store as the terminals.

- Every run starts with fresh working storage.
- Each write to the store counts at once. Batch has no rollback, so a job that fails leaves what it wrote.
- A job is sent only while no session is `BUSY`. Terminals keep their screens and context areas. CICS has its files open for update again before the next key, so no online program finds them closed.
- `DISPLAY` output goes to standard error.

The job's folder exists. Each sequential file of the program is a file in it, named by its DD name:

| Files | Record length | Notes |
|---|---|---|
| `BIPARM` | 80 | There before the job starts, with one record. Missing if the job has no parameter. |
| `SEEDCTL` to `SEEDCHG` | As in Files | There before `BJ01` starts, one for each file of the store. |
| `JOBLOG` | 100 | |
| `AUDRPT`, `ARRRPT`, `INVPRT` | 81 | A carriage control character, then 80 print positions. `1` prints on the first line of a new page and a space on the next line. |
| `UNLDCTL` to `UNLDCHG` | As in Files | |

- Every record has its full length and ends with a line feed.
- Write the files the program opens, at every return code. One without records may be missing or empty. Leave no other files in the folder.
- The indexes over alternate keys are always up to date.

## Files

`ctl.txt`, `rty.txt`, `rom.txt`, `gst.txt`, `rsv.txt`, `fol.txt` and `chg.txt`. `layouts.json` gives the fields. `SEED` and `UNLD` files have the same records.

- ASCII, fixed-length records, each ending with a line feed, in ascending key order.
- Keep all spaces inside a record, including trailing ones.
- Signed amounts are a sign, seven digits, a point and two digits. Signed rates have five digits before the point. Unsigned rates have two and no sign. In `DUMP` and `UNLD` files a signed zero always has a plus sign.
- Change counters and audit records are not in any file.
- `OPEN` gets well-formed records but does not repeat the checks of `BIVB01`. They can show what a failed job left behind.
- An empty file in `OPEN` is one that was never loaded. While there is one, only `BJ01` and `DUMP` are sent.
- `SEED` files have full-length ASCII records but can break any other rule of this list. `BIVB01` alone decides which of them it refuses.
- Compare text in ASCII order.
- A browse started with a key of HIGH-VALUES stands after the last record, ready to read backward.
