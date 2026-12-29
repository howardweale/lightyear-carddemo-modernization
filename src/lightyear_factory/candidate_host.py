"""Hold one candidate module in a process of its own and answer questions about it.

Started by ``candidate_probe``. This process never receives an expected answer, so
nothing a candidate does here can decide a gate. The read guard also keeps the
candidate from opening the gate's source. It is a guard, not a sandbox: untrusted
candidates still need the networkless container.
"""

from __future__ import annotations

import json
import os
import sys
import types
from collections.abc import Callable
from decimal import Decimal
from typing import Any


SEQUENCES = {"list": list, "tuple": tuple, "set": set, "frozenset": frozenset}
WRITE_FLAGS = os.O_WRONLY | os.O_RDWR | os.O_APPEND | os.O_CREAT | os.O_TRUNC
BLOCKED_EVENTS = ("_winapi.", "ctypes.", "os.", "pty.", "shutil.", "socket.", "subprocess.", "tempfile.")
IMPORT_EVENTS = ("os.listdir", "os.scandir")


def encode(value: Any, refer: Callable[[Any], int]) -> list[Any]:
    """Describe a plain value exactly; anything else stays behind a reference."""
    kind = type(value)
    if value is None or kind in (bool, int, float, str):
        return ["plain", value]
    if kind is Decimal:
        return ["decimal", str(value)]
    if kind in SEQUENCES.values():
        return [kind.__name__, [encode(item, refer) for item in value]]
    if kind is dict:
        return ["dict", [[encode(key, refer), encode(item, refer)] for key, item in value.items()]]
    return ["reference", refer(value)]


def decode(item: list[Any], resolve: Callable[[int], Any]) -> Any:
    """Rebuild what ``encode`` described."""
    kind, body = item
    if kind == "plain":
        return body
    if kind == "decimal":
        return Decimal(body)
    if kind in SEQUENCES:
        return SEQUENCES[kind](decode(entry, resolve) for entry in body)
    if kind == "dict":
        return {decode(key, resolve): decode(entry, resolve) for key, entry in body}
    if kind == "reference":
        return resolve(body)
    raise ValueError("unknown value description")


def read_guard() -> Callable[[str, tuple[Any, ...]], None]:
    """Allow reads of Python's own library, which imports need, and refuse the rest."""
    realpath, fsdecode, separator = os.path.realpath, os.fsdecode, os.sep
    library = tuple(realpath(entry) + separator for entry in sys.path if entry)

    def guard(event: str, args: tuple[Any, ...]) -> None:
        if event == "open":
            path, _, flags = args
            if (
                isinstance(path, int)
                or (flags or 0) & WRITE_FLAGS
                or not realpath(fsdecode(path)).startswith(library)
            ):
                raise PermissionError("candidate file access refused")
        elif event.startswith(BLOCKED_EVENTS) and event not in IMPORT_EVENTS:
            raise PermissionError("candidate operation refused: " + event)

    return guard


def main() -> None:
    requests, answers = sys.stdin.buffer, sys.stdout.buffer
    # A candidate's own prints must not reach the answer channel.
    sys.stdin, sys.stdout = None, sys.stderr
    opening = json.loads(requests.readline())
    candidate = types.ModuleType(opening["name"])
    candidate.__file__ = opening["file"]
    sys.modules[candidate.__name__] = candidate
    code = compile(opening["source"], opening["file"], "exec", dont_inherit=True)
    objects: list[Any] = [candidate]

    def refer(value: Any) -> int:
        objects.append(value)
        return len(objects) - 1

    sys.addaudithook(read_guard())
    exec(code, candidate.__dict__)
    for line in requests:
        question = json.loads(line)
        target = objects[question["target"]]
        if "name" in question:
            value = getattr(target, question["name"])
        else:
            args = [decode(item, objects.__getitem__) for item in question["args"]]
            options = {key: decode(item, objects.__getitem__) for key, item in question["options"].items()}
            value = target(*args, **options)
        answers.write(json.dumps(encode(value, refer)).encode("ascii") + b"\n")
        answers.flush()


if __name__ == "__main__":
    main()
