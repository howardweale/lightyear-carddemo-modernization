"""Offline CI-bootstrap fixtures: reuse permitted bytes; never perform a download."""
from hashlib import sha256
import json
import os
from pathlib import Path
import unittest

from spectrum_r1.acquire import members, prepare
from spectrum_r1.fixture_support import ROOT, MANIFEST, PIN


class AcquisitionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.spec = json.loads(Path(__file__).with_name("acquisition.json").read_bytes())
        cls.archive = Path(os.environ["SPECTRUM_PUBLIC_ARCHIVE"]).read_bytes()
        cls.resources = {r["url"]: r["item"]["path"] for r in cls.spec["resources"]}

    def get(self, url, expected):
        if url == self.spec["public_captures"]["url"]:
            return self.archive
        return (ROOT / self.resources[url]).read_bytes()

    def test_portable_manifest_reconstructs_all_302_exact_public_inputs(self):
        manifest, prepared = prepare(self.spec, self.get)
        self.assertEqual(manifest, MANIFEST.read_bytes())
        self.assertEqual(sha256(manifest).hexdigest(), PIN)
        self.assertEqual(len(prepared), 302)
        for item, raw in prepared:
            self.assertEqual(sha256(raw).hexdigest(), item["sha256"])

    def test_substituted_dependency_and_archive_refuse_before_materialization(self):
        for target in (self.spec["resources"][0]["url"], self.spec["public_captures"]["url"]):
            def corrupt(url, expected):
                return b"substituted" if url == target else self.get(url, expected)
            with self.subTest(target=target), self.assertRaisesRegex(ValueError, "digest"):
                prepare(self.spec, corrupt)

    def test_capture_extraction_has_an_exact_finite_member_allowlist(self):
        allowed = members()
        self.assertEqual(len(allowed), 286)
        self.assertEqual(len(set(allowed)), 286)
        self.assertIn("W16/first/stdout.bin", allowed)
        self.assertNotIn("W16/first/after/DALYTRAN.ascii.fb", allowed)
        self.assertTrue(all(member.startswith(tuple(f"W{i:02}/" for i in range(1, 17))) for member in allowed))
