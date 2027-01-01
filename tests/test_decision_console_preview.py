"""Hosted synthetic checks only. No external identity service or live estate."""
from dataclasses import replace
from hashlib import sha256
from http.client import HTTPConnection
from http.server import ThreadingHTTPServer
import json
from pathlib import Path
from threading import Thread
import unittest
from unittest.mock import patch
from urllib.parse import urlencode

from lightyear_knowledge_graph.explorer import ExplorerRequestHandler, _preview_link
from lightyear_preview.__main__ import PREFIX, PreviewServer
from lightyear_preview.projection import LINKS, SERVICES, resolve
from lightyear_preview.reader import Access, Feed, Reader, Refusal, SCHEMA
from lightyear_preview.registry import EXAMPLES, FIELDS, REGISTRY, SCOPES, Observation, inventory


def selection(index):
    w = REGISTRY[index]
    return dict(zip(FIELDS, w.scope), reader=w.reader, registry_revision="r1")


BASE = dict(schema=SCHEMA, selection_generation="1", request_sequence="1")
STOCK = selection(4)
TARGET = dict(objective="last-unit", target="wh-east", campaign="race-01")
RUN = dict(TARGET, run="run-017")


def handles(row):
    return {k: row[k] for k in ("navigation_id", "snapshot_id")}


class Reading(unittest.TestCase):
    def setUp(self):
        self.now = 10
        self.user = Access("demo", "reader", "session", "p1", frozenset(SCOPES), 1100)
        self.feed = Feed(1, 1, self.now, "r1", EXAMPLES)
        self.reader = Reader(lambda: self.user, lambda: self.feed, lambda: self.now)

    def get(self, path, *args, **kwargs):
        query = {k: v for params in (BASE, *args, kwargs) for k, v in params.items()}
        return self.reader.read(path, list(query.items()), "session")

    def refused(self, status, *args, **kwargs):
        with self.assertRaises(Refusal) as failure:
            self.get(*args, **kwargs)
        self.assertEqual(failure.exception.code, status)

    def start(self, scope=STOCK):
        return self.get("campaigns", scope, start="1")

    def test_pilot_is_scoped_to_a_complete_inspectable_pair(self):
        script = (Path(__file__).resolve().parents[1] / "knowledge/preview/reader.js").read_text("utf8")
        for i, workload in enumerate(REGISTRY):
            with self.subTest(workload.name):
                self.user = replace(self.user, scopes=frozenset([workload.scope]), inspect=True)
                summary = self.get("summary", selection(i))
                self.assertNotIn("pilot", self.start(selection(i)))
                if i not in (3, 4):
                    self.assertNotIn("pilot", summary)
                    continue
                pilot = summary["pilot"]
                self.assertEqual(pilot["key"], "/".join((*workload.scope, workload.reader)))
                self.assertEqual(pilot["services"], summary["inventory"]["services"])
                self.assertEqual(len(pilot["steps"]), 4)
                encoded = json.dumps(pilot, ensure_ascii=False, separators=(",", ":")).encode()
                self.assertIn(sha256(encoded).hexdigest(), script)
                pilot["steps"].clear()
                self.assertEqual(len(self.get("summary", selection(i))["pilot"]["steps"]), 4)
                self.refused(404, "summary", selection(7 - i))
                links = tuple(x for x in LINKS if x[1] != workload.scope or
                              x[2].endswith(summary["inventory"]["services"][0]))
                with patch("lightyear_preview.projection.LINKS", links):
                    partial = self.get("summary", selection(i))
                    self.assertEqual(len(partial["inventory"]["services"]), 1)
                    self.assertNotIn("pilot", partial)
                self.user = replace(self.user, inspect=False)
                self.assertNotIn("pilot", self.get("summary", selection(i)))

    def test_inventory_has_no_fallback(self):
        left, right = REGISTRY[0].scope, REGISTRY[1].scope
        rows = [("a", left), ("a", left), ("b", left), ("c", right),
                ("x", None), ("y", left), ("y", right)]
        mapped, held, edges = inventory(rows, [("a", "b"), ("b", "c"), ("a", "x")], SCOPES)
        self.assertEqual(set(mapped), {"a", "b", "c"})
        self.assertEqual(held, {"x", "y"})
        self.assertEqual(len(mapped) + len(held), len({k for k, _ in rows}))
        self.assertEqual(edges, {("a", "b")})
        self.assertEqual(inventory(rows, [("a", "b")], {right})[0], {"c": right})

    def test_distinct_owners_unlinked_roots_and_conflicting_edges(self):
        for i, w in enumerate(REGISTRY):
            with self.subTest(w.name):
                a = next(s for s in SERVICES if s.scope == w.scope)
                other = REGISTRY[i - 1].scope
                link = ("demo", w.scope, a.root)
                foreign = replace(a, tenant="foreign", configuration="different")
                same_name = replace(a, scope=other, root="other")
                records = (a, a, foreign, same_name)
                links = (link, link, ("foreign", other, a.root), ("demo", other, "other"))
                visible, held = resolve(records, links, "demo", {w.scope})
                self.assertEqual((visible, held), ({w.scope: (a,)}, set()))
                for broken, edges in (
                    ((a,), ()),
                    ((a, replace(a, release="other")), (link,)),
                    ((a, replace(a, repository="")), (link,)),
                    ((a,), (link, ("demo", other, a.root))),
                    ((), (link,)),
                ):
                    self.assertEqual(resolve(broken, edges, "demo", {w.scope}), ({}, {a.root}))
        visible, held = resolve(SERVICES * 2, LINKS * 2, "demo", SCOPES)
        self.assertFalse(held)
        self.assertEqual(set(visible), set(SCOPES))
        self.assertEqual(sum(map(len, visible.values())), 12)

    def test_live_totals_and_read_context_across_six_workloads(self):
        expected = [(1, 1, 1), (1, 1, 1), (2, 2, 2), (0, 0, 0), (1, 1, 2), (0, 0, 0)]
        for i, w in enumerate(REGISTRY):
            with self.subTest(w.name):
                self.user = replace(self.user, scopes=frozenset({w.scope}))
                catalog = self.get("catalog")
                self.assertEqual(len(catalog["items"]), 1)
                summary = self.get("summary", selection(i))
                inv = summary["inventory"]
                self.assertEqual(len(set(inv["services"])), 2)
                self.assertEqual(tuple(inv[f] for f in ("campaigns", "runs", "attempts")), expected[i])
                self.assertEqual(summary["read_context"], catalog["read_context"])
                self.assertEqual(summary["filters"], {})
                start = self.start(selection(i))
                self.assertEqual(start["filters"], {"start": "1"})
                self.assertEqual((start["resource"], start["total"]), ("campaigns", expected[i][0]))
                self.refused(404, "summary", selection(i - 1))
                original = self.user
                self.user = replace(original, tenant="other")
                self.assertEqual(self.get("catalog")["items"], [])
                self.refused(404, "summary", selection(i))
                self.assertFalse(self.reader.views or self.reader.owners)
                self.user = original
                self.assertNotEqual(self.get("catalog")["read_context"], start["read_context"])
                self.refused(404, "campaigns", selection(i), handles(start))

    def test_unknown_authority_and_corrupt_index_fail_closed(self):
        self.start()
        with patch.object(self.reader, "access", side_effect=TimeoutError):
            self.refused(401, "catalog")
        self.assertFalse(self.reader.views or self.reader.owners)
        original = self.feed
        for faulty in (None, replace(original, revision=None), replace(original, heartbeat=float("nan")),
                       replace(original, projected=True)):
            self.feed = faulty
            self.refused(503, "summary", STOCK)
        self.assertIs(self.reader.latest, original)
        self.feed = original
        self.assertEqual(self.get("summary", STOCK)["inventory"]["attempts"], 2)

    def test_invalid_bindings_and_evidence_at_new_positions(self):
        campaign = EXAMPLES[-1]
        empty, partial = EXAMPLES[2].observations
        broken = [None, replace(campaign, campaign="unknown"), replace(campaign, scope=REGISTRY[1].scope),
                  replace(EXAMPLES[0], scope=REGISTRY[2].scope), replace(campaign, target="another"),
                  replace(campaign, sequence="18"), replace(campaign, observations=(None,))]
        for row in (replace(empty, differences=("scale",)), replace(partial, differences=("negative_zero",)),
                    replace(partial, differences=("a", "b", "c", "d")), replace(partial, observed=5),
                    replace(partial, candidate_missing=("scale",)), replace(partial, differences=("a", "a"))):
            broken.append(replace(EXAMPLES[2], observations=(row,)))
        self.get("catalog")
        for position, damaged in enumerate(broken, 2):
            self.feed = Feed(position, position, self.now, "r1", (damaged,))
            self.refused(503, "catalog")
            self.assertEqual(self.reader.latest.position, position - 1)
            self.feed = replace(self.feed, rows=EXAMPLES)
            self.assertEqual(self.get("catalog")["source_position"], position)

    def test_context_rotation_back_to_original_still_refuses_reply(self):
        original = self.user

        def rotate():
            self.user = replace(original, policy="temporary")
            self.reader.authorize(original.epoch)
            self.user = original
            self.reader.authorize(original.epoch)
            return self.feed

        with patch.object(self.reader, "feed", rotate):
            self.refused(403, "summary", STOCK)

    def test_change_of_grants_or_epoch_during_history_on_each_selection(self):
        for i in range(6):
            for kind in ("withdraw", "policy", "replace"):
                with self.subTest(index=i, change=kind):
                    original = self.user
                    scope = selection(i)
                    pair = handles(self.start(scope))

                    def change():
                        self.user = {"withdraw": None, "policy": replace(original, inspect=False),
                                     "replace": replace(original, actor="other", epoch="other")}[kind]
                        return self.feed

                    with patch.object(self.reader, "feed", change):
                        self.refused(403 if kind == "policy" else 401, "campaigns", scope, pair)
                    self.user = original
                    self.refused(404, "campaigns", scope, pair)

    def test_catalog_empty_and_hidden_scope(self):
        self.assertEqual([i["name"] for i in self.get("catalog")["items"]],
                         ["CardDemo", "iDempiere", "CloudBank", "Retail", "Logistics", "APAC Accounting"])
        for i, workload in enumerate(REGISTRY):
            scope = selection(i)
            summary = self.get("summary", scope)
            self.assertTrue(summary["blocker"])
            self.assertEqual(summary["checklist"], list(workload.checklist))
            self.refused(404, "summary", scope, workload=REGISTRY[i - 1].workload)
            first, second = handles(self.start(scope)), handles(self.start(scope))
            self.refused(409, "campaigns", scope, first, snapshot_id=second["snapshot_id"])
        for i in (3, 5):
            empty = self.start(selection(i))
            self.assertEqual((empty["status"], empty["total"], empty["next_cursor"]), ("empty", 0, None))
        self.refused(400, "catalog", schema="older")
        self.refused(400, "summary", selection_generation="0")
        self.refused(400, "catalog", registry_revision="r1")
        self.refused(404, "summary", STOCK, estate="other")
        self.refused(404, "summary", STOCK, reader="erp")
        self.refused(409, "summary", STOCK, registry_revision="old")
        self.user = replace(self.user, scopes=frozenset({REGISTRY[1].scope}))
        self.assertEqual(len(self.get("catalog")["items"]), 1)
        self.refused(404, "summary", STOCK, registry_revision="old")

    def test_tab_history_and_final_gap(self):
        first = handles(self.start())
        attempt = self.get("attempts", STOCK, RUN, first)
        self.assertEqual([x["attempt"] for x in attempt["items"]], ["attempt-2", "attempt-1"])
        check = self.get("evidence", STOCK, RUN, first, attempt="attempt-1")["items"][0]
        self.assertEqual((check["status"], check["differences"]), ("Gap", ["hold_status"]))
        old = EXAMPLES[-1]
        complete = replace(old.observations[-1], observed=101, missing=())
        newer = Observation("run-018", 19, "attempt-1", 4, 4)
        changed = replace(old, observations=(old.observations[0], complete, newer))
        self.feed = Feed(2, 2, self.now, "r1", (changed,))
        second = handles(self.start())
        pinned = self.get("evidence", STOCK, RUN, first, attempt="attempt-2")
        self.assertEqual((pinned["items"][0]["observed"], pinned["newer_available"]), (100, True))
        self.assertEqual(pinned["items"][0]["missing"], ["final_stock"])
        self.assertEqual(self.get("evidence", STOCK, RUN, second, attempt="attempt-2")["items"][0]["observed"], 101)
        self.assertEqual(self.get("runs", STOCK, TARGET, first)["total"], 1)
        runs = self.get("runs", STOCK, TARGET, second)
        self.assertEqual([x["status"] for x in runs["items"]], ["Illustrative match", "Gap · Different"])
        self.assertEqual(runs["items"][1]["sequence"], 17)
        self.refused(409, "evidence", STOCK, RUN, first, attempt="attempt-2", snapshot_id=second["snapshot_id"])
        self.refused(404, "runs", STOCK, TARGET, first, navigation_id="foreign", registry_revision="old")
        self.refused(400, "campaigns", STOCK, first, start="1")
        self.refused(404, "attempts", STOCK, RUN, first, campaign="other")
        self.refused(409, "campaigns", selection(3), first)
        self.refused(400, "runs", STOCK, TARGET)
        self.user = replace(self.user, inspect=False)
        self.refused(403, "evidence", STOCK, RUN, first, attempt="attempt-2")
        limited = self.start()
        rows = self.get("attempts", STOCK, RUN, handles(limited))
        self.assertEqual((limited["allowed_actions"], rows["allowed_actions"], rows["total"]), ([], [], 2))
        self.refused(403, "evidence", STOCK, RUN, handles(limited), attempt="attempt-2")

    def test_paired_counts_and_campaign_without_runs(self):
        bank = selection(2)
        pair = handles(self.start(bank))
        scope = dict(objective="decimals", target="demo")
        empty = self.get("runs", bank, pair, scope, campaign="pending-sample")
        self.assertEqual((empty["status"], empty["total"], empty["returned"], empty["items"],
                          empty["next_cursor"], empty["truncated"]), ("empty", 0, 0, [], None, False))
        for run, count in (("run-010", 0), ("run-011", 3)):
            data = self.get("evidence", bank, pair, scope, campaign="scale", run=run, attempt="attempt-1")
            row = data["items"][0]
            self.assertEqual((row["original"], row["candidate"], row["paired"], row["required"]),
                             (count, 4, count, 4))
            self.assertEqual(row["status"], "Gap")
            self.assertEqual(row["candidate_missing"], [])
            self.assertEqual(len(row["original_missing"]), 4 - count)
        # Two sides can each have three observations but only two common fields.
        sample = Observation("run-cross", 12, "attempt-1", 2, 4, ("scale", "sign"),
                             original_missing=("scale",), candidate_missing=("sign",))
        changed = replace(EXAMPLES[2], observations=(sample,))
        self.feed = Feed(2, 2, self.now, "r1", (changed,))
        result = self.get("evidence", bank, handles(self.start(bank)), scope, campaign="scale",
                          run="run-cross", attempt="attempt-1")["items"][0]
        self.assertEqual((result["original"], result["candidate"], result["paired"]), (3, 3, 2))

    def test_identifiable_children_precede_shape_errors(self):
        pair = handles(self.start())
        for key in ("campaign", "run", "attempt"):
            query = dict(RUN, attempt="attempt-2", request_sequence="0")
            query[key] = "unknown"
            self.refused(404, "evidence", STOCK, pair, query)
        self.refused(404, "attempts", STOCK, pair, RUN, campaign="unknown", request_sequence="0")
        self.refused(400, "attempts", STOCK, pair, RUN, request_sequence="0")

    def test_paging_cursor_and_fixed_deadline(self):
        many = tuple(Observation("r-" + str(i), i, "a", 1, 1) for i in range(101))
        self.feed = replace(self.feed, rows=(replace(EXAMPLES[-1], observations=many),))
        pair = handles(self.start())
        page1 = self.get("runs", STOCK, TARGET, pair)
        cursor = page1["next_cursor"]
        self.assertEqual((page1["total"], page1["returned"], page1["truncated"]), (101, 100, True))
        self.assertEqual(page1["items"][0]["run"], "r-100")
        self.feed = Feed(2, 2, self.now, "r1", (replace(EXAMPLES[-1], observations=many[1:]),))
        second = handles(self.start())
        exact = self.get("runs", STOCK, TARGET, second)
        self.assertEqual((exact["total"], exact["next_cursor"]), (100, None))
        self.refused(409, "runs", STOCK, TARGET, second, cursor=cursor)
        self.refused(409, "campaigns", STOCK, pair, cursor=cursor)
        self.feed = replace(self.feed, projected=0)
        self.refused(409, "runs", STOCK, TARGET, second, cursor=cursor)
        self.refused(409, "runs", STOCK, pair, cursor=cursor, objective=TARGET["objective"], target=TARGET["target"])
        self.refused(503, "runs", STOCK, TARGET, pair, cursor=cursor)
        self.now += 299
        self.feed = replace(self.feed, projected=2, heartbeat=self.now)
        last = self.get("runs", STOCK, TARGET, pair, cursor=cursor)
        self.assertEqual((last["items"][0]["run"], last["remaining_ms"]), ("r-0", 1000))
        self.assertIsNone(last["next_cursor"])
        self.now += 1
        self.refused(409, "runs", STOCK, TARGET, pair)
        self.assertNotIn(pair["navigation_id"], self.reader.views)

    def test_stale_corrupt_and_withdrawn(self):
        self.get("catalog")
        original = self.feed
        for failed in (replace(original, projected=0), replace(original, heartbeat=self.now - 30),
                       replace(original, position=0, projected=0), replace(original, rows=()),
                       Feed(2, 2, self.now, "r1", EXAMPLES * 2)):
            self.feed = failed
            self.refused(503, "summary", STOCK)

        def withdraw():
            self.user = None
            return original

        self.reader.feed = withdraw
        self.refused(401, "catalog")
        self.refused(401, "summary", STOCK)

    def test_access_rotation_between_lookup_and_reply(self):
        original = self.user

        def change():
            self.user = replace(original, policy="p2")
            return self.feed

        self.reader.feed = change
        for i in range(6):
            self.user = original
            self.refused(403, "summary", selection(i))
        self.user = replace(original, epoch="replacement", actor="second")
        self.refused(401, "catalog")


class Transport(unittest.TestCase):
    def setUp(self):
        server = self.server = PreviewServer(synthetic=True)
        thread = Thread(target=server.serve_forever, daemon=True)
        thread.start()
        self.addCleanup(server.server_close)
        self.addCleanup(thread.join, 3)
        self.addCleanup(server.shutdown)

    def request(self, path, method="GET", **overrides):
        conn = HTTPConnection("127.0.0.1", self.server.server_port, timeout=5)
        headers = {"Host": self.server.host, "X-Preview-Epoch": self.server.user.epoch,
                   "X-Preview-Request": "a" * 32}
        headers.update(overrides)
        try:
            conn.request(method, path, headers=headers)
            response = conn.getresponse()
            self.assertEqual(response.getheader("Cache-Control"), "no-store")
            self.assertIsNone(response.getheader("Set-Cookie"))
            return response.status, response.read()
        finally:
            conn.close()

    def test_dedicated_origin_and_opt_in(self):
        with self.assertRaises(ValueError):
            PreviewServer()
        marker = b"<!-- isolated-workload-preview -->"
        for bad in ("", "8768", "70000", "https://other", "8080?x"):
            self.assertEqual(_preview_link(marker, "127.0.0.1", bad), marker)
        self.assertIn(b"http://localhost:8781/", _preview_link(marker, "127.0.0.1", "8781"))
        self.assertEqual(_preview_link(marker, "0.0.0.0", "8781"), marker)
        self.assertIn(b"Explore workloads", self.request("/")[1])
        for key in ("Host", "Authorization", "Cookie"):
            self.assertEqual(self.request("/", **{key: "wrong"})[0], 403)
        catalog = PREFIX + "catalog?" + urlencode(BASE)
        status, body = self.request(catalog)
        self.assertEqual((status, len(json.loads(body)["items"])), (200, 6))
        self.assertEqual(self.request(catalog + "&schema=extra")[0], 400)
        self.assertEqual(self.request(catalog, **{"X-Preview-Epoch": "expired"})[0], 401)

    def test_no_action_surface(self):
        for path in ("/api/decisions/approve", "/api/campaign/start", "/api/workflow/start",
                     PREFIX + "releases", PREFIX + "decisions", "/../reader.py"):
            self.assertEqual(self.request(path), (404, b'{"reason": "unavailable"}'))
            for method in ("POST", "PUT", "DELETE", "PATCH"):
                self.assertEqual(self.request(path, method)[0], 405)
        self.assertFalse(self.server.reader.views)

    def test_http_reads_and_direct_action_denial_on_every_selection(self):
        for i, w in enumerate(REGISTRY):
            with self.subTest(w.name):
                query = dict(BASE, **selection(i))
                query["registry_revision"] = "examples-1"
                url = PREFIX + "summary?" + urlencode(query)
                status, body = self.request(url)
                self.assertEqual(status, 200)
                self.assertEqual(json.loads(body)["scope"]["workload"], w.workload)
                self.assertEqual(self.request(url, Cookie="unexpected")[0], 403)
                for action in ("approve", "ticket", "draft", "enqueue", "start"):
                    path = PREFIX + action + "?" + urlencode(query)
                    self.assertEqual(self.request(path)[0], 404)
                    self.assertEqual(self.request(path, "POST")[0], 405)
        self.assertFalse(self.server.reader.views or self.server.reader.owners)

    def test_first_history_replies_have_distinct_request_ids(self):
        query = dict(BASE, **STOCK, start="1")
        query["registry_revision"] = "examples-1"
        start = PREFIX + "campaigns?" + urlencode(query)
        for invalid in ("", "a" * 33, "not-an-id"):
            self.assertEqual(self.request(start, **{"X-Preview-Request": invalid})[0], 400)
        hidden = start.replace("logistics-demo", "unknown")
        self.assertEqual(self.request(hidden, **{"X-Preview-Request": ""})[0], 404)
        self.assertFalse(self.server.reader.views)
        results = []
        for request_id in ("a" * 32, "b" * 32):
            status, body = self.request(start, **{"X-Preview-Request": request_id})
            self.assertEqual(status, 200)
            result = json.loads(body)
            self.assertEqual(result["request_id"], request_id)
            self.assertEqual(result["request_sequence"], "1")
            results.append(handles(result))
        self.assertNotEqual(results[0], results[1])

    def test_real_operator_menu_and_no_forwarding(self):
        # Only the static viewer. No graph, decision service or job store installed.
        with ThreadingHTTPServer(("127.0.0.1", 0), ExplorerRequestHandler) as front:
            front.viewer_root = Path(__file__).resolve().parents[1] / "knowledge" / "viewer"
            thread = Thread(target=front.serve_forever, daemon=True)
            thread.start()
            link = f"http://{self.server.host}/".encode()

            def read(method, path, headers):
                client = HTTPConnection("127.0.0.1", front.server_port, timeout=5)
                try:
                    client.request(method, path, headers=headers)
                    reply = client.getresponse()
                    return reply.status, reply.read()
                finally:
                    client.close()

            try:
                for port in ("", str(self.server.server_port)):
                    with patch.dict("os.environ", {"LIGHTYEAR_SYNTHETIC_PREVIEW_PORT": port}):
                        status, html = read("GET", "/", {})
                        self.assertEqual(status, 200)
                        self.assertIn(b'id="customer-context"', html)
                        self.assertEqual(link in html, bool(port))
                        for method in ("GET", "POST"):
                            for header in ("X-Preview-Epoch", "X-Preview-Request"):
                                status, _ = read(method, "/api/campaign/start", {header: "demo"})
                                self.assertEqual(status, 403)
            finally:
                front.shutdown()
                thread.join(3)

    def test_revocation_outranks_feed_failure(self):
        feed = self.server.reader.feed
        original = self.server.user

        def withdraw():
            self.server.user = None
            return replace(feed(), projected=0)

        self.server.reader.feed = withdraw
        self.assertEqual(self.request(PREFIX + "catalog?" + urlencode(BASE)), (401, b'{"reason": "session"}'))
        self.server.user = original

        def change():
            self.server.user = replace(original, policy="revoked")
            raise OSError("offline")

        self.server.reader.feed = change
        self.assertEqual(self.request(PREFIX + "catalog?" + urlencode(BASE)), (403, b'{"reason": "forbidden"}'))

    def test_feed_timeout_returns_no_store_error_unless_revoked(self):
        path = PREFIX + "catalog?" + urlencode(BASE)

        def timeout():
            raise TimeoutError("private feed detail")

        self.server.reader.feed = timeout
        self.assertEqual(self.request(path), (503, b'{"reason": "index_error"}'))

        def revoke():
            self.server.user = None
            timeout()

        self.server.reader.feed = revoke
        self.assertEqual(self.request(path), (401, b'{"reason": "session"}'))
