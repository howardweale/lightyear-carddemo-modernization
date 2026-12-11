"""Public fixtures for the hosted double-build comparison."""
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from . import measure


class MeasurementTests(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.base = Path(temp.name)
        self.dirs = [self.base / name for name in ("a", "b")]
        for ordinal, root in enumerate(self.dirs, 1):
            root.mkdir()
            image = bytearray(160)
            image[:2] = b"MZ"
            image[60:64] = (80).to_bytes(4, "little")
            image[80:86] = b"PE\0\0\x64\x86"
            image[88:92] = ordinal.to_bytes(4, "little")
            image[104:106] = b"\x0b\x02"
            (root / "quicknet.exe").write_bytes(image)
            self.record_link(root)

    def record_link(self, root):
        measure.write(root / "blst_native_closure.json",
                      {"linked_into": measure.pin(root / "quicknet.exe"), "version": "public-fixture"})

    def inventories(self):
        return [measure.inventory(root) for root in self.dirs]

    def assert_refused(self):
        before = self.inventories()
        self.assertFalse(measure.normalize_timestamp_only(self.base, before))
        self.assertEqual(self.inventories(), before)
        self.assertFalse((self.base / "PE-NORMALIZATION.json").exists())

    def test_exact_timestamp_only(self):
        originals = [(root / "quicknet.exe").read_bytes() for root in self.dirs]
        before = self.inventories()
        self.assertTrue(measure.normalize_timestamp_only(self.base, before))
        after = self.inventories()
        self.assertEqual(after[0], after[1])
        receipt = json.loads((self.base / "PE-NORMALIZATION.json").read_bytes())
        self.assertEqual(receipt["offset"], 88)
        self.assertEqual(receipt["normalized_sha256"], after[0]["quicknet.exe"][1])
        for root, raw, inventory in zip(self.dirs, originals, before):
            self.assertEqual(receipt[root.name + "_sha256"], inventory["quicknet.exe"][1])
            self.assertEqual(receipt[root.name + "_le_hex"], raw[88:92].hex())
            self.assertEqual((root / "quicknet.exe").read_bytes(), raw[:88] + bytes(4) + raw[92:])
            closure = json.loads((root / "blst_native_closure.json").read_bytes())
            self.assertEqual(closure["linked_into"], receipt["normalized_sha256"])

    def test_other_executable_byte(self):
        root = self.dirs[1]
        path = root / "quicknet.exe"
        path.write_bytes(path.read_bytes() + b"x")
        self.record_link(root)
        self.assert_refused()

    def test_other_closure_byte(self):
        path = self.dirs[1] / "blst_native_closure.json"
        path.write_bytes(path.read_bytes() + b" ")
        self.assert_refused()

    def test_unrelated_member_and_missing_member(self):
        (self.dirs[0] / "missing-in-b").touch()
        (self.dirs[1] / "missing-in-a").touch()
        self.assertEqual(measure.differences(*self.inventories()),
                         ["blst_native_closure.json", "missing-in-a", "missing-in-b", "quicknet.exe"])
        self.assert_refused()

    def test_invalid_pe(self):
        for root in self.dirs:
            path = root / "quicknet.exe"
            path.write_bytes(b"XX" + path.read_bytes()[2:])
            self.record_link(root)
        self.assert_refused()
