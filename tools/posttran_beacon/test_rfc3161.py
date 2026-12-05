"""Produce only local synthetic RFC 3161 data in a temporary test directory."""
from datetime import datetime, timedelta, timezone
from pathlib import Path
import subprocess
import tempfile
import unittest

from asn1crypto import tsp
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.x509.oid import ExtendedKeyUsageOID, NameOID

from .evidence import timestamp
from .schema import Refused, digest


def fixture(path, raw, accuracy_seconds=2):
    now = datetime.now(timezone.utc)
    root_key = ec.derive_private_key(1, ec.SECP256R1())
    tsa_key = ec.derive_private_key(2, ec.SECP256R1())
    def name(label):
        return x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "public test " + label)])
    def builder(subject, key, serial):
        return (x509.CertificateBuilder().subject_name(name(subject)).issuer_name(name("root"))
                .public_key(key.public_key()).serial_number(serial).not_valid_before(now-timedelta(days=1))
                .not_valid_after(now+timedelta(days=1)))
    root = (builder("root",root_key,1).add_extension(x509.BasicConstraints(ca=True,path_length=0),True)
            .sign(root_key,hashes.SHA256()))
    tsa = (builder("tsa",tsa_key,2).add_extension(x509.BasicConstraints(ca=False,path_length=None),True)
           .add_extension(x509.ExtendedKeyUsage([ExtendedKeyUsageOID.TIME_STAMPING]),True)
           .sign(root_key,hashes.SHA256()))
    pem = serialization.Encoding.PEM
    roots = root.public_bytes(pem)
    (path/"ca.pem").write_bytes(roots)
    (path/"tsa.pem").write_bytes(tsa.public_bytes(pem))
    (path/"test.pem").write_bytes(tsa_key.private_bytes(pem,serialization.PrivateFormat.PKCS8,
                                                        serialization.NoEncryption()))
    (path/"serial").write_text("01\n")
    (path/"tsa.cnf").write_text("""[tsa]
default_tsa=local
[local]
serial=serial
signer_cert=tsa.pem
certs=ca.pem
signer_key=test.pem
signer_digest=sha256
default_policy=1.2.3.4.5
digests=sha256
accuracy=secs:{accuracy_seconds}
ordering=no
tsa_name=no
ess_cert_id_chain=no
ess_cert_id_alg=sha256
""".format(accuracy_seconds=accuracy_seconds))
    (path/"data").write_bytes(raw)
    def openssl(*args):
        subprocess.run(["openssl","ts",*args],cwd=path,check=True,capture_output=True)
    openssl("-query","-data","data","-sha256","-cert","-out","req")
    openssl("-reply","-config","tsa.cnf","-queryfile","req","-out","resp")
    policy = dict(ca_file_sha256=digest(roots),leaf_der_sha256=digest(tsa.public_bytes(
        serialization.Encoding.DER)),oid="1.2.3.4.5",absent_accuracy_bound_seconds=None)
    return (path/"req").read_bytes(), (path/"resp").read_bytes(), roots, policy


class TokenTest(unittest.TestCase):
    def test_signature_imprint_nonce_policy_and_time(self):
        raw = b"public dummy\n"
        with tempfile.TemporaryDirectory() as scratch:
            query, reply, roots, policy = fixture(Path(scratch),raw)
        future = int(datetime.now(timezone.utc).timestamp()) + 600
        self.assertTrue(timestamp(raw,query,reply,roots,policy,future))
        with self.assertRaisesRegex(Refused, "signed-accuracy-range"):
            timestamp(raw, query, reply, roots, policy, future, max_accuracy_seconds=1)
        for data, rules, deadline in ((b"altered",policy,future),(raw,dict(policy,oid="1.2.3"),future),
                (raw,dict(policy,ca_file_sha256="0"*64),future),(raw,policy,future-610)):
            with self.assertRaises(Refused):
                timestamp(data,query,reply,roots,rules,deadline)
        altered = tsp.TimeStampReq.load(query)
        altered["nonce"] = altered["nonce"].native + 1
        with self.assertRaisesRegex(Refused,"nonce"):
            timestamp(raw,altered.dump(),reply,roots,policy,future)
        response = tsp.TimeStampResp.load(reply)
        signer = response["time_stamp_token"]["content"]["signer_infos"][0]
        sig = signer["signature"].native
        signer["signature"] = sig[:-1] + bytes([sig[-1] ^ 1])
        with self.assertRaises(subprocess.CalledProcessError):
            timestamp(raw,query,response.dump(),roots,policy,future)

    def test_signed_one_second_inside_exclusive_deadline(self):
        raw = b"public one second"
        with tempfile.TemporaryDirectory() as scratch:
            req, resp, roots, policy = fixture(Path(scratch), raw, accuracy_seconds=1)
        ts = tsp.TimeStampResp.load(resp)["time_stamp_token"]["content"]["encap_content_info"]["content"].parsed
        instant = int(ts["gen_time"].native.timestamp())
        self.assertTrue(timestamp(raw, req, resp, roots, policy, instant+2, max_accuracy_seconds=1))
        with self.assertRaisesRegex(Refused, "tsa-late"):
            timestamp(raw, req, resp, roots, policy, instant+1, max_accuracy_seconds=1)
