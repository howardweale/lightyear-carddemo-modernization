"""Local credentials for authorities without single sign-on."""

import hashlib
import hmac
from typing import Protocol
from .decisions import DecisionUnauthorized


class IdentityProvider(Protocol):
    authentication: str

    def authenticate(self, credential: str, operators: list[dict]) -> dict: ...


class LocalIdentityProvider:
    authentication = "individual-local-credential"

    def authenticate(self, credential, operators):
        if not isinstance(credential, str) or not 1 <= len(credential) <= 300:
            raise DecisionUnauthorized("Invalid credential")
        supplied = hashlib.sha256(credential.encode()).hexdigest()
        matches = [u for u in operators if hmac.compare_digest(supplied, u["token_sha256"])]
        if len(matches) != 1 or matches[0].get("disabled", False):
            raise DecisionUnauthorized("Invalid credential")
        return matches[0]
