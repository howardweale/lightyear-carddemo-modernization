"""Offline CI-bootstrap fixtures: reuse permitted bytes; never perform a download."""
from hashlib import sha256
import io
import json
import os
from pathlib import Path
import unittest
from unittest.mock import call, patch
from urllib.error import HTTPError, URLError

from spectrum_r1.acquire import fetch, members, prepare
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

    def test_fetch_retries_only_rate_limits_and_server_errors_with_a_three_attempt_bound(self):
        url = self.spec["resources"][0]["url"]
        correct = b"verified public fixture bytes"
        expected = sha256(correct).hexdigest()
        def http(code):
            return HTTPError(url, code, "offline fixture", None, None)
        for codes in ((429, 429), (500, 599)):
            with self.subTest(codes=codes), \
                    patch("spectrum_r1.acquire.urlopen", side_effect=[
                        *(http(code) for code in codes), io.BytesIO(correct)]) as getter, \
                    patch("spectrum_r1.acquire.sleep") as backoff:
                self.assertEqual(fetch(url, expected), correct)
                self.assertEqual(getter.call_count, 3)
                self.assertEqual(backoff.call_args_list, [call(5), call(20)])
        with patch("spectrum_r1.acquire.urlopen", side_effect=[http(429)] * 3) as getter, \
                patch("spectrum_r1.acquire.sleep") as backoff:
            with self.assertRaises(HTTPError):
                fetch(url, expected)
            self.assertEqual(getter.call_count, 3)
            self.assertEqual(backoff.call_args_list, [call(5), call(20)])
        for raw in (b"wrong bytes", b"x" * 2_000_001):
            with self.subTest(bytes=len(raw)), \
                    patch("spectrum_r1.acquire.urlopen", return_value=io.BytesIO(raw)) as getter, \
                    patch("spectrum_r1.acquire.sleep") as backoff:
                with self.assertRaisesRegex(ValueError, "public-dependency-digest"):
                    fetch(url, expected)
                self.assertEqual(getter.call_count, 1)
                backoff.assert_not_called()
        for error in (http(404), http(408), http(600), URLError("offline timeout")):
            with self.subTest(error=error), \
                    patch("spectrum_r1.acquire.urlopen", side_effect=error) as getter, \
                    patch("spectrum_r1.acquire.sleep") as backoff:
                with self.assertRaises(type(error)):
                    fetch(url, expected)
                self.assertEqual(getter.call_count, 1)
                backoff.assert_not_called()
