"""Negative tests use synthetic mount tables, never operator media or a host daemon."""
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

from tools.posttran_private import continuity, exporter, staging, supervisor


class BoundaryTests(unittest.TestCase):
    def test_guest_memory_controls(self):
        with TemporaryDirectory() as tmp:
            scratch = Path(tmp)
            for fs,active,hard,pattern,code in (
                ("ext4",False,0,"core","scratch-tmpfs"), ("tmpfs",True,0,"core","swap-active"),
                ("tmpfs",False,1,"core","core-limit"),("tmpfs",False,0,"|collector %p","core-pipe"),
                ("tmpfs",False,0,"core",None)):
                def read(path):
                    return {"/proc/self/mountinfo":f"1 2 0:1 / {tmp} rw - {fs} scratch rw",
                            "/proc/swaps":"Filename Type Size Used Priority\n"+("test file 1 0 1\n" if active else ""),
                            "/proc/sys/kernel/core_pattern":pattern}[str(path)]
                with self.subTest(code=code), patch.object(Path,"read_text",read), \
                     patch.object(exporter.resource,"getrlimit",return_value=(hard,hard)):
                    if code:
                        with self.assertRaisesRegex(ValueError,code):
                            exporter.volatile_root(scratch)
                    else:
                        self.assertEqual(exporter.volatile_root(scratch),scratch)

    def test_library_drift_refuses_before_loader(self):
        with TemporaryDirectory() as tmp:
            (Path(tmp)/"oracle").write_bytes(b"changed public ELF stand-in")
            with patch.object(supervisor.subprocess,"check_output") as invoke, self.assertRaisesRegex(ValueError,"oracle-closure"):
                supervisor.measure_libraries(Path(tmp),{})
            invoke.assert_not_called()

    def test_wrong_key_confirmation_never_opens_mount(self):
        with TemporaryDirectory() as tmp:
            control=Path(tmp)
            (control/"CUSTODY.json").write_bytes(b"public custody")
            day={"operation":"1"*64,"challenge_nonce":"2"*64}
            from datetime import datetime, timedelta, timezone
            now=datetime.now(timezone.utc)
            day.update(valid_from=(now-timedelta(seconds=5)).isoformat(),valid_until=(now+timedelta(hours=1)).isoformat())
            leaves={"PUBLIC-CHALLENGE.age":b"public challenge","DESIGNATION.json":b"designation","LOCK.json":b"lock"}
            with patch("builtins.input",return_value="invalid"), patch.object(continuity,"decrypt") as decrypt, \
                 self.assertRaisesRegex(ValueError,"confirmation"):
                continuity.test_key(control,day,leaves)
            decrypt.assert_not_called()
            self.assertFalse((control/"key-test.issued.json").exists())

    def test_absence_rejects_mount_alias(self):
        with patch.object(Path,"read_text",return_value="102 1 8:1 / /alias ro - vfat /dev/test ro"), \
             self.assertRaisesRegex(ValueError,"key-removal"):
            continuity.absent((101,"8:1"))

    def test_sandbox_requests_exact_image_and_denies_bad_inspect(self):
        from datetime import datetime, timedelta, timezone
        from tools.posttran_private.admission import canonical, sha
        with TemporaryDirectory() as tmp:
            base = Path(tmp)
            client = base/"fixture-docker"
            client.write_bytes(b"public stub")
            for name in ("tools","src","members","controls","output"):
                (base/name).mkdir()
            image="sha256:"+"c"*64
            now=datetime.now(timezone.utc)
            day={"image":image,"members":str(base/"members"),"valid_from":now.isoformat(),
                 "valid_until":(now+timedelta(minutes=10)).isoformat()}
            profile={"binaries":{"docker":{"path":str(client),"sha256":sha(client.read_bytes())}},
                     "client_config":str(base)}
            cid="d"*64
            detail={"Id":cid,"Image":image,"Config":{},"HostConfig":{"NetworkMode":"bridge",
                    "ReadonlyRootfs":True,"CapDrop":["ALL"],"Privileged":False}}
            with patch.object(supervisor.subprocess,"check_output",
                              side_effect=[cid.encode(),canonical([detail]),cid.encode()]) as invocations, \
                 patch.object(supervisor.subprocess,"run") as start, self.assertRaisesRegex(ValueError,"sandbox"):
                supervisor.sandbox(day,profile,base,base)
            flags=invocations.call_args_list[0].args[0]
            for required in ("--pull=never","--network=none","--read-only","--cap-drop=ALL","core=0:0",image):
                self.assertIn(required,flags)
            start.assert_not_called()
            self.assertEqual(invocations.call_args_list[-1].args[0][-3:],["rm","--force",cid])


    def test_wrong_decryption_output_refuses_even_with_exit_zero(self):
        from datetime import datetime, timedelta, timezone
        from subprocess import CompletedProcess
        from tools.posttran_private.admission import sha
        with TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"age").write_bytes(b"public fake executable")
            (root/"ly-identity.txt").write_bytes(b"public stand-in; no identity")
            now=datetime.now(timezone.utc)
            day={"members":tmp,"key_mount":tmp,"operation":"1"*64,"challenge_nonce":"2"*64,
                 "valid_from":(now-timedelta(seconds=1)).isoformat(),"valid_until":(now+timedelta(hours=1)).isoformat()}
            with patch.dict(continuity.BIN,age=sha((root/"age").read_bytes())), \
                 patch.object(continuity,"mount_pair",return_value=(101,"8:1")), \
                 patch.object(continuity.subprocess,"run",return_value=CompletedProcess([],0,b"wrong bytes")), \
                 self.assertRaisesRegex(ValueError,"key-test"):
                continuity.decrypt(day,b"reviewed public ciphertext")
