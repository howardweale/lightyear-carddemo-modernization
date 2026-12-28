"""Question a candidate from outside its process, so it cannot decide its own result.

The gate keeps the expected answers and makes every comparison. The candidate runs in
``candidate_host`` and only returns values. Stopping early, printing or replacing
built-in functions there yields a missing or wrong answer, never a pass.
"""

from __future__ import annotations

import contextlib
import json
import os
import subprocess
import sys
import threading
from collections.abc import Iterator
from pathlib import Path
from typing import Any

from .candidate_host import decode, encode


HOST = Path(__file__).with_name("candidate_host.py")
HOST_ENVIRONMENT = ("LD_LIBRARY_PATH", "SYSTEMROOT", "WINDIR")
LIMIT_SECONDS = 20.0  # Below the 30-second gate limit, so the candidate is always reaped here.
MAX_ANSWER_BYTES = 1024 * 1024


class CandidateFault(RuntimeError):
    """The candidate stopped, stalled or gave no usable answer."""


class RemoteValue:
    """An object, class or function that stays in the candidate process."""

    def __init__(self, link: _Link, target: int) -> None:
        self._link = link
        self._target = target

    def __getattr__(self, name: str) -> Any:
        return self._link.ask({"target": self._target, "name": name})

    def __call__(self, *args: Any, **options: Any) -> Any:
        return self._link.ask({
            "target": self._target,
            "args": [encode(item, _reference) for item in args],
            "options": {key: encode(item, _reference) for key, item in options.items()},
        })

    def __bool__(self) -> bool:
        raise CandidateFault("candidate gave an object where a plain value is required")


class _Link:
    """One question and one answer at a time over the host's pipes."""

    def __init__(self, child: subprocess.Popen[bytes]) -> None:
        self._child = child

    def send(self, message: dict[str, Any]) -> None:
        try:
            self._child.stdin.write(json.dumps(message).encode("ascii") + b"\n")
            self._child.stdin.flush()
        except OSError:
            raise CandidateFault("candidate stopped before the question") from None

    def ask(self, question: dict[str, Any]) -> Any:
        self.send(question)
        line = self._child.stdout.readline(MAX_ANSWER_BYTES)
        if not line.endswith(b"\n"):
            raise CandidateFault("candidate gave no complete answer")
        return decode(json.loads(line), lambda target: RemoteValue(self, target))


def _reference(value: Any) -> int:
    if type(value) is not RemoteValue:
        raise TypeError("only plain values and candidate objects can be sent")
    return value._target


def workspace_candidate(relative: str, label: str, *variables: str) -> Path:
    """Find the candidate inside the first workspace named by the environment."""
    names = variables or ("LIGHTYEAR_FACTORY_WORKSPACE",)
    workspace = Path(next((os.environ[name] for name in names if os.environ.get(name)), "")).resolve()
    path = workspace / relative
    if not workspace.is_dir() or workspace not in path.resolve().parents or not path.is_file():
        raise RuntimeError(f"{label} candidate is unavailable")
    return path


@contextlib.contextmanager
def isolated_candidate(path: Path, *, seconds: float = LIMIT_SECONDS) -> Iterator[RemoteValue]:
    """Start the candidate in its own process and always stop it afterwards."""
    source = path.read_text(encoding="utf-8")
    child = subprocess.Popen(
        [sys.executable, "-I", "-S", "-B", str(HOST)],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        cwd=os.path.abspath(os.sep),
        env={name: os.environ[name] for name in HOST_ENVIRONMENT if name in os.environ},
    )
    timer = threading.Timer(seconds, child.kill)
    timer.daemon = True
    timer.start()
    try:
        link = _Link(child)
        link.send({"name": path.stem, "file": path.name, "source": source})
        yield RemoteValue(link, 0)
    finally:
        timer.cancel()
        child.kill()
        child.wait()
        for pipe in (child.stdin, child.stdout):
            with contextlib.suppress(OSError):
                pipe.close()
