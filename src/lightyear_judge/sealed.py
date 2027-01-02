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
    for name in ("exports", "tower_workspace"):
        if not Path(config[name]).resolve().is_relative_to(private.resolve()):
            raise ValueError("sealed-results-must-stay-private")
    return {**config, "submissions": 1, "attempt_slots": 1}


def require_unused(ledger):
    """Stop if any task has used these test files, or could have used them more than once."""
    with ledger.locked():
        budget, _ = ledger.read()
    if budget["attempt_slots"] != 1 or budget["effective_limit"] - budget["used"] != 1:
        raise ValueError("sealed-tests-already-used")


def grade(judge, program):
    """Use a sealed task's one try on a program. Return the signed receipt."""
    if judge.config.get("sealed") is not True:
        raise ValueError("task-not-sealed")
    with judge.lock:
        sent = judge.submit(str(uuid.uuid4()), b64encode(program).decode("ascii"))
    judge.pool.shutdown(wait=True)
    return judge.public_receipt(sent["attempt_id"])
