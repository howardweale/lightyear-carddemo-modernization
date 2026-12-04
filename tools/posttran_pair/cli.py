"""Render only reviewed diagnostic tokens at an operator command boundary."""
import argparse
import sys

PUBLIC_CODES = frozenset("""
windows-record libraries sandbox key-test key-mount key-removal ACCTFILE-closure ACCTFILE-pin TCATBALF-closure TCATBALF-pin TRANFILE-closure TRANFILE-pin
XREFFILE-closure XREFFILE-pin abend-streams age-closure age-pin answer-deadline
append-readback arguments asset-bytes asset-format asset-pin authority-key closing-deadline
confirmation core-limit core-pipe coverage-closure coverage-implementation coverage-pin
custody-duration custody-pin custody-window decision-arm decision-bindings
decision-encoding decision-fields decision-identity decision-window domain domain-closure
domain-implementation domain-pin dump-helper encrypted-output-exists encryption
encryption-closed encryption-deadline existing-governing-authority export-limit
exporter-implementation exporter-pin factory-scope fresh-custody generator-implementation
generator-pin generator-policy-lock generator_policy-pin head-changed host-join host-pin
immutable-mount input-allocations input-codec interpreter interrupted
invalid-numeric-export issued-readback kit load-helper lock-domain lock-pin member-shape
members missing-daily-changed-file missing-export mode opening opening-window operation
operation-fault operator oracle-closure oracle-pin owner-directory postflight-time
profile-pin public-identities public-population publication-pins publication-time
published-asset qualified-host receipt-count receipt-fields receipt-join receipt-length
receipt-name receipt-order receiver-implementation receiver-pin recipient
recipient-designation recipient-pin reference-invariant-or-109 reference-nondeterminism
release-identity repeated-input runtime-observation runtime-readback-pin
runtime_closure-closure runtime_closure-pin scratch-owner scratch-tmpfs session-head
sitting sitting-conflict sitting-digest skipped-decision spent-operation staging-paths
stratum stream-limit suite-closure suite-pin swap-active trusted-head unexpected-allocation
unexpected-application-rc unsafe-receipt
""".split())


class Refusal(ValueError):
    def __init__(self, code):
        self.code = code
        super().__init__(code)


def require(ok, code):
    if not ok:
        raise Refusal(code)


class Arguments(argparse.ArgumentParser):
    def error(self, message):
        raise Refusal("arguments")


def command(label, action, codes=PUBLIC_CODES):
    try:
        action()
        return 0
    except KeyboardInterrupt:
        code = "interrupted"
    except Refusal as refusal:
        code = refusal.code if type(refusal.code) is str and refusal.code in codes else "operation-fault"
    except Exception:
        code = "operation-fault"
    print(label, code, file=sys.stderr)
    return 2
