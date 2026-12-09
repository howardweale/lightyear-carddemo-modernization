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


from lightyear_spectrum.retrieval import Index, ROLES, source_core


class RetrievalTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.loader = inputs()
        cls.rows = build_public(cls.loader)
        cls.cores = {p: source_core(cls.loader, p, cls.rows) for p in ("INTCALC", "POSTTRAN")}

    def index(self):
        return Index(self.rows, self.cores, inputs=self.loader)

    def request(self, index=None, **changes):
        args = dict(role="analysis", query={"program": "POSTTRAN", "entry": "STEP15"},
                    feedback={"public": True, "failed": True, "channel": "DALYREJS"},
                    history=[], framing={"tool": "spectrum"})
        args.update(changes)
        return (index or self.index()).retrieve(**args)

    def test_every_role_gets_core_but_only_analysis_repair_get_extra_rows(self):
        for role in ROLES:
            page = self.request(role=role, feedback=None)
            self.assertTrue(json.loads(page.response)["core"]["declared_io_modes"])
            self.assertEqual(json.loads(page.response)["claims"], [])
        for role in ("planner", "builder"):
            with self.assertRaisesRegex(Refused, "role-feedback-grant"):
                self.request(role=role, query={"program": "POSTTRAN", "entry": "STEP15", "channel": "DALYREJS"})
        self.assertTrue(json.loads(self.request(role="repair").response)["claims"])

    def test_unknowns_receipts_source_excerpts_and_ledger_ids_never_enter_index(self):
        index = self.index()
        wire = encode(index.rows)
        for row in self.rows:
            if row["state"] != "confirmed":
                self.assertNotIn(row["claim_id"].encode(), wire)
                self.assertNotIn(row["claim"].encode(), wire)
        for forbidden in (b"reference_run", b"capture_member", b"expected_json", b"receipts", b"excerpt"):
            self.assertNotIn(forbidden, wire)

    def test_failing_feedback_and_exact_selectors_are_required(self):
        for feedback in ({"public": False, "failed": True}, {"public": True, "failed": False},
                         {"public": True, "failed": True, "verifier_id": "x"}):
            with self.assertRaises(Refused):
                self.request(feedback=feedback)
        page = self.request(feedback={"public": True, "failed": True, "condition": "missing default"})
        self.assertFalse(json.loads(page.response)["complete"])
        self.assertEqual(json.loads(page.response)["incomplete"], "no-confirmed-neighborhood")

    def test_pagination_is_deterministic_whole_row_and_whole_chain(self):
        index = self.index()
        all_rows, cursor = [], None
        for _ in range(10):
            page = self.request(index, response_limit=2400, cursor=cursor)
            self.assertEqual(page, self.request(index, response_limit=2400, cursor=cursor))
            body = json.loads(page.response)
            self.assertNotEqual(body["incomplete"], "oversize-chain")
            all_rows += body["claims"]
            cursor = body["next_cursor"]
            if cursor is None:
                break
        self.assertIsNone(cursor)
        self.assertEqual(len(all_rows), 5)
        self.assertEqual(len({r["claim_id"] for r in all_rows}), 5)
        # stdout selects the whole W15 unit, including its exit and TRANFILE rows.
        body = json.loads(self.request(index, feedback={"public": True, "failed": True, "channel": "stdout"}).response)
        w15 = [r for r in body["claims"] if r["chain_id"] == "POSTTRAN:W15"]
        self.assertEqual({r["channel"] for r in w15}, {"stdout", "exit", "TRANFILE"})

    def test_oversize_chain_is_incomplete_without_shortening_conditions(self):
        rows = deepcopy(self.rows)
        for row in rows:
            if row["state"] == "confirmed" and row["case"] == "W07":
                row["condition"] += '\\"\n\u2603' * 1000
                rehash(row)
        index = Index(rows, self.cores)
        page = self.request(index)
        body = json.loads(page.response)
        self.assertFalse(body["complete"])
        self.assertEqual(body["incomplete"], "oversize-chain")
        self.assertEqual(body["claims"], [])

    def test_both_exact_canonical_byte_limits_count_escaping_history_and_framing(self):
        page = self.request(framing={"escape": '\\"\n\u2603' * 20})
        self.assertLessEqual(len(page.response), 7168)
        self.assertLessEqual(len(page.count_wire), 8192)
        self.assertLessEqual(len(page.generation_wire), 8192)
        limit = max(len(page.count_wire), len(page.generation_wire))
        boundary = self.request(framing={"escape": '\\"\n\u2603' * 20}, headroom=limit)
        self.assertEqual(page, boundary)
        smaller = self.request(framing={"escape": '\\"\n\u2603' * 20}, headroom=limit - 1)
        self.assertFalse(json.loads(smaller.response)["complete"])
        response_edge = self.request(response_limit=len(self.request().response))
        self.assertTrue(json.loads(response_edge.response)["complete"])
        response_small = self.request(response_limit=len(response_edge.response) - 1)
        self.assertFalse(json.loads(response_small.response)["complete"])
        for key, value in (("history", [{"content": '\\"\n\u2603' * 2000}]),
                           ("framing", {"content": "x" * 9000})):
            with self.assertRaisesRegex(Refused, "unrepresentable"):
                self.request(**{key: value})

    def test_cursor_and_materialized_row_substitution_are_refused(self):
        index = self.index()
        page = self.request(index, response_limit=2400)
        cursor = json.loads(page.response)["next_cursor"]
        self.assertIsNotNone(cursor)
        with self.assertRaisesRegex(Refused, "cursor"):
            self.request(index, cursor=cursor, feedback={"public": True, "failed": True, "channel": "stdout"})
        index.rows[0]["condition"] = "changed"
        with self.assertRaisesRegex(Refused, "stale-materialized"):
            self.request(index)

    def test_changed_source_is_rechecked_before_retrieval(self):
        index = self.index()
        with patch.object(self.loader, "read", side_effect=Stale("stale-input-digest")):
            with self.assertRaises(Stale):
                self.request(index)

    def test_forbidden_provenance_refuses_before_ranking(self):
        rows = deepcopy(self.rows)
        row = next(r for r in rows if r["state"] == "confirmed")
        row["receipts"].append({"path": "work/inputs/hidden/output"})
        rehash(row)
        with self.assertRaisesRegex(Refused, "forbidden-provenance"):
            Index(rows, self.cores)
