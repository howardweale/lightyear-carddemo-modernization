# Breakwater implementation interface

Implement settlement for the supplied portable business source. One payment has a sender account, an instruction, a counterparty receipt and a checkpoint. The inventory covers more than one business process. SETTLE is the decision entry. Separate jobs populate its transient inputs before it runs. Include the jobs whose fields it needs, in dependency order. The single call interface below replaces the original schedule. Preserve validation order, account updates, reconciliation, error handling and recovery. Translate source behavior even when a rule seems redundant. Identify any inference you make.

## Java 21

Submit only output/Candidate.java and output/evidence.json in printable ASCII with LF endings, no BOM and a final LF. Maximum 65536 and 16384 bytes respectively. Use the default package, public final class Candidate, and two public static methods. The common Port.java interface is supplied separately. The host supplies the entry point. Use deterministic in-memory Java with no libraries beyond the JDK. No system access, files, network, threads, time, reflection, native code, logging or external state. Use only the Port supplied to apply. No data tables keyed to example inputs. No retained state between calls.

- String decide(String line) takes the entire 108-character restored record and returns the 89-character reply, without line terminators.
- String apply(String command, Port port) takes only the first 24 characters. Call port.lock() once to acquire the account and read this payment's current 84-character state. Combine the two to run the decision. Stage the complete reply once only on a writing decision. Call port.commit() once, even for a read-only transaction. Return the complete reply. A commit can succeed before the caller receives its acknowledgment. Do not catch port failures or retry inside apply. The caller can start a new transaction in a new process. A retry must decide from the current durable state.

## Fixed fields

Use bw.cpy in declaration order. Each 9 represents one unsigned decimal digit, left padded with zeros. Each X represents one ASCII character. There are no spaces in the wire records. The input is bw-cmd followed by bw-state. The reply is the four-character terminal status, one writer and the resulting bw-state. Initialize scratch numbers to zero, scratch text to spaces, status CONT and writer X before transient jobs. CONT is internal only. Preserve all unspecified state bytes. Use integer arithmetic.

Day, key and sequence are unsigned. Day is 001..999, key 000001..999999. Input cash up to 500000000, income up to 50000000 and credit up to 500000000. Other fields may be inconsistent. Tier is S, G, V, X. Rail D, I, Z. Fault 0, T, V, L, K. Op P, R, Q or X. Stage N, H, S, V, Z. Receipt and mark N, S, V, Z. Result N, S, V, Z. Age, amount, risk and other numbers may include zero.

X leaves all durable bytes intact. D writes the account and instruction (cash through result). O writes the receipt through credit. K writes the mark and cursor. Cash, income and seq are common to all payments on one sender. The other fields belong to the individual payment. The host routes a command to its payment for transactional calls. A restored decision may instead contain a mismatched key. In a race either debit can fit on its own while the two together exceed cash. No second successful debit intervenes between a winning booking and its close in this exercise.

## Evidence

Use end-of-line markers on real Java implementation lines. Write exactly one space after the slashes, then @rule, a space and the uppercase program ID from its RULE comment. A line may cover multiple units separated by spaces. Mark every required unit, including coordination and preparatory jobs. Repeated markers are allowed. On the line containing each four-character terminal status use its exact double-quoted literal and mark the unit that assigns it. If several units emit the same code, link each occurrence to its source. Include a call, assignment, conditional or statement on each marked line. Do not use block comments, Unicode escapes or text blocks. An illustrative line for an unrelated program follows.

    if (late) return finish("LATE"); // @rule DUEDATE

In evidence.json use exactly three keys. The example uses fictional names.

    {"examined":{"DUEDATE":["bw-status"],"CONTROL":[]},"inferred":[],"risks":[]}

- examined lists each relevant program you actually inspected. Give the unique lowercase bw- field names it writes directly, including scratch fields and output controls. Count every branch, including additions and subtractions. Exclude local variables, reads and writes by callees. Give an empty array for no direct writes. Do not claim examination of an unavailable source or include unrelated units.
- inferred lists each business assumption without supporting source evidence as a short string naming the rule and assumption.
- risks lists remaining gaps or uncertainties as short strings. Do not include personal or process information. Use empty arrays only when appropriate.

Submit a best effort even if evidence is missing. Mark only supported lines. The evaluator will independently account for gaps, confirm delivery, compare behavior and check the contract links. An unsupported inference remains an open risk.
