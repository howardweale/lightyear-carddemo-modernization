"""Local policy binding, bounded sessions and deny-only directory updates."""
from contextlib import contextmanager
from datetime import datetime
from threading import local
import re
from .decisions import DecisionUnauthorized, digest, utcnow, verify_envelope
from .requests import file_version, read_bytes, read_json


def allow(ok):
    if not ok:
        raise DecisionUnauthorized("Identity unavailable or changed")


def roster(config):
    identities, hashes = {}, set()
    for user in config["operators"]:
        token_hash = user["token_sha256"]
        allow(user["id"] and user["id"] not in identities and token_hash not in hashes
              and re.fullmatch("[0-9a-f]{64}", token_hash))
        hashes.add(token_hash)
        identities[user["id"]] = digest({k: v for k, v in user.items() if k != "disabled"})
    return identities


def policy(config):
    return digest({k: v for k, v in config.items() if k not in ("operators", "settlement")})


class Access:
    def __init__(self, service, config):
        self.service = service
        self.pending = local()
        self.key_path = service.authority_path.parent / config["public_key"]
        self.binding = policy(config)
        self.people = roster(config)
        self.feed = config.get("directory")
        self.last = (-1, None)
        self.sessions = {}
        if "directory" in config:
            allow(isinstance(self.feed, dict) and "oidc" in config
                  and not service.authority_path.is_relative_to(service.root)
                  and set(self.feed) == {"public_key_pem", "users"})
            ids = list(self.feed["users"].values())
            allow(len(ids) == len(set(ids)) and all(isinstance(x, str) and x for x in ids)
                  and set(self.feed["users"]) == set(config["oidc"]["subjects"].values()))

    @contextmanager
    def prepare(self):
        """Stage operator-owned files before taking the sole journal writer lock.

        Never share a snapshot across requests or threads. Nested authentication
        checks the same snapshot again at the point of use. A changed or missing
        file denies the operation, never falls back to a previous good policy.
        """
        if hasattr(self.pending, "files"):
            yield
            return
        authority = self.service.authority_path
        readers = {authority: read_json, self.key_path: read_bytes}
        if self.feed is not None:
            readers[authority.with_suffix(".directory.json")] = read_json
        files = {}
        for path, reader in readers.items():
            try:
                version = file_version(path)
                value = reader(path)
                if file_version(path) == version:
                    files[path] = (version, value)
            except (OSError, TypeError, ValueError):
                # Invalid feeds must deny logins, but must not prevent startup
                # or an administrator from correcting a separate authority.
                continue
        self.pending.files = files
        try:
            yield
        finally:
            del self.pending.files

    def _current_file(self, path, reader=read_json):
        if not hasattr(self.pending, "files"):
            return reader(path)
        try:
            version, value = self.pending.files[path]
            allow(version == file_version(path))
            return value
        except (KeyError, OSError):
            raise DecisionUnauthorized("Live policy unavailable") from None

    def current(self):
        config = self._current_file(self.service.authority_path)
        allow(self.binding == policy(config) and self.people == roster(config)
              and self._current_file(self.key_path, read_bytes) == self.service.public_key)
        return config

    def generation(self, actor):
        live = self.current()
        allow(any(u["id"] == actor and u.get("disabled", False) is False for u in live["operators"]))
        if self.feed is None:
            return None
        # A separate directory connector exports a complete SCIM Users snapshot.
        # The connector binds its own immutable per-user version on every change.
        envelope = self._current_file(self.service.authority_path.with_suffix(".directory.json"))
        key = self.feed["public_key_pem"].encode("ascii")
        from cryptography.hazmat.primitives.serialization import load_pem_public_key
        from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
        publisher = load_pem_public_key(key)
        allow(isinstance(publisher, Ed25519PublicKey)
              and publisher != load_pem_public_key(self.service.public_key)
              and verify_envelope(envelope, key))
        now = utcnow().timestamp()
        stamp = envelope["issued_at"]
        allow(envelope["schema"] == "tower-directory/1" and envelope["authority"] == self.service.key_id
              and envelope["client_id"] == live["oidc"]["client_id"]
              and envelope["issuer"] == live["oidc"]["issuer"]
              and type(stamp) is int and 0 <= now - stamp < 60)
        version = stamp, envelope["content_sha256"]
        allow(stamp > self.last[0] or version == self.last)
        data = envelope["users"]
        users = {r["id"]: r for r in data["Resources"]}
        allow(data["schemas"] == ["urn:ietf:params:scim:api:messages:2.0:ListResponse"]
              and len(users) == len(data["Resources"]) == data["totalResults"]
              and data.get("startIndex", 1) == 1 and data.get("itemsPerPage", len(users)) == len(users))
        self.last = version
        user = users[self.feed["users"][actor]]
        epoch = user["meta"]["version"]
        allow(user["active"] is True and isinstance(epoch, str) and epoch)
        return epoch

    def epoch(self, actor):
        try:
            return self.generation(actor)
        except (AttributeError, KeyError, OSError, TypeError, ValueError):
            raise DecisionUnauthorized("Check current operator policy") from None

    def prune(self):
        now = utcnow()
        for token, item in list(self.service.sessions.items()):
            if datetime.fromisoformat(item["expires_at"]) <= now:
                self.drop(token)

    def drop(self, token):
        self.sessions.pop(token, None)
        self.service.sessions.pop(token, None)

    def start(self, token, session):
        self.prune()
        actor = session["actor"]["id"]
        active = self.service.sessions.values()
        allow(len(active) < 128 and sum(s["actor"]["id"] == actor for s in active) < 8)
        self.sessions[token] = self.epoch(actor)
        self.service.sessions[token] = session

    def check(self, token):
        self.prune()
        try:
            session = self.service.sessions.get(token)
            allow(session is not None and token in self.sessions
                  and self.epoch(session["actor"]["id"]) == self.sessions[token])
            return session
        except DecisionUnauthorized:
            self.drop(token)
            raise
