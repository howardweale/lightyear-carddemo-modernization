"""Public dummy workflow. Simulate physical devices and the private reference endpoints only."""
from contextlib import ExitStack, contextmanager
from datetime import datetime, timedelta, timezone
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
import tempfile
import unittest
from unittest.mock import Mock, patch

from tools import intcalc_private_reference_host as h1
from tools.posttran_pair import protocol
from tools.posttran_pair.journal import verify_sitting
from tools.posttran_private import continuity, controls, guest, intel, production, staging
from tools.posttran_private.admission import canonical, sha


class PublicSitting(unittest.TestCase):
    def setUp(self):
        self.stack = ExitStack()
        self.addCleanup(self.stack.close)
        self.parent = Path(self.stack.enter_context(tempfile.TemporaryDirectory()))
        self.packet = self.parent/"day"
        self.packet.mkdir(mode=0o700)
        now = datetime.now(timezone.utc)
        source = "a"*40
        self.profile = dict(schema="ha-private-host-profile/1",source_commit="b"*40,source_tree="c"*40,
                            client_config="/public/config",private_root=str(self.parent),
                            binaries={k:{"sha256":"1"*64,"path":"/test/"+k} for k in h1.BINS},
                            dockerd_sha256="2"*64)
        recipient = "age1" + "q"*58
        raw_profile = canonical(self.profile)
        files = {"PROFILE.json":raw_profile,"LOCK.json":b"dummy lock",
                 "HOST.json":canonical(dict(status="CRITERION_MET",profile_sha256=sha(raw_profile),
                     source_commit="b"*40,source_tree="c"*40,cases=16,probes=9,cleanup=True,
                     comparison_criterion_met=True,public_only=True)),
                 "DESIGNATION.json":canonical(dict(public_recipient=recipient,recipient_sha256=sha(recipient.encode()),
                     source_commit=source,program="POSTTRAN",purposes=["heldout-encryption"])),
                 "PUBLIC-CHALLENGE.age":b"public fixture ciphertext",
                 "WINDOWS-RECORD.txt":b"POWERCFG /A (read locally in the operator language)\nPublic fixture report\n"+canonical({"schema":"posttran-windows-backing-observation/1",
                     "observed_utc":now.isoformat(),"allocated_mib":1024,"auto_pagefile":True,"hiberfile_present":True,
                     "fast_startup":1,"cim_debug_info_type":7,"wsl2_config":{},"boot_utc":now.isoformat(),
                     "physical_page_residency":"unverified","active_pagefiles":1,"hibernate_enabled":1,"crash_dump_mode":7})}
        self.day = dict(schema="posttran-intel-day/1",operation="f"*64,source_commit=source,source_tree="d"*40,
                        image="sha256:"+"1"*64,interpreter_sha256="2"*64,key_mount="/public/key",
                        members="/public/members",challenge_nonce="f"*64,valid_from=(now-timedelta(seconds=2)).isoformat(),
                        valid_until=(now+timedelta(hours=1)).isoformat(),files={k:sha(v) for k,v in files.items()})
        for k,path in (("LOCK","LOCK.json"),("PROFILE","PROFILE.json"),("HOST","HOST.json")):
            self.stack.enter_context(patch.object(staging,k,sha(files[path])))
        self.stack.enter_context(patch.object(staging,"RECIPIENT",sha(recipient.encode())))
        self.stack.enter_context(patch.dict(staging.PATHS,{"scratch":str(self.parent/"tmp"),
            "encrypted":str(self.parent/("posttran-"+self.day["operation"])/"output"/"encrypted")}))
        for n,raw in {**files,"DAY.json":canonical(self.day)}.items():
            h1.exclusive(self.packet/n,raw)
        day,files = staging.inputs(self.packet)
        self.leaves = staging.records(day,files)
        self.run_dir = staging.stage(self.parent,day["operation"],self.leaves)
        self.control = self.run_dir/"controls"
        # Exercise the real decision issuer, including prefix and fresh immutable receipts.
        def human(directory,action,row):
            digest = sha(canonical(row))
            return protocol.issue(directory,row,action,report=lambda _:None,confirm=lambda:digest[:16])
        for module in (intel,continuity,controls):
            self.stack.enter_context(patch.object(module,"present",side_effect=human))
        self.stack.enter_context(patch("builtins.input",side_effect=lambda prompt:
            "PRESENT" if "group state" in prompt else "OBSERVED"))

    def sitting(self, launch):
        intel.sitting(self.run_dir,self.day,self.leaves,self.profile,lambda:None,continuity.test_key,launch)

    def test_complete_public_dummy(self):
        pair = (101,"8:1")
        with patch.object(continuity,"decrypt",return_value=pair), patch.object(continuity,"absent") as removed:
            def launch(day,profile,repo,run_dir):
                def synthetic_measure(control,day,root,scratch):
                    r = dict(operation=day["operation"],network="none",readonly_root=True,guest_swap_entries=0,
                             core_limits=[0,0],core_handler_piped=False,key_absent=True,usbip_rules_disabled=True,
                             libraries_exact=True,runtime_closure=sha(b"fixture closure"),windows_scope=staging.WINDOWS_SCOPE,
                             windows_record_sha256=day["files"]["WINDOWS-RECORD.txt"],
                             key_continuity_sha256=sha(h1.read(control/"KEY-CONTINUITY.json")))
                    h1.exclusive(control/"RUNTIME-READBACK.json",canonical(r))

                suite = BytesIO()
                with ZipFile(suite,"w") as z:
                    cases = {}
                    for i in range(1,17):
                        name = f"W{i:02}"
                        z.writestr(name,b"witness-"+name.encode())
                        cases[name]={"dds":{"ACCTFILE":{"member":name}}}
                    z.writestr("catalog.json",canonical({"cases":cases}))
                executable = self.parent/"public-hash-sink"
                executable.write_bytes(b"#!/bin/sh\nexec /usr/bin/sha256sum\n")
                executable.chmod(0o500)

                @contextmanager
                def public_members(*args,**kwargs):
                    with executable.open("rb") as sink:
                        yield {"recipient":BytesIO(b"age1"+b"q"*58),"runtime_closure":BytesIO(b"fixture closure"),
                               "suite":suite,"age":sink}

                def public_case(seed,index):
                    self.assertEqual(seed,b"P"*32)
                    self.assertTrue((self.control/"CLAIM").is_file())
                    self.assertGreaterEqual(removed.call_count,2)
                    return {"ACCTFILE":f"public-marker-{index}".encode()}

                with ExitStack() as ports:
                    ports.enter_context(patch.object(production,"verified_members",public_members))
                    ports.enter_context(patch.object(production,"executable_closure"))
                    ports.enter_context(patch.object(production.exporter,"volatile_root"))
                    ports.enter_context(patch.object(production.receiver,"volatile_root"))
                    ports.enter_context(patch.object(production.receiver.secrets,"token_bytes",return_value=b"P"*32))
                    ports.enter_context(patch.object(production.generator,"before_images",public_case))
                    capture = ports.enter_context(patch.object(production.receiver,"capture",return_value={"public":True}))
                    guest.enter(self.control,measure=synthetic_measure)
                    self.assertEqual(capture.call_count,128)
            self.sitting(launch)
        raw=(self.control/"SITTING.json").read_bytes()
        self.assertEqual([r["action"] for r in verify_sitting(raw,sha(raw))["receipts"]],["custody","key-test","generate"])
        out=h1.strict((self.run_dir/"output/encrypted/completion.json").read_bytes())
        sink=(self.run_dir/"output/encrypted/answers.age").read_bytes()
        self.assertEqual(out["frames_sha256"],sink.decode("ascii").split()[0])
        self.assertEqual(out["ciphertext_sha256"],sha(sink))
        self.assertEqual(out["windows_exposure"],staging.WINDOWS_SCOPE)
        self.assertEqual(out["windows_record_sha256"],self.day["files"]["WINDOWS-RECORD.txt"])

    def test_key_loss_or_residual_device_refuses_before_seed(self):
        launch=Mock()
        with patch.object(continuity,"decrypt",side_effect=ValueError("wrong key")), self.assertRaises(ValueError):
            self.sitting(launch)
        launch.assert_not_called()
        self.assertFalse((self.control/"CLAIM").exists())
        self.assertFalse((self.control/"generate.json").exists())
        with self.assertRaises(FileExistsError):
            self.sitting(launch)

    def test_absence_failure(self):
        launch=Mock()
        with patch.object(continuity,"decrypt",return_value=(101,"8:1")), \
             patch.object(continuity,"absent",side_effect=ValueError("still attached")), self.assertRaises(ValueError):
            self.sitting(launch)
        launch.assert_not_called()
        self.assertFalse((self.control/"KEY-CONTINUITY.json").exists())

    def test_changed_stage_and_duplicate(self):
        with self.assertRaises(FileExistsError):
            staging.stage(self.parent,self.day["operation"],self.leaves)
        p=self.control/"LOCK.json"
        p.write_bytes(b"changed")
        with self.assertRaises(ValueError):
            self.sitting(Mock())
        self.assertFalse((self.control/"STARTED").exists())
