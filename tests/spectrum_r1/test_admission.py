from collections import Counter
from copy import deepcopy
import json
from pathlib import Path
import unittest
from unittest.mock import patch

from lightyear_spectrum.core import (Evidence, Inputs, Refused, Stale, admit, digest, encode,
                                    provenance_closure, settle_dependencies)
from lightyear_spectrum.public import build_public
from spectrum_r1.fixture_support import inputs, rehash, proposition, ROOT, MANIFEST, PIN


class AdmissionTests(unittest.TestCase):
    def test_missing_witness_is_unconfirmed_even_with_review(self):
        row = admit(proposition(), Evidence(anchor=True, reviewed=True))
        self.assertEqual(row["state"], "unconfirmed")

    def test_unreviewed_join_is_not_confirmed(self):
        self.assertEqual(admit(proposition(), Evidence(anchor=True, witness=True))["state"], "unconfirmed")

    def test_missing_matching_anchor_is_observed_only(self):
        self.assertEqual(admit(proposition(), Evidence(witness=True, reviewed=True,
                                                      observations=["receipt"]))["state"], "observed-only")

    def test_stale_and_conflicting_observations_remain_in_ledger(self):
        for evidence in (Evidence(anchor=True, witness=True, reviewed=True, stale=True),
                         Evidence(anchor=True, witness=True, reviewed=True,
                                  observations=[{"sha256": "a"}, {"sha256": "b"}])):
            self.assertEqual(admit(proposition(), evidence)["state"], "disputed/stale")
        evidence = Evidence(observations=[{"sha256": "a"}, {"sha256": "b"}],
                            receipts=[{"member": "first"}, {"member": "second"}])
        result = admit(proposition(), evidence)
        self.assertEqual(len(result["receipts"]), 2)
        self.assertEqual(result["observations"], [{"sha256": "a"}, {"sha256": "b"}])

    def test_stale_dependency_invalidates_transitive_conclusions(self):
        rows = [{"claim_id": "a", "program": "p", "case": "c", "state": "disputed/stale"},
                {"claim_id": "b", "program": "p", "case": "c", "state": "confirmed", "depends_on": ["a"]},
                {"claim_id": "c", "program": "p", "case": "c", "state": "confirmed", "depends_on": ["b"]}]
        self.assertTrue(all(r["state"] == "disputed/stale" for r in settle_dependencies(rows)))
        rows[0]["depends_on"] = ["c"]
        with self.assertRaisesRegex(Refused, "cyclic"):
            settle_dependencies(rows)

    def test_content_hash_binds_condition_representation_and_state(self):
        evidence = Evidence(anchor=True, witness=True, reviewed=True, observations=["receipt"])
        hashes = {admit(proposition(condition=x, scale=scale), evidence)["content_hash"]
                  for x in ("input A", "input B") for scale in (0, 2)}
        self.assertEqual(len(hashes), 4)

    def test_incomplete_proposition_and_unobserved_confirmation_refuse(self):
        with self.assertRaisesRegex(Refused, "incomplete-proposition"):
            admit({}, Evidence())
        self.assertEqual(admit(proposition(), Evidence(anchor=True, witness=True, reviewed=True))["state"],
                         "unconfirmed")


class AllowlistTests(unittest.TestCase):
    def test_unknown_and_noncanonical_paths_refuse_before_open(self):
        loader = inputs()
        bad = ["work/inputs/not-listed.json", "work/inputs/../catalog/claims.json",
               "work/inputs//catalog/claims.json", "C:/secret", "\\\\host\\share",
               "work\\inputs\\catalog\\claims.json", "work/inputs/x:stream",
               "work/inputs/sealed/a", "work/inputs/hidden/a", "work/inputs/generators/a",
               "work/inputs/answer-key/a", "work/inputs/candidate-ledger/a",
               "work/inputs/SYN1/a", "work/inputs/SYN2/a", "work/inputs/Maintec/a",
               "work/inputs/paid-run/a", "work/inputs/preview-run/a", "work/inputs/API_KEY"]
        with patch.object(Path, "read_bytes", side_effect=AssertionError("opened")):
            for value in bad:
                with self.subTest(value=value), self.assertRaises(Refused):
                    loader.read(value)

    def test_stale_digest_refuses_and_manifest_substitution_refuses(self):
        loader = inputs()
        with patch.object(Path, "read_bytes", return_value=b"changed"):
            with self.assertRaisesRegex(Stale, "digest"):
                loader.read("work/inputs/catalog/claims.json")
        with self.assertRaisesRegex(Refused, "manifest-pin"):
            Inputs(ROOT, b"{}", PIN)

    def test_link_escape_is_rejected_before_read(self):
        loader = inputs()
        with patch.object(Path, "resolve", return_value=ROOT / "elsewhere"), \
                patch.object(Path, "read_bytes", side_effect=AssertionError("opened")):
            with self.assertRaisesRegex(Refused, "link-or-escape"):
                loader.read("work/inputs/catalog/claims.json")

    def test_derived_from_provenance_is_filtered_transitively(self):
        graph = {"nodes": [{"id": "a"}, {"id": "b"},
                           {"id": "c", "properties": {"provenance": "held-out"}}],
                 "edges": [{"source": "a", "target": "b", "relation": "DERIVED_FROM"},
                           {"source": "b", "target": "c", "relation": "DERIVED_FROM"}]}
        with self.assertRaisesRegex(Refused, "forbidden-provenance"):
            provenance_closure(graph, ["a"])
        graph["nodes"][2]["properties"] = {"visibility": "private"}
        with self.assertRaisesRegex(Refused, "nonpublic"):
            provenance_closure(graph, ["a"])
        graph["nodes"][2]["properties"] = {"visibility": "public"}
        graph["edges"][1]["provenance"] = "sealed"
        with self.assertRaisesRegex(Refused, "forbidden"):
            provenance_closure(graph, ["a"])


class PublicTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.loader = inputs()
        cls.rows = build_public(cls.loader)

    def test_reproduce_exact_22_rows_and_18_2_2(self):
        catalog = self.loader.json("work/inputs/catalog/claims.json")
        self.assertEqual(len(self.rows), 22)
        self.assertEqual(Counter(r["state"] for r in self.rows),
                         {"confirmed": 18, "observed-only": 2, "unconfirmed": 2})
        self.assertEqual({r["claim_id"]: r["state"] for r in self.rows},
                         {r["claim_id"]: r["state"] for r in catalog})
        for row in self.rows:
            self.assertEqual(row["content_hash"], digest(encode({
                k: v for k, v in row.items() if k != "content_hash"})))

    def test_public_source_and_receipts_have_all_independent_joins(self):
        for row in self.rows:
            if row["state"] == "confirmed":
                self.assertTrue(row["source"]["source_sha256"])
                self.assertTrue(row["source"]["projection_sha256"])
                self.assertGreaterEqual(len(row["receipts"]), 2)
                self.assertEqual(row["missing"], [])

    def test_missing_public_capture_is_not_promoted(self):
        original = self.loader.read
        def missing(key):
            if "/W07/" in key:
                raise Refused("missing-witness")
            return original(key)
        with patch.object(self.loader, "read", side_effect=missing):
            rows = build_public(self.loader)
        affected = [r for r in rows if r["case"] == "W07"]
        self.assertTrue(affected)
        self.assertTrue(all(r["state"] == "unconfirmed" for r in affected))

    def test_changed_capture_digest_is_disputed(self):
        original = self.loader.read
        def changed(key):
            data = original(key)
            return data + b"!" if key.endswith("W07/first/after/DALYREJS.ascii.fb") else data
        with patch.object(self.loader, "read", side_effect=changed):
            rows = build_public(self.loader)
        affected = next(r for r in rows if r["case"] == "W07")
        self.assertEqual(affected["state"], "disputed/stale")
        self.assertEqual(len(set(affected["observations"])), 2)
        self.assertEqual(len(affected["receipts"]), 3)
