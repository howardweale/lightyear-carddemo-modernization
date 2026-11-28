"""Public synthetic bytes; exercise admission through the fixed route, stopping before cipher open."""
import copy
from datetime import datetime, timedelta, timezone
from pathlib import Path
import unittest
from unittest.mock import Mock, patch

from tools import intcalc_stage2_memory_route as route
from test_intcalc_native_candidate_runtime import archive, image_data
from test_stage2_admission import approval

b = route.b1
raw = b.ctl.canonical
sha = b.ctl.sha
digest = b.ctl.digest


def receipt(profile, commit, tree):
    reference = b.admission.key.QUALIFICATION
    return dict(schema="ha-public-host-qualification/1", status="CRITERION_MET", operation_id="2"*64,
                source_commit=commit, source_tree=tree, profile_sha256=profile, custody_sha256="c"*64,
                postflight_custody_sha256="d"*64, report_sha256="e"*64, inventory_sha256="f"*64,
                comparison_criterion_met=True, cases=16, probes=9, all_probes_match=False, cleanup=True,
                public_only=True, host_resources={}, local_image_id="sha256:"+"a"*64, image_digest_bound=False,
                private_use_authorized=False, limits=["public fixture"], package_library_sha256=b.admission.PACKAGE,
                public_suite_sha256=reference["public_suite_sha256"],
                qualification_source_commit=reference["qualification_commit"],
                qualification_source_tree=reference["qualification_tree"],
                reviewed_qualification_sha256=reference["qualification_sha256"])


class DualHostTests(unittest.TestCase):
    def setUp(self):
        now = datetime.now(timezone.utc)
        self.row, self.e = approval(now)
        row, e = self.row, self.e
        del e["host_qualification"]
        self.host = Mock()
        self.host.p = dict(source_commit=row["source_commit"], source_tree=row["source_tree"], private_root="/synthetic")
        self.host.commands.out.return_value = (row["source_commit"]+"\n").encode()
        profile = b.h1.sha(b.h1.canonical(self.host.p))
        row.update(schema=b.V2, host_profile_sha256=profile)
        origin = {key: "a"*64 for key in b.rx.writer.BINDINGS}
        origin.update(source_commit="1"*40, source_tree="2"*40)
        e["h2_origin_host"] = raw(receipt(origin["profile_sha256"], origin["source_commit"], origin["source_tree"]))
        e["verifier_host"] = raw(receipt(profile, row["source_commit"], row["source_tree"]))
        origin["host_qualification_sha256"] = sha(e["h2_origin_host"])
        row["h2_origin_bindings"] = origin
        e["source_manifest"] = raw(dict(generator_sha256=origin["generator_sha256"]))
        self.complete = dict(schema="heldout-private-completion/1", bindings=copy.deepcopy(origin), count=64,
                             ciphertext=dict(bytes=128, sha256="a"*64), postflight_sha256="e"*64, cleanup=True)
        projection = row["receiver"]
        projection.update(count=64, completion_sha256=sha(raw(self.complete)+b"\n"),
                          bindings_sha256=b.rx.writer.checked_binding(origin), age_sha256=origin["encryptor_sha256"],
                          input_sha256=origin["input_commitment_sha256"], source_manifest_sha256=sha(e["source_manifest"]))
        paid = row["paid_source"] = dict(source_commit="3"*40, source_tree="4"*40, modules_sha256="5"*64,
                                         operation_id="6"*64)
        loc = dict(repository=b.admission.REPOSITORY, tag="public-set", release_id=9, asset_id=10)
        asset = raw(dict(schema="heldout-public-commitment/1", commitment_sha256=projection["completion_sha256"]))+b"\n"
        published = (now-timedelta(days=1)).isoformat()
        issued = (now-timedelta(hours=1)).isoformat()
        observation = row["publication_observation"] = dict(loc, published_at=published, asset_created_at=published,
                                                             asset_updated_at=published, draft=False, public=True,
                                                             asset_sha256=sha(asset))
        pre = dict(schema="heldout-pre-run-commitment/1", committed_at=published,
                   commitment_sha256=projection["completion_sha256"], publication_receipt_sha256=digest(observation))
        binding = dict(mode="STAGED_PUBLIC", implementation_sha256=paid["modules_sha256"], approval_timestamp=issued,
                       public_answer_key_sha256=b.native.KEY_HASH, runtime_profile_sha256="a"*64, worker_source_sha256="b"*64,
                       pre_run_commitment=pre, heldout_commitment_sha256=digest(pre))
        self.intent = raw(dict(schema="graph-off-admission-intent/1", source_commit=paid["source_commit"],
                               source_tree=paid["source_tree"], modules_sha256=paid["modules_sha256"],
                               binding_intent_sha256=digest(binding), host_qualification_sha256=sha(e["h2_origin_host"]),
                               key_release_sha256=b.admission.key.RELEASE_BINDING_SHA256, publication=loc,
                               proofs={k:"a"*64 for k in b.admission.PROOFS}, rates=b.admission.RATES,
                               holds_microdollars=b.ctl.HOLDS))
        e["stage1_approval"] = raw(dict(schema="staged-paid-run-approval/1", operator="Howard", mode="STAGED_PUBLIC",
                                       graph_mode="off", operation_id=paid["operation_id"], approved_at=issued,
                                       latest_start=now.isoformat(), intent_sha256=sha(self.intent),
                                       window_seconds=b.ctl.WINDOW, model=b.ctl.MODEL,
                                       cap_microdollars=b.ctl.CEILING, count_billing_assumption_accepted=True))
        binding["authority_sha256"] = sha(e["stage1_approval"])
        e["binding"] = raw(binding)
        jar = e["jar"] = archive()
        artifact = sha(b"public synthetic source")
        e["build"] = raw(dict(operation="compile", public_only=True, result=dict(artifact_sha256=artifact,jar_sha256=sha(jar))))
        e["public_eval"] = raw(dict(match=16, different=0))
        e["closure"] = raw(dict(schema="staged-model-closure/1", binding_sha256=digest(binding),
                                model_ports_closed=True, further_model_calls_allowed=False))+b"\n"
        e["provider_closed"] = raw(dict(schema="public-provider-closed/1", key_process_reaped=True,
                                        further_sends_possible=False, memory_erasure_claimed=False))+b"\n"
        selected = dict(match=16, different=0, artifact_sha256=artifact, build_receipt_sha256=sha(e["build"]),
                        public_receipt_sha256=sha(e["public_eval"]))
        descriptor = dict(schema="retained-selected-jar/1", binding_sha256=digest(binding), source_sha256=artifact,
                          jar_sha256=sha(jar), jar_bytes=len(jar), retained_leaf=b.staged.LEAF, readback_sha256=sha(jar),
                          closure_record_sha256=sha(e["closure"]), build_receipt_sha256=sha(e["build"]),
                          public_receipt_sha256=sha(e["public_eval"]), **{k:binding[k] for k in
                          ("runtime_profile_sha256", "worker_source_sha256", "heldout_commitment_sha256")})
        e["result"] = raw(dict(schema="staged-public-result/1", mode="STAGED_PUBLIC", status="PUBLIC_COMPLETE_HIDDEN_PENDING",
                               qualified=False, hidden_execution_authorized=False, binding_sha256=digest(binding),
                               public_answer_key_sha256=b.native.KEY_HASH, pre_run_commitment_sha256=digest(pre),
                               closure_record_sha256=sha(e["closure"]), selected=selected, retained_jar=descriptor,
                               hidden=dict(status="PENDING", reason="separate-human-verifier", selected_jar_sha256=sha(jar))))+b"\n"
        projection.update(jar_sha256=sha(jar), stage1_sha256=sha(e["result"]))
        image, e["image_manifest"], e["image_config"], e["licences"] = image_data()
        image["host_profile_sha256"] = profile
        e["image_binding"] = raw(image)
        e["runtime_policy"] = raw(route.route_spec())
        e["native_qualification"] = raw(dict(schema="native-candidate-public-check/1", runtime_binding_sha256=digest(image),
            host_profile_sha256=profile, answer_key_manifest_sha256=b.native.KEY_HASH, public_cases_matched=16,
            public_cases_with_parity=16, adversarial_probes_passed=3, private_execution_authorized=False,
            fixtures_sha256="a"*64, arm64_observations_sha256="b"*64, limits=list(b.native.LIMITS)))
        e["route_qualification"] = raw(dict(schema="stage2-memory-route-public-check/1", route_sha256=sha(e["runtime_policy"]),
            native_qualification_sha256=sha(e["native_qualification"]), host_profile_sha256=profile,
            image_binding_sha256=digest(image), answer_key_sha256=b.native.KEY_HASH, fixture_catalog_sha256="a"*64,
            arm64_parity_sha256="b"*64, public_matches=16, public_parity=16, probes=3, private_execution_authorized=False,
            source_commit=row["source_commit"], source_tree=row["source_tree"]))
        self.custody = dict(schema="ha-separate-account-custody-return/1", status="OBSERVED",
            observed_at_with_offset=now.isoformat(), private_profile_commitment_sha256=profile,
            reviewed_source_commit=row["source_commit"], reviewed_source_tree=row["source_tree"],
            raw_private_evidence_retained_by="Howard", raw_private_values_included=False, docker_users_group_state="ABSENT",
            engine_kind="PRIVATE_DISTRO_ENGINE", public_host_qualification="PASSED", qualification_receipt_sha256=sha(e["verifier_host"]),
            checks=dict.fromkeys(b.h1.PRE+b.h1.POST,True), administrators_including_howard_trusted=True,
            no_swap_required=False,no_hibernation_required=False,crash_dump_controls_required=False,execution_authorized=False)

        # Replace host I/O only. Approval, joins, evaluator preflight, receiver and broker are real.
        self.enterContext(patch.object(b.h1,"profile"))
        self.enterContext(patch.object(b.h1,"source_identity",return_value=(row["source_commit"],row["source_tree"])))
        self.enterContext(patch.object(b,"replay_parent",return_value=Path("/synthetic-claims")))
        self.enterContext(patch.object(b.h1,"private_directory",side_effect=lambda path:Path(path)))
        self.enterContext(patch.object(b.h1,"private_control_file"))
        self.read = self.enterContext(patch.object(b.h1,"read",side_effect=lambda *a:raw(self.complete)+b"\n"))
        self.cipher = self.enterContext(patch.object(b.custody.CustodyBroker,"open_cipher",side_effect=ValueError("synthetic stop")))
        self.guards = set()
        self.stores = self.enterContext(patch.object(b.durable,"DurablePorts",side_effect=self.exclusive))

    def exclusive(self, parent, key, end):
        if key in self.guards:
            raise FileExistsError("already consumed")
        self.guards.add(key)
        store=Mock()
        store.record.side_effect=lambda name,row:sha(raw(row)+b"\n")
        return store

    def invoke(self):
        self.e["custody"] = raw(dict(self.custody,operation_id=self.row["operation_id"]))
        self.row["pins"] = {k:sha(v) for k,v in self.e.items()}
        issued = raw(self.row)
        with self.assertRaises(b.Refused):
            route.evaluate_private(issued,sha(issued),self.e,self.host,None,paid_intent=self.intent)

    def refused_before_claim(self):
        self.invoke()
        self.stores.assert_not_called()
        self.read.assert_not_called()
        self.cipher.assert_not_called()

    def test_exact_pair_and_intent_reach_cipher_boundary_after_both_legacy_guards(self):
        self.invoke()
        self.assertEqual(self.guards,{b.replay_key(self.e["binding"]),digest(dict(schema="stage2-once-per-commitment/1",
                             commitment=self.row["receiver"]["completion_sha256"]))})
        self.read.assert_called_once()
        self.cipher.assert_called_once()

    def test_swapped_receipts(self):
        self.e["h2_origin_host"],self.e["verifier_host"]=self.e["verifier_host"],self.e["h2_origin_host"]
        self.refused_before_claim()

    def test_v1_still_requires_current_host_in_sealed_completion(self):
        self.row["schema"] = b.V1
        for key in ("paid_source", "publication_observation", "h2_origin_bindings"):
            del self.row[key]
        self.e["host_qualification"] = self.e.pop("verifier_host")
        del self.e["h2_origin_host"]
        self.intent = None
        self.invoke()
        self.assertEqual(len(self.guards), 2)
        self.read.assert_called_once()
        self.cipher.assert_not_called()

    def test_historical_generator_or_policy_substitution(self):
        for key in ("generator_sha256", "policy_sha256", "encryptor_sha256"):
            with self.subTest(key=key), patch.dict(self.row["h2_origin_bindings"], {key: "1"*64}):
                self.refused_before_claim()
        changed = raw(dict(generator_sha256="1"*64))
        self.e["source_manifest"] = changed
        self.row["receiver"]["source_manifest_sha256"] = sha(changed)
        self.refused_before_claim()

    def test_origin_receipt_on_current_custody(self):
        self.custody["qualification_receipt_sha256"]=sha(self.e["h2_origin_host"])
        self.refused_before_claim()

    def test_stale_verifier_profile(self):
        self.row["host_profile_sha256"]="1"*64
        self.refused_before_claim()

    def test_wrong_source_in_current_receipt(self):
        self.e["verifier_host"]=raw(dict(b.staged.strict(self.e["verifier_host"]),source_tree="8"*40))
        self.custody["qualification_receipt_sha256"]=sha(self.e["verifier_host"])
        self.refused_before_claim()

    def test_wrong_historical_source_even_with_consistent_projection(self):
        self.row["h2_origin_bindings"]["source_tree"]="7"*40
        self.row["receiver"]["bindings_sha256"]=digest(self.row["h2_origin_bindings"])
        self.refused_before_claim()

    def test_issued_intent_or_paid_identity_substitution(self):
        for key in self.row["paid_source"]:
            with self.subTest(field=key),patch.dict(self.row["paid_source"],{key:"0"*len(self.row["paid_source"][key])}):
                self.refused_before_claim()
        self.intent += b"\n"
        self.refused_before_claim()

    def test_publication_change_or_wrong_order(self):
        for key,value in (("release_id",99),("asset_sha256","0"*64),("asset_updated_at",self.row["expires_at"])):
            with self.subTest(field=key),patch.dict(self.row["publication_observation"],{key:value}):
                self.refused_before_claim()
        self.row["receiver"]["completion_sha256"]="0"*64
        self.refused_before_claim()

    def test_substituted_jar_image_policy_or_route_receipt(self):
        for key in ("jar","image_config","runtime_policy","public_eval"):
            with self.subTest(field=key),patch.dict(self.e,{key:self.e[key]+b" "}):
                self.refused_before_claim()
        changed=dict(b.staged.strict(self.e["route_qualification"]),source_commit="0"*40)
        self.e["route_qualification"]=raw(changed)
        self.refused_before_claim()

    def test_cross_version_extra_missing_and_duplicate_fields(self):
        self.e["host_qualification"]=self.e.pop("h2_origin_host")
        self.refused_before_claim()
        self.e["h2_origin_host"]=self.e["host_qualification"]
        self.refused_before_claim()
        del self.e["host_qualification"]
        issued=raw(self.row)
        self.assertRaises(ValueError,b.approve,b'{"schema":"x",'+issued[1:],sha(b'{"schema":"x",'+issued[1:]),self.e,datetime.now(timezone.utc))
        for schema in (b.V1, "private-stage2-approval/3"):
            with patch.dict(self.row,schema=schema):
                self.refused_before_claim()

    def test_sealed_content_mismatch_is_consumed_before_cipher_and_cannot_be_retried(self):
        self.complete["bindings"]["host_qualification_sha256"]=sha(self.e["verifier_host"])
        self.invoke()
        self.assertEqual(len(self.guards),2)
        self.read.assert_called_once()
        self.cipher.assert_not_called()
        self.row["receiver"]["operation_id"]=self.row["operation_id"]="9"*64
        self.invoke()
        self.read.assert_called_once()
        self.cipher.assert_not_called()

    def test_each_preexisting_v1_guard_stops_new_stage2_id(self):
        paid=b.replay_key(self.e["binding"])
        commitment=digest(dict(schema="stage2-once-per-commitment/1",commitment=self.row["receiver"]["completion_sha256"]))
        for old in (paid,commitment):
            with self.subTest(guard=old):
                self.guards={old}
                self.row["receiver"]["operation_id"]=self.row["operation_id"]=sha(old.encode())
                self.invoke()
                self.read.assert_not_called()
                self.cipher.assert_not_called()
