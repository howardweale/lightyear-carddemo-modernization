"""Hosted tests. No live identity provider, user credentials or network."""
import importlib.util
import json
import time
import unittest
from unittest.mock import patch
from urllib.parse import parse_qs, urlsplit

from tests import test_decision_console_http as fixture
from lightyear_control_tower.decisions import DecisionUnauthorized
from lightyear_control_tower.oidc import OIDC, challenge


class AccessTests(unittest.TestCase):
    setUp = fixture.HttpTests.setUp
    make_request = fixture.HttpTests.make_request
    call = fixture.HttpTests.call

    def configure(self):
        self.service.add_identity("reader", "Independent reader")
        self.service.grant_roles("reader", ["auditor"], reason="Fixture")
        config = json.loads(self.authority.read_bytes())
        self.policy = config["oidc"] = dict(issuer="https://issuer.invalid",
            authorization_endpoint="https://issuer.invalid/auth",
            token_endpoint="https://issuer.invalid/token", jwks_uri="https://issuer.invalid/jwks",
            client_id="tower", subjects={"first": "howard", "second": "reader"})
        self.authority.write_text(json.dumps(config))
        self.service.oidc = OIDC(self.policy, config["operators"])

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
            with patch("lightyear_control_tower.oidc.fetch", return_value={"id_token": "test"}) as fetch, \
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
        with patch.object(front.oidc, "finish", return_value=("howard", time.time()+60)):
            session = front.front_sso({}, self.base)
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
        with patch("lightyear_control_tower.oidc.fetch") as fetch:
            self.assertEqual(403, self.call("sso-finish", data=dict(flow, binding="b"*64))[0])
            self.assertEqual(403, self.call("sso-finish", data=flow)[0])
            flow, _ = self.begin()
            with patch("lightyear_control_tower.oidc.time.monotonic", return_value=10**14):
                with self.assertRaises(DecisionUnauthorized):
                    self.service.oidc.finish(flow, self.base + "/")
            fetch.assert_not_called()
        with self.assertRaises(DecisionUnauthorized):
            OIDC(dict(self.policy, subjects={"a": "howard", "b": "howard"}), self.service.operators)

    @unittest.skipUnless(importlib.util.find_spec("jwt"), "Tower extra required")
    def test_strict_provider_contract(self):
        self.configure()
        client = self.service.oidc
        now = int(time.time())
        claims = dict(sub="second", nonce="n", iat=now, exp=now+60, roles=["campaign-authorizer"])
        with patch("jwt.get_unverified_header", return_value=dict(alg="RS256", kid="one")), \
                patch("lightyear_control_tower.oidc.fetch", return_value={"keys":[dict(kid="one", kty="RSA")]}), \
                patch("jwt.PyJWK.from_dict"), patch("jwt.decode", return_value=claims) as decode:
            self.assertEqual(("reader", now+60), client.validate("token", "n"))
            self.assertEqual(["RS256"], decode.call_args.kwargs["algorithms"])
            self.assertEqual(self.policy["issuer"], decode.call_args.kwargs["issuer"])
            self.assertEqual("tower", decode.call_args.kwargs["audience"])
            for change in (dict(nonce="x"), dict(azp="other"), dict(exp=now-1), dict(sub="unknown")):
                decode.return_value = dict(claims, **change)
                with self.assertRaises((DecisionUnauthorized, KeyError)):
                    client.validate("token", "n")
