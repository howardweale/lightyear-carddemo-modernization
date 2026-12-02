import hashlib
import json
from pathlib import Path
import unittest
from unittest.mock import patch

from spectrum_view import program_view


class SpectrumTests(unittest.TestCase):
    def test_provenance_and_content_ids(self):
        rows = json.loads(Path(__file__).with_name("claims.json").read_bytes())
        for row in rows:
            digest = row.pop("claim_id")
            raw = json.dumps(row, sort_keys=True, separators=(",", ":")).encode()
            self.assertEqual(digest, hashlib.sha256(raw).hexdigest())
            self.assertTrue(row["source"]["source_sha256"])
            self.assertTrue(row["observation"]["inputs"] if row["program"] == "POSTTRAN"
                            else row["observation"]["input_digests"])

    def test_unknowns_are_review_only_and_programs_separate(self):
        for program in ("POSTTRAN", "INTCALC"):
            audit = program_view(program, include_unknowns=True)
            ordinary = program_view(program)
            self.assertTrue(audit["unknowns"])
            self.assertEqual(ordinary["unknowns"], [])
            self.assertEqual(ordinary["confirmed"], audit["confirmed"])
            self.assertTrue(all(x["case"].startswith("PC-" if program == "INTCALC" else "W")
                                for x in ordinary["confirmed"]))

    def test_catalog_substitution_refuses_before_rendering(self):
        with patch("spectrum_view.Path.read_bytes", return_value=b"[]"):
            with self.assertRaisesRegex(ValueError, "catalog-pin"):
                program_view("POSTTRAN")
