# Spectrum generator

`spectrum-gen` is a deterministic, standard-library acquisition pipeline. It
parses COBOL, derives targets and input variants, executes the original programs
in the pinned toolchain, checks reference/trace agreement, and admits finite-input
observations through the unchanged Spectrum r1 engine. No model runs inside it.

From the repository checkout:

```text
python -m lightyear_spectrum.gen build --source source.tar --kit run-kit --out catalog --seed 0
python -m lightyear_spectrum.gen coverage --source source.tar --catalog catalog/catalog.json
```

Installing the repository also provides the `spectrum-gen` entry point. The
output directory must be empty. Failed acceptance returns exit code 2 and retains
the evidence for review. Runtime audits live separately under the checkout's
`work/`; the deliverable contains only deterministic, qualified artifacts.

## Build kit and platform

The supplied kit contains `REFERENCE-BUILD-PROFILE.json`, its own probe callers
and fixture inputs, and visible witness receipts with DD bindings and optional
database snapshots. Input digests are verified before mutation. The generator
uses source layouts for numeric boundaries and linkage callers; recorded kit
inputs provide successful main-program seeds. Without a recorded main seed it
tries empty, source-derived file states, which still require runtime acceptance.

The profile pins the source archive, toolchain and PostgreSQL image IDs, compiler
arguments, GixSQL preprocessor, and runtime settings. Each system retains its
own compiler flags. SQL includes are acquired from the pinned toolchain before
the pure source-model stage. Unsupported storage clauses fail explicitly.

On this Windows platform, the controller uses native Docker and checks the
operator's Ubuntu `cycagent` account. Linux uses `pgrep` directly. A busy account
defers runtime work for at most ten minutes. Containers run as the operator's
UID, have `--network none`, use only workspace bind mounts, and have
`spectrum-gen-*` names. PostgreSQL communicates through a private Unix socket
in an owned temporary volume. Owned runtime resources are removed on completion.

Berkeley DB secondary files are rebuilt from primary records using the modeled
keys. Canonical receipts hash sorted record bytes; physical database identifiers
and raw diagnostic audits remain in `work/`.

## Artifacts and limits

The six stage artifacts are `model.json`, `targets.json`, `probes.json`,
`runs.json`, `claims.json`, and `catalog.json`. Additional files include
`coverage.json`, `trace-coverage.json`, qualified receipts/captures, and
`FILE-HASHES.json`. The catalog schema is `spectrum-syn2/1`; this schema name does
not authorize use on any evaluation system.

Claims describe the recorded finite inputs, not universal or causal rules.
Source spans and excerpt hashes, exact reference captures, matching attribution
runs, and statement traces support each template. Input echoes are excluded
from returned-field contrasts. Unqualified or differing observations are refused
and logged. Coverage recomputes its source denominators independently and lists
every remaining target with its reason. Paragraph reachability is distinguished
from branch-outcome confirmation.

Current limitations include conservative dynamic-call dataflow, some joins
between internal arithmetic and observable values, formatted report fields,
cross-generation DD transfers, and sort-release observations. Missing evidence
stays a reported gap. The kit's own seed corpus is an input, not a benchmark.

Development and validation are restricted to SYN1 and public CardDemo programs.
The hand-built SYN1 catalog is reserved for the separate M4 benchmark. No SYN2,
study, evaluator, answer-key, or held-out input is used by this workflow. After
the M6 tag, changes for any particular system are prohibited.

## Tests

```text
PYTHONPATH=src:tests python -B -m unittest discover -s tests/spectrum_gen -v
```

CI runs the complete generator suite and unchanged r1 public fixture suite.
COBOL integration qualification requires the operator's pinned local images and
approved source/run kit; it is separate from the offline CI tests.
