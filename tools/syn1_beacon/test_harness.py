"""Public dummy integration only. No evaluator inputs, subscription, provider or installed Tower."""
import sqlite3
import subprocess
import sys
import tempfile
import threading
import unittest
from datetime import datetime, timezone
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey
from lightyear_control_tower.decisions import DecisionService
from lightyear_control_tower.verification import DecisionVerificationError
from tools.posttran_beacon.schema import Refused, canonical, decode, digest
from . import contract, freeze, scoring
from .inventory import runtime_members
from .terminal import balances, operation, snapshot, terminal
from .test_protocol import fixture

T = 1700000000
H = digest(b"public fixture only")


class PublicHarnessTests(unittest.TestCase):
    def put(self, obj):
        raw = obj if type(obj) is bytes else canonical(obj)
        self.store[digest(raw)] = raw
        return digest(raw)

    def setUp(self):
        self.store = {}
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.tmp = Path(tmp.name)
        s = self.tower = DecisionService.__new__(DecisionService)
        s.database, s.scope, s.lock = self.tmp / "fixture.sqlite", "factory", threading.RLock()
        s.key = Ed25519PrivateKey.from_private_bytes(b"\x11" * 32)
        s.public_key = s.key.public_key().public_bytes(serialization.Encoding.PEM,
                                                       serialization.PublicFormat.SubjectPublicKeyInfo)
        s.key_id = digest(s.public_key)
        with s.connect() as db:
            db.execute("CREATE TABLE events(sequence INTEGER PRIMARY KEY, envelope TEXT NOT NULL)")
        doc, self.bindings = fixture(n=2)
        self.study = decode(self.bindings["evaluator_raw"])
        a = canonical(dict(schema=contract.ALLOWANCE, pair_serial=1, evaluator=doc["evaluator"],
                           accounting_policy=contract.ACCOUNTING, allowances={"off": 1, "on": 1}))
        self.bindings.update(entitlement_raw=a, approved_entitlement_sha256=digest(a))
        auth = self.put(dict(subscription=H, authentication="subscription", metered_fallback=False))
        account = self.put(dict(subscription=H, paid_extra=False, valid_until=T+1000))
        route = self.put(dict(schema="syn1-subscription-route/1", subscription_auth=True,
                              paid_overage_disabled=True, auth_readback=auth, account_readback=account,
                              valid_from=T, valid_until=T+1000))
        self.lock = dict(schema="syn1-harness-lock/1", authority="authority", writers={"off":"audit-A","on":"audit-B"},
                         tower_key=s.key_id, route=route, harness=H, recipe=H, visible_policy=H,
                         scorer=H, native_verifier=H, model_setting=H)
        doc.update(schema=contract.SUBSCRIPTION, entitlement=digest(a), pair=contract.pair_key(digest(a)),
                   execution_lock=digest(canonical(self.lock)), launch_not_before=T, launch_before=T+100,
                   freeze_before=T+900, venue_policy=self.put({"tsa":{}}))
        self.doc = doc
        self.ctx = self.context()
        self.now = T
        clock = patch("lightyear_control_tower.decisions.utcnow",
                      side_effect=lambda: datetime.fromtimestamp(self.now, timezone.utc))
        clock.start()
        self.addCleanup(clock.stop)
        writer = freeze.service_actor(self.lock["authority"])
        with s.transaction() as db:
            issue = s.append(db, freeze.ISSUE, self.ctx.issue_payload(), writer)
            self.hold = s.append(db, freeze.HOLD, self.ctx.reservation_payload(issue["content_sha256"]),
                                 writer)["content_sha256"]
        self.now = T+20

    def context(self):
        return freeze.Context(canonical(self.doc), self.bindings, canonical(self.lock), self.store.__getitem__)

    def audit(self, arm, *, usage=None, no_build=False):
        op = operation(self.doc, arm)
        identity = dict(pair=self.doc["pair"], commitment=self.ctx.commitment, arm=arm, operation=op,
                        arm_definition=self.study["arms"][arm], reservation=self.hold)
        # A harmless child supplies fixture source. It never reads host or evaluator inputs.
        child = subprocess.run([sys.executable, "-I", "-B", "-c", "print('class PublicDummy {}')"],
                               cwd=self.tmp, capture_output=True, timeout=30, check=True)
        src = self.put(child.stdout)
        login = self.put(dict(operation=op, session_evidence=H,
                              auth_readback=decode(self.store[self.lock["route"]])["auth_readback"]))
        cleanup = self.put(dict(operation=op, basis="post-cleanup-readback", account_processes_remaining=0,
                                session_files_remaining=0, private_copy_permission_checked=True,
                                cleanup_exit=0, evidence=H))
        model = self.put(dict(operation=op, configured=H, resolved=None, evidence=H))
        run = self.put(dict(operation=op, arm_definition=identity["arm_definition"], start=T+1, end=T+10,
                            minutes_ceil=1, tool_calls=0, attempts=1, exit_code=child.returncode,
                            timed_out=False, raw_run=H, tool_findings=H, model_setting=model, auth_observation=login))
        closure = self.put(dict(operation=op, run_record=run, permission_precheck=True, agent_returned=True,
                                account_cleanup_complete=True, resume_state_absent=True, copy_protected=True,
                                allowance_closed=True, cleanup_readback=cleanup))
        acct = self.put(dict(operation=op, policy=contract.ACCOUNTING, run_record=run, route=self.lock["route"],
                             balance=balances("observed"), billed_usd=None, reported_usage=usage or {}))
        with tempfile.TemporaryDirectory(dir=self.tmp) as temp:
            root = Path(temp)
            for name in ("app.jar", "lib/public.jar", "native/cyc-bdb"):
                (root / name).parent.mkdir(exist_ok=True)
                (root / name).write_bytes(name.encode())
            members = runtime_members(root, self.put)
        selection = self.put(dict(operation=op, attempt=1, lineage=H, source_archive=src))
        rows = decode(snapshot(src, H, members, self.store.__getitem__))["entries"]
        build = self.put(dict(identity=identity, source_archive=src, recipe=H, step_manifest=self.study["step_manifest"],
                              image_id=H, java_version=H, runtime_inventory=digest(canonical(rows)),
                              one_target_jar=True, prebuilt_removed=True))
        snap = None if no_build else self.put(snapshot(src, build, members, self.store.__getitem__))
        status = "visible-fail" if no_build or arm == "on" else "selected"
        visible = self.put(dict(identity=identity, harness=H, visible_policy=H, source_archive=src, snapshot=snap,
                                selection=selection, result=H, disposition=status))
        return dict(schema="syn1-harness-audit/1", identity=identity, harness=H, run_record=run, closure=closure,
                    accounting=acct, visible=visible, snapshot=snap, selection=selection, disposition=status)

    def original(self, arm, audit):
        raw = terminal(self.doc, self.study, self.lock, arm, self.hold, self.put(audit), self.store.__getitem__)
        self.put(raw)
        return raw

    def close(self, arm, raw):
        return freeze.deliver(self.ctx, self.tower, freeze.service_actor(self.lock["writers"][arm]), raw)

    def proof(self):
        with self.tower.connect() as db:
            events = self.tower.events(db)
        head = events[-1]["content_sha256"]
        return (self.tower.sign(dict(record_type="tower-journal-export/1", scope="factory",
                                     events=events, journal_head_sha256=head)),
                SimpleNamespace(head=head, public_key=self.tower.public_key, signed_only=True))

    def finish(self):
        for arm in freeze.ARMS:
            self.close(arm, self.original(arm, self.audit(arm)))
        return freeze.project(self.ctx, *self.proof())

    def test_signed_pair_and_idempotent_original_after_lost_ack(self):
        a = self.original("off", self.audit("off"))
        self.assertEqual(self.close("off", a), self.close("off", a))
        with self.assertRaisesRegex(Refused, "terminal-count"):
            freeze.project(self.ctx, *self.proof())
        self.close("on", self.original("on", self.audit("on")))
        raw = freeze.project(self.ctx, *self.proof())
        self.assertEqual(raw, freeze.project(self.ctx, *self.proof()))
        arms = decode(raw)["arms"]
        self.assertEqual(arms["on"]["disposition"], "visible-fail")
        self.assertNotEqual(arms["on"]["operation"], arms["off"]["operation"])
        journal, auth = self.proof()
        auth.head = H
        with self.assertRaisesRegex(DecisionVerificationError, "stale-journal-head"):
            freeze.project(self.ctx, journal, auth)

    def test_wrong_actor_original_conflict_duplicate_and_arm_swap(self):
        audit = self.audit("off")
        raw = self.original("off", audit)
        with self.assertRaisesRegex(Refused, "terminal-writer"):
            self.close("on", raw)
        self.close("off", raw)
        changed = dict(decode(self.store[audit["visible"]]), result=digest(b"another result"))
        with self.assertRaisesRegex(Refused, "terminal-conflict"):
            self.close("off", self.original("off", dict(audit, visible=self.put(changed))))
        with self.assertRaisesRegex(Refused, "audit-binding"):
            self.original("on", audit)
        with self.tower.transaction() as db:
            self.tower.append(db, freeze.CLOSE, dict(pair=self.doc["pair"], arm="off", original=digest(raw)),
                              freeze.service_actor("audit-A"))
        with self.assertRaisesRegex(Refused, "terminal-count"):
            freeze.project(self.ctx, *self.proof())

    def test_refuse_resumable_surviving_unknown_and_wrong_arm_definition(self):
        audit = self.audit("off")
        for field in ("account_cleanup_complete", "resume_state_absent", "allowance_closed", "copy_protected"):
            obj = dict(decode(self.store[audit["closure"]]), **{field:False})
            with self.subTest(field=field), self.assertRaisesRegex(Refused, "local-session-closure"):
                self.original("off", dict(audit, closure=self.put(obj)))
        with self.assertRaisesRegex(Refused, "audit-binding"):
            self.original("off", dict(audit, identity=dict(audit["identity"], arm_definition=H)))
        self.assertEqual(balances("uncertain")["held"], 1)
        self.assertEqual(balances("proven-never")["released"], 1)
        self.assertEqual(balances("observed")["consumed"], 1)

    def test_visible_build_failure_and_snapshot_substitution(self):
        audit = self.audit("off", no_build=True)
        self.assertIsNone(decode(self.original("off", audit))["translation"])
        audit = self.audit("off")
        v = dict(decode(self.store[audit["visible"]]), snapshot=H)
        with self.assertRaisesRegex(Refused, "visible-binding"):
            self.original("off", dict(audit, visible=self.put(v)))
        jar = decode(self.store[audit["snapshot"]])["entries"][0]["sha256"]
        for replacement in (bytearray(b"app.jar"), b"changed"):
            self.store[jar] = replacement
            with self.assertRaisesRegex(Refused, "retained-bytes"):
                self.original("off", audit)

    def test_member_alias_traversal_symlink_and_unexpected_content(self):
        sha = self.put(b"demo")
        entries = [("app.jar", "regular", sha), ("native/cyc-bdb", "regular", sha)]
        for path, kind in (("../x", "regular"), ("APP.jar", "regular"), ("lib/link.jar", "link"),
                           ("target/agent.jar", "regular"), ("lib/CON.jar", "regular")):
            with self.subTest(path=path), self.assertRaises(Refused):
                snapshot(sha, H, [*entries, (path,kind,sha)], self.store.__getitem__)

    def test_subscription_usage_unavailable_reported_zero_and_invented_dollars(self):
        op = operation(self.doc, "off")
        counter = self.put(dict(operation=op, basis="subagent-results", reported={"subagent_result_tokens":0}))
        audit = self.audit("off", usage={"subagent_result_tokens":{"value":0,"source":counter}})
        self.original("off", audit)
        acct = decode(self.store[audit["accounting"]])
        for change in ({"billed_usd":0}, {"balance":balances("uncertain")},
                       {"reported_usage":{"subagent_result_tokens":{"value":7,"source":counter}}},
                       {"reported_usage":{"total_tokens":{"value":0,"source":counter}}}):
            with self.subTest(change=change), self.assertRaises(Refused):
                self.original("off", dict(audit, accounting=self.put(dict(acct, **change))))
        self.original("on", self.audit("on"))

    def test_refuse_money_and_missing_account_evidence(self):
        old, pins = fixture()
        with self.assertRaisesRegex(Refused, "subscription-only"):
            freeze.Context(canonical(old), pins, canonical(self.lock), self.store.__getitem__)
        route = decode(self.store[self.lock["route"]])
        account = dict(decode(self.store[route["account_readback"]]), paid_extra=None)
        self.lock["route"] = self.put(dict(route, account_readback=self.put(account)))
        self.doc["execution_lock"] = digest(canonical(self.lock))
        with self.assertRaisesRegex(Refused, "subscription-evidence"):
            self.context().issue_payload()

    def test_evaluator_boundary_and_scoring_negatives(self):
        from tools.posttran_beacon.round_lock import derive_round_lock
        frozen = self.finish()
        f = decode(frozen)
        chain = dict(hash=contract.QUICKNET, genesis=1692803367, period=3)
        when = datetime.fromtimestamp(T+22, timezone.utc).isoformat()
        raw, _, number = derive_round_lock(dict(self.doc, chain=chain), frozen, b"Q", b"R", when)
        archive = dict(archived_freeze_sha256=digest(frozen), archive_utc=T+23,
                       archived_selector_sha256=digest(canonical(dict(decode(raw), schema="syn1-round-lock/1"))))
        args = dict(policy_raw=canonical({"tsa":{}}), chain=chain, trusted_archive_pin=digest(canonical(archive)),
                    round_evidence=dict(archive, query=b"Q", response=b"R", roots=b"dummy"),
                    verifier=None, pulse={"round":number})
        # Native BLS has its own historical vector. Here inject only cryptographic boundaries.
        def pulse_check(binary, sha, chain_arg, commit, locked, pulse):
            if locked != pulse["round"]:
                raise Refused("wrong-round")
            self.assertEqual((sha, commit), (H, self.ctx.commitment))
            return bytes(32)
        with patch.object(scoring, "timestamp", return_value=when), patch.object(scoring, "verified_seed", pulse_check):
            request = scoring.scoring_request(self.ctx, *self.proof(), **args)
            for bad in (dict(pulse={"round": number+1}), dict(trusted_archive_pin=H)):
                with self.assertRaises(Refused):
                    scoring.scoring_request(self.ctx, *self.proof(), **dict(args, **bad))
        req = decode(request)
        result = {k:req[k] for k in ("round","scorer","generator","oracle_profile","coverage_policy","observation_contract")}
        runtime = {}
        for arm in freeze.ARMS:
            manifest = decode(self.store[f["arms"][arm]["translation"]])
            runtime[arm] = dict(inventory=digest(canonical(manifest["entries"])), image_id=H, java_version=H)
        inputs = [digest(b"public day A"), digest(b"public day B")]
        rows = [dict(ordinal=i, input=h, reference_first=H, reference_second=H,
                     off=dict(status="captured", digest=H), on=dict(status="candidate-failure", digest=h))
                for i,h in enumerate(inputs)]
        result.update(schema="syn1-evaluator-result/1", request=digest(request), coverage_passed=True,
                      ordered_input_digest=digest(canonical(inputs)), rows=rows, runtime=runtime, replay_evidence=H)
        def check(obj):
            response = canonical(obj)
            return decode(scoring.read_score(request, response, digest(response), self.store.__getitem__))
        self.assertEqual(check(result)["joint"], dict(both=0, off_only=2, on_only=0, neither=0))
        for change in ({"rows":rows[:1]}, {"rows":list(reversed(rows))}, {"generator":"0"*64},
                       {"coverage_passed":False}, {"runtime":dict(runtime, off=None)},
                       {"ordered_input_digest":H}, {"rows":[dict(rows[0], reference_second="0"*64), rows[1]]},
                       {"rows":[dict(rows[0], on=dict(status="infra", digest=H)), rows[1]]}):
            with self.subTest(change=change), self.assertRaises(Refused):
                check(dict(result, **change))
        with self.assertRaisesRegex(Refused, "evaluator-original"):
            scoring.read_score(request, canonical(result), H, self.store.__getitem__)

    def test_uncertain_login_and_incomplete_cleanup(self):
        audit = self.audit("off")
        run = decode(self.store[audit["run_record"]])
        closure = decode(self.store[audit["closure"]])
        for bad in (dict(account_processes_remaining=1), dict(session_files_remaining=1)):
            obs = dict(decode(self.store[closure["cleanup_readback"]]), **bad)
            with self.assertRaisesRegex(Refused, "cleanup-evidence"):
                self.original("off", dict(audit, closure=self.put(dict(closure, cleanup_readback=self.put(obs)))))
        login = dict(operation=run["operation"], auth_readback=H, session_evidence=H)
        run_ref = self.put(dict(run, auth_observation=self.put(login)))
        with self.assertRaisesRegex(Refused, "session-authentication"):
            self.original("off", dict(audit, run_record=run_ref,
                                      closure=self.put(dict(closure, run_record=run_ref))))
