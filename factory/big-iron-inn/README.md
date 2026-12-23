# Big Iron Inn pilot

Planned: a blind translation of an online CICS application, checked screen by screen. Two first attempts are written. Not yet judged.

Big Iron Inn is an invented hotel front-desk application by Giovanni Pellicciotta, MIT licensed, vendored unchanged from `HiNoLuGi/big-iron-inn` at `aabbd098231cecf900001ca153c00b6776527043`. The pilot uses the COBOL, CICS and VSAM variant.

## Stages

1. Main menu and check-in: 5 published scenarios and 13 source-derived cases.
2. The other online functions, including the self-continuing housekeeping sweep.
3. Batch jobs and the full demo story.

## Files

- `CONTRACT.md`: what the translator must deliver, and the terminal protocol.
- `stage-1.json`: the cases. Source-derived ones name the COBOL paragraphs they were read from.
- `fields.json`: screen positions, derived from the upstream functional specification.
- `judge_candidates.sh`: compiles and judges submissions under `candidates/` in closed containers. It first checks its own containers with a program that looks for gaps, one that never answers, and replayed right answers.
- `candidates/`: each first attempt exactly as written, with a record of its run. The transcripts are kept outside the repository.
- `tools/big_iron_inn_pack.py`: builds the translator's folder from checksummed files. It leaves out the scenarios and seed data, and one source comment that names an untested screen.
- `tools/big_iron_inn_judge.py`: drives a candidate and compares screens, cursor, protection and data changes.

## Limits

- The author states that no variant has run on z/OS, so a pass does not show equivalence to CICS.
- The published scenario AS-002 is not used. It expects the menu to stay on screen at session end, but the COBOL erases it. Case SD-01 follows the COBOL.
- Source-derived cases come from the judge's author reading the COBOL. A reviewer derived them again and agreed. Results are reported separately from the published ones.
- Not observed: attributes other than protection, colours, change counters, audit records, lock waits, technical errors, and a list of more than 19 free rooms.
- The application is public. A run counts as blind only if the translator's access was closed and its transcript was checked.
- This is a pilot of the method. It is not a scored comparison and carries no release claim.
