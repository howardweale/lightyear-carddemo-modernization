"""Kill a disposable coordinator process after Tower commit and before acknowledgement."""
import multiprocessing
from types import SimpleNamespace
from tools.posttran_beacon.schema import require
from tools.syn1_beacon import freeze
from tools.syn1_beacon.coordinator import Coordinator


def _child(pipe, database, raw, bindings, wrapper, review, store, envelope):
    def rpc(name, *args):
        pipe.send((name, args))
        return pipe.recv()
    ctx = freeze.Context(raw, bindings, wrapper, store.__getitem__, deployment_review=review)
    proxy = SimpleNamespace(ctx=ctx, issue=lambda env:rpc("issue", env),
                            reserve=lambda env, issue:rpc("reserve", env, issue))
    Coordinator(database, proxy, envelope, lambda:rpc("journal")).admit()
    raise RuntimeError("expected-parent-termination")


def lose_ack(fx, ledger, stop, journal):
    spawn = multiprocessing.get_context("spawn")
    parent, child = spawn.Pipe()
    proc = spawn.Process(target=_child, args=(child, ledger, fx.raw, fx.install.bindings,
                         fx.lock_raw, fx.install.review_pin, fx.f.store, fx.env))
    proc.start()
    child.close()
    try:
        while parent.poll(30):
            name, args = parent.recv()
            if name == "journal":
                parent.send(journal())
                continue
            require(name == stop, "unexpected-dispatch")
            sha = getattr(fx.adapter, name)(*args)
            proc.terminate()
            proc.join(10)
            require(proc.exitcode not in (None, 0), "crash-not-observed")
            return {"lost_ack":name, "committed_event":sha, "process_exit":proc.exitcode}
        raise TimeoutError("coordinator-rpc")
    finally:
        parent.close()
        if proc.is_alive():
            proc.kill()
        proc.join(10)
        proc.close()
