import errno
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import wsl_marker as marker


class AckTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.fd = os.open(self.root, os.O_RDONLY | os.O_DIRECTORY)
        self.addCleanup(os.close, self.fd)

    def test_in_place_write_sync_collision_and_readback(self):
        with patch.object(os, "fsync", wraps=os.fsync) as sync:
            marker.publish_ack(self.fd, b"public ack\n")
        sync.assert_called_once()
        self.assertEqual([p.name for p in self.root.iterdir()], ["000.ack"])
        self.assertEqual((self.root / "000.ack").read_bytes(), b"public ack\n")

    def test_preexisting_ack_fails_first_create_without_modifying(self):
        ack = self.root / "000.ack"
        ack.write_bytes(b"existing")
        with self.assertRaises(FileExistsError) as caught:
            marker.publish_ack(self.fd, b"next")
        self.assertEqual(caught.exception.errno, errno.EEXIST)
        self.assertEqual(ack.read_bytes(), b"existing")

    def test_fsync_failure_keeps_residue_and_refuses(self):
        with patch.object(os, "fsync", side_effect=OSError(errno.EIO, "sensitive text")):
            with self.assertRaises(OSError) as caught:
                marker.publish_ack(self.fd, b"public")
        self.assertEqual(marker.public_code(caught.exception), "probe-os-error-EIO")
        self.assertTrue((self.root / "000.ack").exists())

    def test_collision_requires_eexist(self):
        ordinary_open = os.open
        creates = 0
        def fake_open(name, flags, mode=0o777, *, dir_fd=None):
            nonlocal creates
            if flags & os.O_CREAT:
                self.assertTrue(flags & os.O_EXCL)
                self.assertFalse(flags & os.O_TRUNC)
                creates += 1
                if creates == 2:
                    raise OSError(errno.EINVAL, "private example")
            return ordinary_open(name, flags, mode, dir_fd=dir_fd)
        with patch.object(os, "open", side_effect=fake_open):
            with self.assertRaises(OSError) as caught:
                marker.publish_ack(self.fd, b"public")
        self.assertEqual(creates, 2)
        self.assertEqual(marker.public_code(caught.exception), "probe-os-error-EINVAL")

    def test_scratch_ordinary_write_denial(self):
        self.assertNotEqual(os.geteuid(), 0, "run this fixture as the ordinary CI user")
        record = marker.scratch_capabilities(self.fd)
        self.assertEqual(record, {"schema": "public-drvfs-capability/1",
                                 "exclusive_create": True, "collision_eexist": True,
                                 "bytes_match": True, "ordinary_write_open_denied": True})

    def test_unexpected_open_success_refuses_scratch(self):
        with patch.object(marker, "denied", return_value=False):
            with self.assertRaisesRegex(marker.ProbeRefusal, "^scratch-write-allowed$"):
                marker.scratch_capabilities(self.fd)

    def test_unknown_errno_generic(self):
        self.assertEqual(marker.public_code(OSError(9000, "host/path")), "probe-os-error")
        self.assertEqual(marker.public_code(PermissionError(errno.EACCES, "x")), "probe-os-error-EACCES")


if __name__ == "__main__":
    unittest.main()
