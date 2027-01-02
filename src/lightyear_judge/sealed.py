"""The sealed judge: one try, on files nobody has used, with no way in for a builder.

The public judge is a service, so a builder can use it while it works. A sealed task is
never served. The operator starts it by hand, when the builder has finished, and it opens
no port. Everything it writes stays in the operator's private folder.
"""

from base64 import b64encode
from pathlib import Path
import uuid

from .sandbox import require_isolation


def settings(config, root):
    """Return a sealed task's settings, or refuse any that would make it less than sealed."""
    if config["sealed"] is not True:
        raise ValueError("sealed-must-be-true-or-false")
    if config.get("fixture"):
        raise ValueError("sealed-test-cannot-use-practice-mode")
    if any(config.get(name, 1) != 1 for name in ("submissions", "attempt_slots")):
        raise ValueError("sealed-test-has-one-try")
    private = Path(root).absolute().parent
    require_isolation(private, config["agent_uid"])
    # The status files name the verdict, so they must not go to a folder others can read.
    # Keep full paths: a short one would mean another folder if grading starts elsewhere.
    results = {name: str(Path(config[name]).resolve()) for name in ("exports", "tower_workspace")}
    if not all(Path(folder).is_relative_to(private.resolve()) for folder in results.values()):
        raise ValueError("sealed-results-must-stay-private")
    return {**config, **results, "submissions": 1, "attempt_slots": 1}


def require_unused(ledger):
    """Stop unless these test files have one try left, and never had more than one open.

    A person can approve one more try after an equipment failure. Two open tries at any time
    mean that someone could have tested a program on the files first.
    """
    with ledger.locked():
        budget, events = ledger.read()
    limit, used = budget["attempt_slots"], 0
    still_open = [limit]
    for event in events:
        if "new_limit" in event:
            limit = event["new_limit"]
        else:
            used += 1
        still_open.append(limit - used)
    if max(still_open) != 1 or still_open[-1] != 1:
        raise ValueError("sealed-tests-already-used")


def grade(judge, program):
    """Use a sealed task's one try on a program. Return the signed receipt."""
    if judge.config.get("sealed") is not True:
        raise ValueError("task-not-sealed")
    require_unused(judge.ledger)  # Again, because that can change after the task is made.
    with judge.lock:
        sent = judge.submit(str(uuid.uuid4()), b64encode(program).decode("ascii"))
    judge.pool.shutdown(wait=True)
    return judge.public_receipt(sent["attempt_id"])
