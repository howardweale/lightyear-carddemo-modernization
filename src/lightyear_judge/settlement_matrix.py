"""Compare independent suppliers using existing settlement receipts. No release authority."""
from collections import defaultdict
from copy import deepcopy
from hashlib import sha256
import sqlite3
from uuid import uuid4

from lightyear_common.settlement import capture, check, digest, label, state, validate
from lightyear_common.settlement_proof import separate, signed, witness
from .settlement import compare, replay, verify
from .settlement_scenarios import ERRORS, _hex, bindings, calibrate, checked


def _shape(matrix, contract):
    check(isinstance(matrix, list) and len(matrix) == len(contract["builders"])
          and all(isinstance(row, list) and len(row) == len(contract["cases"]) for row in matrix))


class _StableStore:
    """For an isolated fixture only. Never replace the independent observer with these reads."""
    def __init__(self, host, plan):
        self._host = host
        self._plan = plan
        self.prefix = []
        self._pending = None
        self.revision = host.revision
        self.configuration = host.configuration

    def _call(self, action, *args):
        try:
            return action(*args)
        except (sqlite3.Error, OverflowError) as exc:
            raise OSError("Storage adapter unavailable") from exc

    def restore(self, image):
        self._last = digest(image)
        self._call(self._host.restore, image)

    def _read(self):
        token, image = self._call(self._host.measured_read)
        check(token == self._marker)
        value = deepcopy(image)
        state(value)
        repeated, later = self._call(self._host.measured_read)
        check(repeated == token and digest(value) == digest(later))
        return value

    def readback(self):
        # Only in an isolated test store. The reader gets no expected token.
        self._marker = uuid4().hex
        self._call(self._host.mark_snapshot, self._marker)
        value = self._read()
        if self._last is not None:
            check(digest(value) == self._last)
        if self._pending is not None:
            row = dict(self._pending, state=deepcopy(value))
            short = dict(self._plan, steps=self._plan["steps"][:len(self.prefix) + 1])
            _tail(row, short["steps"][-1], self._before)
            self.prefix.append(row)  # Keep the observation even if the transition fails.
            validate(short, self.prefix)
            self._pending = None
        self._before = deepcopy(value)
        self._last = digest(value)
        return value

    def execute(self, command):
        check(digest(self._read()) == self._last)
        self._last = None
        original = deepcopy(command)
        result = self._call(self._host.execute, command)
        check(type(result) is dict and set(result) == {"ack", "commit", "reply"})
        self._pending = dict(deepcopy(result), input=original, before=self._before)
        return result

    def restart(self):
        self._call(self._host.restart)

    def attestation(self):
        check(digest(self._read()) == self._last)
        return self._call(self._host.attestation)


def observe_reference(contract, contract_pin, legacy_host, witness_key):
    """Measure the legacy program alone. Keep a separate pin before admitting suppliers."""
    profile = checked(contract, contract_pin)
    calibrate()
    samples = []
    for i, case in enumerate(profile["cases"]):
        old = _StableStore(legacy_host(i), case["plan"])
        check(old.revision == profile["common"]["source"]
              and old.configuration == profile["common"]["configuration"])
        rows = capture(deepcopy(case["plan"]), old)
        samples.append(dict(rows=rows, proof=deepcopy(old.attestation())))
    reference = dict(schema="settlement-reference/1", contract_sha256=contract_pin, samples=samples)
    _reference(profile, reference, digest(reference), witness_key)
    return reference


def _independent_reads(proof):
    events = proof["events"]
    check({e["reader"] for e in events}.isdisjoint(e["writer"] for e in events))
    active, retired = events[0]["process"], set()
    for event in events:
        check(event["process"] == active)
        if event["restart"] is not None:
            retired.add(active)
            active = event["restart"]
            check(active not in retired)


def _reference(profile, reference, pin, witness_key):
    check(set(reference) == {"schema", "contract_sha256", "samples"}
          and reference["schema"] == "settlement-reference/1"
          and reference["contract_sha256"] == digest(profile) and digest(reference) == pin)
    samples = reference["samples"]
    check(isinstance(samples, list) and len(samples) == len(profile["cases"]))
    shared = profile["common"]
    context = {k: shared[k] for k in ("scope", "source", "configuration")}
    identities, controls, fees, completed = set(), {}, [], 0
    for case, sample in zip(profile["cases"], samples):
        check(set(sample) == {"rows", "proof"})
        rows, plan = sample["rows"], case["plan"]
        validate(plan, rows)
        manifest = witness(sample["proof"], witness_key, context, shared["legacy_binary"], plan, rows)
        check(manifest["decoder"] == shared["legacy_decoder"])
        _independent_reads(manifest)
        completed = max(completed, manifest["completed"])
        for key in ("run", "store"):
            identity = (key, manifest[key])
            check(identity not in identities)
            identities.add(identity)
        name = case["name"]
        if "." in name:
            check(_recovery(controls[name.split(".")[0]], rows))
        else:
            check(_effect(rows))
            controls[name] = rows
            if name in {"payment-first", "minus-cent", "plus-cent"}:
                fees.append(rows[-1]["state"]["fee"])
    check(len(set(fees)) > 1)
    return identities, completed


def collect(contract, contract_pin, adapters, judge, witness_key, *, reference, reference_pin):
    """Use fresh legacy and candidate hosts per case. Retain the inventory independently."""
    profile = checked(contract, contract_pin)
    calibrate()
    separate(judge.public_key, witness_key)
    _reference(profile, reference, reference_pin, witness_key)
    evidence, receipts, partials = [], [], []
    for b in range(len(profile["builders"])):
        row, pins, extra = [], [], []
        for i, case in enumerate(profile["cases"]):
            failure = None
            try:
                old, new = adapters(b, i)
                failure = "host-mismatch"
                check(old is not new)
                legacy, candidate = _StableStore(old, case["plan"]), _StableStore(new, case["plan"])
                check(legacy.revision == profile["common"]["source"]
                      and candidate.revision == profile["builders"][b]["candidate"]
                      and legacy.configuration == candidate.configuration == profile["common"]["configuration"])
            except (OSError, RuntimeError, sqlite3.Error, *ERRORS):
                row.append(None)
                pins.append(None)
                extra.append(failure)
                continue
            # A judge or signing failure aborts collection.
            bundle = verify(bindings(profile, b, i), deepcopy(case["plan"]), legacy, candidate, judge, witness_key)
            pin = bundle["receipt"]["content_sha256"]
            pins.append(pin)
            if bundle["record"]["replacement"] is None and candidate.prefix:
                # Keep private, unverified observations outside the signed receipt.
                row.append(dict(bundle=bundle, prefix=candidate.prefix))
                extra.append(digest([b, i, pin, candidate.prefix]))
            else:
                row.append(bundle)
                extra.append(None)
        evidence.append(row)
        receipts.append(pins)
        partials.append(extra)
    inventory = dict(schema="settlement-inventory/1", contract_sha256=contract_pin,
                     reference_sha256=reference_pin, partials=partials,
                     judge_sha256=sha256(judge.public_key).hexdigest(),
                     observer_sha256=sha256(witness_key).hexdigest(), receipts=receipts)
    return evidence, inventory


def _locations(plan, result):
    for step, section, *names in result["differences"]:
        command = plan["steps"][step]
        phase = command["cut"]
        previous = plan["steps"][step-1] if step else None
        if previous and previous["cut"] != "none" and dict(previous, cut="none") == command:
            phase = "retry"
        yield dict(step=step + 1, entry=command["entry"], phase=phase,
                   field=".".join([section, *names]))


def preview(plan, legacy, replacement):
    """Unsigned development diagnostic. No raw values and no acceptance semantics."""
    calibrate()
    result = compare(plan, legacy, replacement)
    return dict(mode="diagnostic", verdict=result["verdict"], steps=result["steps"],
                differences=list(_locations(plan, result)), release_authority=False)


def _tail(row, command, before):
    """Check shape and continuity. Only full transition validation can earn credit."""
    check(set(row) == {"input", "before", "state", "commit", "ack", "reply"}
          and digest(row["input"]) == digest(command) and digest(row["before"]) == digest(before)
          and type(row["commit"]) is type(row["ack"]) is bool)
    state(row["state"])
    reply = row["reply"]
    check(reply is None or (set(reply) == {"status", "writer", "fee", "sent"}
          and label(reply["writer"]) and label(reply["status"])
          and type(reply["sent"]) is type(reply["fee"]) is int))


def _warnings(cell, plan, original, rows):
    """Compare usable observations without conferring any signed step credit."""
    n = len(rows)
    check(isinstance(rows, list) and 0 < n <= len(original))
    short = dict(plan, steps=plan["steps"][:n])
    partial = compare(short, original[:n], rows)
    if partial["steps"] == n:
        warnings = list(_locations(short, partial))
    else:
        last, expected = rows[-1], original[n-1]
        _tail(last, short["steps"][-1], rows[-2]["state"] if n > 1 else plan["initial"])
        warnings = []
        if n > 1:
            prior = dict(plan, steps=short["steps"][:-1])
            earlier = compare(prior, original[:n-1], rows[:-1])
            check(earlier["steps"] == n-1)
            warnings.extend(_locations(prior, earlier))
        rollback = not last["commit"] and last["state"] != last["before"]
        cell["gaps"].append("rollback-changed-state" if rollback else "invalid-transition")
        changes = []
        for key in ("commit", "ack", "reply", "before", "state"):
            old, new = expected[key], last[key]
            if isinstance(old, dict) and isinstance(new, dict):
                for field in sorted(old):
                    if old[field] != new[field] or (rollback and key == "state" and new[field] != last["before"][field]):
                        changes.append([n-1, key, field])
            elif old != new:
                changes.append([n-1, key])
        warnings.extend(_locations(short, {"differences": changes}))
    cell.update(diagnostic_steps=n, unverified_differences=warnings)


def _cell(profile, b, i, bundle, pin, judge_key, witness_key, partial_pin, original):
    case = profile["cases"][i]
    plan = case["plan"]
    result = dict(case=case["name"], expected_steps=len(plan["steps"]), receipt_verdict=None,
                  checked_steps=0, verdict="indeterminate", differences=[], gaps=[],
                  reference_differences=[], diagnostic_steps=0, unverified_differences=[])
    if bundle is None or pin is None:
        gap = "host-mismatch" if partial_pin == "host-mismatch" else "missing-capture"
        if bundle is not None:
            gap = "missing-receipt-pin"
        result["gaps"].append("lost-bundle" if pin is not None else gap)
        return result, None
    record = None
    try:
        inner = bundle.get("bundle", bundle)
        body = replay(inner, bindings(profile, b, i), judge_key, witness_key)
        check(digest(body) == pin)
        record = inner["record"]
        result.update(checked_steps=body["steps"], verdict=body["verdict"], receipt_verdict=body["verdict"],
                      differences=list(_locations(plan, body)))
        if partial_pin is not None:
            check(set(bundle) == {"bundle", "prefix"} and body["verdict"] == "indeterminate"
                  and record["replacement"] is None and digest([b, i, pin, bundle["prefix"]]) == partial_pin)
            _warnings(result, plan, original, bundle["prefix"])
        else:
            check(inner is bundle)
            if body["verdict"] == "indeterminate" and record["replacement"] is not None:
                _warnings(result, plan, original, record["replacement"])
        if body["verdict"] == "indeterminate":
            result["gaps"].append("incomplete-observation")
    except ERRORS:
        result["gaps"].append("unverified-evidence")
    return result, record


def _effect(rows):
    """A matching refusal on every step would exercise none of the intended writes."""
    field = {"online": "balance", "dispute": "frozen", "sweep": "paid"}
    for row in rows:
        entry = row["input"]["entry"]
        before, after = row["before"], row["state"]
        if (not row["commit"] or before[field[entry]] == after[field[entry]]
                or (entry == "sweep" and after["checkpoint"] <= before["checkpoint"])):
            return False
    return True


def _recovery(clean, rows):
    """Check the legacy control against the uninterrupted journey, independent of suppliers."""
    i = next(n for n, r in enumerate(rows) if r["input"]["cut"] != "none")
    interrupted, retry = rows[i:i+2]
    after = interrupted["input"]["cut"] == "after"
    reference = clean[i]
    return (rows[:i] == clean[:i] and rows[i+2:] == clean[i+1:]
            and interrupted["state"] == reference["state" if after else "before"]
            and retry["state"] == reference["state"] and retry["commit"]
            and (after or retry["reply"] == reference["reply"]))


def _context_checks(results, records, reference, reserved, completed, profile, witness_key):
    """Index each authenticated side, even when its partner failed."""
    identities = defaultdict(list)
    samples = reference["samples"]
    legacy = {}
    common = profile["common"]
    context = {k: common[k] for k in ("scope", "source", "configuration")}
    for (b, i), record in records.items():
        cell, plan = results[b][i], profile["cases"][i]["plan"]
        bound = bindings(profile, b, i)
        for side, artifact in (("legacy", "legacy_binary"), ("replacement", "candidate")):
            try:
                envelope = record["proofs"][side]
                # Authenticated identities can disqualify reuse even when events or rows fail.
                claims = signed(envelope, witness_key, set(envelope) - {"signature", "content_sha256"})
                for key in ("run", "store"):
                    if label(claims.get(key)):
                        identities[key, claims[key]].append(cell)
                proof = witness(envelope, witness_key, context, bound[artifact], plan, record[side])
            except ERRORS:
                check(cell["receipt_verdict"] == "indeterminate")
                continue
            if proof["started"] <= completed:
                cell["gaps"].append("before-reference")
            try:
                validate(plan, record[side])
                _independent_reads(proof)
                check(proof["decoder"] == bound[side + "_decoder"])
                if side == "legacy" and proof["started"] > completed:
                    legacy[b, i] = record[side]
            except ERRORS:
                cell["gaps"].append("unverified-evidence")
        rows = record["legacy"] if cell["checked_steps"] else legacy.get((b, i))
        if rows is None:
            continue
        if digest(rows) != digest(samples[i]["rows"]):
            legacy.pop((b, i), None)
            cell["gaps"].append("legacy-disagreement")
            if cell["checked_steps"]:
                fixed = compare(plan, samples[i]["rows"], record["replacement"])
                cell["reference_differences"] = list(_locations(plan, fixed))
        control = cell["case"].split(".")[0]
        if "." in cell["case"]:
            original = next(j for j, c in enumerate(results[b]) if c["case"] == control)
            if not _recovery(samples[original]["rows"], rows):
                cell["gaps"].append("unconfirmed-recovery")
        elif not _effect(rows):
            cell["gaps"].append("unexercised-write")
    for (key, value), group in identities.items():
        if len(group) > 1 or (key, value) in reserved:
            for cell in group:
                cell["gaps"].append("reused-" + key)
    for b, row in enumerate(results):
        indices = [i for i, c in enumerate(row) if c["case"] in
                   ("payment-first", "minus-cent", "plus-cent")]
        fees = {legacy[b, i][-1]["state"]["fee"] for i in indices if (b, i) in legacy
                and not {"reused-run", "reused-store"}.intersection(row[i]["gaps"])}
        if len(fees) < 2:
            for i in indices:
                row[i]["gaps"].append("fee-boundary-unobserved")


def _summary(index, cells, builder, lost):
    for cell in cells:
        cell["gaps"] = list(dict.fromkeys(cell["gaps"])) or (["isolation-unconfirmed"] if lost else [])
        if cell["gaps"]:
            cell["verdict"] = "indeterminate"
    gaps = sum(bool(c["gaps"]) for c in cells)
    matches = sum(c["verdict"] == "equivalent" for c in cells)
    different = sum(c["verdict"] == "divergent" for c in cells)
    check(matches + different + gaps == len(cells) > 0)
    differences = sum(len(c["differences"]) for c in cells)
    fixed = sum(len(c["reference_differences"]) for c in cells)
    partial = sum(bool(c["unverified_differences"]) for c in cells)
    return dict(builder=index + 1, candidate_sha256=builder["candidate"],
                expected_cases=len(cells), cases_with_gaps=gaps,
                matched_cases=matches, divergent_cases=different,
                incomplete_with_unverified_differences=partial,
                reference_differences=fixed, observed_differences=bool(differences or fixed), incomplete=bool(gaps),
                expected_steps=sum(c["expected_steps"] for c in cells),
                checked_steps=sum(c["checked_steps"] for c in cells),
                differences=differences, cases=cells,
                verdict="indeterminate" if gaps else "divergent" if differences else "equivalent")


def audit(contract, contract_pin, inventory, inventory_pin, evidence, judge_key, witness_key,
          *, reference, reference_pin):
    """Recompute from private records and independent trust inputs. No supplied summaries."""
    check(set(inventory) == {"schema", "contract_sha256", "reference_sha256",
                             "judge_sha256", "observer_sha256", "receipts", "partials"}
          and inventory["schema"] == "settlement-inventory/1" and digest(inventory) == inventory_pin
          and inventory["judge_sha256"] == sha256(judge_key).hexdigest()
          and inventory["observer_sha256"] == sha256(witness_key).hexdigest())
    check(inventory["contract_sha256"] == contract_pin and inventory["reference_sha256"] == reference_pin)
    profile = checked(contract, contract_pin)
    for grid in (inventory["receipts"], inventory["partials"], evidence):
        _shape(grid, profile)
    for pins, extras in zip(inventory["receipts"], inventory["partials"]):
        for pin, extra in zip(pins, extras):
            check((pin is None and extra in (None, "host-mismatch"))
                  or (_hex(pin) and (extra is None or _hex(extra))))
    separate(judge_key, witness_key)
    controls = calibrate()
    reserved, completed = _reference(profile, reference, reference_pin, witness_key)
    records, results, lost = {}, [], False
    for b, bundles in enumerate(evidence):
        row = []
        for i, bundle in enumerate(bundles):
            cell, record = _cell(profile, b, i, bundle, inventory["receipts"][b][i],
                                 judge_key, witness_key, inventory["partials"][b][i],
                                 reference["samples"][i]["rows"])
            row.append(cell)
            if record is not None:
                records[b, i] = record
            elif bundle is not None or inventory["receipts"][b][i] is not None:
                lost = True
        results.append(row)
    _context_checks(results, records, reference, reserved, completed, profile, witness_key)
    summaries = [_summary(b, row, profile["builders"][b], lost) for b, row in enumerate(results)]
    return dict(schema="settlement-diagnostic/1", profile=profile["schema"],
                scope_limits=dict(non_authoritative=True, capture_scope="synthetic-serial",
                                  excluded=["external-transfers", "concurrency", "native-hosts", "release"]),
                legacy_sha256=profile["common"]["legacy_binary"], configuration_sha256=profile["common"]["configuration"],
                controls=controls, inventory_sha256=inventory_pin, reference_sha256=reference_pin,
                contract_sha256=contract_pin, release_authority=False, builders=summaries)
