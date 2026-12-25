"""Public synthetic examples and physical writer interruption tests. CI only."""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
SOURCE = HERE / "source"
PORT = HERE / "portable"
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(PORT))
from stores import cluster, initialize, persist, read, require

PROFILE = "310006310006A1" + "02000000" + "00000000"
CUTS = [(None, None)] + [(n, phase) for n in (0, 2, 3, 4) for phase in ("before", "after")]


def digest(blob):
    return hashlib.sha256(blob).hexdigest()


def emit(kind, obj):
    print("BR01", kind, json.dumps(obj, sort_keys=True, separators=(",", ":")), flush=True)


def check_start():
    require(os.environ.get("GITHUB_ACTIONS") == "true" and
            os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted" and
            os.environ.get("GITHUB_RUN_ATTEMPT") == "1", "hosted first attempt only")
    pins = json.loads((HERE / "pins.json").read_bytes())
    for name, expected in pins.items():
        path = REPO / name
        require(path.resolve() == path and digest(path.read_bytes()) == expected, "pin mismatch")
    actual = {p.relative_to(REPO).as_posix() for p in HERE.rglob("*")
              if p.is_file() and p != HERE / "pins.json"}
    require({p for p in pins if p.startswith("factory/bank-recovery/")} == actual, "inventory")
    emit("start", dict(head=os.environ["GITHUB_SHA"], files=len(pins),
                       pins=digest((HERE / "pins.json").read_bytes())))


def compile_reference(dest):
    obj = dest / "bridge.o"
    binary = dest / "meridian"
    subprocess.run(["gcc", "-std=c11", "-Wall", "-Wextra", "-Werror", "-c",
                    PORT / "bridge.c", "-o", obj], cwd=dest, timeout=30, check=True)
    subprocess.run(["cobc", "-free", "-x", "-I", SOURCE, "-o", binary, SOURCE / "main.cob",
                    SOURCE / "guard.cob", SOURCE / "post.cob", SOURCE / "resume.cob",
                    PORT / "creditfx.cob", obj], cwd=dest, timeout=60, check=True)
    emit("compiler", subprocess.check_output(["cobc", "-V"], text=True).splitlines()[0])
    return binary


def reference(binary, requests):
    require(all(re.fullmatch("[A-Z0-9]{157}", x) for x in requests), "request framing")
    payload = "".join(x + "\n" for x in requests).encode("ascii")
    run = subprocess.run([binary], input=payload, capture_output=True, cwd=binary.parent,
                         timeout=10, check=True)
    require(not run.stderr and len(run.stdout) == len(requests)*112, "reference lengths")
    lines = run.stdout.decode("ascii").splitlines()
    require(len(lines) == len(requests) and
            all(re.fullmatch("[A-Z]{4}[XDOK][A-Z0-9]{106}", x) for x in lines),
            "reference output")
    return lines


def job():
    deck = (SOURCE / "restart.jcl").read_text("ascii")
    steps = re.findall(r"^//([A-Z]+) +EXEC PGM=MERIDIAN,PARM='([A-Z])'", deck, flags=re.M)
    require(steps == [("POST", "P"), ("RECOVER", "R"), ("AUDIT", "Q")], "job deck")
    require("KEYS(6 0) RECORDSIZE(17 17)" in (SOURCE / "checkpt.vsam").read_text("ascii"),
            "checkpoint shape")
    hierarchy = (SOURCE / "mandate.dbd").read_text("ascii")
    require("NAME=CUSTOMER,PARENT=0,BYTES=6" in hierarchy and
            "NAME=MANDATE,PARENT=CUSTOMER,BYTES=24" in hierarchy, "hierarchy")
    return steps[0][1] * 2 + steps[1][1] * 4 + steps[2][1]


def known_images(key, disposition):
    # Independently authored arithmetic for these two public examples only.
    # 100000 principal, fee floor(370 / 2) + 75, opening fees 11.
    empty = "N" + "0"*39 + "N"
    pending = "W" + key + "0100000" + "000260" + "0420008" + "0"*13 + "N"
    closed = disposition + pending[1:27] + key + "0420009" + disposition
    original = "0030000000000000000000000110007"
    booked = "0028997400001000000000002710008"
    settled = "0028997400000000000000002710009"
    reversed_book = original[:27] + "0009"
    no_credit = "N" + "0"*13 + "000005000"
    credit = disposition + key + ("0100000000105000" if disposition == "S" else "0000000000005000")
    blank = "N" + "0"*10
    mark = disposition + key + "0009"
    final = (settled if disposition == "S" else reversed_book) + closed + credit
    images = [original + empty + no_credit + blank, booked + pending + no_credit + blank,
              booked + pending + credit + blank, final + blank, final + mark]
    require(all(len(x) == 106 for x in images), "public image size")
    return images


def command(op, key, fault="0"):
    return op + key + "0100000CC0042" + fault


def public_workflow(root, decide, key, disposition, break_at, phase, plan):
    states = known_images(key, disposition)
    initialize(root, key, PROFILE, states[0])
    index = 0
    history = []
    codes = ["BOOKD", "SENDO" if disposition == "S" else "DECLO",
             "DONED" if disposition == "S" else "UNDOD", "MARKK", "SAMEX"]
    for i, op in enumerate(plan):
        cut = phase if i == break_at else None
        current = read(root, key)
        require(current == PROFILE + states[index], "unexpected opening state")
        fault = "V" if op == "R" and disposition == "V" else "0"
        inp = command(op, key, fault) + current
        code = "INQRX" if op == "Q" else "DUPLX" if op == "P" and index else codes[index]
        after = index + int(code[-1] != "X")
        reply = decide(inp)
        require(reply == code + states[after], "reference differs from public contract")
        result = persist(root, key, states[index], reply, cut)
        if cut != "before":
            index = after
        require(result == states[index], "recovery oracle")
        history.append((code, cut, digest(result.encode())))
    require(index == 4 and read(root, key) == PROFILE + states[-1], "incomplete recovery")
    return history


def restore_checks(root, binary):
    # Keep residual bytes even if the presence flag says 'absent'.
    checks = []
    for i, (offset, code) in enumerate([(78, "ORPH"), (85, "ORPH"),
                                        (101, "CKPT"), (105, "CKPT")]):
        key = str(720001 + i)
        empty = known_images(key, "S")[0]
        damaged = empty[:offset] + "1" + empty[offset+1:]
        initialize(root, key, PROFILE, damaged)
        snapshot = read(root, key)
        inp = command("P", key) + snapshot
        reply = reference(binary, [inp])[0]
        require(snapshot == PROFILE + damaged and reply == code + "X" + damaged,
                "damaged empty record was normalized or accepted")
        persist(root, key, damaged, reply)
        require(read(root, key) == snapshot, "damaged record changed on refusal")
        checks.append(code)
    emit("restore", dict(unchanged=checks))


def probes(binary):
    key = "700001"
    empty, waiting, paid, closed, marked = known_images(key, "S")
    def replace(s, pos, value):
        return s[:pos] + value + s[pos + len(value):]
    cases = [
        (command("P", key), empty, "BOOKD", waiting, "post.cob"),
        (command("P", key), waiting, "DUPLX", waiting, "post.cob"),
        (command("R", key), waiting, "SENDO", paid, "creditfx.sql"),
        (command("R", key), paid, "DONED", closed, "resume.cob"),
        (command("R", key), closed, "MARKK", marked, "resume.cob"),
        (command("R", key), marked, "SAMEX", marked, "resume.cob"),
    ]
    for request, before, code, src in [
        (command("P", key, "I"), empty, "IMSE", "post.cob"),
        (command("P", key, "D"), empty, "RETR", "post.cob"),
        (replace(command("P", key), 14, "D"), empty, "PACK", "brpack.asm"),
        (command("R", key, "T"), waiting, "TIME", "creditfx.sql"),
        (command("R", key), replace(waiting, 58, "000001"), "BORD", "guard.cob"),
        (command("Q", key), replace(paid, 73, "700099"), "ORPH", "guard.cob"),
        (command("R", key, "D"), paid, "RETR", "resume.cob"),
        (command("R", key, "K"), closed, "BUSY", "resume.cob"),
        (command("Q", key), replace(marked, 102, "0001"), "CKPT", "guard.cob"),
    ]:
        cases.append((request, before, code + "X", before, src))
    inputs = [c + PROFILE + s for c, s, *_ in cases]
    replies = reference(binary, inputs)
    require(replies == reference(binary, inputs), "reference repeat")
    rows = []
    for inp, reply, (_, _, code, after, src) in zip(inputs, replies, cases, strict=True):
        require(reply == code + after, "public probe " + code)
        rows.append((inp, reply, src))
    return rows


def main():
    check_start()
    plan = job()
    with tempfile.TemporaryDirectory() as tmp:
        binary = compile_reference(Path(tmp))
        rows = probes(binary)
        with cluster() as (root, version):
            restore_checks(root, binary)
            histories = []
            for d, disposition in enumerate("SV"):
                for j, (step, phase) in enumerate(CUTS):
                    key = str(710000 + d*100 + j)
                    histories.append(public_workflow(root, lambda x: reference(binary, [x])[0],
                                                     key, disposition, step, phase, plan))
            require(len(histories) == 18 and sum(bool(c) for h in histories for _, c, _ in h) == 16,
                    "incomplete campaign")
            emit("physical", dict(pg=version, sessions=len(histories), steps=sum(map(len, histories)),
                                  kills=16, checkpoints=18, digest=digest(json.dumps(histories).encode())))
    from evidence import acquire
    summary = acquire(SOURCE, REPO, rows, emit)
    emit("complete", dict(head=os.environ["GITHUB_SHA"], probes=len(rows), **summary))


if __name__ == "__main__":
    main()
