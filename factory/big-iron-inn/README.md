# Big Iron Inn pilot

A blind translation of a CICS application with batch jobs, checked screen by screen and file by file. Two first attempts at stage 1 each passed all 18 cases in run 51409356119 on `ed23f61c`. In run 51415039635 on `af527948` they gave the same 36,000 screens for 600 random key sequences.

First attempts at stage 3, the whole application, judged in run 51467189102 on `bbf60b24`. Both compiled as written:

| Cases passed | `claude-opus-5-6` | `gpt-6.3-astra` |
|---|---|---|
| Stage 1 | 18 of 18 | 18 of 18 |
| Stage 2 | 123 of 123 | 123 of 123 |
| Stage 3, published | 11 of 11 | 11 of 11 |
| Stage 3, source-derived | 35 of 35 | 35 of 35 |

In 1,000 random walks of the same run they gave the same 55,106 screens, the same results of 4,894 batch jobs, and the same data. The walks reached 105 of the 109 online messages and all 13 batch messages.

Both are new translations from scratch, not repairs of the stage 2 attempts, and were made in different ways. `claude-opus-5-6` wrote 9,348 lines of Java by hand. `gpt-6.3-astra` wrote a converter that generated most of its 20,232 lines from the COBOL, and deleted it. Its Java keeps the paragraphs and the memory layout of the COBOL.

First attempts at stage 2, judged in run 51435353469 on `89ad14ba`:

| Cases passed | `claude-opus-5-6` | `gpt-6.3-astra` |
|---|---|---|
| Stage 1 | 18 of 18 | 14 of 18 |
| Stage 2, published | 43 of 43 | 21 of 43 |
| Stage 2, source-derived | 80 of 80 | 28 of 80 |

All 78 failures say that a field was locked. `gpt-6.3-astra`'s list of open-field codes leaves out `I`, which the programs give a field in error, so an operator cannot correct it. Every stage 2 failure is on such a field. The judge stops a case at its first failure, so this could hide other mistakes. In 1,000 random walks the two attempts showed 54,006 screens alike, and all 5,994 differences were a field locked on one side only. The walks reached 104 of the 109 messages of the online programs. A terminal is not used again after a difference, so nothing after a corrected field was compared.

A copy of `gpt-6.3-astra`'s attempt with only that letter added was judged in run 51445800447 on `0c961846`. It passed 18 of 18 and 123 of 123, and showed the same 60,000 screens as `claude-opus-5-6`'s attempt in 1,000 random walks. So the letter explains all 78 failures. The copy is not a submission, and the table above stands.

Big Iron Inn is an invented hotel front-desk application by Giovanni Pellicciotta, MIT licensed, vendored unchanged from `HiNoLuGi/big-iron-inn` at `aabbd098231cecf900001ca153c00b6776527043`. The pilot uses the COBOL, CICS and VSAM variant.

## Stages

1. Main menu and check-in: 5 published scenarios and 13 source-derived cases.
2. All nine online programs, including the housekeeping sweep that updates its screen by itself: 43 published scenarios and 80 source-derived cases, besides those of stage 1.
3. The whole application: all nine online programs and the five batch jobs (load, night audit, arrivals report, invoices, unload). 11 published scenarios, one of them the author's full demo story, and 35 source-derived cases, besides those of stages 1 and 2.

## Files

- `CONTRACT.md`, `CONTRACT-STAGE-2.md` and `CONTRACT-STAGE-3.md`: what the translator must deliver in each stage, and the terminal protocol.
- `stage-1.json`, `stage-2/` and `stage-3/`: the cases, from stage 2 on in one file per function. Source-derived ones name the COBOL paragraphs they were read from. There, `completes` adds what the author left out of each published step, so every screen, job log and report is checked in full.
- `fields.json`: screen positions, derived from the upstream functional specification, and which fields hold edited numbers.
- `judge_candidates.sh`: compiles and judges submissions under `candidates/` in closed containers. It first checks its own containers with a program that looks for gaps, one that never answers, and replayed right answers.
- `compare_candidates.sh`: sends two submissions the same random key sequences and lists where they differ. It first checks that it finds a planted fault and that each submission agrees with itself.
- `diagnostics/`: a patch that adds that one letter. CI judges and compares a patched copy, `gpt-6.3-astra-diagnostic`, to see whether the letter explains all failures. It does, as told above.
- `containers.sh`: the closed containers both scripts use.
- `candidates/`, `candidates-stage-2/` and `candidates-stage-3/`: each first attempt exactly as written, with a record of its run. `claude-opus-5-6` had file tools only, while `gpt-6.3-astra` could also run commands, so the attempts are not a contest between models. The transcripts are kept outside the repository.
- `tools/big_iron_inn_pack.py`: builds the translator's folder from checksummed files. It leaves out the scenarios and seed data, and one source comment that names an untested screen.
- `tools/big_iron_inn_judge.py`: drives a candidate and compares screens, cursor, protection and data changes. For a job it compares the return code, every record of the files the job wrote, and the data before and after. After ten cases in which the program ran out of time it runs no more, and says so for each of the rest.
- `tools/big_iron_inn_compare.py`: chooses the random keys, typed text and starting data, and compares every screen, `LOCKED` answer and dump, and the cursor of every screen that takes input. `--seed` and `--walk` repeat one sequence. For stage 2, `tools/big_iron_inn_forms.py` fills in whole forms, so that many bookings, postings and changes get past the checks. For stage 3, `tools/big_iron_inn_jobs.py` adds batch jobs between the keys, some with bad parameters or damaged seed files, and one walk in five starts with an application that was never loaded.

## Limits

- The author's README says that its steps for z/OS have not been verified on a real system, and the pilot has not run the original either. So a pass does not show equivalence to CICS.
- The published scenario AS-002 is not used. It expects the menu to stay on screen at session end, but the COBOL erases it. Case SD-01 follows the COBOL.
- The author wrote numbers without the leading spaces the COBOL shows. The judge adds them, so a number in the wrong column fails.
- From stage 2 on, the judge runs each case with a screen a second time if it passes. Both times it types into every named field that should be locked, except on the passing screens of a sweep, and checks that typing changes no data. The second time it also types every open field again as it stands, which a correct program does not notice. For stage 1 it runs each case once and tries only the locked fields the case names.
- Source-derived cases come from the judge's author reading the COBOL. For stage 1 a reviewer derived them again and agreed. Results are reported separately from the published ones, but from stage 2 on a published scenario can also fail on a result its author did not write down.
- A job runs through one request, with a plain file for each DD name and the carriage control in a report's first column. The job streams, abends and restarts by the system are not covered. The night audit is interrupted only by the author's own `STOPAFTER` parameter and, in SB-206, by a conflicting folio line.
- No job runs while a task is busy, and only the load runs on an application that was never loaded.
- Cases SB-305, SB-306, SB-403 and SB-405 start with data that the load job would refuse. They show what the reports do with it.
- Not observed: attributes other than protection, colours, change counters, audit records, lock waits, technical errors of the online programs, and a list of more than 19 free rooms.
- The application is public. A run counts as blind only if the translator's access was closed and its transcript was checked.
- Agreement between two submissions does not show that either is right. A difference shows only that one is wrong or the source is unclear, so each is checked against the source by hand.
- This is a pilot of the method. It is not a scored comparison and carries no release claim.
