"""Hosted, one-attempt Meridian comparison. Emit only aggregates and mismatch locations."""
from collections import Counter
import os
from pathlib import Path
import re
import sys
import tempfile
import time

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
import preflight as b
from stores import cluster, initialize, ledger, persist, read, require
from isolated import InvalidOutput, Sandbox
from audit_rules import FAMILIES, assess, controls, expected, snapshots_grade

IDS = [f"C{i:02}" for i in range(1, 13)]
TRIAL = ROOT / "trial"


def verify_reference(binary, inputs, answers):
    require(len(inputs) == len(answers), "reference shape")
    for offset in range(0, len(inputs), 1024):
        payload = inputs[offset:offset+1024]
        a = b.reference(binary, payload)
        c = b.reference(binary, payload)
        require(a == c, "COBOL replay")
        for pos, (got, want) in enumerate(zip(a, answers[offset:offset+1024], strict=True)):
            require(got == want, f"reference disagreement at record {1+pos+offset}")


def snapshot_suite(binary, rows):
    require(Counter(x[0] for x in rows) == FAMILIES and
            len({x[2] for x in rows}) == len(rows) == 19520 and
            len({x[3][:4] for x in rows}) == 37, "snapshot inventory")
    require(all(re.fullmatch("[a-z0-9_]{1,40}", x[1]) and
                100001 <= int(x[2][1:7]) <= 299999 for x in rows), "snapshot scope")
    require(sum(f == "exception" and label[4] != "X" for f, _, _, label in rows) == 96,
            "write-authorizing exceptions")
    clean = {x[2][1:7] for x in rows if x[0] == "clean"}
    damaged = {x[2][1:7] for x in rows if x[0] == "corrupt"}
    require(damaged <= clean and sum(x[1] == "restore_clean" for x in rows) == 64,
            "unpaired restoration")
    refs = [expected(inp, label) for _, _, inp, label in rows]
    verify_reference(binary, [x[2] for x in rows], refs)
    b.emit("snapshots", dict(families=FAMILIES, records=len(rows), decisions=37,
                             controls=controls(rows, refs), repeat=2, exception_writes=96,
                             intact_additions=64))
    return refs


def reconcile(opening, state, key, disposition, amount, fee):
    cash, held, income, seq = ledger(opening)
    initial_remote = int(opening[86:95])
    debit, cost = (amount, fee) if disposition == "S" else (0, 0)
    return (held == 0 and ledger(state) == (cash-debit-cost, 0, income+cost, seq+2)
            and state[31] == state[71] == state[72] == state[95] == disposition
            and state[32:38] == state[58:64] == state[73:79] == state[96:102] == key
            and int(state[38:45]) == amount and int(state[45:51]) == fee
            and int(state[79:86]) == debit and int(state[86:95]) == initial_remote + debit
            and int(state[67:71]) == int(state[102:106]) == seq+2)


def journey_suite(binary, cases):
    require(len(cases) == len({row[0] for row in cases}) == 36 and
            Counter(row[4] for row in cases) == {"S": 18, "V": 18}, "journey inventory")
    plans, inputs, answers = [], [], []
    cuts, commits = Counter(), Counter()
    for key, profile, opening, steps, outcome, fee in cases:
        require(400001 <= int(key) <= 400999 and len(steps) in range(15, 19)
                and len(profile) == 30 and len(opening) == 106, "journey shape")
        state, path, amount, writers = opening, [], 0, []
        require(sum(bool(z[1]) for z in steps) <= 1, "multiple cuts")
        for command, cut, label in steps:
            require(command[1:7] == key and cut in (None, "before", "after"), "command")
            inp = command + profile + state
            reply = expected(inp, label)
            inputs.append(inp)
            answers.append(reply)
            if cut:
                require(label[4] != "X", "inert cut")
                cuts[outcome, label, cut] += 1
            if cut != "before":
                state = reply[5:]
                if label[4] != "X":
                    writers.append(label[4])
                    commits[label] += 1
                if label == "BOOKD":
                    amount = int(command[7:14])
            path.append((command, cut, reply, state))
        require(writers == list("DODK") and amount > 0 and
                reconcile(opening, state, key, outcome, amount, fee), "journey terminal state")
        plans.append((key, profile, opening, path, outcome, amount, fee))
    for outcome, remote, closure in (("S", "SENDO", "DONED"), ("V", "DECLO", "UNDOD")):
        for kind in ("BOOKD", remote, closure, "MARKK"):
            for phase in ("before", "after"):
                require(cuts[outcome, kind, phase] == 2, "cut coverage")
    require(len(answers) == 616 and sum(cuts.values()) == 32 and
            sum(commits.values()) == 144, "journey totals")
    verify_reference(binary, inputs, answers)
    b.emit("journeys", dict(steps=len(answers), sessions=len(plans), kills=sum(cuts.values()),
                            commits=sum(commits.values()), repeat=2))
    return plans


def replay(plans, box=None, binary=None):
    """The host persists only authorized, exact after-images, never substitutes a reference reply."""
    errors, flags, phases = Counter(), Counter(), Counter()
    examples = []
    executed = exact = observed = committed = good = started = cuts = 0
    settle = reverse = 0
    with cluster() as (root, version):
        for number, (key, profile, opening, path, outcome, amount, fee) in enumerate(plans, 1):
            initialize(root, key, profile, opening)
            started += 1
            try:
                complete = True
                for ordinal, (command, cut, reply, target) in enumerate(path, 1):
                    current = read(root, key)
                    require(current[:30] == profile, "changed profile")
                    inp = command + current
                    executed += 1
                    actual = box.ask(inp) if box else b.reference(binary, [inp])[0]
                    observed += 1
                    problems, where = assess(inp, reply, actual, "journey")
                    if problems:
                        errors["rejected_output"] += 1
                        flags.update(problems)
                        if len(examples) < 6:
                            examples.append([number, ordinal, where])
                        complete = False
                        break
                    # Apply bytes from this process. Read back even on no-write replies.
                    saved = persist(root, key, current[30:], actual, cut)
                    require(saved == target and read(root, key) == profile + saved,
                            "persistence evidence")
                    # A later stream error fails the journey but cannot undo verified storage.
                    committed += int(actual[4] != "X" and cut != "before")
                    exact += 1
                    if cut:
                        cuts += 1
                        phases[cut] += 1
                        if box:
                            box.finish()
                if box:
                    box.finish()
                if complete:
                    final = read(root, key)[30:]
                    require(reconcile(opening, final, key, outcome, amount, fee), "end reconciliation")
                    good += 1
                    settle += int(outcome == "S")
                    reverse += int(outcome == "V")
            except InvalidOutput as exc:
                errors[str(exc)] += 1
                # No credit for the interrupted journey or any future unrun work.
                if len(examples) < 6:
                    examples.append([number, ordinal, "stream"])
                break
    malformed = errors["malformed"]
    absent = executed - observed - malformed
    require(absent >= 0 and executed <= 616, "response accounting")
    return dict(started=started, passed=good, attempted=executed, responses=observed, steps=exact,
                unrun=616-executed, missing=absent, malformed=malformed, cuts=cuts, phases=phases,
                commits=committed, settled=settle, reversed=reverse, flags=flags, errors=errors,
                examples=examples, postgres=version)


def through_all(r):
    return (r["started"] == r["passed"] == 36 and
            r["attempted"] == r["responses"] == r["steps"] == 616 and
            r["commits"] == 144 and r["settled"] == r["reversed"] == 18 and
            r["cuts"] == 32 and r["phases"] == {"before": 16, "after": 16}
            and not r["errors"] and not r["flags"])


def score(tag, rows, refs, plans):
    source = TRIAL / tag / "Candidate.java"
    result = dict(id=tag, sha=b.digest(source.read_bytes()), passed=False,
                  snapshot_count=19520, journey_count=36, step_count=616)
    with Sandbox(source) as box:
        if not box.compile():
            return dict(result, status="compile_failed")
        replies, rc, stderr = box.batch(rows)
        answer = snapshots_grade(rows, refs, replies)
        result.update(snapshots=answer, exit=rc, stderr=stderr)
        recover = replay(plans, box=box)
        ok = (not rc and not stderr and answer["exact"] == answer["executed"] == 19520
              and not answer["extra"] and not answer["errors"] and through_all(recover))
        return dict(result, recovery=recover, status="scored", passed=ok)


def main():
    b.check_start()
    sys.path.insert(0, str(TRIAL))
    import snapshots
    import journeys
    with tempfile.TemporaryDirectory() as tmp:
        binary = b.compile_reference(Path(tmp))
        b.probes(binary)
        rows = list(snapshots.cases())
        refs = snapshot_suite(binary, rows)
        plans = journey_suite(binary, list(journeys.cases()))
        baseline = replay(plans, binary=binary)
        require(through_all(baseline), "incomplete reference")
        b.emit("reference", baseline)
    results = []
    for tag in IDS:
        start = time.monotonic()
        result = score(tag, rows, refs, plans)
        result["elapsed_s"] = round(time.monotonic()-start, 3)
        results.append(result)
        b.emit("candidate", result)
    b.emit("complete", dict(head=os.environ["GITHUB_SHA"], graded=len(results),
                            compiled=sum(x["status"] == "scored" for x in results),
                            passed=sum(x["passed"] for x in results)))


if __name__ == "__main__":
    main()
