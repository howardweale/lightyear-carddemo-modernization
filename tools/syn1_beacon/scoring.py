"""Digest-only handoff to the evaluator. No scenario generation or scoring execution."""
from datetime import datetime

from tools.posttran_beacon.evidence import timestamp
from tools.posttran_beacon.round_lock import derive_round_lock
from tools.posttran_beacon.schema import canonical, decode, digest, fields, pin, require
from .contract import QUICKNET
from .freeze import ARMS, project
from .seed import verified_seed
from .terminal import record


def _select(ctx, journal, authority, *, policy_raw, chain, round_evidence, trusted_archive_pin):
    """All archive pins must come from the independent pre-reveal venue readback."""
    frozen = project(ctx, journal, authority)
    require(digest(policy_raw) == ctx.doc["venue_policy"], "venue-policy")
    require(chain["hash"] == QUICKNET and chain["genesis"] == 1692803367 and chain["period"] == 3, "chain")
    proof = round_evidence
    archive = {k: proof[k] for k in ("archived_freeze_sha256", "archived_selector_sha256", "archive_utc")}
    require(digest(canonical(archive)) == trusted_archive_pin, "archive-readback")
    require(proof["archived_freeze_sha256"] == digest(frozen), "archived-freeze")
    when = timestamp(frozen, proof["query"], proof["response"], proof["roots"], decode(policy_raw)["tsa"],
                     ctx.doc["freeze_before"], max_accuracy_seconds=1)
    raw, cutoff, number = derive_round_lock(dict(ctx.doc, chain=chain), frozen, proof["query"],
                                             proof["response"], when)
    selector = canonical(dict(decode(raw), schema="syn1-round-lock/1"))
    require(proof["archived_selector_sha256"] == digest(selector) and
            type(proof["archive_utc"]) is int and
            datetime.fromisoformat(when).timestamp() <= proof["archive_utc"] < cutoff, "archived-selector")
    return frozen, selector, number


def reveal(ctx, journal, authority, *, policy_raw, chain, round_evidence, trusted_archive_pin,
           verifier, utc_seconds, read_pulse):
    """Online coordinator entry: audit the selector and enforce time before asking for a pulse."""
    frozen, selector, number = _select(ctx, journal, authority, policy_raw=policy_raw, chain=chain,
                                       round_evidence=round_evidence, trusted_archive_pin=trusted_archive_pin)
    require(utc_seconds() >= chain["genesis"] + (number-1)*chain["period"], "early-pulse")
    return _request(ctx, frozen, selector, number, chain, verifier, read_pulse(number))


def scoring_request(ctx, journal, authority, *, policy_raw, chain, round_evidence, trusted_archive_pin, verifier, pulse):
    frozen, selector, number = _select(ctx, journal, authority, policy_raw=policy_raw, chain=chain,
                                       round_evidence=round_evidence, trusted_archive_pin=trusted_archive_pin)
    return _request(ctx, frozen, selector, number, chain, verifier, pulse)


def _request(ctx, frozen, selector, number, chain, verifier, pulse):
    seed = verified_seed(verifier, ctx.lock["native_verifier"], chain, ctx.commitment, number, pulse)
    f = decode(frozen)
    return canonical(dict(schema="syn1-evaluator-request/1", pair=ctx.doc["pair"], freeze=digest(frozen),
                          selector=digest(selector), round=number, seed=seed.hex(),
                          evaluator=ctx.doc["evaluator"], scorer=ctx.lock["scorer"],
                          **{k: ctx.study[k] for k in ("scenario_count", "generator", "coverage_policy",
                                                       "oracle_profile", "observation_contract")},
                          translations={a: f["arms"][a]["translation"] for a in ARMS}))


def read_score(request, response, reviewed_response_sha256, read):
    """response pin supplied by evaluator independently; request reproduced by scoring_request."""
    require(digest(response) == reviewed_response_sha256, "evaluator-original")
    req, result = decode(request), decode(response)
    fields(result, ("schema", "request", "round", "scorer", "generator", "oracle_profile", "coverage_policy",
                    "observation_contract", "coverage_passed", "ordered_input_digest", "rows", "runtime",
                    "replay_evidence"))
    require(result["schema"] == "syn1-evaluator-result/1" and result["request"] == digest(request)
            and all(result[k] == req[k] for k in ("round", "scorer", "generator", "oracle_profile",
                                                  "coverage_policy", "observation_contract"))
            and type(result["round"]) is int and result["coverage_passed"] is True, "score-binding")
    pin(result["replay_evidence"])
    fields(result["runtime"], ARMS)
    for arm in ARMS:
        ref = req["translations"][arm]
        # Compare the complete runnable inventory. Repacked or rebuilt differing bytes are ineligible.
        runtime = None
        if ref is not None:
            manifest = record(read, ref)
            build = record(read, manifest["build"])
            runtime = dict(inventory=digest(canonical(manifest["entries"])), image_id=build["image_id"],
                           java_version=build["java_version"])
        require(result["runtime"][arm] == runtime, "scored-executable")
    rows = result["rows"]
    require(type(rows) is list and len(rows) == req["scenario_count"], "scenario-count")
    counts = {"both": 0, "off_only": 0, "on_only": 0, "neither": 0}
    inputs = []
    for i, row in enumerate(rows):
        fields(row, ("ordinal", "input", "reference_first", "reference_second", "off", "on"))
        require(type(row["ordinal"]) is int and row["ordinal"] == i, "scenario-order")
        for k in ("input", "reference_first", "reference_second"):
            pin(row[k])
        require(row["reference_first"] == row["reference_second"], "oracle-discrepancy")
        inputs.append(row["input"])
        match = {}
        for arm in ARMS:
            observation = row[arm]
            fields(observation, ("status", "digest"))
            if req["translations"][arm] is None:
                require(observation == {"status":"no-executable", "digest":None}, "absent-candidate")
            else:
                require(observation["status"] in ("captured", "candidate-failure"), "unscored")
                pin(observation["digest"])
            match[arm] = observation["status"] == "captured" and observation["digest"] == row["reference_first"]
        cell = ("both" if match["on"] else "off_only") if match["off"] else ("on_only" if match["on"] else "neither")
        counts[cell] += 1
    require(result["ordered_input_digest"] == digest(canonical(inputs)), "ordered-inputs")
    return canonical(dict(schema="syn1-score-readback/1", request=digest(request), result=digest(response),
                          n=len(rows), joint=counts, off=counts["both"] + counts["off_only"],
                          on=counts["both"] + counts["on_only"]))
