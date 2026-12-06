"""Sequential per-arm turns with a pair-wide stop and one shared start barrier."""
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier, Event
from time import monotonic

from .schema import require


def dispatch(mode, workers, stop):
    names = ("graph-on", "graph-off")
    require(set(workers) == set(names), "worker-pair")
    require(mode in ("concurrent", "fixed-alternation-on-off"), "dispatch")
    # Each isolated owner must check stop and deadline at admission of each count AND
    # generation. A turn returns True only after authenticated public terminal closure.
    deadline = monotonic() + 17520
    def turn(arm, slot):
        try:
            require(not stop.is_set() and monotonic() < deadline, "pair-stopped")
            terminal = workers[arm].turn(slot, deadline, stop)
            require(type(terminal) is bool, "worker-terminal")
            require(monotonic() < deadline, "arm-deadline")
            return terminal
        except BaseException:
            stop.set()
            raise
    try:
        if mode == "fixed-alternation-on-off":
            closed = set()
            for i in range(12):
                for arm in names:
                    if arm not in closed and turn(arm, i):
                        closed.add(arm)
            require(closed == set(names), "missing-terminal")
        else:
            barrier = Barrier(2, timeout=30)
            def arm_run(arm):
                barrier.wait()
                for i in range(12):
                    if turn(arm, i):
                        return
                stop.set()
                require(False, "missing-terminal")
            with ThreadPoolExecutor(max_workers=2) as pool:
                futures = [pool.submit(arm_run, arm) for arm in names]
                for f in futures:
                    f.result()
    finally:
        stop.set()
