"""Candidate-only public fixtures. TLS is real and confined to a local socket pair."""
import json
import socket
import ssl
import threading
import unittest
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import Mock, patch

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.x509.oid import NameOID
from lightyear_control_tower import syn1_authority as route
from tools.posttran_beacon.schema import Refused, canonical, decode, digest
from . import contract, freeze, signer, test_deployment, test_harness


class FixtureTLS:
    def __init__(self, root):
        self.clients = {}
        self.pins = {}
        now = datetime.now(timezone.utc)
        root_key = ec.derive_private_key(101, ec.SECP256R1())
        issuer = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "public-ci-ca")])

        def cert(name, key, serial, ca=False):
            return (x509.CertificateBuilder().subject_name(name).issuer_name(issuer)
                    .public_key(key.public_key()).serial_number(serial)
                    .not_valid_before(now - timedelta(days=1)).not_valid_after(now + timedelta(days=1))
                    .add_extension(x509.BasicConstraints(ca=ca, path_length=None), critical=True)
                    .add_extension(x509.SubjectKeyIdentifier.from_public_key(key.public_key()), False)
                    .add_extension(x509.AuthorityKeyIdentifier.from_issuer_public_key(root_key.public_key()), False)
                    .add_extension(x509.KeyUsage(digital_signature=True, content_commitment=False,
                                                 key_encipherment=False, data_encipherment=False, key_agreement=False,
                                                 key_cert_sign=ca, crl_sign=ca, encipher_only=False,
                                                 decipher_only=False), True)
                    .add_extension(x509.SubjectAlternativeName([x509.DNSName(name.get_attributes_for_oid(NameOID.COMMON_NAME)[0].value)]), False)
                    .sign(root_key, hashes.SHA256()))

        pem = serialization.Encoding.PEM
        ca = cert(issuer, root_key, 1, True).public_bytes(pem).decode()
        for i, role in enumerate(("server", "off", "on", "unknown"), 2):
            key = ec.derive_private_key(101+i, ec.SECP256R1())
            leaf = cert(x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, role)]), key, i)
            keyfile, certfile = root / (role+".test-key"), root / (role+".crt")
            keyfile.write_bytes(key.private_bytes(pem, serialization.PrivateFormat.PKCS8,
                                                  serialization.NoEncryption()))
            certfile.write_bytes(leaf.public_bytes(pem))
            ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER if role == "server" else ssl.PROTOCOL_TLS_CLIENT)
            ctx.minimum_version = ssl.TLSVersion.TLSv1_3
            ctx.verify_mode = ssl.CERT_REQUIRED
            ctx.load_verify_locations(cadata=ca)
            ctx.load_cert_chain(str(certfile), str(keyfile))
            if role == "server":
                self.server = ctx
            else:
                self.clients[role] = ctx
                self.pins[role] = digest(leaf.public_bytes(serialization.Encoding.DER))

    def deliver(self, adapter, role, original):
        a, b = socket.socketpair()
        with a, b, ThreadPoolExecutor(max_workers=1) as pool:
            a.settimeout(5)
            b.settimeout(5)

            sent = threading.Event()

            def receive():
                with self.server.wrap_socket(a, server_side=True) as stream:
                    if not sent.wait(5):
                        raise TimeoutError("fixture-client")
                    return adapter.receive_terminal(stream)

            result = pool.submit(receive)
            with self.clients[role].wrap_socket(b, server_hostname="server") as stream:
                stream.sendall(len(original).to_bytes(4, "big") + original)
                sent.set()
                return result.result(timeout=8)


class SubscriptionAdapterTests(unittest.TestCase):
    def setUp(self):
        f = self.f = test_harness.PublicHarnessTests()
        self.addCleanup(f.doCleanups)
        f.setUp()
        # Independent Tower database. The harness fixture's older events are never reused.
        self.service = f.tower
        self.service.database = f.tmp / "candidate.sqlite"
        with self.service.connect() as db:
            db.execute("CREATE TABLE events(sequence INTEGER PRIMARY KEY, envelope TEXT NOT NULL)")
        with self.service.transaction() as db:
            self.anchor = self.service.append(db, "fixture_genesis", {}, {"kind":"fixture"})["content_sha256"]
        self.trust = SimpleNamespace(head=self.anchor, signed_only=True, public_key=self.service.public_key)
        self.authority = self.mock(route, "configured_authority", return_value=self.trust)
        self.tls = FixtureTLS(f.tmp)
        pins = json.loads((Path(__file__).parent/"build/inputs.json").read_bytes())
        module_pin = pins["source"]["src/lightyear_control_tower/syn1_authority.py"]
        self.assertEqual(module_pin, digest(Path(route.__file__).read_bytes()))
        config = canonical(dict(schema="syn1-tower-adapter/1", module_sha256=module_pin,
                                writers={a:self.tls.pins[a] for a in freeze.ARMS}))
        measured = self.fixture_members(f)
        candidate, review, wrapper = test_deployment.records(f.put, f.lock)
        candidate["members"].update(measured)
        candidate["members"]["installation_adapter"] = {"bytes":len(config), "sha256":f.put(config)}
        subject = f.put(candidate)
        review["candidate"] = subject
        for gate, old in list(review["gates"].items()):
            review["gates"][gate] = f.put(dict(decode(f.store[old]), candidate=subject))
        wrapper["deployment_review"] = f.put(review)
        self.lock_raw = canonical(wrapper)
        f.doc["execution_lock"] = digest(self.lock_raw)
        self.raw = canonical(f.doc)
        key = ec.derive_private_key(17, ec.SECP256R1())
        spki = key.public_key().public_bytes(serialization.Encoding.DER,
                                             serialization.PublicFormat.SubjectPublicKeyInfo)
        designation = patch.object(contract, "PUBLISHER", digest(spki))
        designation.start()
        self.addCleanup(designation.stop)
        self.env = signer.sign_commitment(self.raw, bindings=f.bindings, spki=spki,
                                          sign_der=lambda b:key.sign(b, ec.ECDSA(hashes.SHA256())))
        self.fence = f.put(dict(schema="syn1-legacy-fence/1", entitlement=f.doc["entitlement"], exclusive=True))
        self.install = SimpleNamespace(bindings=f.bindings, read=f.store.__getitem__, spki=spki,
                                       review_pin=wrapper["deployment_review"], venue_inputs=lambda _: {},
                                       verify_exclusive_entitlement=Mock(return_value=self.fence))
        self.venue = self.mock(route.venue, "audit", return_value={"commitment":digest(self.raw)})
        self.adapter = self.reopen()
        f.ctx = self.adapter.ctx
        f.now = test_harness.T

    def fixture_members(self, f):
        return {}

    def mock(self, obj, name, **kwargs):
        p = patch.object(obj, name, **kwargs)
        self.addCleanup(p.stop)
        return p.start()

    def reopen(self):
        return route.SubscriptionAdapter(self.service, self.install, self.raw, self.lock_raw)

    def events(self):
        with self.service.connect() as db:
            return self.service.events(db)

    def admit(self):
        issue = self.adapter.issue(self.env)
        self.trust.head = issue
        self.f.hold = self.adapter.reserve(self.env, issue)
        self.trust.head = self.f.hold
        self.f.now += 20

    def test_refresh_atomic_hold_and_replay_refusals(self):
        issue = self.adapter.issue(self.env)
        with self.assertRaisesRegex(Refused, "head-changed"):
            self.adapter.reserve(self.env, issue)
        self.trust.head = issue
        with self.assertRaisesRegex(Refused, "already-issued"):
            self.adapter.issue(self.env)
        with self.assertRaisesRegex(Refused, "issue-binding"):
            self.adapter.reserve(self.env, self.anchor)
        self.trust.head = self.adapter.reserve(self.env, issue)
        with self.assertRaisesRegex(Refused, "allowance-already-used"):
            self.reopen().reserve(self.env, issue)
        events = self.events()
        self.assertEqual([e["kind"] for e in events], ["fixture_genesis", freeze.ISSUE, freeze.HOLD])
        self.assertEqual(events[-1]["payload"]["allowances"], {"off":1,"on":1})

    def test_admission_refusals_write_nothing(self):
        for failure in ("trust", "backfill", "venue", "fence", "deadline", "publisher"):
            with self.subTest(failure=failure):
                self.f.now = self.f.doc["launch_before"] if failure == "deadline" else test_harness.T
                self.trust.signed_only = failure != "trust"
                self.authority.side_effect = ValueError("backfill") if failure == "backfill" else None
                self.venue.return_value = {"commitment":self.anchor if failure == "venue" else digest(self.raw)}
                self.install.verify_exclusive_entitlement.return_value = self.f.put(dict(
                    schema="syn1-legacy-fence/1", entitlement=self.f.doc["entitlement"], exclusive=failure != "fence"))
                env = canonical(dict(decode(self.env), signature_der_hex="00")) if failure == "publisher" else self.env
                with self.assertRaises(ValueError):
                    self.adapter.issue(env)
                self.assertEqual(len(self.events()), 1)

    def test_authenticated_terminal_replay_conflict_and_fence(self):
        self.admit()
        audit = self.f.audit("off")
        original = self.f.original("off", audit)
        with self.assertRaisesRegex(Refused, "peer-transport"):
            self.adapter.receive_terminal({"actor":"audit-A"})
        for role, label in (("on", "terminal-writer"), ("unknown", "peer-certificate")):
            with self.subTest(role=role), self.assertRaisesRegex(Refused, label):
                self.tls.deliver(self.adapter, role, original)
        ack = self.tls.deliver(self.adapter, "off", original)
        self.assertEqual(ack, self.tls.deliver(self.reopen(), "off", original))
        visible = dict(decode(self.f.store[audit["visible"]]), result=digest(b"changed"))
        changed = self.f.original("off", dict(audit, visible=self.f.put(visible)))
        with self.assertRaisesRegex(Refused, "terminal-conflict"):
            self.tls.deliver(self.adapter, "off", changed)
        self.f.now = self.f.doc["freeze_before"]
        with self.assertRaisesRegex(Refused, "closure-time"):
            self.tls.deliver(self.adapter, "on", self.f.original("on", self.f.audit("on")))
        self.assertEqual([e["kind"] for e in self.events()].count(freeze.CLOSE), 1)
