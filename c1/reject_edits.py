"""Exercise the offline refusal paths in a temporary copy of one verified synthetic cell."""
import argparse
import json
import shutil
import tempfile
from pathlib import Path

from audit import audit, check


def reject(action, message):
    try:
        action()
    except ValueError as e:
        check(str(e) == message, f"unexpected refusal {e}")
    else:
        raise AssertionError("altered evidence accepted")


def changed(rows, event, field, value):
    next(r for r in rows if r["event"] == event)[field] = value


def run(source):
    audit(source, "restart", "normal")
    with tempfile.TemporaryDirectory() as folder:
        root = Path(folder) / "cell"
        root.mkdir()
        for name in ("events.jsonl", "before.json", "after.json", "target.json", "B-result.json",
                     "postgres.log", "control-dump.sql", "endpoint-dump.sql"):
            shutil.copyfile(source / name, root / name)
        shutil.copytree(source / "dual", root / "dual", ignore=shutil.ignore_patterns("reference"))
        path = root / "events.jsonl"
        original = path.read_bytes()

        def journal(edit, reason):
            rows = [json.loads(line) for line in original.splitlines()]
            edit(rows)
            path.write_text("".join(json.dumps(r) + "\n" for r in rows))
            reject(lambda: audit(root, "restart", "normal"), reason)
            path.write_bytes(original)

        journal(lambda rows: rows.pop(next(i for i,r in enumerate(rows) if r["event"] == "server-dead")),
                "event order")
        journal(lambda rows: rows.reverse(), "event order")
        journal(lambda rows: changed(rows, "reconciled", "fence", 1), "recovery fence or disposition")
        def regress(rows):
            next(r for r in rows if r["event"] == "validated")["server"]["flush"] = "0/0"
        journal(regress, "flush regression")
        reject(lambda: audit(root, "restart", "ambiguous"), "journal identity")
        snap = root / "after.json"
        initial = snap.read_bytes()
        snap.write_bytes(initial + b" ")
        reject(lambda: audit(root, "restart", "normal"), "snapshot digest")
        snap.write_bytes(initial)
        dump = root / "endpoint-dump.sql"
        lines = dump.read_text().splitlines(keepends=True)
        first = next(i for i,r in enumerate(lines) if r.startswith("COPY ep.invoices ")) + 1
        for i, amount in ((first, "59"), (first+1, "61")):
            check(lines[i].endswith("\t60\n"), "fixture invoice")
            lines[i] = lines[i][:-3] + amount + "\n"
        dump.write_text("".join(lines))
        reject(lambda: audit(root, "restart", "normal"), "native dump mismatch ep.invoices")
    print("7 altered evidence cases refused")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("restart_normal", type=Path)
    run(p.parse_args().restart_normal.resolve())
