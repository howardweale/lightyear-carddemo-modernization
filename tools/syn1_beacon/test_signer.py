import unittest
from unittest.mock import Mock, patch

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from tools.posttran_beacon.history import DOMAIN
from tools.posttran_beacon.schema import Refused, canonical, decode, digest
from . import contract, signer, test_harness, venue


class SignerTests(unittest.TestCase):
    def setUp(self):
        fixture = test_harness.PublicHarnessTests()
        self.addCleanup(fixture.doCleanups)
        fixture.setUp()
        self.raw = canonical(fixture.doc)
        self.bindings = fixture.bindings
        self.key = ec.derive_private_key(17, ec.SECP256R1())  # Public test vector only.
        self.spki = self.key.public_key().public_bytes(
            serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
        self.args = dict(bindings=self.bindings, spki=self.spki)
        designation = patch.object(contract, "PUBLISHER", digest(self.spki))
        designation.start()
        self.addCleanup(designation.stop)

    def test_once_and_compatible_with_venue_reader(self):
        callback = Mock(side_effect=lambda b: self.key.sign(b, ec.ECDSA(hashes.SHA256())))
        envelope = signer.sign_commitment(self.raw, **self.args, sign_der=callback)
        callback.assert_called_once_with(DOMAIN + self.raw)
        self.assertEqual(venue.statement(envelope, self.key.public_key(), decode(self.raw)), self.raw)
        other = canonical(dict(decode(self.raw), freeze_before=decode(self.raw)["freeze_before"] + 1))
        with self.assertRaises(Refused):
            signer.verify_envelope(other, envelope, **self.args)
        legacy = canonical(dict(decode(envelope), schema="posttran-beacon-signed/1"))
        with self.assertRaises(Refused):
            signer.verify_envelope(self.raw, legacy, **self.args)

    def test_invalid_inputs_never_invoke_signer(self):
        callback = Mock()
        legacy = canonical(dict(decode(self.raw), schema="posttran-beacon-commitment/3"))
        for raw, key in ((legacy, self.spki), (self.raw.rstrip(), self.spki), (self.raw, b"wrong")):
            with self.subTest(raw_size=len(raw)), self.assertRaises(Refused):
                signer.sign_commitment(raw, bindings=self.bindings, spki=key, sign_der=callback)
        callback.assert_not_called()

    def test_wrong_domain_key_and_malformed_signature(self):
        other = ec.derive_private_key(18, ec.SECP256R1())
        for callback in (lambda _: self.key.sign(self.raw, ec.ECDSA(hashes.SHA256())),
                         lambda b: other.sign(b, ec.ECDSA(hashes.SHA256())), lambda _: b"x"):
            with self.subTest(), self.assertRaises(Refused):
                signer.sign_commitment(self.raw, **self.args, sign_der=callback)
