"""One externally admitted settlement comparison. No credentials, model or release route."""
from copy import deepcopy
from hashlib import sha256
import os
import platform
from importlib.metadata import version
from pathlib import Path
import re
import time
import uuid

from lightyear_common.settlement import canonical, check, digest, label, state
from lightyear_common.settlement_proof import separate
from .portable import build
from .settlement import qualify, replay, verify
from .settlement_io import read_bounded, strict_json


def fingerprint(data):
    return sha256(data).hexdigest()


def order(bindings, judge_key, observer_key):
    """Prepare for independent review BEFORE admission. Never infer approval from this digest."""
    separate(judge_key, observer_key)
    check(set(bindings) == {"scope", "source", "configuration", "candidate", "challenge",
                            "legacy_binary", "legacy_decoder", "replacement_decoder"})
    check(label(bindings["scope"]) and re.fullmatch("[0-9a-f]{40}", bindings["source"])
          and bindings["legacy_decoder"] != bindings["replacement_decoder"]
          and all(re.fullmatch("[0-9a-f]{64}", value) for k, value in bindings.items()
                  if k not in ("scope", "source")))
    check(version("cryptography").startswith("46."))
    return dict(schema="prism-single/1", bindings=deepcopy(bindings),
                python=platform.python_version(), cryptography=version("cryptography"),
                verifier=fingerprint(build()), controls=qualify(),
                judge=fingerprint(judge_key), observer=fingerprint(observer_key))


def validate_plan(plan):
    check(set(plan) == {"initial", "steps"} and isinstance(plan["steps"], list)
          and 0 < len(plan["steps"]) <= 4096)
    state(plan["initial"])
    entries, cuts, ids = set(), set(), set()
    for i, step in enumerate(plan["steps"]):
        check(set(step) == {"id", "entry", "amount", "cut"} and label(step["id"])
              and type(step["amount"]) is int)
        entries.add(step["entry"])
        retry = i and plan["steps"][i-1]["cut"] != "none"
        check(retry or step["id"] not in ids)
        ids.add(step["id"])
        if step["cut"] != "none":
            check(step["cut"] not in cuts)
            cuts.add(step["cut"])
            check(i+1 < len(plan["steps"]) and plan["steps"][i+1] == dict(step, cut="none"))
    check(entries == {"online", "dispute", "sweep"} and cuts == {"before", "after"})


class MeasuredHost:
    """Trusted operator transport. Only the isolated worker sees the individual business commands.

    The controller owns restore, worker measurement, bounded waits, process cleanup and a separate
    reader. The observer owns the signing service. Neither service is supplied by the candidate.
    """

    def __init__(self, controller, observer, context, executable, decoder, revision):
        self.control, self.observer, self.context = controller, observer, context
        self.executable, self.decoder, self.revision = executable, decoder, revision
        self.configuration = context["configuration"]
        self.worker = None

    def _start(self):
        self.worker = self.control.start()
        w = self.worker
        check(w.executable == self.executable and w.decoder == self.decoder
              and w.configuration == self.configuration and w.store == self.store
              and label(w.process) and label(w.writer) and w.process not in self.seen)
        self.seen.add(w.process)

    def restore(self, initial):
        self.started = int(time.time())
        self.run = uuid.uuid4().hex
        self.rows, self.events, self.seen = [], [], set()
        self.cut_image = None
        self.plan = dict(initial=deepcopy(initial), steps=[])
        self.store = self.control.restore(deepcopy(initial))
        check(label(self.store))
        self._start()

    def execute(self, command):
        w = self.worker
        self.plan["steps"].append(deepcopy(command))
        # The unacknowledged command has no reply. Never tell the program the cut schedule.
        check(w.stage({k: command[k] for k in ("entry", "amount", "id")}) == "staged")
        check(self.control.barrier(w, "staged") is True)
        committed = command["cut"] != "before"
        if committed:
            check(w.commit() == "committed")
            check(self.control.barrier(w, "committed") is True)
        ack = command["cut"] == "none"
        if ack:
            reply = w.reply()
        else:
            check(w.terminate_and_wait() is True)
            self.worker = None
            reply = None
        self.events.append(dict(process=w.process, writer=w.writer, restart=None,
                                commit=committed, ack=ack))
        self.result = dict(commit=committed, ack=ack, reply=deepcopy(reply))
        return self.result

    def restart(self):
        check(self.worker is None)
        # A restart must not repair or conceal the result of the interrupted transaction.
        store, reader, image = self.control.readback()
        check(store == self.store and label(reader) and reader != self.events[-1]["writer"])
        state(image)
        self.cut_image = digest(image)
        self._start()
        self.events[-1]["restart"] = self.worker.process

    def readback(self):
        store, reader, image = self.control.readback()
        check(store == self.store and label(reader) and reader != self.worker.writer)
        state(image)
        if self.cut_image is not None:
            check(self.cut_image == digest(image))
            self.cut_image = None
        if not self.events:
            check(digest(image) == digest(self.plan["initial"]))
        else:
            event = self.events[-1]
            check(label(reader) and reader != event["writer"])
            event.update(reader=reader, readback=digest(image))
            self.rows.append(dict(self.result, input=self.plan["steps"][-1],
                                  before=self.before, state=deepcopy(image)))
        self.before = deepcopy(image)
        return image

    def attestation(self):
        return self.observer.sign(dict(schema="settlement-witness/1", context=self.context,
            executable=self.executable, decoder=self.decoder, snapshot=digest(self.plan["initial"]),
            plan=digest(self.plan), rows=digest(self.rows), registration=None, started=self.started,
            completed=int(time.time()), run=self.run, store=self.store, events=self.events))


def _write(directory, name, data):
    check(len(data) <= 8 << 20)
    with (directory / name).open("xb") as stream:
        stream.write(data)
        stream.flush()
        os.fsync(stream.fileno())


def run_once(root, approved_order, order_pin, plan, legacy, replacement, judge, observer):
    """Caller supplies authorized controllers, distinct external signers and a protected run root.

    An exclusive directory reserves the attempt. A missing completion marker requires manual
    reconciliation. Never retry, publish, invoke Tower or treat successful replay as acceptance.
    """
    frozen, plan = deepcopy(approved_order), deepcopy(plan)
    b = frozen["bindings"]
    check(digest(frozen) == order_pin and legacy is not replacement)
    check(digest(order(b, judge.public_key, observer.public_key)) == order_pin)
    validate_plan(plan)
    check(digest(plan) == b["challenge"])
    binary = build()
    check(fingerprint(binary) == frozen["verifier"])
    root = Path(root)
    check(root.is_dir() and root.resolve(strict=True) == root.absolute())
    folder = root / order_pin
    folder.mkdir(mode=0o700)
    _write(folder, "order.json", canonical(frozen))
    _write(folder, "prism.pyz", binary)
    context = {k: b[k] for k in ("scope", "source", "configuration")}
    old = MeasuredHost(legacy, observer, context, b["legacy_binary"], b["legacy_decoder"], b["source"])
    new = MeasuredHost(replacement, observer, context, b["candidate"], b["replacement_decoder"], b["candidate"])
    try:
        bundle = verify(b, plan, old, new, judge, observer.public_key)
    finally:
        try:
            legacy.close()
        finally:
            replacement.close()
    check(digest(frozen) == order_pin)
    _write(folder, "bundle.json", canonical(bundle))
    retained = strict_json(read_bounded(folder / "bundle.json"))
    result = replay(retained, b, judge.public_key, observer.public_key)
    check(result["controls"] == frozen["controls"] and digest(result) == bundle["receipt"]["content_sha256"])
    summary = dict(schema="prism-single-result/1", order=order_pin, verifier=frozen["verifier"],
                   receipt=digest(result), verdict=result["verdict"], steps=result["steps"],
                   differences=len(result["differences"]), release_authorized=False)
    _write(folder, "complete.json", canonical(summary))
    return summary


def record_effort(root, order_pin, tasks):
    """Write one private operator log. Presence counts are never an audit conclusion."""
    check(re.fullmatch("[a-f0-9]{64}", order_pin) and type(tasks) is list and len(tasks) <= 4096)
    directory = Path(root) / order_pin
    check(directory.is_dir() and directory.resolve(strict=True) == directory.absolute())
    totals = {}
    for task in tasks:
        check(set(task) == {"stage", "seconds"} and type(task["seconds"]) is int
              and 0 <= task["seconds"] <= 86400
              and task["stage"] in {"preparation", "custody", "comparison", "replay", "recovery"})
        stage = totals.setdefault(task["stage"], dict(seconds=0, steps=0))
        stage["seconds"] += task["seconds"]
        stage["steps"] += 1
    missing = []
    for name in ("order.json", "prism.pyz", "bundle.json", "complete.json"):
        try:
            raw = read_bounded(directory / name)
        except FileNotFoundError:
            missing.append(name)
            continue
        if name == "order.json":
            check(fingerprint(raw) == order_pin)
        if name == "bundle.json":
            bundle = strict_json(raw)
            if not bundle.get("receipt"):
                missing.append("receipt")
            for side in ("legacy", "replacement"):
                if not bundle["record"]["proofs"].get(side):
                    missing.append(side + " witness")
    log = dict(schema="prism-effort/1", order=order_pin, manual_steps=len(tasks), stages=totals,
               operator_seconds=sum(task["seconds"] for task in tasks), missing=missing,
               release_authorized=False)
    _write(directory, "effort.json", canonical(log))
    return log
