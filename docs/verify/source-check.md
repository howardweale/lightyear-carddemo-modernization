# Accounting for every source file

A rewritten program can pass every test and still have missed a file nobody thought
to test. This check compares the source a builder was given with what the builder says
it used. The judge refuses to set up a sealed test on private data until every file is
either used or explained.

## The builder's statement

```json
{
  "schema": "source-use-statement/1",
  "builder": "Name of the team or tool that wrote the new program",
  "used": {
    "cbl/POST.cbl": "<sha256>"
  },
  "left_out": {
    "cbl/OLDRPT.cbl": {
      "sha256": "<sha256>",
      "reason": "Prints a report that is no longer produced",
      "approved_by": "Name of a person other than the builder"
    }
  }
}
```

The hashes tie the statement to exact file contents, so a file that changes later has to
be looked at again. A name or reason needs letters or digits that a reader can see, and
no characters that reorder the text on screen.

## Run it

When you approve the source, before the builder gets it, record its fingerprint:

```sh
python -m lightyear_judge.source_check --source approved-source
```

It reads every file in the folder and prints how many there are and one fingerprint for
all of them. It stops at a link, a special file or anything it can't read, because
skipping one would hide it. When the builder is done, check the statement:

```sh
python -m lightyear_judge.source_check --source approved-source --statement statement.json
```

It prints the result and exits with 1 if anything is open:

| Problem | Meaning |
| --- | --- |
| `unexplained` | In the source folder, but not in the statement |
| `not_in_source` | In the statement, but not in the source folder |
| `different_version` | The statement names other contents for the file |
| `listed_twice` | Both used and left out |
| `reason_or_name_missing` | Left out without a reason or without a name |
| `excused_by_builder` | The builder excused its own omission |

Add `--graph` with a knowledge graph to see what each unexplained file writes and who
calls it. Files that write data are listed first. `in_graph: false` means the graph has no
entry for the file, so its empty lists say nothing. The graph only adds clues and never
explains a file, so a gap in the graph cannot hide one.

## In a judge task

Name the folder, the statement and the fingerprint you recorded in the task's private
`config.json`. The folder must belong to the judge account and be closed to everyone else
(`chmod 700`):

```json
"source_check": {
  "source": "/var/lib/lightyear-verify/source",
  "statement": "/var/lib/lightyear-verify/statement.json",
  "approved_sha256": "<source_sha256 from the first command>"
}
```

`init` runs the check itself and stores the finished result in the task record, including
each reason and name. Without a complete check on that exact source it stops before
creating anything. A practice task with `fixture: true` may leave `source_check` out only
when its test data is exactly the public INTCALC runs in
`tests/mainframe/fixtures/arrival-rehearsal`.

`fixture: true` also lets the judge name the fields that differ. To use it on other
made-up data, such as a changed copy of the public runs, add that data's fingerprint as
`synthetic_sha256`. The first command above prints it for any folder. Without it, `init`
refuses the task. Never do this for private data.

`init` also gives the task its own copy of the test files, in the task's private folder.
Changing the folder you named has no effect on that task afterwards. The judge compares
the copy with what `init` recorded before it starts a program and again before it gives a
verdict, and `replay` checks it too.

## Limits

- The check shows that no file in the source folder was overlooked. It cannot show that
  a file was read with care, or that a reason is a good one.
- Names are recorded as written. The check does not confirm who a person is.
- The statement covers the source, and is not tied to one particular JAR.
- On Windows it can miss some kinds of folder link. The judge itself needs Linux.
- The judge takes your word that data named in `synthetic_sha256` is made up.

The tests replay the file choices of twelve earlier builds. Each was limited to 40 of 56
programs, and the check flags all 16 that each one skipped.
