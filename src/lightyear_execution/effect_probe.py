"""Operator-side recovery diagnostic for one request with one external effect.

Only trusted controllers are in-process. The sender never receives the planned
cut, expected state or receiver credentials. No signing or admission authority.
"""
from copy import deepcopy
import re
import sqlite3
import subprocess

from lightyear_common.settlement import canonical, check, digest, label
from .settlement_process import ProcessWorker

CUTS = ("control", "before_commit", "after_commit", "after_delivery")
SIDES = ("legacy", "target")


def _object(value):
    check(type(value) is dict and 0 < len(value) <= 64
          and all(label(k) and type(v) in (str, int, bool) for k, v in value.items())
          and len(canonical(value)) <= 8192)
    return value


def _effect(value):
    check(type(value) is dict and set(value) == {"id", "data"} and label(value["id"]))
    _object(value["data"])
    return value


def _pin(value):
    check(type(value) is str and re.fullmatch("[a-f0-9]{64}", value))
    return value


def _plan(plan):
    check(type(plan) is dict and set(plan) == {
        "command", "effect", "opening", "posted", "first", "repeat", "builds"})
    _object(plan["command"])
    _effect(plan["effect"])
    check(plan["command"]["id"] == plan["effect"]["id"])
    for key in ("opening", "posted", "first", "repeat"):
        _pin(plan[key])
    check(plan["opening"] != plan["posted"])
    builds = plan["builds"]
    check(type(builds) is dict and set(builds) == set(SIDES))
    for build in builds.values():
        check(type(build) is dict and set(build) == {"binary", "decoder", "configuration"})
        for value in build.values():
            _pin(value)
    check(builds["legacy"]["binary"] != builds["target"]["binary"])


class _Trial:
    def __init__(self, plan, side, cut, control, used, record):
        self.plan, self.build, self.cut = plan, plan["builds"][side], cut
        self.control, self.used, self.record = control, used, record
        self.sender, self.receiver = control.stores()
        self._reserve(self.sender, self.receiver)
        self.sent = []

    def _reserve(self, *names):
        for name in names:
            check(label(name) and name not in self.used)
            self.used.add(name)

    def _observe(self, point, posted, delivered):
        """Two fresh reads, including all attempts and actual durable applications."""
        store, reader, image = self.control.local_read()
        check(store == self.sender)
        self._reserve(reader)
        _pin(image)
        differences = self.record["differences"]
        if image != self.plan["posted" if posted else "opening"]:
            differences.append([point, "sender"])
        store, reader, attempts, applied = self.control.remote_read()
        check(store == self.receiver)
        self._reserve(reader)
        for events in (attempts, applied):
            check(type(events) is list and len(events) <= 64)
            for event in events:
                _effect(event)
        self.record["observations"].append(dict(point=point, attempts=len(attempts),
                                                applications=len(applied)))
        if canonical(attempts) != canonical(self.sent):
            differences.append([point, "delivery_log"])
        expected = self.plan["effect"]
        if any(canonical(event) != canonical(expected) for event in attempts):
            differences.append([point, "delivery_payload"])
        if canonical(applied) != canonical([expected] if delivered else []):
            differences.append([point, "receiver"])

    def _step(self, restart):
        worker = self.control.start()
        try:
            check(type(worker) is ProcessWorker and worker.phase == "ready"
                  and worker.store == self.sender and worker.executable == self.build["binary"]
                  and worker.decoder == self.build["decoder"]
                  and worker.configuration == self.build["configuration"])
            self._reserve(worker.process, worker.writer)
            committed = restart and self.cut != "before_commit"
            delivered = restart and self.cut in ("control", "after_delivery")
            self._observe("reopened" if restart else "opened", committed, delivered)
            check(worker.stage(deepcopy(self.plan["command"])) == "staged")
            check(self.control.transaction_open() is True)
            cut = None if restart else self.cut
            if cut != "before_commit":
                batch = worker.commit()
                check(self.control.transaction_open() is False)
                check(type(batch) is list and len(batch) <= 8)
                for event in batch:
                    _effect(event)
                # Inspect the outbox even when delivery is deliberately interrupted.
                expected = [self.plan["effect"]]
                if canonical(batch) != canonical(expected) and not (delivered and not batch):
                    self.record["differences"].append(["retry" if restart else "first", "outbox"])
                if cut != "after_commit":
                    for event in batch:
                        self.sent.append(deepcopy(event))
                        self.control.deliver(deepcopy(event))
            if cut and cut != "control":
                check(worker.terminate_and_wait() is True)
                self.record["forced"] = True
            else:
                reply = _object(worker.reply())
                if digest(reply) != self.plan["repeat" if committed else "first"]:
                    self.record["differences"].append(["retry" if restart else "first", "reply"])
                check(self.control.finish(worker) is True)
                check(worker.child.poll() == 0 and worker.phase == "ready")
        finally:
            worker.terminate_and_wait()

    def measure(self):
        self._observe("baseline", False, False)
        self._step(False)
        self._observe("interruption" if self.cut != "control" else "normal",
                      self.cut != "before_commit", self.cut in ("control", "after_delivery"))
        self._step(True)
        self._observe("recovered", True, True)


def probe(plan, plan_sha256, provision):
    """Compare both sides to one frozen contract in eight disposable environments.

    provision(side) returns a trusted context manager. Only this operator code
    sees the schedule. A missing read cannot override a difference already seen.
    """
    plan = deepcopy(plan)
    _plan(plan)
    check(digest(plan) == _pin(plan_sha256))
    rows, used = [], set()
    report = dict(status="indeterminate", plan=plan_sha256, planned=len(SIDES)*len(CUTS), cases=rows)
    for side in SIDES:
        for cut in CUTS:
            row = dict(side=side, cut=cut, forced=False, complete=False,
                       observations=[], differences=[])
            rows.append(row)
            try:
                finished = False
                with provision(side) as control:
                    _Trial(plan, side, cut, control, used, row).measure()
                    finished = True
                check(finished)
                row["complete"] = True
            except (OSError, ValueError, TypeError, KeyError, AttributeError, OverflowError,
                    RecursionError, RuntimeError, sqlite3.Error, subprocess.SubprocessError):
                # Abort the campaign on a bad boundary or uncertain cleanup.
                return report
    differences = any(row["differences"] for row in rows)
    report["status"] = "different" if differences else "matched"
    return report
