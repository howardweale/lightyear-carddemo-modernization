# A public judge and a sealed one

A builder needs feedback while it works. But if the final test gives feedback too, the
builder can fit its program to the test. So use two judges:

| | Public judge | Sealed judge |
| --- | --- | --- |
| Purpose | Help the builder find mistakes | Decide whether the program is right |
| Test files | Public practice files, or made-up ones | Files the builder has never seen |
| Tries | Several | One |
| What it reports | Which fields differ | Match, different or inconclusive, and which output file differs |
| Who uses it | The builder, through a service | The operator, by hand, when the builder has finished |
| Way in for the builder | One local port, with a token | None: it opens no port |

## Set up the public judge

Follow the [main guide](README.md#trust-boundary-and-installation). Use the practice files
or [made-up data](source-check.md), with `"fixture": true`.

## Set up the sealed judge

The best place is another machine, where the builder has no account. The next best is the
same machine with a second private folder. Use a folder that only the judge account can
open, such as `/var/lib/lightyear-sealed`, and put everything in it:

```sh
sudo install -d -m 700 -o lyjudge -g lyjudge /var/lib/lightyear-sealed
sudo install -d -m 700 -o lyjudge -g lyjudge /var/lib/lightyear-sealed/evaluation
sudo install -d -m 700 -o lyjudge -g lyjudge /var/lib/lightyear-sealed/source
```

Fill them like this:

- **`evaluation`** gets one folder for each mainframe run, with a name of your choice. Each
  holds `run.json`, the `before` and `after` folders, and the job's own text files. The
  practice run in `tests/mainframe/fixtures/arrival-rehearsal/INTCALC-run1-2026-10-05`
  shows the layout.
- **`source`** gets every COBOL source file you gave the builder, in the same folders.

**Decide now whether you want a way back after a fault in the judge.** A fault uses up the
one try. A person can allow one more in Control Tower, but only if the first task for these
files has `tower_public_key` in its `config.json`. You can't add it later. See
[after an equipment failure](#after-an-equipment-failure).

Then write `config.json` in that folder:

```json
{
  "task_id": "sealed-intcalc",
  "agent_uid": 1002,
  "sealed": true,
  "evaluation": "/var/lib/lightyear-sealed/evaluation",
  "exports": "/var/lib/lightyear-sealed/results/exports",
  "tower_workspace": "/var/lib/lightyear-sealed/results",
  "public_task": {"source": "CBACT04C", "target": "Java"},
  "source_check": {
    "source": "/var/lib/lightyear-sealed/source",
    "statement": "/var/lib/lightyear-sealed/statement.json",
    "approved_sha256": "<fingerprint of the approved source>"
  }
}
```

`agent_uid` is the builder's account. On a machine without one, use any other account that
isn't the judge's. See [accounting for every source file](source-check.md) for
`source_check`. Give everything in the folder to the judge account:

```sh
sudo chown -R lyjudge:lyjudge /var/lib/lightyear-sealed
```

## Use it once

1. Wait until the builder has finished. Stop its session, and copy its JAR and its
   statement to the sealed folder as `program.jar` and `statement.json`. Repeat the
   `chown` command above.
2. Create the task, then grade the JAR. With the [standalone package](standalone-package.md),
   the command is `/opt/lightyear-judge-venv/bin/lightyear-judge`.

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge init \
  --data-root /var/lib/lightyear-sealed/session --config /var/lib/lightyear-sealed/config.json
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge grade \
  --data-root /var/lib/lightyear-sealed/session --task sealed-intcalc \
  --program /var/lib/lightyear-sealed/program.jar
```

It prints the receipt. The exit code is 0 only for a match. Keep the whole folder, because
the offline replay needs it.

Read the verdict first. If the program fails, the verdict is `indeterminate`, and the
receipt names `STEP15/ACCTFILE` whether or not that file is right.

After a difference, the test files are used up. Telling the builder what the sealed judge
said turns them into practice files. A corrected program needs new sealed files.

## What the judge refuses

| Refusal | Reason |
| --- | --- |
| `sealed-must-be-true-or-false` | The setting is anything but `true` or `false` |
| `sealed-test-cannot-use-practice-mode` | `fixture` is set, which would show fields |
| `sealed-test-has-one-try` | The task asks for more than one submission or attempt |
| `sealed-results-must-stay-private` | A result would go outside the private folder. This also happens if you move or copy the task |
| `sealed-tests-already-used` | The one try on these files is used up, or there was once more than one |
| `sealed-task-is-never-served` | Someone tried to start a sealed task as a service |

## After an equipment failure

A fault in the judge uses up the try as well. To keep the option of one more, add this line
to `config.json` before you create the first task. It holds the full text of Control Tower's
public key file, with each line break written as `\n`:

```json
"tower_public_key": "-----BEGIN PUBLIC KEY-----\n<the key>\n-----END PUBLIC KEY-----\n"
```

The [main guide](README.md#control-tower) describes the decision. Its example is for a public
judge. For the sealed one, use `sealed-intcalc` as the scope and
`/var/lib/lightyear-sealed/results` as the workspace. Only the judge's account can open that
folder, so use Control Tower from that account. Not yet covered by a check in CI: this whole
path with a real decision.

1. Ask for exactly one more try than has been used. The first time, that is 2:

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge inventory-budget \
  --data-root /var/lib/lightyear-sealed/session --new-limit 2
```

2. After the decision in Control Tower, repeat the command with `--proof` and
   `--trusted-head`.
3. Create a new task for the same files. In `config.json`, change `exports` to
   `/var/lib/lightyear-sealed/results/exports-2`. In the `init` and `grade` commands, use
   `/var/lib/lightyear-sealed/session-2`. The old task stays used up.

With a higher number, more than one try would be open, and the judge would refuse these
files for any sealed test from then on.

## What it can't check

- **Files that look alike.** The judge recognizes an exact set of test files. If you change
  one file and keep the rest, it counts as new. Choose sealed files the builder can't guess
  from the practice ones.
- **Other judges.** It knows only what its own account on this machine has used. If a judge
  on another machine has used the files, it can't tell.
- **What people say.** Don't discuss the sealed files or results with the builder.
- **The same machine.** The builder's account can see that the sealed judge is working, and
  the names of the folder, task and program in its command line. Keep secrets out of those
  names. The judge relies on Linux to keep accounts apart, and can't protect against a flaw
  in Linux itself. Another machine avoids both.
