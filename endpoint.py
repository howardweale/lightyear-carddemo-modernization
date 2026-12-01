"""Two public fixture processes; fixed peer roles and a bounded test control interface."""
import json
import sys
from pathlib import Path

from protocol import Refusal
from synthetic import Desk


def main(role):
    if len(sys.argv)!=3 or sys.argv[1] not in ("private","public"):
        return 2
    desk=Desk(Path(sys.argv[2]),role,sys.argv[1])
    try:
        for line in sys.stdin:
            action=line.strip()
            if action=="close":
                complete=desk.link.seq==len(desk.steps) and not desk.halted
                print(json.dumps({"complete":complete,"events":desk.events}),flush=True)
                return 0 if complete else 2
            offset=len(desk.events)
            phase=desk.step(action)
            print(json.dumps({"phase":phase,"action":action,"seq":desk.link.seq,"new_events":desk.events[offset:]}),flush=True)
        return 2
    except Refusal as error:
        print(json.dumps({"refusal":str(error),"stopped":True}),flush=True)
        return 2
