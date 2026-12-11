"""Opt-in SYN1 protocol for a trusted Tower host. No route registration or device access.

Construction inputs belong to the installation; a request cannot choose its own
review pin, publisher, trust pointer, peer mapping, venue evidence or fencing verifier.
"""
import ssl
from pathlib import Path

from lightyear_factory.tower_authority import configured_authority
from tools.posttran_beacon.schema import decode, digest, fields, pin, require
from tools.syn1_beacon import freeze, signer, venue
from tools.syn1_beacon.terminal import record, retained


class SubscriptionAdapter:
    def __init__(self, service, installation, raw, lock_raw):
        self.service = service
        self.installation = installation
        self.raw = raw
        self.ctx = freeze.Context(raw, installation.bindings, lock_raw, installation.read,
                                  deployment_review=installation.review_pin)
        require(self.ctx.deployment_review is not None, "review-required")
        review = record(installation.read, installation.review_pin)
        candidate = record(installation.read, review["candidate"])
        member = candidate["members"]["installation_adapter"]
        descriptor = retained(installation.read, member["sha256"])
        require(len(descriptor) == member["bytes"], "adapter-length")
        config = decode(descriptor)
        fields(config, ("schema", "module_sha256", "writers"))
        require(config["schema"] == "syn1-tower-adapter/1"
                and config["module_sha256"] == digest(Path(__file__).read_bytes()), "adapter-module")
        fields(config["writers"], freeze.ARMS)
        self.peers = {}
        for arm, cert in config["writers"].items():
            pin(cert)
            require(cert not in self.peers, "peer-alias")
            self.peers[cert] = freeze.service_actor(self.ctx.lock["writers"][arm])

    def _admission(self, envelope):
        install = self.installation
        signer.verify_envelope(self.raw, envelope, bindings=install.bindings, spki=install.spki)
        result = venue.audit(self.raw, bindings=install.bindings, spki=install.spki,
                             **install.venue_inputs(self.ctx.commitment))
        require(result["commitment"] == self.ctx.commitment, "venue-subject")
        entitlement = self.ctx.doc["entitlement"]
        fence = record(install.read, install.verify_exclusive_entitlement(entitlement))
        fields(fence, ("schema", "entitlement", "exclusive"))
        require(fence["schema"] == "syn1-legacy-fence/1" and fence["entitlement"] == entitlement
                and fence["exclusive"] is True, "legacy-fence")
        # Reads the independent consumer configuration and verifies its backfill.
        authority = configured_authority()
        require(authority is not None and authority.signed_only
                and authority.public_key == self.service.public_key
                and digest(authority.public_key) == self.ctx.lock["tower_key"]
                and self.service.scope == "factory", "governing-authority")
        return authority

    def _append(self, envelope, kind, issue_sha=None):
        authority = self._admission(envelope)
        ctx = self.ctx
        actor = freeze.service_actor(ctx.lock["authority"])
        with self.service.transaction() as db:
            events = self.service.events(db)
            require(events and events[-1]["content_sha256"] == authority.head, "head-changed")
            issues = ctx.relevant(events, freeze.ISSUE)
            require(not ctx.relevant(events, freeze.HOLD) and not ctx.relevant(events, freeze.CLOSE),
                    "allowance-already-used")
            payload = ctx.issue_payload()
            if kind == freeze.ISSUE:
                require(not issues, "already-issued")
            else:
                require(len(issues) == 1 and issues[0]["content_sha256"] == issue_sha
                        and issues[0]["actor"] == actor and issues[0]["payload"] == payload,
                        "issue-binding")
                payload = ctx.reservation_payload(issue_sha)
            event = self.service.append(db, kind, payload, actor)
            # Check the actual persisted timestamp before the transaction can commit.
            when = freeze.event_time(event)
            require(ctx.doc["launch_not_before"] <= when < ctx.doc["launch_before"], "admission-window")
            if kind == freeze.HOLD:
                ctx.reservation([*events, event])
            return event["content_sha256"]

    def issue(self, envelope):
        return self._append(envelope, freeze.ISSUE)

    def reserve(self, envelope, issue_sha):
        pin(issue_sha)
        return self._append(envelope, freeze.HOLD, issue_sha)

    def receive_terminal(self, connection):
        """Read the original from the same authenticated TLS session that names its writer."""
        require(isinstance(connection, ssl.SSLSocket) and connection.server_side
                and connection.context.verify_mode == ssl.CERT_REQUIRED
                and connection.version() == "TLSv1.3", "peer-transport")
        cert = connection.getpeercert(binary_form=True)
        require(cert and digest(cert) in self.peers, "peer-certificate")
        peer = self.peers[digest(cert)]
        size = int.from_bytes(_read_exact(connection, 4), "big")
        require(0 < size <= 64 * 1024, "terminal-frame-size")
        original = _read_exact(connection, size)
        return freeze.deliver(self.ctx, self.service, peer, original)


def _read_exact(connection, size):
    data = bytearray()
    while len(data) < size:
        chunk = connection.recv(size - len(data))
        require(chunk, "terminal-frame-eof")
        data.extend(chunk)
    return bytes(data)
