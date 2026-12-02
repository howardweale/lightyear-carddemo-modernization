"""Alter verified public evidence only in a fresh scratch copy and check specific refusals."""
import argparse
from copy import deepcopy
import json
from pathlib import Path
import tempfile

from audit import audit_cell, must, unpack, verify


def run(archive,digest):
    with tempfile.TemporaryDirectory() as td:
        root = Path(td)
        unpack(archive,digest,root)
        verify(root)
        def alter(cell, file, edit, why):
            path = root/cell/file
            old = path.read_bytes()
            lines = file.endswith(".jsonl")
            obj = [json.loads(v) for v in old.splitlines()] if lines else json.loads(old)
            edit(obj)
            value = "\n".join(json.dumps(x) for x in obj) if lines else json.dumps(obj)
            path.write_text(value+"\n",encoding="ascii")
            try:
                audit_cell(root/cell)
            except ValueError as e:
                must(str(e)==why, "unexpected refusal: "+str(e))
            else:
                raise AssertionError("accepted altered evidence")
            finally:
                path.write_bytes(old)
        def field(event, key, value, idx=0):
            def change(rows):
                [r for r in rows if r["event"]==event][idx][key]=deepcopy(value)
            return change
        def mutate_low(rows):
            row = next(r for r in rows if r.get("control")=="low-flush")
            row["supplied"]["receive"] = row["observed"]["receive"]
        alter("fence","faults.jsonl",field("kill","death",{}),"kill evidence")
        alter("eligibility","faults.jsonl",mutate_low,"low-flush control")
        def same_disk(rows):
            pin=next(r["pin"] for r in rows if r["event"]=="qualified")
            pin["spare"]["storage"]=pin["candidate"]["storage"]
        alter("eligibility","faults.jsonl",same_disk,"topology")
        alter("durability","faults.jsonl",lambda r:r.reverse(),"event order")
        def wrong_history(rows):
            next(r for r in rows if r["event"]=="promoted")["history"]["fork"]="0/0"
        alter("durability","faults.jsonl",wrong_history,"promotion lineage")
        alter("durability","spare-offline.json",lambda r:r.update(admissions=1),"outcome spare-offline")
        def async_spare(rows):
            next(r for r in rows if r["event"]=="durability-restored")["leader"]["senders"][0]["sync"]="async"
        alter("durability","faults.jsonl",async_spare,"named synchronous peer")
        alter("durability","final-spare.json",lambda r:r["rows"].update(effects=[]),"outcome final-spare")
        alter("durability","shutdown.json",lambda r:r["stopped"].remove("primary"),"shutdown receipt")
        for cell in ("fence","eligibility","durability"):
            audit_cell(root/cell)
    print("9 altered evidence cases refused")


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("zip",type=Path)
    parser.add_argument("sha256")
    a=parser.parse_args()
    run(a.zip,a.sha256)
