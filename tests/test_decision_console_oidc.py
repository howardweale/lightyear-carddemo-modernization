"""Hosted tests. No live identity provider, user credentials or network."""
import threading
from pathlib import Path
from urllib.request import Request, urlopen
import json
import time
import unittest
from unittest.mock import patch
from urllib.parse import parse_qs, urlsplit

from tests import test_decision_console_http as fixture
from lightyear_control_tower.decisions import DecisionService, DecisionUnauthorized, OIDC, challenge


class AccessTests(unittest.TestCase):
    setUp = fixture.HttpTests.setUp
    make_request = fixture.HttpTests.make_request
    call = fixture.HttpTests.call

    def test_headless_transaction_checks_journal_without_browser_policy(self):
        # The beacon adapters own a journal and verification key only.
        journal = DecisionService.__new__(DecisionService)
        journal.database = self.root / "headless.sqlite3"
        journal.lock = threading.RLock()
        journal.public_key = self.service.public_key
        with self.service.connect() as source, journal.connect() as db:
            source.backup(db)
        with journal.transaction() as db:
            self.assertTrue(journal.events(db))
        with self.assertRaisesRegex(DecisionUnauthorized, "Live operator policy required"):
            with journal.operator_transaction():
                self.fail("Operator access requires a live authority")
        with journal.connect() as db:
            db.execute("UPDATE events SET envelope = '{}' WHERE sequence = 1")
        with self.assertRaisesRegex(ValueError, "journal integrity"):
            with journal.transaction():
                self.fail("Invalid journal was opened")

    def test_displaced_sql_key_blocks_reads_and_appends(self):
        with self.service.connect() as db:
            last = db.execute("SELECT max(sequence) FROM events").fetchone()[0]
            db.execute("UPDATE events SET sequence = sequence + 4 WHERE sequence = ?", (last,))
            before = db.execute("SELECT * FROM events ORDER BY sequence").fetchall()
        with self.assertRaisesRegex(ValueError, "journal integrity"):
            self.service.export_session(self.token)
        with self.assertRaisesRegex(ValueError, "journal integrity"):
            with self.service.transaction():
                self.fail("An inconsistent journal reached the append boundary")
        with self.service.connect() as db:
            self.assertEqual(before, db.execute("SELECT * FROM events ORDER BY sequence").fetchall())

    @staticmethod
    def before_lock(service, change):
        # Deterministically interleave a second action after policy staging.
        original = service.transaction

        def intervene():
            with patch.object(service, "transaction", original):
                change()
            return original()

        return patch.object(service, "transaction", side_effect=intervene)

    def test_scoped_history_refuses_role_withdrawal_before_signing(self):
        def withdraw():
            self.service.grant_roles("howard", [], reason="Withdraw access")

        with self.before_lock(self.service, withdraw), patch.object(
                self.service, "sign", wraps=self.service.sign) as sign:
            status, body = self.call("history")
        self.assertEqual(403, status)
        self.assertNotIn("events", body)
        self.assertFalse(any(c.args[0].get("record_type") == "tower-journal-export/1"
                             for c in sign.call_args_list))

    def test_scoped_reads_refuse_logout_before_lock(self):
        for route in ("queue", "people", "item?id=launch", "history"):
            with self.subTest(route=route):
                token = self.service.login(self.credential)["token"]
                with self.before_lock(self.service, lambda: self.service.logout(token)):
                    status, body = self.call(route, token)
                self.assertEqual(403, status)
                self.assertNotIn("events", body)
                self.assertNotIn(token, self.service.sessions)

    def test_front_queue_and_export_refuse_inflight_logout(self):
        from lightyear_control_tower.decisions import initialize_authority
        path = self.root.parent / "front" / "authority.json"
        credential = initialize_authority(path, "owner", "Operator").read_text().strip()
        front = DecisionService(self.root, path)
        self.addCleanup(front.close)
        for read in (front.queue, front.export_session):
            token = front.login(credential)["token"]
            with self.before_lock(front, lambda: front.logout(token)), patch.object(
                    front, "items", return_value=[]), self.assertRaises(DecisionUnauthorized):
                read(token)
            self.assertNotIn(token, front.sessions)

    def test_session_expiring_during_signing_cannot_release_history(self):
        sign = self.service.sign

        def expire(body):
            result = sign(body)
            self.service.sessions[self.token]["expires_at"] = "2000-01-01T00:00:00+00:00"
            return result

        with patch.object(self.service, "sign", side_effect=expire):
            self.assertEqual(403, self.call("history")[0])
        self.assertNotIn(self.token, self.service.sessions)

    def configure(self, directory=None):
        self.service.add_identity("reader", "Independent reader")
        self.service.grant_roles("reader", ["auditor"], reason="Fixture")
        config = json.loads(self.authority.read_bytes())
        self.policy = config["oidc"] = dict(issuer="https://issuer.invalid",
            authorization_endpoint="https://issuer.invalid/auth",
            token_endpoint="https://issuer.invalid/token", jwks_uri="https://issuer.invalid/jwks",
            client_id="tower", subjects={"first": "howard", "second": "reader"})
        if directory:
            config["directory"] = directory
        self.http.shutdown()
        self.service.close()
        self.authority.write_text(json.dumps(config))
        from lightyear_control_tower.console import ConsoleService
        from lightyear_control_tower.server import create_server
        self.service = ConsoleService(self.root, self.authority)
        self.addCleanup(self.service.close)
        server = create_server(self.service, port=0)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        self.base = "http://127.0.0.1:" + str(server.server_port)

    def begin(self, binding="a" * 64):
        status, data = self.call("sso-start", data={"binding": binding})
        self.assertEqual(200, status)
        fields = parse_qs(urlsplit(json.loads(data)["url"]).query)
        self.assertEqual([self.base + "/"], fields["redirect_uri"])
        self.assertEqual(["S256"], fields["code_challenge_method"])
        return {"binding": binding, "state": fields["state"][0], "code": "fixture"}, fields

    def test_two_independent_sessions_no_local_fallback(self):
        self.configure()
        self.assertEqual(403, self.call("session", data={"credential": self.credential})[0])
        self.assertEqual(403, self.call("sso-start", data={"binding": "a"*64}, origin=False)[0])
        sessions = []
        for name in ("howard", "reader"):
            flow, fields = self.begin()
            with patch("lightyear_control_tower.decisions.fetch", return_value={"id_token": "test"}) as fetch, \
                    patch.object(self.service.oidc, "validate", return_value=(name, time.time()+300)):
                status, body = self.call("sso-finish", data=flow)
                self.assertEqual(200, status)
                self.assertEqual(fields["code_challenge"][0], challenge(fetch.call_args.args[1]["code_verifier"]))
                sessions.append(json.loads(body)["token"])
                self.assertEqual(403, self.call("sso-finish", data=flow)[0])
        operator, reader = sessions
        self.assertNotEqual(operator, reader)
        self.assertEqual(2, len(json.loads(self.call("people", operator)[1])["people"]))
        own = json.loads(self.call("people", reader)[1])
        self.assertEqual(["reader"], [p["id"] for p in own["people"]])
        self.assertNotIn("token_sha256", str(own))
        self.assertEqual(403, self.call("decide", reader, {})[0])
        self.assertEqual(200, self.call("logout", operator, {})[0])
        self.assertEqual(403, self.call("people", operator)[0])
        self.assertEqual(200, self.call("people", reader)[0])
        self.service.grant_roles("reader", [], reason="Withdraw access")
        self.assertEqual(403, self.call("people", reader)[0])

    def test_front_page_separate_authority(self):
        from lightyear_control_tower.decisions import DecisionService, initialize_authority
        self.configure()
        path = self.root.parent / "front" / "test.json"
        credential = initialize_authority(path, "howard", "Operator").read_text().strip()
        config = json.loads(path.read_bytes())
        config["oidc"] = dict(self.policy, subjects={"first":"howard"})
        path.write_text(json.dumps(config))
        front = DecisionService(self.root, path)
        self.addCleanup(front.close)
        with self.assertRaises(DecisionUnauthorized):
            front.login(credential)
        from http.server import ThreadingHTTPServer
        from lightyear_knowledge_graph.explorer import ExplorerRequestHandler
        server = ThreadingHTTPServer(("127.0.0.1", 0), ExplorerRequestHandler)
        server.viewer_root = Path(__file__).resolve().parents[1] / "knowledge/viewer"
        server.decision_service = front
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        base = f"http://127.0.0.1:{server.server_port}"
        with urlopen(base + "/?code=example&state=test", timeout=4) as page:
            self.assertEqual("no-store", page.headers["Cache-Control"])
        def post(route, body):
            req = Request(base + "/api/decisions/" + route, data=json.dumps(body).encode(),
                          headers={"Content-Type":"application/json", "Origin":base})
            with urlopen(req, timeout=4) as response:
                return json.load(response)
        flow = post("sso-start", {"binding":"c"*64})
        fields = parse_qs(urlsplit(flow["url"]).query)
        with self.provider(fields["nonce"][0], sub="first"):
            session = post("sso-finish", {"binding":"c"*64, "state":fields["state"][0], "code":"sample"})
        self.assertEqual("oidc-code-pkce", front.authenticate(session["token"])["authentication"])
        with self.assertRaises(DecisionUnauthorized):
            self.service.authenticate(session["token"])
        config["operators"][0]["disabled"] = True
        path.write_text(json.dumps(config))
        with self.assertRaises(DecisionUnauthorized):
            front.authenticate(session["token"])

    def test_wrong_browser_expiry_and_duplicate_assignment(self):
        self.configure()
        flow, _ = self.begin()
        with patch("lightyear_control_tower.decisions.fetch") as fetch:
            self.assertEqual(403, self.call("sso-finish", data=dict(flow, binding="b"*64))[0])
            self.assertEqual(403, self.call("sso-finish", data=flow)[0])
            flow, _ = self.begin()
            with patch("lightyear_control_tower.decisions.time.monotonic", return_value=10**14):
                with self.assertRaises(DecisionUnauthorized):
                    self.service.oidc.finish(flow, self.base + "/")
            fetch.assert_not_called()
        with self.assertRaises(DecisionUnauthorized):
            OIDC(dict(self.policy, subjects={"a": "howard", "b": "howard"}), self.service.operators)

    def provider(self, nonce, **changes):
        import jwt
        from cryptography.hazmat.primitives.asymmetric.rsa import generate_private_key
        key = generate_private_key(public_exponent=65537, key_size=2048)
        jwk = dict(json.loads(jwt.algorithms.RSAAlgorithm.to_jwk(key.public_key())), kid="example")
        now = int(time.time())
        claims = dict(iss=self.policy["issuer"], aud="tower", sub="second",
                      nonce=nonce, exp=now+120, iat=now, roles=["campaign-authorizer"])
        claims.update(changes)
        token = jwt.encode(claims, key, algorithm="RS256", headers={"kid":"example"})
        return patch("lightyear_control_tower.decisions.fetch",
                     side_effect=[{"id_token":token}, {"keys":[jwk]}])

    def test_signature_and_journal(self):
        self.configure()
        with urlopen(self.base + "/?code=test&state=test", timeout=4) as response:
            self.assertEqual("no-store", response.headers["Cache-Control"])
        for change in ({}, {"iss":"other"}, {"aud":"other"}, {"sub":"absent"}, {"exp":1}):
            flow, fields = self.begin()
            with self.provider(fields["nonce"][0], **change):
                status, raw = self.call("sso-finish", data=flow)
            self.assertEqual(403 if change else 200, status)
            if not change:
                self.assertEqual(["auditor"], json.loads(raw)["roles"])
                with self.service.connect() as db:
                    event = self.service.verified_events(db)[-1]
                self.assertEqual("reader", event["actor"]["id"])
                self.assertEqual("oidc-code-pkce", event["payload"]["authentication"])

    def test_local_users_and_inflight_revocation(self):
        from lightyear_control_tower.decisions import DecisionService
        other = self.service.add_identity("reader", "Reader")
        self.service.grant_roles("reader", ["auditor"], reason="Fixture")
        self.assertEqual("reader", self.service.login(other)["actor"]["id"])
        with self.assertRaises(ValueError):
            DecisionService(self.root, self.authority)
        original = self.service.inbox.item
        config = json.loads(self.authority.read_bytes())
        def disable(name):
            item = original(name)
            config["operators"][0]["disabled"] = True
            self.authority.write_text(json.dumps(config))
            return item
        with patch.object(self.service.inbox, "item", side_effect=disable), self.assertRaises(DecisionUnauthorized):
            self.service.review(self.token, "launch")
        config["operators"][0]["disabled"] = False
        self.authority.write_text(json.dumps(config))
        with self.assertRaises(DecisionUnauthorized):
            self.service.authenticate(self.token)
        config["operators"][1]["token_sha256"] = config["operators"][0]["token_sha256"]
        self.authority.write_text(json.dumps(config))
        with self.assertRaises(DecisionUnauthorized):
            self.service.login(self.credential)

    def test_directory_disables_live_session_and_expires(self):
        from lightyear_control_tower.console import provision, ConsoleService
        path = self.root.parent / "publisher" / "authority.json"
        provision(path, "fixture", "sender", "Publisher")
        publisher = ConsoleService(self.root.parent / "publisher-root", path)
        self.addCleanup(publisher.close)
        self.configure(dict(public_key_pem=publisher.public_key.decode(), users={"reader":"u1","howard":"u2"}))
        def snapshot(stamp, active):
            data = {"schemas":["urn:ietf:params:scim:api:messages:2.0:ListResponse"],
                    "totalResults":1, "Resources":[{"id":"u1", "active":active, "meta":{"version":"1"}}]}
            record = publisher.sign(dict(schema="tower-directory/1", issued_at=stamp, users=data,
                                    authority=self.service.key_id, client_id="tower", issuer=self.policy["issuer"]))
            self.authority.with_suffix(".directory.json").write_text(json.dumps(record))
        now = int(time.time())
        for stamp, status in ((now-70,403), (now-2,200)):
            snapshot(stamp, True)
            flow, fields = self.begin()
            with self.provider(fields["nonce"][0]):
                code, raw = self.call("sso-finish", data=flow)
                self.assertEqual(status, code)
        snapshot(now, False)
        self.assertEqual(403, self.call("queue", json.loads(raw)["token"])[0])

    def test_session_expiring_after_review_begins_cannot_append(self):
        original = self.service.inbox.item
        def expire(name):
            item = original(name)
            self.service.sessions[self.token]["expires_at"] = "2000-01-01T00:00:00+00:00"
            return item
        with patch.object(self.service.inbox, "item", side_effect=expire):
            self.assertEqual(403, self.call("review", data={"id":"launch"})[0])
        with self.service.connect() as db:
            self.assertNotIn("tower_item_viewed", [e["kind"] for e in self.service.verified_events(db)])

    def test_disable_after_policy_preparation_refuses_append(self):
        # Replace the file as the transaction rechecks its session, after the
        # out-of-lock policy snapshot. The prior session must also be dropped.
        config = json.loads(self.authority.read_bytes())
        config["operators"][0]["disabled"] = True
        pending = self.authority.with_suffix(".replacement")
        pending.write_text(json.dumps(config))
        live = self.service._live_write

        def revoke(*args, **kwargs):
            pending.replace(self.authority)
            return live(*args, **kwargs)

        with patch.object(self.service, "_live_write", side_effect=revoke):
            with self.assertRaises(DecisionUnauthorized):
                self.service.review(self.token, "launch")
        self.assertNotIn(self.token, self.service.sessions)
        with self.service.connect() as db:
            self.assertNotIn("tower_item_viewed", [e["kind"] for e in self.service.verified_events(db)])

    def test_changed_journal_cannot_supply_roles(self):
        with self.service.connect() as db:
            db.execute("UPDATE events SET envelope='{}' WHERE sequence=1")
        self.assertEqual(422, self.call("people")[0])
        with self.assertRaisesRegex(ValueError, "integrity"):
            self.service.authenticate(self.token)

    def test_same_scope_cannot_replace_user_or_policy(self):
        config = json.loads(self.authority.read_bytes())
        for field, value in (("normalization_workload", "other"), ("public_key", "other.pem")):
            self.authority.write_text(json.dumps(dict(config, **{field:value})))
            with self.assertRaises(DecisionUnauthorized):
                self.service.login(self.credential)
        config["operators"][0]["name"] = "Replaced"
        self.authority.write_text(json.dumps(config))
        with self.assertRaises(DecisionUnauthorized):
            self.service.login(self.credential)

    def test_strict_provider_contract(self):
        self.configure()
        client = self.service.oidc
        now = int(time.time())
        claims = dict(sub="second", nonce="n", iat=now, exp=now+60, roles=["campaign-authorizer"])
        with patch("jwt.get_unverified_header", return_value=dict(alg="RS256", kid="one")), \
                patch("lightyear_control_tower.decisions.fetch", return_value={"keys":[dict(kid="one", kty="RSA")]}), \
                patch("jwt.PyJWK.from_dict"), patch("jwt.decode", return_value=claims) as decode:
            self.assertEqual(("reader", now+60), client.validate("token", "n"))
            self.assertEqual(["RS256"], decode.call_args.kwargs["algorithms"])
            self.assertEqual(self.policy["issuer"], decode.call_args.kwargs["issuer"])
            self.assertEqual("tower", decode.call_args.kwargs["audience"])
            for change in (dict(nonce="x"), dict(azp="other"), dict(exp=now-1), dict(sub="unknown")):
                decode.return_value = dict(claims, **change)
                with self.assertRaises((DecisionUnauthorized, KeyError)):
                    client.validate("token", "n")
