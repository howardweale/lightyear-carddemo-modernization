"""Linux public CI entry point. The standalone verifier is check.py."""
import json
import multiprocessing as mp
import os
import signal
import sys
import time

from reference.stores import CUTS, JOBS, LANES, digest
from endpoint import (delivery, initialize, invoice_for, lookup_supported, recovery_lookup,
                      session as endpoint_session)
from pg_control import accept_result, advance, fence, reserve_batch, session, state_of, worker_role


def write_json(path, obj):
    with path.open("x", encoding="ascii") as handle:
        json.dump(obj, handle, sort_keys=True, separators=(",", ":"))
        handle.write("\n")
        handle.flush()
        os.fsync(handle.fileno())


def scheduler(pipe, root, crash):
    db = session("a_scheduler")
    try:
        while True:
            command = pipe.recv()
            if command == "park":
                db.close()
                pipe.send(("parked", os.getpid()))
                continue
            if command != "next":
                break
            if db.closed:
                db = session("a_scheduler")
            batch = reserve_batch(db)
            if crash:
                pipe.send(("reserved-before-dispatch", batch))
                pipe.recv()  # Supervisor kills this process while delivery is still blocked.
                raise RuntimeError("scheduler barrier released")
            pipe.send(batch)
    finally:
        db.close()


def worker(pipe, root):
    ctl = None
    remote = None
    try:
        while True:
            task = pipe.recv()
            if task is None:
                break
            if task == "park":
                if ctl is not None:
                    ctl.close()
                    remote.close()
                    ctl = remote = None
                pipe.send(("parked", os.getpid()))
                continue
            j, gen, cut = task
            role = worker_role(j)
            if ctl is None or ctl.info.user != role:
                if ctl is not None:
                    ctl.close()
                ctl = session(role)
                if remote is not None:
                    remote.close()
                remote = endpoint_session(f"b_t{j//500}")
            current, state, sid = state_of(ctl, j)
            if current != gen:
                raise ValueError("stale assignment")

            def barrier(phase):
                if cut == phase:
                    pipe.send(("barrier", j, gen, phase))
                    pipe.recv()
                    raise RuntimeError("worker barrier released")

            if state == "reserved":
                barrier("reserved")
                state = advance(ctl, j, gen, "reserved", "intent")
                barrier("intent")
                first_send = True
            else:
                first_send = False
            if state == "intent":
                if not first_send and not lookup_supported(remote, j):
                    state = advance(ctl, j, gen, "intent", "quarantine")
                else:
                    if first_send or recovery_lookup(remote, j, sid) is None:
                        delivery(remote, j, sid, "add-2-3=5")
                    barrier("effect")
                    if invoice_for(remote, sid) != (sid, j, 60):
                        raise ValueError("unacknowledged effect")
                    state = advance(ctl, j, gen, "intent", "ack")
            if state == "ack":
                barrier("ack")
                state = advance(ctl, j, gen, "ack", "settled", invoice_for(remote, sid))
            if state == "settled":
                barrier("settled")
                state = accept_result(ctl, j, gen, sid, digest(f"fixture-result/{sid}/5"))
            pipe.send(("finished", j, gen, state))
    finally:
        if ctl is not None:
            ctl.close()
        if remote is not None:
            remote.close()


class Child:
    def __init__(self, target, *args):
        ctx = mp.get_context("spawn")
        self.pipe, other = ctx.Pipe()
        self.proc = ctx.Process(target=target, args=(other, *args))
        try:
            self.proc.start()
        finally:
            other.close()

    def read(self, deadline):
        if not self.pipe.poll(min(120, max(0, deadline - time.monotonic()))):
            raise TimeoutError("child did not reply")
        return self.pipe.recv()

    def kill(self):
        if not self.proc.is_alive():
            raise RuntimeError("kill target already exited")
        self.proc.kill()
        self.proc.join(10)
        if self.proc.exitcode != -signal.SIGKILL:
            raise RuntimeError("kill not observed")
        return self.proc.exitcode

    def stop(self):
        if self.proc.is_alive():
            self.proc.kill()
        self.proc.join(10)
        self.pipe.close()
        if self.proc.is_alive():
            raise RuntimeError("child did not exit")

    def finish(self, message):
        self.pipe.send(message)
        self.proc.join(30)
        if self.proc.exitcode != 0:
            raise RuntimeError("unclean child exit")


def expect(actual, expected):
    if actual != expected:
        raise ValueError(f"observed {actual!r}; required {expected!r}")


def exercise(root, seed, negative, monitor):
    if sys.platform != "linux":
        raise ValueError("Linux SIGKILL required")
    root.mkdir(mode=0o700)  # Fresh directory only; preserve partial and completed runs.
    initialize(root, seed)
    ordered = sorted(range(JOBS), key=lambda j: digest(f"order/{seed}/{j}"))
    schedule = {ordered[w * LANES + i]: cut for w, cut in enumerate(CUTS)
                for i in range(10)}
    expect((ordered[2 * LANES], schedule[327]), (327, "effect"))
    unknown = ordered[2 * LANES] if negative else None
    write_json(root / "schedule.json", {"seed": seed, "cuts": schedule, "unknown": unknown})
    ctl = session("a_scheduler")
    remote = endpoint_session("b_coordinator")
    if unknown is not None:
        remote.execute("INSERT INTO unavailable VALUES(%s)", (unknown,))
    children = []
    started = time.monotonic()
    deadline = started + 1200

    def start(target, *args):
        child = Child(target, *args)
        children.append(child)
        return child

    try:
        dispatch = start(scheduler, root, True)
        dispatch.pipe.send("next")
        label, first = dispatch.read(deadline)
        expect(label, "reserved-before-dispatch")
        expect(first, [(j, 1) for j in ordered[:LANES]])
        expect(ctl.execute("SELECT count(*) FROM money").fetchone()[0], LANES)
        scheduler_kill = dispatch.kill()
        dispatch = start(scheduler, root, False)
        pool = [start(worker, root) for _ in range(LANES)]
        kills = []
        drain_start = None
        for offset in range(0, JOBS, LANES):
            dispatch.pipe.send("next")
            batch = dispatch.read(deadline)
            expect(batch, [(j, 1) for j in ordered[offset:offset + LANES]])
            isolated = batch[0][0] == 327
            if isolated:
                parked = [dispatch, *pool]
                for child in parked:
                    child.pipe.send("park")
                for child in parked:
                    expect(child.read(deadline), ("parked", child.proc.pid))
                monitor.paused([child.proc.pid for child in parked])
            for child, (j, gen) in zip(pool, batch[:1] if isolated else batch):
                child.pipe.send((j, gen, schedule.get(j)))
            for i, (j, gen) in enumerate(batch):
                child = pool[i]
                cut = schedule.get(j)
                if cut:
                    expect(child.read(deadline), ("barrier", j, gen, cut))
                    _, state, sid = state_of(ctl, j)
                    expect(state, "intent" if cut == "effect" else cut)
                    effect = invoice_for(remote, sid)
                    expect(effect, (sid, j, 60) if cut in ("effect", "ack", "settled") else None)
                    if j == 327:
                        monitor.cut(ctl, remote, sid, gen, child.proc.pid)
                        ctl.close()
                        remote.close()
                        ctl = session("a_scheduler")
                        remote = endpoint_session("b_coordinator")
                        monitor.routed(ctl, remote)
                    exitcode = child.kill()
                    fence(ctl, j, gen)
                    if cut == "effect":
                        expect(accept_result(ctl, j, gen, sid, digest(f"fixture-result/{sid}/5")),
                               "fenced")
                    replacement = start(worker, root)
                    pool[i] = replacement
                    kills.append([j, cut, gen, exitcode, child.proc.pid, replacement.proc.pid])
                    gen += 1
                    replacement.pipe.send((j, gen, None))
                    child = replacement
                    if len(kills) == len(schedule):
                        drain_start = time.monotonic()
                        deadline = min(deadline, drain_start + 600)
                expected = "quarantine" if j == unknown else "done"
                expect(child.read(deadline), ("finished", j, gen, expected))
                if j == 327:
                    monitor.reconciled(sid, expected, gen)
                    for peer, (other, version) in zip(pool[1:], batch[1:]):
                        peer.pipe.send((other, version, schedule.get(other)))

        dispatch.pipe.send("next")
        expect(dispatch.read(deadline), [])
        # Re-deliver original requests to the endpoint and invoices to the same settlement path.
        replayed = [j for j in ordered if j != unknown][:100]
        for j in replayed:
            gen, _, sid = state_of(ctl, j)
            delivery(remote, j, sid, "add-2-3=5")
            expect(advance(ctl, j, gen, "ack", "settled", invoice_for(remote, sid)),
                   "duplicate-invoice")
        elapsed = time.monotonic() - drain_start
        if elapsed > 600:
            raise TimeoutError("drain deadline")
        dispatch.finish("stop")
        for child in pool:
            child.finish(None)
        write_json(root / "observations.json", {
            "scheduler_exit": scheduler_kill, "workers": LANES, "kills": kills,
            "drain_seconds": elapsed, "elapsed_seconds": time.monotonic() - started})
    finally:
        for child in reversed(children):
            child.stop()
        remote.close()
        ctl.close()
