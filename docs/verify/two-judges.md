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
`source_check`. Give everything in the folder to the judge account.

## Use it once

1. Wait until the builder has finished. Stop its session, and copy its JAR and its
   statement to the sealed folder.
2. Create the task, then grade the JAR:

```sh
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge init \
  --data-root /var/lib/lightyear-sealed/session --config /var/lib/lightyear-sealed/config.json
sudo -u lyjudge /opt/lightyear-verify-venv/bin/lightyear-judge grade \
  --data-root /var/lib/lightyear-sealed/session --task sealed-intcalc \
  --program /var/lib/lightyear-sealed/program.jar
```

It prints the receipt. The exit code is 0 only for a match. Keep the whole folder, because
the offline replay needs it.

After a difference, the test files are used up. Telling the builder what the sealed judge
said turns them into practice files. A corrected program needs new sealed files.

## What the judge refuses

| Refusal | Reason |
| --- | --- |
| `sealed-must-be-true-or-false` | The setting is anything but `true` or `false` |
| `sealed-test-cannot-use-practice-mode` | `fixture` is set, which would show fields |
| `sealed-test-has-one-try` | The task asks for more than one submission or attempt |
| `sealed-results-must-stay-private` | A result would go outside the private folder |
| `sealed-tests-already-used` | Another task used these files, or could have used them more than once |
| `sealed-task-is-never-served` | Someone tried to start a sealed task as a service |

An equipment failure uses up the try as well. To be able to approve one more, set
`tower_public_key` in `config.json` before you create the task. The
[main guide](README.md) describes that key and the `inventory-budget` command. After the
approval, create a new task for the same files, with a new session folder and a new
`exports` folder.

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
