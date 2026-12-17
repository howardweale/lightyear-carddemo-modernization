"""CI only. Independent public observations, authenticated reference, no providers."""
import io
import json
import os
from pathlib import Path
import tarfile
import tempfile
import unittest
from unittest.mock import patch

from lightyear_factory import public_evaluator_adapter as adapter
from lightyear_factory import public_repair_answer_key as key
from lightyear_factory import public_repair_worker as native
from tools.ci import check_intcalc_public_coverage as audit
from lightyear_mainframe import intcalc_candidate_gate as gate
from lightyear_mainframe import intcalc_public_candidate_gate as public
from lightyear_mainframe import intcalc_retirement as retirement

SCOPE = ("public cases PC-01..PC-16 only; no hidden cases; not a P5 route; "
         "no run, release or qualification authority")
MANIFEST = "fb51317ab1f5bba9677e543133364b34e893babcac279519b6f743d9568f3b37"
IMAGE = "sha256:3d25d5cb6ca22137a17d2aeddc7b965027ce1e404d52c5c92a8796cece4d7b07"


class FixtureWorker:
    """Replay hand observations independently of the verifier's release bytes."""

    def __init__(self, cases, platform, image, change):
        self.cases = cases
        self.calls = []
        self.runtime_platform = platform
        self.runtime_image = image
        self.change = change

    def run_public(self, built, inputs, timestamp, processing_date, deadline, limits):
        index = len(self.calls)
        self.calls.append((built, inputs, timestamp, processing_date, deadline, limits))
        expected = self.cases[index]["expected"]
        result = dict(ACCTFILE=b"", TRANSACT=b"", cleanup=True, timed_out=False,
                      output_capped=False, receipt_sha256=key.sha(str(index).encode()),
                      artifact_sha256=built["artifact_sha256"],
                      build_receipt_sha256=built["build_receipt_sha256"])
        result.update(expected)
        if self.change:
            self.change(index, result)
        return result


class CandidateGateTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # Mandatory even outside Actions. A missing release is a setup error.
        root = key.root_path(Path(os.environ["RUNNER_TEMP"]).resolve())
        cls.archive = key.read(root, "public-reference-answer-key.zip", 21988)
        cls.hand = adapter.public_suite((public.SUITE / "SUITE.json").read_bytes(), public.SUITE)

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name).resolve()
        self.jar = b"synthetic public build, not runnable"
        self.compile_result = dict(phase="javac", exit_code=0, timed_out=False,
                                   artifact_sha256=key.sha(b"public fixture source"),
                                   jar_sha256=key.sha(self.jar), daemon_ok=True,
                                   image_match=True, tool_hash_match=True)
        self.build = dict(schema="public-worker-receipt/1", public_only=True,
                          operation="compile", cleanup_sha256="a"*64,
                          jre_sha256=IMAGE[7:], result=self.compile_result)
        self.binding = dict(schema="intcalc-public-candidate/1", attempt="attempt-1",
                            case_ids=[f"PC-{i:02d}" for i in range(1, 17)],
                            suite_sha256=adapter.PUBLIC_SUITE, manifest_sha256=MANIFEST,
                            adoption_sha256=public.ADOPTION_SHA256,
                            jar_sha256=key.sha(self.jar), runtime_platform="linux/arm64",
                            runtime_image=IMAGE, max_elapsed_seconds=300,
                            comparison_policy="exact-compared-bytes-and-exit/1",
                            build_receipt_sha256=key.sha(key.canonical(self.build)))
        self.now = 10.0
        self.number = 0

    def attempt(self, change=None, *, binding=None, digest=None, archive=None,
                jar=None, build=None, attempt=None, worker=None):
        self.number += 1
        row = dict(self.binding if binding is None else binding)
        row["attempt"] = attempt or f"attempt-{self.number}"
        self.worker = worker or FixtureWorker(self.hand, row.get("runtime_platform"),
                                              row.get("runtime_image"), change)
        raw = key.canonical(row)
        return public.evaluate(raw, key.sha(raw) if digest is None else digest,
                               archive=self.archive if archive is None else archive,
                               jar=self.jar if jar is None else jar,
                               build_receipt=key.canonical(self.build if build is None else build),
                               worker=self.worker, evidence_root=self.root, clock=lambda: self.now)

    def refused(self, label, **kwargs):
        with self.assertRaisesRegex(ValueError, "^" + label + "$"):
            self.attempt(**kwargs)
        self.assertEqual(self.worker.calls, [])

    def stopped(self, record, index, verdict):
        self.assertFalse(record["all_cases_match"])
        self.assertFalse(record["complete"])
        self.assertEqual(record["cases"][index]["verdict"], verdict)
        self.assertEqual(len(self.worker.calls), index + 1)
        self.assertEqual([r["verdict"] for r in record["cases"][index+1:]],
                         ["NOT_RUN"] * (15-index))

    def test_complete_frozen_inventory(self):
        record = self.attempt()
        self.assertEqual((record["match"], record["total"]), (16, 16))
        self.assertTrue(record["all_cases_match"] and record["complete"])
        self.assertEqual(record["scope"], SCOPE)
        self.assertEqual(record["reference"]["manifest_sha256"], MANIFEST)
        self.assertEqual(record["archive_sha256"], key.sha(self.archive))
        self.assertEqual(record["binding"], self.binding)
        self.assertEqual([r["id"] for r in record["cases"]], self.binding["case_ids"])
        self.assertEqual([r["id"] for r in record["cases"] if not r["compare_output_files"]],
                         ["PC-10", "PC-11", "PC-12"])
        folder = self.root / "attempt-1"
        self.assertEqual(json.loads((folder / "receipt.json").read_bytes()), record)
        self.assertEqual(len(self.worker.calls), 16)
        for index, case in enumerate(record["cases"]):
            self.assertEqual(case["scope"], SCOPE)
            self.assertEqual(key.sha((folder / (case["id"] + ".json")).read_bytes()),
                             case["receipt_sha256"])
            built, inputs, timestamp, date, _, limits = self.worker.calls[index]
            self.assertEqual(set(inputs), key.INPUT_NAMES)
            self.assertEqual(inputs, self.hand[index]["inputs"])
            self.assertEqual(timestamp, self.hand[index]["timestamp"])
            self.assertEqual(date, self.hand[index]["processing_date"])
            self.assertEqual(set(built), {"status", "artifact_sha256", "build_receipt_sha256",
                                          "jar_sha256", "runtime_platform", "runtime_image"})
            self.assertEqual(set(limits), {"execution_deadline", "cleanup_deadline", "output_bytes"})
            self.assertEqual(case["expected"]["exit"], 12 if 9 <= index <= 11 else 0)

        # Keep the successful synthetic baseline for the separate ledger audit.
        if os.environ.get("GITHUB_ACTIONS") == "true":
            dest = Path(os.environ["RUNNER_TEMP"]) / "intcalc-public-fixture.json"
            with dest.open("xb") as stream:
                stream.write((folder / "receipt.json").read_bytes())

    def test_only_adopted_case_set_even_with_fresh_binding_digest(self):
        ids = self.binding["case_ids"]
        # A different, well-formed set of 16 unique PC-nn IDs must fail even
        # with an authentic release, matching binding digest and correct count.
        for other in (ids[:-1] + ["PC-17"], ids[:-1], ids + ["PC-17"],
                      ids[::-1], ids[:-1] + ["PC-01"], []):
            with self.subTest(other=other):
                self.refused("adopted-cases-only", binding=dict(self.binding, case_ids=other))
        self.refused("adopted-cases-only", binding=dict(self.binding, suite_sha256="0"*64))
        self.refused("binding-schema", binding=dict(self.binding, profile_path="other"))
        self.refused("binding-schema", binding=dict(self.binding, schema="full-intcalc-c1/2"))
        self.assertEqual(list(self.root.iterdir()), [])

    def test_mutated_case_manifest_refused(self):
        self.refused("manifest", binding=dict(self.binding, manifest_sha256="e"*64))
        self.refused("answer-release-archive", archive=self.archive[:-1])
        self.refused("answer-release-archive", archive=b"!" + self.archive[1:])

    def test_changed_artifact_refused(self):
        self.refused("artifact-hash", jar=self.jar + b"!")
        self.refused("build-hash", build=dict(self.build, public_only=False))
        for change in (dict(jar_sha256="0"*64), dict(timed_out=True), dict(exit_code=1)):
            build = dict(self.build, result=dict(self.compile_result, **change))
            binding = dict(self.binding, build_receipt_sha256=key.sha(key.canonical(build)))
            self.refused("build-result", build=build, binding=binding)

    def test_unpinned_runtime_and_invalid_deadline_refused(self):
        for seconds in (0, True, -1, 601):
            self.refused("deadline", binding=dict(self.binding, max_elapsed_seconds=seconds))
        for image in ("latest", "sha256:abc", None):
            self.refused("runtime", binding=dict(self.binding, runtime_image=image))
        self.refused("runtime", binding=dict(self.binding, runtime_platform="linux/other"))
        self.refused("build-receipt", binding=dict(self.binding, runtime_image="sha256:"+"0"*64))

    def test_unreviewed_binding_cannot_start(self):
        self.refused("binding-hash", digest="0"*64)
        self.refused("attempt", attempt="../outside")
        with patch.object(retirement, "REGISTRY", self.root / "missing"):
            self.refused("retirement-registry-invalid")
        self.assertEqual(list(self.root.iterdir()), [])

    def test_findings_refuse_before_candidate(self):
        self.refused("adoption", binding=dict(self.binding, adoption_sha256="f"*64))
        with patch.dict(key.QUALIFICATION, qualification_sha256="0"*64):
            self.refused("qualification")
        with self.assertRaisesRegex(ValueError, "^retired-verifier-set$"):
            retirement.require_current()

    def test_original_deadline_and_attempt_separation(self):
        def advance(index, response):
            self.now += 1
        short = dict(self.binding, max_elapsed_seconds=22)
        first = self.attempt(advance, binding=short)
        self.assertTrue(first["all_cases_match"])
        self.assertEqual([call[4] for call in self.worker.calls], [30, 31] + [32]*14)
        for call in self.worker.calls:
            self.assertEqual(call[5]["execution_deadline"] + 5, call[4])
            self.assertEqual(call[5]["cleanup_deadline"], call[4])
        with self.assertRaises(FileExistsError):
            self.attempt(attempt="attempt-1")
        self.assertEqual(self.worker.calls, [])
        second = self.attempt()
        self.assertNotEqual(first["binding_sha256"], second["binding_sha256"])
        self.assertTrue((self.root / "attempt-3/receipt.json").is_file())

    def test_nonzero_without_diagnostic_does_not_satisfy_refusal(self):
        def missing(index, result):
            if index in (9, 10, 11):
                result.update(stdout=b"", stderr=b"")
        report = self.attempt(missing)
        self.assertEqual(report["match"], 13)
        self.assertEqual([r["verdict"] for r in report["cases"][9:12]], ["DIFFERENT"]*3)

    def test_cleanup_fault_stops_later_cases(self):
        report = self.attempt(lambda i, r: r.update(cleanup=False))
        self.stopped(report, 0, "FAULT")
        self.assertEqual(report["cases"][0]["reason"], "cleanup-unconfirmed")
        self.assertFalse(report["cases"][0]["cleanup"])

    def test_unassigned_bytes_remain_visible_and_verdict_bearing(self):
        def changed(index, result):
            if index == 1:
                value = bytearray(result["TRANSACT"])
                value[56] ^= 1
                result["TRANSACT"] = bytes(value)
        report = self.attempt(changed)
        self.assertEqual(report["match"], 15)
        row = report["cases"][1]
        self.assertEqual(row["verdict"], "DIFFERENT")
        self.assertNotEqual(row["expected"]["TRANSACT"], row["observed"]["TRANSACT"])

    def test_bad_output_inventory_is_candidate_failure(self):
        # Exercise the collector's pure decoder independently. An invalid
        # trusted worker envelope, in contrast, must stop the whole attempt.
        pair = ["ACCTFILE.bin", "TRANSACT.bin"]
        for files in ([], pair + ["extra"], pair + [pair[0]], pair + ["../escape"]):
            raw = io.BytesIO()
            with tarfile.open(fileobj=raw, mode="w") as archive:
                for name in files:
                    archive.addfile(tarfile.TarInfo(name), io.BytesIO())
            with self.assertRaises(gate.OutputProblem):
                gate.output_tar(raw.getvalue())
        self.stopped(self.attempt(lambda i, r: r.pop("TRANSACT")), 0, "FAULT")

    def test_candidate_output_faults_do_not_stop_later_cases(self):
        def faults(index, result):
            if index == 0:
                result["output_capped"] = True
            if index == 1:
                result["TRANSACT"] = result["TRANSACT"][:-1]
        report = self.attempt(faults)
        self.assertTrue(report["complete"])
        self.assertEqual(report["match"], 14)
        self.assertEqual([r["verdict"] for r in report["cases"][:2]],
                         ["OUTPUT_LIMIT", "OUTPUT_CONTRACT_VIOLATION"])
        self.assertEqual(len(self.worker.calls), 16)

    def test_infrastructure_and_deadline_stop_attempt(self):
        def fault(index, result):
            raise OSError("untrusted-error-text")
        report = self.attempt(fault)
        self.stopped(report, 0, "FAULT")
        self.assertNotIn("untrusted-error-text", json.dumps(report))
        def late(index, result):
            self.now += 21
        self.stopped(self.attempt(late), 0, "TIMEOUT")
        for field in ("artifact_sha256", "build_receipt_sha256"):
            self.stopped(self.attempt(lambda i, r: r.update({field: "0"*64})), 0, "FAULT")

    def test_partial_numeric_and_non_ascii_output_have_failing_verdicts(self):
        expected = self.hand[1]["expected"]
        for label, offset, value in (("partial", None, None), ("numeric", 132, 0), ("non-ascii", 330, 0x51)):
            raw = bytearray(expected["TRANSACT"])
            if offset is None:
                raw = raw[:-1]
            else:
                raw[offset] = value
            actual = dict(expected, TRANSACT=bytes(raw))
            output = self.root / label
            output.mkdir()
            with self.assertRaises(gate.OutputProblem) as caught:
                gate.compare_case(expected, actual, "cp037", output)
            self.assertEqual(caught.exception.verdict,
                             "OUTPUT_CONTRACT_VIOLATION" if label == "partial" else "UNDECODABLE")
            report = self.attempt(lambda i, r: r.update(actual) if i == 1 else None)
            self.assertEqual(report["match"], 15)
            self.assertNotEqual(report["cases"][1]["verdict"], "MATCH")

    def test_named_report_only_regions_are_fully_reported_without_changing_verdict(self):
        expected = self.hand[1]["expected"]
        data = bytearray(expected["TRANSACT"])
        data[56], data[330] = 0x51, 0
        actual = dict(expected, TRANSACT=bytes(data))
        result = gate.compare_report_only_case(expected, actual, "cp037", self.root)
        self.assertEqual(result["verdict"], "MATCH")
        self.assertEqual(sum(r["different"] for r in result["unassigned_region_observations"]), 2)
        self.assertFalse(result["raw_artifacts_changed"])
        report = self.attempt(lambda i, r: r.update(actual) if i == 1 else None)
        self.assertEqual(report["cases"][1]["verdict"], "DIFFERENT")
        other = self.root / "outside"
        other.mkdir()
        data = bytearray(expected["TRANSACT"])
        data[32] = 0xC1
        self.assertEqual(gate.compare_report_only_case(
            expected, dict(expected, TRANSACT=bytes(data)), "cp037", other)["verdict"], "DIFFERENT")

    def test_report_only_policy_needs_exact_scope_and_expiry(self):
        binding = dict(artifact=dict(sha256=key.sha(self.jar)), case_manifest=dict(sha256=MANIFEST))
        self.assertIs(gate.selected_byte_policy(binding), gate.BYTE_POLICY)
        expired = dict(name=gate.REPORT_ONLY_POLICY["name"], artifact_sha256=key.sha(self.jar),
                       case_manifest_sha256=MANIFEST, expires_at="2000-01-01T00:00:00+00:00",
                       attempt_name="one-attempt")
        for policy in ({}, dict(expired, artifact_sha256="0"*64), expired):
            with self.assertRaises(gate.Refused):
                gate.selected_byte_policy(dict(binding, byte_policy=policy))
            self.refused("binding-schema", binding=dict(self.binding, byte_policy=policy))
        self.refused("comparison-policy", binding=dict(self.binding, comparison_policy="report-only"))

    def test_candidate_exec_transport_fault_never_scores_expected_refusal(self):
        for code, message in ((125, b""), (126, b""), (127, b""),
                              (1, b"Error response from daemon: failed"),
                              (0, b"Cannot connect to the Docker daemon")):
            def transport(index, result):
                if index == 9:
                    result.update(exit=code, stderr=message)
            report = self.attempt(transport)
            self.stopped(report, 9, "FAULT")
            self.assertTrue(report["cases"][9]["cleanup"])
            self.assertGreaterEqual(report["cases"][9]["elapsed_ms"], 0)

    def test_candidate_timeout_is_timeout_and_stops_later_cases(self):
        report = self.attempt(lambda i, r: r.update(timed_out=True))
        self.stopped(report, 0, "TIMEOUT")
        self.assertEqual(report["cases"][0]["cleanup_allowance_seconds"], 5)
        self.stopped(self.attempt(lambda i, r: r.update(timed_out=True, cleanup=False)), 0, "FAULT")

    def test_explicit_platform_binding_passed_to_execution(self):
        for platform in ("linux/amd64", "linux/arm64"):
            # Simulated identities only, no native execution claim.
            row = dict(self.binding, runtime_platform=platform)
            self.assertTrue(self.attempt(binding=row)["all_cases_match"])
            self.assertEqual(len(self.worker.calls), 16)
            for built, *_ in self.worker.calls:
                self.assertEqual(built["runtime_platform"], platform)
                self.assertEqual(built["runtime_image"], IMAGE)
        wrong = FixtureWorker(self.hand, "linux/amd64", IMAGE, None)
        report = self.attempt(worker=wrong)
        self.assertFalse(wrong.calls)
        self.assertEqual(report["cases"][0]["reason"], "worker-runtime")
        self.assertFalse(report["complete"])

    def test_worker_build_join_and_sequence_without_processes(self):
        # No constructor, subprocess, account or Docker client. Exercise only
        # the lookup against the existing public worker's in-memory inventory.
        port = object.__new__(native.PublicWorker)
        identity = self.compile_result["artifact_sha256"]
        receipt = self.binding["build_receipt_sha256"]
        port.failed = False
        port.next_case = {receipt: 0}
        port.built = {receipt: (identity, None, key.sha(self.jar))}
        built = public._built(self.binding, self.jar, key.canonical(self.build))
        self.assertTrue(public._worker_matches(port, built, 0))
        self.assertFalse(public._worker_matches(port, built, 1))
        self.assertFalse(public._worker_matches(port, dict(built, jar_sha256="f"*64), 0))
        self.assertFalse(public._worker_matches(port, dict(built, runtime_platform="linux/amd64"), 0))
        port.failed = True
        self.assertFalse(public._worker_matches(port, built, 0))


class CoverageAuditTests(unittest.TestCase):
    def test_required_ids_must_be_present_once_started_and_passed(self):
        rows = [dict(test_id=audit.PREFIX + name, started=True, outcome="passed", skips=[])
                for name in audit.REQUIRED]
        report = dict(schema="ci-test-execution/1", accepted=True, errors=[], tests=rows)
        self.assertEqual(len(audit.coverage(report)), 20)
        for changed in (rows[:-1], rows + rows[:1],
                        [dict(rows[0], outcome="skipped")] + rows[1:],
                        [dict(rows[0], started=False)] + rows[1:],
                        [dict(rows[0], skips=[{"allowed": True}])] + rows[1:]):
            with self.assertRaises(ValueError):
                audit.coverage(dict(report, tests=changed))

    def test_fixture_scope_inventory_and_digests_cannot_be_substituted(self):
        cases = [dict(id=f"PC-{i:02d}", verdict="MATCH", scope=SCOPE, cleanup=True,
                      compare_output_files=i not in (10, 11, 12)) for i in range(1, 17)]
        record = dict(schema="intcalc-public-gate-receipt/1", scope=SCOPE, cases=cases,
                      all_cases_match=True, complete=True, total=16, match=16,
                      archive_sha256="a"*64, reference=dict(manifest_sha256=MANIFEST))
        self.assertEqual(len(audit.inventory(record, "a"*64, MANIFEST)), 16)
        for changed in (dict(record, scope="other"), dict(record, archive_sha256="b"*64),
                        dict(record, cases=cases[:-1]), dict(record, reference=dict(manifest_sha256="f"*64)),
                        dict(record, cases=[dict(cases[0], id="PC-17")] + cases[1:])):
            with self.assertRaises(ValueError):
                audit.inventory(changed, "a"*64, MANIFEST)


class TransportMetadataTests(unittest.TestCase):
    def test_timing_retained_for_result_and_launch_exception(self):
        rows=[]
        result=dict(rc=0,stdout=b"",stderr=b"",timeout=False,overflow=False)
        with patch.object(gate,"capture",return_value=result), patch.object(
                gate.time,"monotonic_ns",side_effect=[1000000,4500000]):
            gate.timed_capture(["docker","inspect","fixture"],10,rows)
        self.assertEqual(rows[0]["elapsed_ms"],3.5)
        with patch.object(gate,"capture",side_effect=OSError("missing docker")), patch.object(
                gate.time,"monotonic_ns",side_effect=[1000000,3000000]):
            with self.assertRaises(OSError):
                gate.timed_capture(["docker","rm","fixture"],10,rows,kind="container",name="fixture")
        self.assertEqual(rows[1]["elapsed_ms"],2.0)
        self.assertEqual(rows[1]["error_type"],"OSError")
        self.assertEqual(rows[1]["kind"],"container")

    def test_collector_daemon_failure_is_infrastructure(self):
        result=dict(rc=1,stderr=b"Error response from daemon: missing container")
        with self.assertRaisesRegex(gate.Refused,"docker-exec-infrastructure:collector"):
            gate.require_exec_transport(result,"collector")



class PlatformBindingTests(unittest.TestCase):
    def test_allowed_platforms(self):
        for value in ("linux/amd64","linux/arm64"):
            self.assertEqual(gate.selected_runtime_platform({"runtime_platform":value}),value)

    def test_absent_or_unknown_platform_refused_before_files(self):
        for binding in ({},{"runtime_platform":None},{"runtime_platform":"linux/ppc64le"},
                        {"runtime_platform":""},{"runtime_platform":[]},{"runtime_platform":True}):
            with self.subTest(binding=binding),patch.object(gate,"bound_file") as read:
                with self.assertRaisesRegex(gate.Refused,"explicit-supported-runtime-platform-required"):
                    gate.validate(binding,Path("unused"))
                read.assert_not_called()

    def _execute(self,platform,daemon,*,info_rc=0):
        # Public synthetic Docker transport only; no case/answer assets or containers.
        calls=[];created={};raw=io.BytesIO()
        with tarfile.open(fileobj=raw,mode="w") as archive:
            for name in ("ACCTFILE.bin","TRANSACT.bin"):
                item=tarfile.TarInfo(name);item.size=0;archive.addfile(item,io.BytesIO())
        image="sha256:"+"1"*64
        def capture(argv,deadline,cap=gate.MAX_CAPTURE):
            calls.append(argv)
            result=dict(rc=0,stdout=b"",stderr=b"",timeout=False,overflow=False)
            if argv[1]=="info":result.update(rc=info_rc,stdout=daemon)
            elif argv[1]=="create":created[argv[argv.index("--name")+1]]=argv
            elif argv[1]=="inspect":
                args=created[argv[2]];mount=args[args.index("--mount")+1]
                volume=mount.split("source=",1)[1].split(",",1)[0]
                collector="target=/capture" in mount
                mounts=([dict(Destination="/capture",Type="volume",Name=volume,RW=False)] if collector else
                    [dict(Destination="/output",Type="volume",Name=volume,RW=True),dict(Destination="/input",RW=False),dict(Destination="/candidate.jar",RW=False)])
                result["stdout"]=json.dumps([dict(HostConfig=dict(NetworkMode="none",ReadonlyRootfs=True),
                    Config=dict(User="65534:65534",Image=image),Mounts=mounts,State=dict(Paused=True))]).encode()
            elif argv[1]=="exec" and "/bin/tar" in argv:result["stdout"]=raw.getvalue()
            return result
        with tempfile.TemporaryDirectory() as directory:
            retained=Path(directory)
            # Only this historical transport double bypasses the legacy refusal.
            with patch.object(retirement, "require_current", return_value=None), \
                    patch.object(gate, "capture", side_effect=capture):
                try:
                    result=gate.execute_case(image,b"public mock jar",{},dict(processing_date="2000-01-01",timestamp="2000-01-01-00.00.00.000000",codec="cp037"),
                        gate.time.monotonic()+60,retained,runtime_platform=platform)
                except gate.Refused as exc:
                    return calls,None,json.loads((retained/"runtime.json").read_text()),str(exc)
            return calls,result,json.loads((retained/"runtime.json").read_text()),None

    def _assert_native(self,platform,arch):
        calls,result,runtime,error=self._execute(platform,json.dumps(dict(os="linux",architecture=arch)).encode())
        self.assertIsNone(error);self.assertEqual(result["exit_code"],0)
        creates=[a for a in calls if a[1]=="create"]
        self.assertEqual(len(creates),2)
        self.assertTrue(all("--platform="+platform in a and "--pull=never" in a for a in creates))
        self.assertEqual(sum(a[1]=="info" for a in calls),2)
        self.assertEqual(runtime["runtime_platform"],platform)
        self.assertEqual(runtime["observed_daemon_platform"],platform)
        self.assertTrue(runtime["cleanup_confirmed"])

    def test_arm64_candidate_and_collector(self):self._assert_native("linux/arm64","aarch64")
    def test_amd64_candidate_and_collector(self):self._assert_native("linux/amd64","x86_64")

    def test_daemon_architecture_mismatch_refuses_before_create(self):
        for platform,arch in (("linux/arm64","x86_64"),("linux/amd64","aarch64")):
            calls,result,runtime,error=self._execute(platform,json.dumps(dict(os="linux",architecture=arch)).encode())
            self.assertEqual(error,"docker-daemon-platform-mismatch-emulation-refused")
            self.assertFalse(any(a[1] in ("create","start","exec","volume") for a in calls))
            self.assertEqual(runtime["cleanup"],[])

    def test_unknown_daemon_refuses_before_create(self):
        for raw in (b"not-json",b"{}",b'{"os":"windows","architecture":"amd64"}',b'{"os":"linux","architecture":"unknown"}'):
            calls,result,runtime,error=self._execute("linux/arm64",raw)
            self.assertEqual(error,"docker-daemon-platform-unknown")
            self.assertFalse(any(a[1]=="create" for a in calls))

    def test_daemon_info_failure_refuses_before_create(self):
        calls,result,runtime,error=self._execute("linux/arm64",b"",info_rc=1)
        self.assertEqual(error,"docker-operation-failed:info")
        self.assertFalse(any(a[1]=="create" for a in calls))


if __name__ == "__main__":
    unittest.main()
