"""Settlement v1 transport only. No expected business results or builder imports."""
from copy import deepcopy
from hashlib import sha256
import json
import re


def check(ok):
    if not ok:
        raise ValueError("Incomplete settlement evidence")


def canonical(value):
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":"),
                      allow_nan=False).encode()


def digest(value):
    return sha256(canonical(value)).hexdigest()


def label(value):
    return isinstance(value, str) and re.fullmatch("[a-zA-Z0-9_.-]{1,80}", value)


def state(image):
    numeric = {"balance", "frozen", "paid", "fee", "revision", "checkpoint"}
    check(set(image) == numeric | {"merchant", "receipt"} and label(image["merchant"])
          and label(image["receipt"]) and all(type(image[k]) is int for k in numeric))


def validate(plan, records):
    check(set(plan) == {"initial", "steps"} and isinstance(plan["steps"], list)
          and isinstance(records, list) and 0 < len(plan["steps"]) == len(records))
    state(plan["initial"])
    before = plan["initial"]
    for command, step in zip(plan["steps"], records):
        check(set(command) == {"entry", "amount", "id", "cut"} and label(command["id"])
              and command["entry"] in {"online", "dispute", "sweep"}
              and command["cut"] in {"none", "before", "after"} and type(command["amount"]) is int)
        check(set(step) == {"input", "before", "commit", "ack", "reply", "state"}
              and digest(step["input"]) == digest(command) and digest(step["before"]) == digest(before))
        check(type(step["commit"]) is bool and step["ack"] is (command["cut"] == "none"))
        if command["cut"] != "none":
            check(step["commit"] is (command["cut"] == "after"))
        state(step["state"])
        check(step["state"]["merchant"] == before["merchant"]
              and (step["commit"] or digest(step["state"]) == digest(before)))
        reply = step["reply"]
        if step["ack"]:
            check(set(reply) == {"status", "writer", "fee", "sent"}
                  and label(reply["status"]) and label(reply["writer"])
                  and type(reply["fee"]) is int and type(reply["sent"]) is int)
        else:
            check(reply is None)
        before = step["state"]


def capture(plan, host):
    """The trusted host restores a fresh store and reads via a separate connection."""
    host.restore(deepcopy(plan["initial"]))
    before = deepcopy(host.readback())
    rows = []
    for command in plan["steps"]:
        result = deepcopy(host.execute(deepcopy(command)))
        check(set(result) == {"commit", "ack", "reply"})
        if command["cut"] != "none":
            host.restart()
        after = deepcopy(host.readback())
        rows.append(dict(result, input=deepcopy(command), before=before, state=after))
        before = after
    validate(plan, rows)
    return rows
