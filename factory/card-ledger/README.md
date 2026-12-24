# Harbor

This is a portable card processing exercise for hosted Linux runs. The original program for this comparison is the COBOL in `source/`. See [the interface](source/TASK.md) and [the porting notes](source/PORT.md).

## Origin and scope

The source adapts selected flows and layouts from [AWS CardDemo](https://github.com/aws-samples/aws-mainframe-modernization-carddemo/tree/59cc6c2fd7ebd7ef7925cad552a01a4b8b6e4d5e). The [license](LICENSE) and [notice](NOTICE) accompany this adaptation. Harbor changes business rules and models online and batch services in process memory. The records and requests are synthetic. The measured behavior applies only to this source and compiler. No IBM compiler, mainframe transaction monitor, production database or live card processing service participates.

## Evidence

The workflow checks the revision, input hashes and pinned GnuCOBOL installer. Each ordered session starts with empty process state. The driver runs it twice, requiring identical ASCII output. A discrepancy, malformed reference, failed control or incomplete job prevents release of the evidence.

* The structural view uses the Lightyear knowledge graph. The adapter identifies programs, named paragraphs, literal calls, single-line named performs, copied layouts and lexical references to shared fields. Edges point to source lines. These references are neither a complete control-flow model nor proof that an update executed.
* The example is available to everyone. Four additional public walks contain source anchors and specific field checks for Spectrum r1. Only observed fields matching the reviewed checks for that exact ordered prefix can enter the contract. A value in the contract carries its field number, source, walk and transcript digest. No implication extends to another input.
* Spectrum admission, dependency settlement and the confirmed index come from the pinned library. The controls cover missing review, contradictory observations and dependency loss. The program-specific adapter exports indexed rows directly. Graph views come from one-hop implementer queries.
* The job reports the full revision, manifest digest, compiler, observation counts, graph statistics and contract snapshot. A consumer must verify the exact event, attempt, completion record and packet integrity before use.
