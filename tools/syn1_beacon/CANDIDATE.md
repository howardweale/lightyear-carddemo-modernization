# Hosted SYN1 candidate

The candidate-dummy matrix targets x86-64 Ubuntu 24.04 and Windows Server 2025. Each leg builds the verifier and client bundle twice, from clean source and compiler/module caches. SHA-256 pins for the Go and Zig distributions, Python wheels, Quicknet sources, public client sources and Sigstore TSA CA are in build/inputs.json. Go also checks blst against go.sum. The builds must match within each OS. A differing binary, compiled binding, toolchain inventory or client archive stops qualification.

The Windows adapter fixture takes module_sha256 from build/inputs.json, compares it to the checked-out module, then places that pin in the descriptor consumed by the Tower adapter. Git preserves the bytes of the hash-bound SYN1 sources.

## Run evidence

The fixture kills a coordinator process after Tower issuance and another after reservation, before either receives its acknowledgement. A restarted coordinator reads an independently anchored signed journal and must recover the original actor, payload and event. A missing event after a durable intent, a competing event or an altered acknowledgement stops recovery. The run must contain exactly one issue, one two-arm reservation, one original terminal per arm and one local freeze write, including recovery after loss of the freeze acknowledgement.

Two public Java programs are compiled from source archives. The fixture runs the JARs selected in the freeze. It checks a local fixture RFC 3161 token at a historical time and uses the real Quicknet round-1 signature and pinned native verifier. The public reference rule doubles an integer. Two seed-derived inputs give one match by both arms and one by the off arm alone. The report retains both original ledgers and result objects via the content-addressed evidence store. No evaluator inputs are needed.

## Independent replay

Use the exact checkout and the artifact for your OS. Compare EVIDENCE.json to the digest printed by the corresponding CI job. The artifact has syn1-evidence/ (originals and readback) and syn1-build/ (BUILDS.json and a/). On Linux restore the execute bit on the extracted a/quicknet if needed. Use Python 3.12.10 with the platform wheels in clients.zip, OpenSSL on PATH, and PYTHONPATH=src. Run from the checkout:

    python -B -m tools.syn1_beacon.public_dummy replay <syn1-build> <syn1-evidence> --evidence-sha256 <independently-read-CI-digest>

Replay verifies the original signed journal, terminal bindings, archived freeze and selector, timestamp signature, native pulse, evaluator request and aggregate against the retained raw results. The replay command does not execute submitted Java. The CI run does execute both public fixture JARs.

## Qualification boundary

These are public fixture identities, a local venue, a disposable journal and a fixture TSA. The admission fixture substitutes the venue and governing-backfill readbacks. The unchanged Tower workflow exercises its backfill verifier separately. Python network clients are guarded in the dummy; the Java programs and OpenSSL verification operate on local inputs. Acquisition is confined to the hosted build and dependency steps. The artifacts measure the hosted tools; they do not qualify live clients, production credentials, deployment on an operator machine, subscriber usage, evaluator scoring or a production execution lock.
