"""Bounded transaction protocol for an operator-launched, isolated process.

The operator owns the sandbox, artifact measurements and the database reader. This module
never resolves executable names, starts a command line or sends a schedule to a program.
"""
from queue import Empty, Queue
from threading import Thread

from lightyear_common.settlement import canonical, check, label
from lightyear_judge.settlement_io import strict_json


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

        def exchange():
            try:
                data = canonical(request) + b"\n"
                check(len(data) <= 65536 and self.child.stdin.write(data) == len(data))
                self.child.stdin.flush()
                raw = self.child.stdout.readline(65537)
                check(len(raw) <= 65536 and raw.endswith(b"\n"))
                result.put((True, strict_json(raw)))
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
        self.phase = "spent"
        alive = self.child.poll() is None
        if alive:
            self.child.kill()
        status = self.child.wait(timeout=60)
        self.phase = "closed"
        self.child.stdin.close()
        self.child.stdout.close()
        return alive and status != 0
