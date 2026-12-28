"""Bounded transaction protocol for an operator-launched, isolated process.

The operator owns the sandbox, artifact measurements and the database reader. This module
never resolves executable names, starts a command line or sends a schedule to a program.
"""
import os
from queue import Empty, Queue
import secrets
import signal
import subprocess
from threading import Thread
import time

from lightyear_common.settlement import canonical, check, label
from lightyear_judge.settlement_io import strict_json


def _interrupt(child, timeout):
    """Require an OS-confirmed forced exit, never a generic nonzero result."""
    if os.name == "nt":
        import _winapi
        marker = 0x40000000 | secrets.randbits(30)
        _winapi.TerminateProcess(int(child._handle), marker)
        return child.wait(timeout=timeout) == marker
    if os.name != "posix":
        return False
    # Freeze the direct child before the cut so a racing self-exit cannot count.
    os.kill(child.pid, signal.SIGSTOP)
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        pid, status = os.waitpid(child.pid, os.WUNTRACED | os.WNOHANG)
        if pid:
            if not os.WIFSTOPPED(status):
                child.returncode = os.waitstatus_to_exitcode(status)
                return False
            check(os.WSTOPSIG(status) == signal.SIGSTOP)
            os.kill(pid, signal.SIGKILL)
            return child.wait(timeout=timeout) == -signal.SIGKILL
        time.sleep(0.002)
    return False


class ProcessWorker:
    """One process, one outstanding request. On any transport fault the session is spent."""

    def __init__(self, child, *, executable, decoder, configuration, store, process, writer,
                 timeout=15):
        self.child = child
        self.executable, self.decoder = executable, decoder
        self.configuration, self.store = configuration, store
        self.process, self.writer = process, writer
        self.timeout = timeout
        self.phase = "new"
        try:
            check(0 < timeout <= 60 and label(process) and label(writer))
            check(self._exchange({"op": "open"}) == "ready")
            self.phase = "ready"
        except BaseException:
            self.terminate_and_wait()
            raise

    def _exchange(self, request):
        result = Queue(maxsize=1)
        ticket = secrets.token_hex(16)

        def exchange():
            try:
                data = canonical(dict(request, ticket=ticket)) + b"\n"
                check(len(data) <= 65536 and self.child.stdin.write(data) == len(data))
                self.child.stdin.flush()
                raw = self.child.stdout.readline(65537)
                check(len(raw) <= 65536 and raw.endswith(b"\n"))
                frame = strict_json(raw)
                check(isinstance(frame, dict) and set(frame) == {"op", "ticket", "value"}
                      and frame["op"] == request["op"] and frame["ticket"] == ticket)
                result.put((True, frame["value"]))
            except (OSError, ValueError, TypeError, RecursionError, OverflowError, AttributeError):
                result.put((False, None))

        task = Thread(target=exchange, daemon=True)
        task.start()
        try:
            ok, response = result.get(timeout=self.timeout)
            check(ok and self.child.poll() is None)
            return response
        except (Empty, ValueError) as exc:
            # End the process first so blocked pipe operations can finish.
            self.terminate_and_wait()
            task.join(timeout=self.timeout)
            if isinstance(exc, Empty):
                raise TimeoutError("Missing transaction barrier") from None
            raise

    def _transition(self, old, new, **request):
        check(self.phase == old)
        self.phase = "spent"
        value = self._exchange(request)
        self.phase = new
        return value

    def stage(self, command):
        return self._transition("ready", "staged", op="stage", command=command)

    def commit(self):
        return self._transition("staged", "committed", op="commit")

    def reply(self):
        return self._transition("committed", "ready", op="reply")

    def terminate_and_wait(self):
        if self.phase == "closed":
            return False
        cut = self.phase in ("staged", "committed")
        self.phase = "spent"
        child = self.child
        forced = False
        try:
            if cut and child.poll() is None:
                forced = _interrupt(child, self.timeout)
        except (OSError, AttributeError, ImportError, ValueError, subprocess.TimeoutExpired):
            forced = False
        if child.poll() is None:
            child.kill()
        child.wait(timeout=60)
        self.phase = "closed"
        child.stdin.close()
        # After exit even a partial extra frame means the cut was not silent.
        eof = Queue(maxsize=1)

        def drain():
            with child.stdout as pipe:
                eof.put(pipe.read(1) == b"")

        task = Thread(target=drain, daemon=True)
        task.start()
        task.join(timeout=self.timeout)
        return forced and not task.is_alive() and not eof.empty() and eof.get_nowait()
