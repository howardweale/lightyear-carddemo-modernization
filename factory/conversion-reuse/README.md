# Inquiry conversion trial

This draft isolates a narrow transfer question. Can rules developed on one COBOL inquiry produce usable Java for another inquiry after the converter is frozen?

**Public generation step.** On the dedicated experiment branch, fetch the exact two public inventories, check each digest, run unrelated harness controls and run the same frozen converter against the hotel and insurance inputs. Each stage receives one read-only application in an isolated container. The input inventory carries the original notices. The job exports the public generated files and generation receipts to its log in numbered chunks. Verify the SHA-256 and byte count after decoding. A supported refusal is an outcome. Technical errors stop the job.

| Input | Scope | Origin |
| --- | --- | --- |
| Development | Hotel guest inquiry, action I | [Big Iron Inn](https://github.com/HiNoLuGi/big-iron-inn/tree/aabbd098231cecf900001ca153c00b6776527043/cobol-cics-vsam) · [license](https://github.com/HiNoLuGi/big-iron-inn/blob/aabbd098231cecf900001ca153c00b6776527043/LICENSE.md) |
| Transfer | Customer inquiry, option 1 | [IBM GenApp](https://github.com/cicsdev/cics-genapp/tree/f6f3f4b2580d31b7d8dcc31ce3e3676f4cceaaaa/base/src) · [license](https://github.com/cicsdev/cics-genapp/blob/f6f3f4b2580d31b7d8dcc31ce3e3676f4cceaaaa/LICENSE) |

**Controls.** A synthetic one-cell program exercises field, record and access comparisons. Check that valid output passes, malformed output fails, a changed field and an omitted response are both detected, a caught write attempt still fails, and an altered read key is detected even when the visible display agrees.

**Separate scoring step.** The score path requires frozen submissions, a reviewed case set and their independent digests. Only the common Java interface, candidate and synthetic inputs enter the isolated application process. Expected output stays outside. Neither a successful generation job nor controls establish application correctness. The public workflow never receives evaluation materials or private scoring results.

**Limits.** The storage adapters and logical display are simulations. This exercise cannot establish native mainframe behavior, full application conversion, or economic savings.
