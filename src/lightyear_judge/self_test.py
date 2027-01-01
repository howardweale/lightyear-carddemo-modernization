"""Prove that the judge gets known answers right before it scores a program.

The records are made up. This file writes each one twice, as mainframe bytes and as the
text a rewritten program would produce, with its own tables and none of the judge's
reading code. Every case then goes through the same grading code as a real program.

Nothing private is read. No program is started either: the prepared answers take the
place of its output, so this does not test the sandbox.
"""

import hashlib
from itertools import starmap
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

from . import evaluation
from .evaluation import evidence

SOURCE = Path(__file__).resolve().parents[1]

# Written out by hand, so a fault in the judge's own reading shows up as a wrong answer.
EBCDIC = {" ": 0x40, ".": 0x4B, "-": 0x60, "?": 0x6F, ":": 0x7A}
for start, letters in (
    (0xC1, "ABCDEFGHI"), (0xD1, "JKLMNOPQR"), (0xE2, "STUVWXYZ"), (0xF0, "0123456789"),
):
    EBCDIC.update((letter, start + n) for n, letter in enumerate(letters))
UNREADABLE = "unreadable"
DATE, STAMP = "2022-07-18", "2022-07-18-00.00.00.000000"

ACCOUNTS = [("00000000101", "1234.56"), ("00000000202", "-78.90")]
INTEREST = [("2022071800000001", "15.43"), ("2022071800000002", "-0.98")]
ACCOUNT_FILE, INTEREST_FILE = "STEP15/ACCTFILE", "STEP15/TRANSACT"
BALANCE, AMOUNT = "ACCOUNT-RECORD.ACCT-CURR-BAL", "TRAN-RECORD.TRAN-AMT"
# Name: the accounts and interest a program wrote, its return code, and the right verdict
# with every finding that belongs to it.
CASES = {
    "match": (ACCOUNTS, INTEREST, 0, "equivalent", []),
    "one cent": ([ACCOUNTS[0], ("00000000202", "-78.89")], INTEREST, 0, "divergent",
                 [(ACCOUNT_FILE, BALANCE, "value-differs")]),
    "wrong sign": (ACCOUNTS, [INTEREST[0], ("2022071800000002", "0.98")], 0, "divergent",
                   [(INTEREST_FILE, AMOUNT, "value-differs")]),
    "missing record": (ACCOUNTS, INTEREST[:1], 0, "divergent",
                       [(INTEREST_FILE, "$record", "count-differs"),
                        (INTEREST_FILE, "$record", "missing-record")]),
    "extra record": (ACCOUNTS, [*INTEREST, ("2022071800000003", "1.00")], 0, "divergent",
                     [(INTEREST_FILE, "$record", "count-differs"),
                      (INTEREST_FILE, "$record", "extra-record")]),
    "unreadable amount": ([ACCOUNTS[0], ("00000000202", UNREADABLE)], INTEREST, 0,
                          "indeterminate", [(ACCOUNT_FILE, "$record", "type-or-format")]),
    "failed program": (ACCOUNTS, INTEREST, 3, "indeterminate",
                       [(ACCOUNT_FILE, "$record", "nonzero-return-code")]),
}
PASSED = {"status": "passed", "cases": len(CASES)}
TIME_LIMIT = 20  # Seconds. A builder's own request gives up after 30.


def amount(value, width):
    """Split an amount such as -78.90 into its digits and whether it is negative."""
    if value == UNREADABLE:
        return "?" * width
    return value.lstrip("-").replace(".", "").zfill(width), value.startswith("-")


def account(number, balance):
    """Lay out one 300-character account record."""
    return [number, "Y", amount(balance, 12), amount("5000.00", 12), amount("1000.00", 12),
            DATE, DATE, DATE, amount("0.00", 12), amount("0.00", 12),
            "12345".ljust(10), "GROUP1".ljust(10), " " * 178]


def transaction(number, interest):
    """Lay out one 350-character interest transaction."""
    return [number, "01", "0005", "SYSTEM".ljust(10), "SELF-TEST INTEREST".ljust(100),
            amount(interest, 11), "0" * 9, " " * 110, "1".zfill(16), STAMP, STAMP, " " * 20]


def mainframe(record):
    """Write a record as mainframe bytes. The last digit of an amount carries its sign."""
    raw = bytearray()
    for part in record:
        if isinstance(part, str):
            raw += bytes(EBCDIC[letter] for letter in part)
        else:
            digits, negative = part
            raw += bytes(0xF0 + int(digit) for digit in digits)
            raw[-1] -= 0x20 if negative else 0x30
    return bytes(raw)


def plain(record):
    """Write a record as the line of text a rewritten program would produce."""
    line = ""
    for part in record:
        if isinstance(part, str):
            line += part
        else:
            digits, negative = part
            line += digits[:-1] + ("}JKLMNOPQR" if negative else "{ABCDEFGHI")[int(digits[-1])]
    return line + "\n"


def deliver(folder):
    """Write a small mainframe delivery with the files and notes a real one has."""
    run = folder / "INTCALC-run1-2022-07-18"
    accounts = [account(*row) for row in ACCOUNTS]
    files = {
        ("before", "ACCTFILE"): accounts,
        ("before", "TCATBALF"): [["00000000101", "01", "0001", amount("100.00", 11), " " * 22]],
        ("before", "DISCGRP"): [["GROUP1".ljust(10), "01", "0001", amount("15.00", 6), " " * 28]],
        ("before", "XREFFILE"): [["1".zfill(16), "1".zfill(9), "00000000101", " " * 14]],
        ("before", "TRANSACT"): [],
        ("after", "ACCTFILE"): accounts,
        ("after", "TRANSACT"): [transaction(*row) for row in INTEREST],
    }
    bindings, listed = evaluation.load_bindings(), []
    for (phase, name), records in files.items():
        binding = evaluation.dataset_binding(bindings, "INTCALC", "STEP15", name)
        path = run / phase / (name + ".bin")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(b"".join(mainframe(record) for record in records))
        listed.append({
            "file": f"{phase}/{name}.bin", "phase": phase, "step": "STEP15", "dd": name,
            "dsn": binding["dsn"], "recfm": "F", "lrecl": binding["record_length"],
            "blksize": 0, "codec": "cp037",
        })
    (run / "run.json").write_text(json.dumps({
        "schema": "zos-delivery-run/1", "job": "INTCALC", "datasets": listed,
        "system_datetime": "2022-07-18T00:00:00Z", "processing_date": "2022071800",
        "candidate_timestamp": STAMP, "starting_state_id": "self-test",
    }))
    (run / "job-output.txt").write_text("JOBNAME=INTCALC JOB00001\n")
    (run / "return-codes.txt").write_text("STEP STEP15 PGM=CBACT04C RC=0000\n")
    shutil.copyfile(evaluation.ROOT / "spec/mainframe/public-source/INTCALC.jcl",
                    run / "submitted.jcl")


def stand_in(accounts, interest, code):
    """Take the sandbox's place and write these answers as if a program had."""
    def run(jar, inputs, output, arguments, log, timeout):
        output.mkdir()
        for name, records in (("acctdata.txt", starmap(account, accounts)),
                              ("transactions.txt", starmap(transaction, interest))):
            (output / name).write_bytes("".join(map(plain, records)).encode("ascii"))
        log.write_bytes(b"")
        return code, "completed"
    return run


def misread(path):
    """Compare what the judge read from the mainframe bytes with the amounts put in."""
    files = evidence.read_json(path / "decoded.json")["datasets"]
    for name, field, rows in ((ACCOUNT_FILE, BALANCE, ACCOUNTS), (INTEREST_FILE, AMOUNT, INTEREST)):
        found = [item["value"] for record in files[name + "/after"]["records"]
                 for item in record["fields"] if item["path"] == field]
        if found != [value for _, value in rows]:
            yield f"reading: {field} came out as {found}"


def unnoticed(path, public):
    """Change each kind of saved evidence in turn. Name every change a replay accepts."""
    original = next((path.parent.parent / "original").rglob("after/ACCTFILE.bin"))
    for name, file, old, new, reason in (
        ("program output", path / "candidate/outputs/acctdata.txt", b"101Y", b"102Y",
         "Candidate output bytes changed"),
        ("mainframe record", original, mainframe(["101Y"]), mainframe(["102Y"]),
         "Original delivery bytes changed"),
        ("verdict", path / "verdict.json", b'"equivalent"', b'"divergent"',
         "Verdict signature failed"),
    ):
        kept = file.read_bytes()
        file.chmod(0o600)
        file.write_bytes(kept.replace(old, new, 1))
        try:
            evaluation.replay(path, public)
            yield f"changed {name}: the replay accepted it"
        except ValueError as error:
            if str(error) != reason:
                yield f"changed {name}: refused for another reason, {error}"
        file.write_bytes(kept)
    evaluation.replay(path, public)


def digest(file):
    """Fingerprint one file."""
    return hashlib.sha256(file.read_bytes()).hexdigest()


def graded(root, delivery, signer, name):
    """Grade one case like a real program and name everything that differs from its answer."""
    accounts, interest, code, verdict, findings = CASES[name]
    evaluation.run = stand_in(accounts, interest, code)
    jar = root / "program.jar"
    jar.write_bytes(b"no program is started")
    submitted = digest(jar)
    supplied = {file.relative_to(delivery).as_posix(): digest(file)
                for file in delivery.rglob("*") if file.is_file()}
    result, closed, runs = evaluation.evaluate(
        root, delivery, jar, signer, review_root=root / "requests")
    found = [(row["dataset"], row["field"], row["kind"], row["count_band"]) for row in closed]
    if (result, found) != (verdict, [(*row, "1") for row in findings]):
        yield f"{name}: expected {verdict} but got {result}, {found}"
    # A right verdict also needs saved evidence. The service and a replay check the same things.
    path = Path(runs[0]["path"]).resolve() if len(runs) == 1 else None
    if path is None or not path.is_relative_to(root):
        yield f"{name}: the saved evidence is missing"
        return
    if evaluation.summarize(runs) != (result, closed):
        yield f"{name}: the saved evidence doesn't lead to the verdict"
    evaluation.replay(path, signer.public)
    if evidence.read_json(path / "candidate/execution.json")["jar_sha256"] != submitted:
        yield f"{name}: the saved evidence is about another program"
    copied = evidence.read_json(path.parent.parent / "manifest.json")["files"]
    if {file["path"]: file["sha256"] for file in copied} != supplied:
        yield f"{name}: the saved evidence is about other test files"
    if name == "match":
        yield from misread(path)
        yield from unnoticed(path, signer.public)


def check(folder):
    """Grade every case inside an empty folder that the caller removes.

    Return how many cases were finished and what went wrong in plain words.
    """
    finished, problems = 0, []
    before = evaluation.run, evidence.ARRIVALS
    base = Path(folder).resolve()
    if any(base.iterdir()):
        raise ValueError("self-test-folder-not-empty")
    deliver(base / "delivery")
    evidence.initialize_key(base / "authority.pem")
    signer = evidence.Signer(base / "authority.pem")
    try:
        for name in CASES:
            root = base / name.replace(" ", "-")
            root.mkdir()
            try:
                problems += graded(root, base / "delivery", signer, name)
                finished += 1
            except Exception as error:
                problems.append(f"{name}: stopped with {type(error).__name__}, {error}")
    finally:
        evaluation.run, evidence.ARRIVALS = before
    return finished, problems


def main(folder):
    """Print the result. The exit code is 1 if any known answer came out wrong."""
    finished, problems = check(folder)
    if finished != len(CASES):
        problems.append(f"only {finished} of {len(CASES)} cases were finished")
    print(json.dumps({"status": "failed", "problems": problems} if problems else PASSED))
    return 1 if problems else 0


def child_env():
    """Copy the environment for a process that must load only the judge's own code.

    Start it with -P as well, so Python doesn't look in the folder the service was started in.
    """
    return {**os.environ, "PYTHONPATH": str(SOURCE)}


def require_own_path():
    """Stop if PYTHONPATH makes Python look for code outside the judge's own installation.

    An empty entry counts too, because Python reads it as the current folder.
    """
    given = os.environ.get("PYTHONPATH")
    for folder in given.split(os.pathsep) if given else ():
        if not os.path.isabs(folder) or not Path(folder).resolve().is_relative_to(SOURCE.parent):
            raise ValueError("python-path-outside-installation")


def outcome():
    """Do the self-test in its own process, like the grader, and return what it found.

    Grading sets a folder for the whole process, so it can't share the service's process.
    This process owns the temporary folder, so nothing is left if the other one is stopped.
    """
    with tempfile.TemporaryDirectory(prefix="self-test-") as scratch:
        try:
            done = subprocess.run(
                [sys.executable, "-P", "-m", "lightyear_judge.self_test", scratch],
                stdin=subprocess.DEVNULL, capture_output=True, timeout=TIME_LIMIT,
                env=child_env())
        except subprocess.TimeoutExpired:
            return {"status": "failed", "problems": [f"no answer in {TIME_LIMIT} seconds"]}
    if (done.returncode, done.stdout.strip()) == (0, json.dumps(PASSED).encode()):
        return PASSED
    try:
        result = json.loads(done.stdout)
        if result["status"] == "failed":
            return result
    except (KeyError, TypeError, ValueError):
        pass
    return {"status": "failed", "problems": [
        "it stopped without a full result", done.stderr.decode("utf-8", "replace")[-500:]]}


def require_self_test():
    """Stop unless every known answer comes out right."""
    if outcome() != PASSED:
        raise ValueError("self-test-failed")


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
