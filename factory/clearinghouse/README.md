# Clearinghouse | Linked-program comparison

This portable Linux exercise models a fictional prepaid clearing network. The COBOL source is the reference for this exercise. One [shared layout](source/shared.cpy) holds accounts, merchants, transaction history, restrictions, holds and batch progress. See the [external interface](source/TASK.md) and [integration contract](source/ABI.md).

| Area | Responsibilities |
| --- | --- |
| [Wallet](source/F.md) | Funding, withdrawals, transfers, restrictions and daily usage |
| [Authorization](source/A.md) | Holds, partial captures, expiry and release |
| [Settlement](source/B.md) | Queued posting, interruption, recovery, rejection and day close |
| [Aftercare](source/D.md) | Returns, dispute handling and customer statements |

## Public evidence

The workflow verifies its parent, manifest and compiler installer before building. Each stream starts from a fresh process. The driver checks an uninterrupted pass against another pass in which processes stop and new processes restore the application's own saved state. The first reply after each restart must be indistinguishable from uninterrupted operation. Only normal output is compared. The checkpoint encoding is private to each implementation.

The knowledge graph records literal static calls, shared names mentioned in procedure code and paragraph locations. A source view reports one-hop implementer links and line citations. Name references do not establish that a write occurred. An unnamed procedure entry block is recorded as `@entry`.

Spectrum r1 admission uses source anchors, public field predictions, repeat observations and the transcript digest. The contract covers only those fields on those ordered prefixes. It uses dependency settlement and the confirmed index with negative controls for missing review, conflict and lost prerequisites. A release requires a complete set of supported views and confirmed observations for the reviewed head.

All requests are synthetic. Process restarts exercise the explicit checkpoint boundary. They do not simulate an unexpected machine crash, concurrent access or a real financial clearing network. The runtime uses GnuCOBOL and does not establish IBM COBOL, CICS, VSAM or IMS compatibility.
