"""Exercise semantic refusals on temporary copies of a verified C2b output."""
import argparse
import json
from pathlib import Path
import tempfile

from readback import audit_cell, check, extract, h, verify


def run(archive,digest):
    with tempfile.TemporaryDirectory() as tmp:
        raw=Path(tmp)
        extract(archive,digest,raw)
        verify(raw)
        cell=raw/"normal"
        journal=cell/"faults.jsonl"
        original=journal.read_bytes()

        def reject(reason):
            try:
                audit_cell(cell)
            except ValueError as e:
                check(str(e)==reason,f"unexpected refusal {e}")
            else:
                raise AssertionError("altered evidence accepted")

        def journal_edit(name,edit,reason):
            rows=[json.loads(l) for l in original.splitlines()]
            edit(next(r for r in rows if r["event"]==name))
            journal.write_text("".join(json.dumps(r)+"\n" for r in rows))
            try:
                reject(reason)
            finally:
                journal.write_bytes(original)

        journal_edit("fenced",lambda r:r["old"].update(ready_rc=0),"old writer fence")
        journal_edit("fenced",lambda r:r["candidate"].update(receive="0/0"),"candidate eligibility")
        journal_edit("spare-refused",lambda r:r.update(route_absent=False),"spare outage fence")
        journal_edit("validated",lambda r:r["spare"].update(replay="0/0"),"replicated WAL")
        journal_edit("validated",lambda r:r["history"].update(fork="0/0"),"timeline ancestry")
        journal_edit("routed",lambda r:r["sessions"][0].__setitem__(2,55431),"routed sessions")
        journal_edit("reconciled",lambda r:r.update(fence=1),"disposition")
        rows=[json.loads(l) for l in original.splitlines()]
        index=next(i for i,r in enumerate(rows) if r["event"]=="reconciled")
        for r in rows[index:]:
            r["monotonic_ns"]+=301_000_000_000
        journal.write_text("".join(json.dumps(r)+"\n" for r in rows))
        reject("recovery deadline")
        journal.write_bytes(original)
        path=cell/"degraded.json"
        blob=path.read_bytes()
        obj=json.loads(blob)
        obj["ctl.clock"][0][-1]+=1
        path.write_text(json.dumps(obj))
        journal_edit("spare-refused",lambda r:r.update(snapshot=h(path)),"committed prefix or degraded work")
        path.write_bytes(blob)
        path=cell/"spare-dumps"/"endpoint-dump.sql"
        blob=path.read_bytes()
        lines=blob.decode().splitlines(True)
        i=next(i for i,line in enumerate(lines) if line.startswith("COPY ep.invoices "))+1
        for j,amount in ((i,59),(i+1,61)):
            check(lines[j].endswith("\t60\n"),"fixture invoices")
            lines[j]=lines[j][:-3]+str(amount)+"\n"
        path.write_text("".join(lines))
        reject("native dump mismatch ep.invoices")
        path.write_bytes(blob)
        verify(raw)
    print("10 altered C2b evidence cases refused")


if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("zip",type=Path)
    p.add_argument("sha256")
    a=p.parse_args()
    run(a.zip,a.sha256)
