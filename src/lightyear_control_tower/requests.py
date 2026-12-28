"""Scope-confined requests and live operator policy for Tower transactions."""

from contextlib import contextmanager
from datetime import datetime
import hashlib
import json
import re
from pathlib import Path
from threading import local
from .decisions import DecisionUnauthorized, canonical, digest, text_field, utcnow, verify_envelope
from .fileio import regular_reader

ID = re.compile(r"[A-Za-z0-9][A-Za-z0-9_.-]{0,127}\Z")
SHA = re.compile(r"[a-f0-9]{64}\Z")
MAX_BYTES = 8 * 1024 * 1024


def identifier(value):
    if not isinstance(value, str) or not ID.fullmatch(value) or value in {".", ".."}:
        raise ValueError("Invalid scoped identifier")
    return value


def confined(root, relative, *, internal=False):
    root = Path(root).resolve()
    if not isinstance(relative, str) or not relative or "\\" in relative:
        raise ValueError("Invalid evidence path")
    p = Path(relative)
    if not internal and any(
        part.lower() in {"control-tower", "private", "authority", "authorities"}
        for part in p.parts
    ):
        raise ValueError("Authority and control-plane paths are not evidence")
    if (
        p.is_absolute()
        or any(part in {"..", "."} for part in p.parts)
        or ":" in relative
    ):
        raise ValueError("Evidence path escaped scope")
    target = root / p
    if any(x.is_symlink() for x in (target, *target.parents) if x != root.parent):
        raise ValueError("Symbolic evidence paths are forbidden")
    if not target.resolve().is_relative_to(root):
        raise ValueError("Evidence path escaped scope")
    return target


def file_version(path):
    """Detect replacement or in-place change across an out-of-lock validation.

    A version is only a race guard. A fresh request still requires all content
    hashes, signatures and authority checks, even if the version is unchanged.
    """
    info = path.stat(follow_symlinks=False)
    return (info.st_dev, info.st_ino, info.st_mode, info.st_size, info.st_mtime_ns,
            info.st_ctime_ns, getattr(info, "st_file_attributes", 0))


def read_bytes(path):
    with regular_reader(path) as stream:
        value = stream.read(MAX_BYTES + 1)
    if len(value) > MAX_BYTES:
        raise ValueError("Evidence exceeds size bound")
    return value


def read_json(path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("Duplicate JSON field")
            result[key] = value
        return result

    return json.loads(
        read_bytes(path),
        object_pairs_hook=unique,
        parse_constant=lambda _: (_ for _ in ()).throw(ValueError("Nonfinite JSON")),
    )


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


class RequestInbox:
    def __init__(self, root, scope, registry):
        self.root = Path(root).resolve()
        self.scope = identifier(scope)
        self.registry = registry
        self.directory = self.root / "work/control-tower/requests" / self.scope

    def classification_ids(self, item):
        if item["kind"] != "classification-acceptance":
            return []
        value = read_json(confined(self.root, item["evidence"]["item_ids"]))
        if not isinstance(value, list) or not value or len(value) > 500:
            raise ValueError("Classification item_ids evidence must be a nonempty list")
        ids = [identifier(v) for v in value]
        if len(set(ids)) != len(ids):
            raise ValueError("Classification IDs must be unique")
        return ids

    def item(self, request_id):
        name = identifier(request_id)
        path = confined(
            self.root,
            f"work/control-tower/requests/{self.scope}/{name}.json",
            internal=True,
        )
        value = read_json(path)
        if not isinstance(value, dict):
            raise ValueError("Request must be a JSON object")
        if (
            value.get("schema") != "tower-request/1"
            or value.get("scope") != self.scope
            or value.get("id") != name
        ):
            raise ValueError("Request scope or schema mismatch")
        kind = self.registry.get(value.get("kind"))
        bound, evidence = value.get("bound", {}), value.get("evidence", {})
        if (
            not isinstance(bound, dict)
            or not isinstance(evidence, dict)
            or "request" in bound
            or not set(kind.hashes) <= set(bound)
            or set(evidence) != set(bound)
        ):
            raise ValueError("Incomplete evidence bindings")
        for key, sha in bound.items():
            if not isinstance(sha, str) or not SHA.fullmatch(sha):
                raise ValueError("Invalid evidence hash")
            if (
                hashlib.sha256(
                    read_bytes(confined(self.root, evidence[key]))
                ).hexdigest()
                != sha
            ):
                raise ValueError("Evidence hash mismatch")
        text_field(value.get("summary"), "Summary")
        proposed = text_field(value.get("proposed_by"), "Proposer", 200)
        identifier(proposed)
        authors = value.get("authored_by", [])
        if not isinstance(authors, list) or len(authors) > 100:
            raise ValueError("Invalid author list")
        for author in authors:
            identifier(author)
        proposal = value.get("proposal_sha256")
        if proposal is not None and (
            not isinstance(proposal, str) or not SHA.fullmatch(proposal)
        ):
            raise ValueError("Invalid proposal event hash")
        # The request envelope is itself bound, including summary, proposer and field policy.
        public = {
            k: value[k]
            for k in (
                "schema",
                "scope",
                "id",
                "kind",
                "evidence",
                "summary",
                "proposed_by",
                "authored_by",
                "workload",
                "created_at_utc",
                "requested_by",
            )
            if k in value
        }
        return {
            **public,
            "bound": {
                **bound,
                "request": digest(value),
                **({"proposal": proposal} if proposal else {}),
            },
            "status": "pending",
            "proposed_by": proposed,
            "kind_version": kind.version,
            "item_sha256": digest(value),
        }

    def queue(self):
        result = []
        for path in sorted(self.directory.glob("*.json")):
            try:
                result.append(self.item(path.stem))
            except (ValueError, OSError, KeyError, TypeError):
                # Never reflect an invalid foreign-scope request's contents or paths.
                result.append(
                    {
                        "id": path.stem,
                        "scope": self.scope,
                        "status": "invalid",
                        "reason_code": "request-evidence-invalid",
                        "decidable": False,
                    }
                )
        return result
