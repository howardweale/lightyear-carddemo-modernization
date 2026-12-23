# Big Iron Inn pilot

Planned: a blind translation of an online CICS application, checked screen by screen. Not yet run.

Big Iron Inn is an invented hotel front-desk application by Giovanni Pellicciotta, MIT licensed, vendored unchanged from `HiNoLuGi/big-iron-inn` at `aabbd098231cecf900001ca153c00b6776527043`. The pilot uses the COBOL, CICS and VSAM variant.

## Stages

1. Main menu and check-in: 6 scenarios.
2. The other online functions: 43 more scenarios, including two terminals at once and the self-continuing housekeeping sweep.
3. Batch jobs and the full demo story: 11 more scenarios.

## Files

- `CONTRACT.md`: what the translator must deliver, and the terminal protocol.
- `pack.py`: builds the translator's folder. It leaves out the scenarios, seed data and install notes.
- `judge.py`: drives a candidate and compares screens, messages, cursor and data changes.
- `fields.json`: screen positions, derived from the upstream functional specification.

## Limits

- The expected results are the author's. The author states that no variant has run on z/OS, so a pass does not show equivalence to CICS.
- Fields that a scenario does not list are not checked. Screen attributes and colours are not checked.
- The application is public, so a translator with web access could find the expected results. A run counts as blind only if its access was closed.
- This is a pilot of the method. It is not a scored comparison and carries no release claim.
