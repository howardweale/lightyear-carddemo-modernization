"""Single-issuer loopback client. No provider claim grants a Tower role."""
import base64
import hashlib
import json
import re
import secrets
import threading
import time
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPRedirectHandler, ProxyHandler, Request, build_opener

from .decisions import DecisionUnauthorized


def require(value):
    if not value:
        raise DecisionUnauthorized("Single sign-on refused")


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def fetch(url, form=None):
    data = urlencode(form).encode("ascii") if form else None
    request = Request(url, data, {"Accept": "application/json"})
    with build_opener(ProxyHandler({}), NoRedirect()).open(request, timeout=5) as response:
        raw = response.read(262145)
        require(response.status == 200 and len(raw) <= 262144)
        return json.loads(raw)


def challenge(secret):
    return base64.urlsafe_b64encode(hashlib.sha256(secret.encode("ascii")).digest()).decode().rstrip("=")


class OIDC:
    authentication = "oidc-code-pkce"

    def __init__(self, policy, operators):
        require(isinstance(policy, dict) and set(policy) == {
            "issuer", "authorization_endpoint", "token_endpoint", "jwks_uri", "client_id", "subjects"
        })
        for key in ("issuer", "authorization_endpoint", "token_endpoint", "jwks_uri"):
            url = urlsplit(policy[key])
            require(url.scheme == "https" and url.hostname and url.username is None
                    and not url.fragment and not url.query and not url.password)
        client = policy["client_id"]
        require(isinstance(client, str) and client.strip())
        subjects = policy["subjects"]
        people = {o["id"] for o in operators if o.get("identity_kind", "human") in ("human", "customer")}
        require(isinstance(subjects, dict) and subjects
                and all(0 < len(k) <= 255 and k.isascii() and v in people for k, v in subjects.items())
                and len(set(subjects.values())) == len(subjects))
        self.policy = policy
        self.pending = {}
        self.lock = threading.Lock()

    def start(self, binding, redirect):
        require(isinstance(binding, str) and re.fullmatch("[a-f0-9]{64}", binding))
        state, nonce, verifier = (secrets.token_urlsafe(32) for _ in range(3))
        with self.lock:
            now = time.monotonic()
            self.pending = {k: v for k, v in self.pending.items() if v[0] > now}
            require(len(self.pending) < 64)
            self.pending[state] = now + 180, challenge(binding), nonce, verifier, redirect
        return {"url": self.policy["authorization_endpoint"] + "?" + urlencode({
            "response_type": "code", "scope": "openid", "client_id": self.policy["client_id"],
            "redirect_uri": redirect, "state": state, "nonce": nonce,
            "code_challenge": challenge(verifier), "code_challenge_method": "S256",
            "prompt": "select_account",
        })}

    def finish(self, payload, redirect):
        try:
            with self.lock:
                deadline, binding, nonce, verifier, target = self.pending.pop(payload["state"])
            require(deadline > time.monotonic() and target == redirect)
            require(secrets.compare_digest(binding, challenge(payload["binding"])))
            require(payload.get("iss", self.policy["issuer"]) == self.policy["issuer"])
            code = payload["code"]
            require(isinstance(code, str) and 0 < len(code) <= 8192)
            result = fetch(self.policy["token_endpoint"], {
                "client_id": self.policy["client_id"], "grant_type": "authorization_code",
                "code": code, "redirect_uri": target, "code_verifier": verifier,
            })
            return self.validate(result["id_token"], nonce)
        except Exception:
            # Do not surface provider responses, codes, subjects or transport errors.
            raise DecisionUnauthorized("Single sign-on refused") from None

    def validate(self, token, nonce):
        import jwt
        header = jwt.get_unverified_header(token)
        require(header["alg"] == "RS256" and header["kid"] and "crit" not in header)
        keys = [k for k in fetch(self.policy["jwks_uri"])["keys"]
                if k.get("kid") == header["kid"] and k["kty"] == "RSA"
                and k.get("use", "sig") == "sig" and k.get("alg", "RS256") == "RS256"]
        require(len(keys) == 1)
        client = self.policy["client_id"]
        claims = jwt.decode(token, jwt.PyJWK.from_dict(keys[0], algorithm="RS256").key,
                            algorithms=["RS256"], issuer=self.policy["issuer"], audience=client,
                            options={"require": ["exp", "iat", "sub", "nonce", "iss", "aud"],
                                     "strict_aud": True})
        require(claims.get("azp", client) == client and secrets.compare_digest(claims["nonce"], nonce))
        require(type(claims["iat"]) is int and type(claims["exp"]) is int
                and time.time() - 300 <= claims["iat"] <= time.time() < claims["exp"])
        return self.policy["subjects"][claims["sub"]], claims["exp"]
