# Big Iron Inn pilot

A blind translation of an online CICS application, checked screen by screen. Two first attempts at stage 1 each passed all 18 cases in run 51409356119 on `ed23f61c`. In run 51415039635 on `af527948` they gave the same 36,000 screens for 600 random key sequences. Stage 3 is planned.

First attempts at stage 2, judged in run 51435353469 on `89ad14ba`:

| Cases passed | `claude-opus-5-6` | `gpt-6.3-astra` |
|---|---|---|
| Stage 1 | 18 of 18 | 14 of 18 |
| Stage 2, published | 43 of 43 | 21 of 43 |
| Stage 2, source-derived | 80 of 80 | 28 of 80 |

All 78 failures say that a field was locked. `gpt-6.3-astra`'s list of open-field codes leaves out `I`, which the programs give a field in error, so an operator cannot correct it. Every stage 2 failure is on such a field. The judge stops a case at its first failure, so this could hide other mistakes. In 1,000 random walks the two attempts showed 54,006 screens alike, and all 5,994 differences were a field locked on one side only. The walks reached 104 of the 109 messages of the online programs. A terminal is not used again after a difference, so nothing after a corrected field was compared.

Big Iron Inn is an invented hotel front-desk application by Giovanni Pellicciotta, MIT licensed, vendored unchanged from `HiNoLuGi/big-iron-inn` at `aabbd098231cecf900001ca153c00b6776527043`. The pilot uses the COBOL, CICS and VSAM variant.

## Stages

1. Main menu and check-in: 5 published scenarios and 13 source-derived cases.
2. All nine online programs, including the housekeeping sweep that updates its screen by itself: 43 published scenarios and 80 source-derived cases, besides those of stage 1.
3. Batch jobs and the full demo story.

## Files

- `CONTRACT.md` and `CONTRACT-STAGE-2.md`: what the translator must deliver in each stage, and the terminal protocol.
- `stage-1.json` and `stage-2/`: the cases, for stage 2 in one file per function. Source-derived ones name the COBOL paragraphs they were read from. In stage 2, `completes` adds what the author left out of each published step, so every screen is checked in full.
- `fields.json`: screen positions, derived from the upstream functional specification, and which fields hold edited numbers.
- `judge_candidates.sh`: compiles and judges submissions under `candidates/` in closed containers. It first checks its own containers with a program that looks for gaps, one that never answers, and replayed right answers.
- `compare_candidates.sh`: sends two submissions the same random key sequences and lists where they differ. It first checks that it finds a planted fault and that each submission agrees with itself.
- `diagnostics/`: a patch that adds that one letter. CI judges and compares a patched copy, `gpt-6.3-astra-diagnostic`, to see whether the letter explains all failures. It is not a submission and does not change the results above. Not yet run.
- `containers.sh`: the closed containers both scripts use.
- `candidates/` and `candidates-stage-2/`: each first attempt exactly as written, with a record of its run. The transcripts are kept outside the repository.
- `tools/big_iron_inn_pack.py`: builds the translator's folder from checksummed files. It leaves out the scenarios and seed data, and one source comment that names an untested screen.
- `tools/big_iron_inn_judge.py`: drives a candidate and compares screens, cursor, protection and data changes.
- `tools/big_iron_inn_compare.py`: chooses the random keys, typed text and starting data, and compares every screen, cursor, `LOCKED` answer and dump. `--seed` and `--walk` repeat one sequence. For stage 2, `tools/big_iron_inn_forms.py` fills in whole forms, so that many bookings, postings and changes get past the checks.

## Limits

- The author states that no variant has run on z/OS, so a pass does not show equivalence to CICS.
- The published scenario AS-002 is not used. It expects the menu to stay on screen at session end, but the COBOL erases it. Case SD-01 follows the COBOL.
- The author wrote numbers without the leading spaces the COBOL shows. The judge adds them, so a number in the wrong column fails.
- The judge runs each stage 2 case twice. Both times it types into every named field that should be locked, except on the passing screens of a sweep, and checks that typing changes no data. The second time it also types every open field again as it stands, which a correct program does not notice. For stage 1 it runs each case once and tries only the locked fields the case names.
- Source-derived cases come from the judge's author reading the COBOL. For stage 1 a reviewer derived them again and agreed. Results are reported separately from the published ones, but a published stage 2 scenario can also fail on a result its author did not write down.
- Not observed: attributes other than protection, colours, change counters, audit records, lock waits, technical errors, and a list of more than 19 free rooms.
- The application is public. A run counts as blind only if the translator's access was closed and its transcript was checked.
- Agreement between two submissions does not show that either is right. A difference shows only that one is wrong or the source is unclear, so each is checked against the source by hand.
- This is a pilot of the method. It is not a scored comparison and carries no release claim.
