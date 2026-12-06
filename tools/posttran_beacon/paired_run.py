"""One-touch flow. Installation supplies separately qualified, narrowly scoped services."""
from datetime import datetime
from threading import Event
from pathlib import Path

from lightyear_control_tower import posttran_beacon_authority as tower
from .audit import audit
from .operator_sign import sign_once as operator_sign
from .evidence import timestamp
from .history import publisher, signed_statement
from .mandate import mandate, tower_freeze
from .pulse_client import derive
from .round_lock import derive_round_lock
from .run_record import RunRecord
from .scheduler import dispatch
from .schema import PLAN_V3, canonical, decode, digest, require
from .score import aggregate


def checked_plan(raw):
    plan, _ = mandate(raw)
    require(plan["schema"] == PLAN_V3, "dynamic-mandate")
    require(digest(Path(__file__).with_name("result-policy.json").read_bytes()) ==
            plan["pins"]["result_policy"], "result-policy")
    return plan


def verified_projection(install, raw):
    return tower.project_freeze(raw, install.original_terminal_journal())


def score(install, raw):
    plan = checked_plan(raw)
    install.verify_scoring_installation(raw)
    args = install.audit_inputs("score", digest(raw))
    require(args.phase == "score" and args.plan_sha256 == digest(raw)
            and args.policy_sha256 == plan["pins"]["venue_policy"], "score-audit-input")
    frozen = verified_projection(install, raw)
    # Do not trust a projection or an R supplied by the caller.
    report = audit(args, verify_tower_freeze=lambda original, _: verified_projection(install, original))
    files = report["files"]
    lock_bytes = (args.evidence / "ROUND-LOCK.json").read_bytes()
    require(files["ROUND-LOCK.json"]["sha256"] == digest(lock_bytes)
            and files["PAIR-FREEZE.json"]["sha256"] == digest(frozen), "score-public-join")
    lock = decode(lock_bytes)
    round_id = files["ROUND-LOCK.json"]["round"]
    require(round_id == lock["reveal_round"], "score-round")
    # The retained mirror pulse may arrive late. The qualified binary calls PR 2 Derive.
    pulse = install.wait_exact_pulse(plan["chain"], round_id)
    seed = derive(install.immutable_quicknet_binary, install.quicknet_binary_sha256,
                  plan["chain"], digest(raw), round_id, pulse)
    rows, evidence = aggregate(tower_freeze(frozen, raw), seed,
                               install.capture_ordinary, install.capture_pinned_jar, install.retain_case_evidence)
    return canonical({"schema":"posttran-beacon-aggregate/1", "funding":plan["funding"],
                      "pair":plan["pair"], "commitment":digest(raw), "freeze":digest(frozen),
                      "round_lock":digest(lock_bytes), "round":round_id, "pulse":digest(canonical(pulse)),
                      "arms":rows, "evidence":evidence,
                      "ots":{k:files[k]["ots"] for k in ("COMMITMENT.json","PAIR-FREEZE.json")}})


def publish_terminal(install, record, h, data):
    def publish():
        observed = install.post_result_and_verify(data)
        require(type(observed) is bytes and observed == data, "result-readback")
        return observed
    record.once("terminal-publication", h, publish)


def sign_and_go(install, raw):
    plan = checked_plan(raw)
    h = digest(raw)
    install.verify_reviewed_installation(raw)  # all five roles, client, mode, rates, broker and signer
    record = RunRecord(install.effect_database, plan["pair"], h)
    install.display_full_mandate(raw)
    def sign_once():
        envelope = operator_sign(install, raw)
        key = publisher(install.spki, install.publisher_sha256)
        require(signed_statement(envelope, key) == (PLAN_V3, raw), "signature")
        return envelope
    envelope = record.once("sign", h, sign_once)
    record.once("commit-publication", h, lambda: install.post_commitment_and_proofs(raw, envelope))
    # The owner that signed and posted the commitment is the only process entering
    # this block. A failed second start cannot publish a competing fault.
    try:
        result = finish_pair(install, record, raw, envelope, plan)
    except (Exception, KeyboardInterrupt):
        fault = canonical({"schema":"posttran-beacon-terminal-fault/1", "funding":plan["funding"],
                           "pair":plan["pair"], "commitment":h, "status":"VOID_UNSCORED"})
        # Validate mandate and public venue independently; refuse if publication is uncertain.
        install.verify_fault_publication_authority(raw, envelope, fault)
        publish_terminal(install, record, h, fault)
        raise
    publish_terminal(install, record, h, result)
    return result


def finish_pair(install, record, raw, envelope, plan):
    h = digest(raw)
    install.await_admission_window(plan["launch_not_before"], plan["launch_before"])
    proof = decode(record.once("tower-issue", h,
                   lambda: canonical(tower.issue(install.service, install, envelope))))
    install.refresh_independent_trust_and_backfill()
    reserved = decode(record.once("reserve-both", digest(canonical(proof)),
                      lambda: canonical(tower.reserve(install.service, install, envelope, proof))))
    def run_pair():
        stop = Event()
        with install.isolated_owners(reserved, plan, stop) as owners:
            dispatch(plan["dispatch"], owners, stop)
        install.verify_and_record_original_closures(reserved)
        install.refresh_independent_trust_and_backfill()
        return verified_projection(install, raw)
    frozen = record.once("pair-execution", digest(canonical(reserved)), run_pair)
    frozen_h = digest(frozen)
    require(verified_projection(install, raw) == frozen, "freeze-projection")
    query = record.once("freeze-tsq", frozen_h, lambda: install.new_nonce_query(frozen))
    reply = record.once("freeze-tsa-dispatch", digest(query), lambda: install.timestamp_once(query))
    when = timestamp(frozen, query, reply, install.tsa_ca, install.tsa_policy, plan["freeze_before"],
                     max_accuracy_seconds=1)
    lock, deadline, r = derive_round_lock(plan, frozen, query, reply, datetime.fromisoformat(when))
    def post_selector():
        install.require_before_cutoff_and_no_early_round(deadline, plan["chain"], r)
        return install.post_atomic_freeze_lock_and_archive(frozen, lock, query, reply, deadline)
    record.once("freeze-and-lock", digest(lock), post_selector)
    result = record.once("reveal-score", digest(lock), lambda: score(install, raw))
    return result
