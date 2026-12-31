# The judge as its own package

This package holds the judge without the rest of the repository. A team that writes
code with its own tools can use it to have the result checked, without taking ours.

## What is in it

It has the judge, the record formats and file comparison it uses, the
CardDemo reference files, and the third-party notices. Every Python file in it is one
the judge can reach, and the build stops at one it never uses. That leaves out the
Factory and the test tools that make altered programs. `PACKAGE.json` inside it names the exact source commit and what was left
out: graph and business-rule commands, factory and CloudBank decisions, Control Tower
sign-in and the agent toolkit's lane lookup.

It grades one program today, the CardDemo interest calculation (INTCALC).

## Build it

```sh
python tools/build_judge_package.py lightyear-judge.zip --commit HEAD
```

Check out the commit you want to pack. The builder reads the files from Git and stops if
the build script itself differs from that commit, so changes you have not committed are
never packed and the same commit always gives the same bytes. It prints the package's
SHA-256.

The build also stops if the judge could reach project code that is neither packed nor on
the builder's left-out list. It follows import statements, package start-up files and
code loaded by a fixed name, and refuses code loaded by a name it can't read. It can't
see through code written to hide what it loads.

## Install it

Use Linux with Python 3.11 or later, Java 17 or later and bubblewrap. As an
administrator, unpack it in a folder that only root can change:

```sh
sudo mkdir /opt/lightyear-judge
sudo python3 -m zipfile -e lightyear-judge.zip /opt/lightyear-judge
cd /opt/lightyear-judge && sha256sum --check --strict SHA256SUMS
sudo python3 -m venv /opt/lightyear-judge-venv
sudo /opt/lightyear-judge-venv/bin/pip install -e /opt/lightyear-judge
```

Keep the unpacked folder, because the judge runs from it. Then follow the
[main guide](README.md#trust-boundary-and-installation) for the two user accounts,
the private folders, the task file and the `init`, `serve` and `replay` commands.

## What the check covers

`.github/workflows/judge-package.yml` builds the package twice and compares the bytes.
It then installs only the package, confirms that no other project code can be
imported, and grades three small stand-in programs built for the check:

| Program | Expected result |
| --- | --- |
| Writes the recorded results | Match |
| Is one cent wrong on one transaction | Difference, naming the amount field |
| Writes the right results but reports failure | Inconclusive |

It rechecks the judge's records with no network, changes one byte of a stored result to
confirm the recheck refuses it, and restores it. The stand-ins copy known answers, so
this tests the package and says nothing about any translated program.

## Limits

- Not yet published. The project's own code has no public licence, so the check does
  not upload the package.
- Not yet able to grade a program other than INTCALC.
- Not yet free of Control Tower code: the judge still uses nine of its files for
  signatures and human decisions.
- A record can be replayed only by the same package with the same Java and bubblewrap
  files in the same places, because the judge signs a fingerprint of all of them. Keep
  each version you used for as long as you need to replay its records.
