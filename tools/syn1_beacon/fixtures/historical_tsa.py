"""Public fixture TSA, valid only for historical replay. No service requests."""
from datetime import datetime, timedelta, timezone

from asn1crypto import cms, tsp, x509 as asncert
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.x509.oid import ExtendedKeyUsageOID, NameOID
from tools.posttran_beacon.schema import digest


class PublicTSA:
    def __init__(self, epoch):
        instant = datetime.fromtimestamp(epoch, timezone.utc)
        ca_key = ec.derive_private_key(101, ec.SECP256R1())
        self.key = ec.derive_private_key(103, ec.SECP256R1())
        ca = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "SYN1 PUBLIC FIXTURE CA")])
        leaf = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "SYN1 PUBLIC FIXTURE TSA")])
        def certificate(subject, key, serial, root):
            b = (x509.CertificateBuilder().issuer_name(ca).subject_name(subject)
                 .public_key(key.public_key()).serial_number(serial)
                 .not_valid_before(instant-timedelta(days=1)).not_valid_after(instant+timedelta(days=1))
                 .add_extension(x509.BasicConstraints(ca=root, path_length=None), critical=True)
                 .add_extension(x509.SubjectKeyIdentifier.from_public_key(key.public_key()), False)
                 .add_extension(x509.AuthorityKeyIdentifier.from_issuer_public_key(ca_key.public_key()), False))
            if not root:
                b = b.add_extension(x509.ExtendedKeyUsage([ExtendedKeyUsageOID.TIME_STAMPING]), True)
            return b.sign(ca_key, hashes.SHA256())
        self.roots = certificate(ca, ca_key, 1, True).public_bytes(serialization.Encoding.PEM)
        der = certificate(leaf, self.key, 2, False).public_bytes(serialization.Encoding.DER)
        self.leaf = asncert.Certificate.load(der)
        self.policy = dict(ca_file_sha256=digest(self.roots), leaf_der_sha256=digest(der),
                           oid="1.2.3.4.5", absent_accuracy_bound_seconds=None)

    def token(self, data, epoch):
        imprint = dict(hash_algorithm={"algorithm":"sha256"}, hashed_message=bytes.fromhex(digest(data)))
        query = tsp.TimeStampReq(dict(version="v1", message_imprint=imprint, nonce=41, cert_req=True))
        info = tsp.TSTInfo(dict(version="v1", policy=self.policy["oid"], message_imprint=imprint,
                               serial_number=3, gen_time=datetime.fromtimestamp(epoch, timezone.utc),
                               accuracy={"seconds":1}, nonce=41))
        attrs = cms.CMSAttributes([
            {"type":"content_type","values":["tst_info"]},
            {"type":"message_digest","values":[bytes.fromhex(digest(info.dump()))]},
            {"type":"signing_certificate_v2","values":[{"certs":[{"cert_hash":bytes.fromhex(self.policy["leaf_der_sha256"])}]}]},
        ])
        signer = dict(version="v1", sid={"issuer_and_serial_number":{"issuer":self.leaf.issuer,"serial_number":2}},
                      digest_algorithm={"algorithm":"sha256"}, signed_attrs=attrs,
                      signature_algorithm={"algorithm":"sha256_ecdsa"},
                      signature=self.key.sign(attrs.dump(), ec.ECDSA(hashes.SHA256())))
        signed = cms.SignedData(dict(version="v3",digest_algorithms=[{"algorithm":"sha256"}],
                                     encap_content_info={"content_type":"tst_info","content":info},
                                     certificates=[self.leaf],signer_infos=[signer]))
        reply = tsp.TimeStampResp(dict(status={"status":"granted"},
                                       time_stamp_token={"content_type":"signed_data","content":signed}))
        return query.dump(), reply.dump()
