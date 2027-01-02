# Judge user guide

The judge answers one question: does a new Java program give the same results as the old
COBOL one? You give it a runnable JAR. It starts the JAR on test files whose mainframe
results are already known, compares every field, and gives a verdict with a receipt. It
uses no AI model.

It grades one program today: the CardDemo interest calculation, called INTCALC (COBOL
program `CBACT04C`).

| If you want to | Read |
| --- | --- |
| Understand a result | [Reading a result](#reading-a-result) |
| Set up the judge and look after it | [For the operator](#for-the-operator) |
| Have a program checked | [For the builder](#for-the-builder) |
| Look up an error message | [When it refuses](#when-it-refuses) |

## How it works

Two people or teams take part, and they need separate accounts:

- **The operator** looks after the judge and holds the test files.
- **The builder** writes the new program. It can be a person or an AI agent.

1. The operator gives the judge the test files: what went into the mainframe job, and what
   came out.
2. The builder hands in a JAR.
3. The judge starts the JAR in a closed box. The program sees only what went in. It can't
   see the right answers, and it has no network.
4. The judge compares what the program wrote with what the mainframe wrote.
5. The judge gives a verdict and keeps a record that can be checked again later.

Use the judge twice. While the builder works, a **public judge** shows it where its
mistakes are. When the builder has finished, a **sealed judge** gives the program one try
on files the builder has never seen. Only the second result tells you whether the program
is right, because a builder can fit a program to a test that gives feedback.

## Reading a result

| Verdict | Meaning |
| --- | --- |
| `equivalent` | Every compared field matches, on these test files |
| `divergent` | The program finished, but at least one result is different |
| `indeterminate` | No answer: the program failed, took too long or wrote something unreadable, or the judge had a fault. Never count it as a pass |

While the judge is still working, the verdict is `pending`.

### What a match doesn't tell you

- It covers only what is in the test files. If they hold no closed account, the match says
  nothing about closed accounts. Choose files with the cases that matter to you.
- It says nothing about speed, security or how well the code is written.
- A match from a public judge is weaker than one from a sealed judge, because the builder
  had feedback. A match on the fifth try is weaker than one on the first.

### What a difference looks like

On practice files, the judge names the field:

```json
{"dataset": "STEP15/TRANSACT", "field": "TRAN-RECORD.TRAN-AMT",
 "kind": "value-differs", "count_band": "1"}
```

`STEP15/ACCTFILE` is the updated accounts and `STEP15/TRANSACT` is the new interest
transactions. `count_band` says how many records are affected: `1`, `2-10` or `>10`. The
judge never shows the values themselves.

| Kind | Meaning |
| --- | --- |
| `value-differs` | The field holds a different value |
| `missing-record` | The mainframe wrote a record that the program didn't |
| `extra-record` | The program wrote a record that the mainframe didn't |
| `count-differs` | The number of records is different |
| `type-or-format` | The judge couldn't read the file as the right kind of records |
| `nonzero-return-code` | The program reported a failure when it ended |
| `abend` | The program was stopped, or took too long |

On private files, the judge names only the output file:

```json
{"dataset": "STEP15/TRANSACT", "kind": "differs"}
```

Read the verdict first. A program that fails on private files is also listed this way,
under `STEP15/ACCTFILE`, and that doesn't mean its account file is wrong.

### The receipt

Every try gets a receipt with a digital signature, so a later change to it can be found.
When someone shows you one, check these:

| Part | Check |
| --- | --- |
| `artifact_sha256` | It equals `sha256sum program.jar` for the program you have |
| `verdict` | It is `equivalent` |
| `attempt_number`, `submission_limit` | Which try this was, and how many there were |
| `status` | `completed`. Anything else means the judge had a fault or was stopped |
| `disclosure_mode` | `field` is only for practice files. Private files always have `confidential` |

To check the signature, get the judge's public key from the operator directly, not from
the person who gave you the receipt. In the operator's folder it is
`session/authority.public.pem`. Then, on a machine with the judge's software:

```sh
/opt/lightyear-verify-venv/bin/python -I - receipt.json authority.public.pem <<'PY'
import json, sys
from lightyear_control_tower.decisions import verify_envelope
receipt, key = (open(name, "rb").read() for name in sys.argv[1:])
receipt = json.loads(receipt)
print("genuine" if verify_envelope(receipt.get("receipt", receipt), key) else "NOT genuine")
PY
```

A genuine receipt shows that this judge gave this verdict. It can't show that the operator
chose good test files.

## For the operator

### 1. Install it

You need Linux, Python 3.11 or later, Java 17 or later, and bubblewrap, which makes the
closed box. On Windows, use Ubuntu in WSL and keep everything on its Linux disk, not under
`/mnt/c`.

As an administrator:

```sh
sudo apt-get install git bubblewrap openjdk-21-jdk-headless python3-venv
sudo useradd --create-home --shell /bin/bash lyjudge
sudo useradd --create-home --shell /bin/bash lyagent
sudo git clone https://github.com/howardweale/lightyear-carddemo-modernization /opt/lightyear-verify
sudo python3 -m venv /opt/lightyear-verify-venv
sudo /opt/lightyear-verify-venv/bin/pip install -e '/opt/lightyear-verify[verify]'
sudo chmod -R go-w /opt/lightyear-verify /opt/lightyear-verify-venv
```

`lyjudge` is the judge's account and `lyagent` is the builder's. Neither may have
administrator rights, and the builder must not be able to change the judge's software.

Ubuntu 24.04 needs one more step for bubblewrap, described in the
[main guide](README.md#apparmor-on-ubuntu-2404-and-wsl). To install only the judge,
without the builder's tools, use the [standalone package](standalone-package.md).

Then ask the judge to grade records with known answers. Start from `/`, because the
judge's account may not be able to open your own folder:

```sh
cd /
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge self-test
```

It should print `{"status": "passed", "cases": 7}`. Don't use the judge if it says
anything else. The judge repeats this check before every submission.

### 2. Set up the public judge

Make the folders and copy in the practice files:

```sh
sudo install -d -m 700 -o lyjudge -g lyjudge /var/lib/lightyear-verify
sudo install -d -m 700 -o lyjudge -g lyjudge /var/lib/lightyear-verify/evaluation
sudo install -d -m 755 -o lyjudge -g lyjudge /srv/verify-tower
sudo cp -r /opt/lightyear-verify/tests/mainframe/fixtures/arrival-rehearsal/INTCALC-run1-2026-10-05 \
  /var/lib/lightyear-verify/evaluation/
sudo chown -R lyjudge:lyjudge /var/lib/lightyear-verify/evaluation
```

Use run 1 only. Run 2 has different times in it on purpose, so a right program doesn't
match it.

Save this as `/var/lib/lightyear-verify/config.json`, owned by `lyjudge`. Replace `1002`
with the number that `id -u lyagent` prints:

```json
{
  "task_id": "practice-intcalc",
  "agent_uid": 1002,
  "fixture": true,
  "evaluation": "/var/lib/lightyear-verify/evaluation",
  "exports": "/srv/verify-tower/exports",
  "tower_workspace": "/srv/verify-tower",
  "submissions": 50,
  "attempt_slots": 50,
  "public_task": {"source": "CBACT04C", "target": "Java"}
}
```

| Setting | Meaning |
| --- | --- |
| `fixture` | `true` for practice files. It lets the judge name fields. Never use it for private data |
| `evaluation` | The test files, in the same private folder as the task |
| `exports`, `tower_workspace` | Where status files and requests for a human decision go |
| `submissions`, `attempt_slots` | How many tries, from 1 to 100. Set both to the same number. The default is 5 |
| `public_task` | Notes the builder can read. Put nothing secret here |

**Choose the number of tries with care.** The first task on a set of test files fixes how
many tries all later tasks on those files share. A new task doesn't reset it.

Create the task, then start the service:

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge init \
  --data-root /var/lib/lightyear-verify/session --config /var/lib/lightyear-verify/config.json
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge serve \
  --data-root /var/lib/lightyear-verify/session --task practice-intcalc --port 8770
```

The first prints `"status": "initialized"`. The second prints `"status": "ready"` and keeps
working until you stop it. You can stop it and start it again with the same command. If
you stop it while it's grading, that try is used up.

Give the builder two things: the address `http://127.0.0.1:8770`, and the contents of
`/var/lib/lightyear-verify/session/token`. The token works like a password. Give the
builder nothing else from that folder.

Last, make the builder's work folder. The builder's tools read only this folder, and need a
list of the public files in it. An empty list is enough to start:

```sh
sudo install -d -m 755 -o lyagent -g lyagent /srv/dev
echo '{"files": {}}' | sudo tee /srv/dev/public.json
```

To let the tools read copybooks and sample records there, add them to the list as the
[main guide](README.md#public-development-workspace-and-tools) shows.

A later task needs a new task folder and a new `exports` folder.

### 3. Run the final test

[A public judge and a sealed one](two-judges.md) has the full steps. In short:

1. Before the builder starts, record the fingerprint of the COBOL source you give it. See
   [accounting for every source file](source-check.md).
2. Choose test files the builder has never seen and can't guess. Use the same layout as
   the practice files.
3. When the builder has finished, stop its session. Collect its JAR, and its statement of
   which source files it used.
4. Create the sealed task and grade the JAR once:

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge grade \
  --data-root /var/lib/lightyear-sealed/session --task sealed-intcalc \
  --program /var/lib/lightyear-sealed/program.jar
```

It prints the receipt. The exit code is 0 only for `equivalent`.

If the builder then corrects its program, the next final test needs new files. The old
ones have become practice files.

### 4. Look after the results

**See why a program failed.** The builder gets no error text, because it could carry
private data. You can read it yourself:

```sh
sudo -u lyjudge find /var/lib/lightyear-verify/session/arrivals -name execution.log
```

Share it with the builder only when the test files are public.

**When the judge pauses.** If the judge has a fault, or is stopped while it's grading, the
try is used up. The judge then waits for a person to decide whether to go on. That
decision needs Control Tower and its key, which you set as `tower_public_key` before you
create the task. Without that key, you can't continue the task or add tries. See
[Control Tower](README.md#control-tower) for the public judge, and
[after an equipment failure](two-judges.md#after-an-equipment-failure) for the sealed one.

**Check an old result.** `replay` compares the saved results again and checks the judge's
records for changes. It doesn't start the program. It needs the fingerprint of the last entry in
the judge's journal. Stop the service, then get it:

```sh
sudo -u lyjudge python3 -I -c 'import json, pathlib
folder = pathlib.Path("/var/lib/lightyear-verify/session/journal")
print(json.loads(max(folder.glob("*.json")).read_text())["content_sha256"])'
```

Write it down somewhere else, such as in an email to a colleague. Without that separate
copy, nobody can tell whether the last entries were removed. To check the results later:

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge replay \
  --data-root /var/lib/lightyear-verify/session \
  --public-key /var/lib/lightyear-verify/session/authority.public.pem \
  --journal-head <the fingerprint you wrote down>
```

It prints `"status": "verified"`. If you start the service again, get a new fingerprint
afterwards.

**What to keep.** Keep the whole private folder, the judge's software, and the folder
`.lightyear-verify-ledger` in the judge account's home, which counts the tries. Don't
delete, edit or move anything in them. If you restore a backup, put it back in the same
place, or the judge will refuse it.

**Updates.** A task works only with the exact judge, Java and bubblewrap it was created
with. After an update to any of them, older tasks take no more submissions and their results
can't be replayed. Finish and check your results first, or keep the old machine.

## For the builder

### What your program must do

The judge starts your JAR like this:

```sh
java -Xmx256m -jar program.jar \
  --carddemo.input-dir=/inputs \
  --carddemo.output-dir=/outputs \
  --carddemo.processing-date=2022071800 \
  --carddemo.timestamp=2022-07-18-00.00.00.000000 \
  --carddemo.final-account-policy=source-faithful
```

- **Read** `tcatbal.txt`, `discgrp.txt`, `cardxref.txt` and `acctdata.txt` from the input
  folder.
- **Write** `acctdata.txt` and `transactions.txt` to the output folder.
- **Use the same record layouts** as the COBOL copybooks. See [the files](#the-files).
- **Use the date and time you are given**, not the computer's clock. They can differ from
  the ones above.
- **Do what the COBOL does**, even where it looks wrong. That is what `source-faithful`
  means.
- **End with exit code 0.** With any other code the verdict is `indeterminate`, even if
  the results are right.

The output files already exist and are empty. Write into them directly. Your program
can't create other files there, and can't replace these by renaming a temporary file. For
temporary files, use `/tmp`.

| Limit | Value |
| --- | --- |
| Time, for all the test files together | 300 seconds |
| Java heap memory | 256 MB |
| Each output file | 16 MB, and 32 MB for all of them |
| Temporary files | 64 MB |
| JAR | 64 MB |
| Network | None |

### The files

Every file is plain ASCII text with one record on each line. The
[copybooks](../../spec/mainframe/copybooks) say where each field starts.

| File | Copybook | Characters on each line |
| --- | --- | --- |
| `tcatbal.txt` | `CVTRA01Y` | 50 |
| `discgrp.txt` | `CVTRA02Y` | 50 |
| `cardxref.txt` | `CVACT03Y` | 50 |
| `acctdata.txt`, in and out | `CVACT01Y` | 300 |
| `transactions.txt`, out | `CVTRA05Y` | 350 |

- **Keep every line at exactly this length**, with its spaces. Public copies of these files
  can have shorter or longer lines. The ones the judge gives you don't.
- **End every line with a line break, the last one too.** Without it, the verdict is
  `indeterminate`.
- **Write amounts without a decimal point.** The last character holds the last digit and the
  sign together: `{` and `A` to `I` are 0 to 9 for a positive amount, and `}` and `J` to `R`
  are 0 to 9 for a negative one. In an 11-character field, 123.45 is `0000001234E` and
  -123.45 is `0000001234N`.

[`candidate-java`](../../candidate-java/README.md) is a finished example of this program.
To find out how well a builder works on its own, don't show it that folder.

### Hand it in

The builder's tools work with Claude Code, Codex and other agents that support MCP. The
[main guide](README.md#harness-configuration) shows how to connect each one, and how to
list the public files it may read. Put the token in the environment variable
`LIGHTYEAR_VERIFY_TOKEN` before you start the agent.

1. Call `get_task` to see the assignment and how many tries are left.
2. Test your program on your own files first. Each submission uses up a try.
3. Put your JAR in the work folder. Call `submit_candidate` with its path inside that
   folder, and a new UUID. You get an attempt ID back.
4. Call `get_verdict` with that ID, at most every two seconds, until it no
   longer says `pending`.
5. Call `get_receipt` with the same ID, and keep what it returns, unchanged.

For a JAR at `/srv/dev/build/program.jar`, step 3 looks like this:

```text
submit_candidate(path="build/program.jar", request_id="3f2b8c1e-5a74-4d0e-9b61-7c2f0e8a1d95")
{"ok": true, "attempt_id": "attempt-5d0c...", "verdict": "pending"}
```

If you lose the connection while submitting, send the same JAR again with the **same**
UUID. You get the same attempt back and lose no try. A new UUID uses up another one.

| Tool | What it does |
| --- | --- |
| `get_task`, `get_budget` | Show the assignment and the tries left |
| `submit_candidate`, `get_verdict`, `get_receipt` | Hand in a program and read the result |
| `describe_copybook`, `decode_records`, `read_job_log` | Read the public files the operator listed |
| `lane_status` | Show whether this kind of conversion has been qualified |
| `propose_normalization` | Ask a person to allow a difference in a time field. It changes nothing by itself |

### When a submission is refused

The judge answers `request-refused` and gives no reason, so that nobody can learn about the
hidden files from it. The reply shows how many tries are left. Check these:

- No tries are left.
- Your last submission is still being graded.
- The judge has paused and the operator has to decide.
- The file isn't a JAR.
- The UUID isn't in the usual lowercase form, or you used it before with a different JAR.
- The judge failed its own check. Ask the operator.

`path-refused` and `file-refused` come from your own tools, before the judge sees anything.
Use a path inside the work folder, such as `build/program.jar`, not a full one, and a JAR of
at most 64 MB.

`judge-unavailable` means the service isn't started, the address or token is wrong, or you
sent more than 120 requests in a minute.

## When it refuses

The operator sees the reason on the last line of the error, such as
`ValueError: private-root-must-be-owner-only`. A refusal before a submission starts uses
up no try.

| Message | What to do |
| --- | --- |
| `judge-requires-unprivileged-linux-user` | Use Linux and the judge's own account, not root |
| `separate-agent-user-required` | Set `agent_uid` to the builder's account number, not the judge's |
| `private-root-must-be-owner-only` | Make the judge's account the owner of the folder, and use `chmod 700` |
| `private-root-link-refused` | Use the folder's real path, without links |
| `sandbox-runtime-unavailable` | Install bubblewrap and Java |
| `agent-writable-installation-refused` | Remove the builder's permission to change the judge's software, Java or bubblewrap |
| `python-path-outside-installation` | Clear the `PYTHONPATH` setting for the judge's account |
| `self-test-failed` | Use the `self-test` command to see why. If the machine was busy, try again |
| `practice-data-not-recognized` | The files aren't the original practice files. See [practice mode](source-check.md#in-a-judge-task) |
| `source-check-required` | Add a [source check](source-check.md). Every task on other files needs one |
| `source-check-incomplete` | A source file is neither used nor explained. Use the source check command to see which |
| `evaluation-must-be-in-private-parent` | Put the test files and the task in the same private folder |
| `operator-budget-invalid` | Use a number of tries from 1 to 100 |
| `confidential-data-requires-confidential-mode` | Remove `disclosure_mode`. Only practice files can show fields |
| `FileExistsError` | That task folder already exists. Choose a new name for it and for `exports`, and keep the old ones |
| `BlockingIOError` | Another judge is already using this task. Stop that one first |
| `judge-implementation-changed` | The judge, Java or bubblewrap has changed since the task was created. Put the old version back, or create a new task |
| `evaluation-changed` | Someone changed the task's test files. Find out who and why before you go on |
| `budget-exhausted` | This task has no tries left. More need a person's decision and a new task. See [Control Tower](README.md#control-tower) |
| `operator-review-required` | A program is still being graded, or the judge has paused for your decision |
| `journal-head-mismatch` | The service added entries after you wrote the fingerprint down, or entries are missing |
| Any message with `sealed` | See [what the sealed judge refuses](two-judges.md#what-the-judge-refuses) |

## What it can't do

- It can't grade a program other than INTCALC.
- It can't tell you whether the test files cover enough.
- It can't protect against someone with administrator rights on its machine, or against a
  flaw in Linux itself.
- It can't keep everything about private test files hidden from a builder that keeps
  submitting. Each verdict tells it a little. That is why the final test has one try.

The [main guide](README.md) has the technical detail behind every section here.
