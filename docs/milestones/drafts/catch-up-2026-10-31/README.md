# Milestone catch-up: MS-115 to MS-125, through 31 October 2026

These are draft milestone records for work merged from 20 October that MS-110 to MS-114 don't cover. They follow MS-114's plain-language format and replace the proposed MS-115 to MS-122 drafts in [#467](https://github.com/howardweale/lightyear-carddemo-modernization/pull/467), which listed hashes but didn't explain the work.

Snapshot: main at `e7204aba` on 31 October 2026. The records cover 59 merged PRs and one comparison run, in MS-116. Receipts for the operational claims are in `receipts/`, carried over from [#467](https://github.com/howardweale/lightyear-carddemo-modernization/pull/467).

| Milestone | Title | Status |
|---|---|---|
| MS #115 | Factory Tower first installation and the MS-106 correction | Installation observed on 23 October. MS-106 claims corrected as unsubstantiated. Current public key not yet at a canonical path |
| MS #116 | POSTTRAN: the sealed candidate under the new key, and its first comparison | 29 of 29 scenarios equivalent against the provisional twin. No z/OS confirmation. Rewrite-109 blocker still open |
| MS #117 | Factory build controls and the sealed offline toolchain | Controls and offline toolchain merged; tested only with scripted providers. No full factory run yet |
| MS #118 | Knowledge graph inside the factory, and a fair test of whether it helps | Graph tools, plain search and a preregistered three-arm comparison merged. Comparison not yet performed |
| MS #119 | Preparing the first judged COPAU factory run | Draft request, private-material helpers and run boundary merged. The 30 October window passed with no run |
| MS #120 | CardDemo account update in hand-written Java | Account update: 43 Java paragraphs, 1 on the engine. Sign-on fully Java. Account view partial |
| MS #121 | CardDemo data, record layouts and IMS checks | Independent layout readers, IMS traversal and disclosed gaps. Migration still indeterminate |
| MS #122 | INTCALC: the true score, a release plan and an argument for every survivor | 311 of 424 mutants killed (73.35%). Not releasable; 71 more kills needed |
| MS #123 | T-SQL procedures: re-checking revision 9 with the current parser | Stage A measured under pglast 7.20. Stage B replay waits for the export |
| MS #124 | Change fences, claim checks and release-grade evidence rules | Fences, claim binding and six release rules merged. Approval tiers are a proposal only |
| MS #125 | CI that reports what really happened, and evidence that lasts | Stranded-work audit, explicit skips, traceable status and 90-day uploads |

## Notes for review

- **Numbering.** These replace the proposed numbering in [#467](https://github.com/howardweale/lightyear-carddemo-modernization/pull/467). The old MS-122 placeholder for the run is dropped; the first judged run gets its own milestone after it happens.
- **MS-106 index row.** It should point to the 21 October correction (see MS-115).
- **MS-94.** The disposition in [#467](https://github.com/howardweale/lightyear-carddemo-modernization/pull/467) is carried over unchanged: closed by Howard's decision to move on, with no claim of completion.
- **Scope of claims.** These records describe engineering work only. They contain no fundraising, commercial or partner statements.
- **Publication.**
  - Documentation commits use `[skip ci]`. Don't dispatch the manual milestone workflow, because it deploys Pages.
  - The operational-claims check must pass in full CI before any merge. The drafts were checked locally with `tools/operational_claims.py` and every flagged clause carries a receipt link or a "Not yet" or "Planned" marker.
  - Word and PDF copies and the catalog and index entries are produced at publication, after the run, with full CI and Howard's approval of the exact head.
