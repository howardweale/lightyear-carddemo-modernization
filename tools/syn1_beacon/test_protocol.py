"""Public dummy metadata and historical Quicknet round 1 only. No case or source inputs."""
import base64
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import unittest

from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec

from tools.posttran_beacon.history import DOMAIN, History
from tools.posttran_beacon.schema import Refused, canonical, decode, digest
from . import contract as c
from .seed import verified_seed
from .venue import ENVELOPE, audit, history, statement


def fixture(n=7, *, oracle_profile="e35f9f87726c36d7c8878257b2244822cd9c4bb9afc87e510834ca73a834e76b"):
    study = {field: digest(field.encode()) for field in (
        "generator", "coverage_policy", "observation_contract", "source", "step_manifest", "preview_report")}
    study.update(schema="syn1-evaluator-designation/1", scenario_count=n,
                 oracle_profile=oracle_profile, arms={"off": "a"*64, "on": "b"*64})
    e = canonical(study)
    a = canonical(dict(schema="syn1-pair-entitlement/1", evaluator=digest(e), pair_serial=1,
                       holds={"off": 1, "on": 1}, combined_micro_usd=2))
    bindings = dict(entitlement_raw=a, approved_entitlement_sha256=digest(a),
                    evaluator_raw=e, reviewed_evaluator_sha256=digest(e))
    doc = dict(schema=c.SCHEMA, entitlement=digest(a), pair=c.pair_key(digest(a)), evaluator=digest(e),
               execution_lock="d"*64, venue_policy="e"*64, chain=c.QUICKNET, seed_rule=c.SEED_LABEL,
               round_rule=c.ROUND_RULE, launch_not_before=10, launch_before=20, freeze_before=30,
               disclosure="digest-only")
    return doc, bindings


class ContractTests(unittest.TestCase):
    def test_independent_count_and_arms(self):
        for n in (1, 7, 173):
            doc, bindings = fixture(n)
            self.assertEqual(c.validate(canonical(doc), **bindings), doc)
            for field in ("scenario_count", "arms", "coverage_policy", "generator", "oracle_profile"):
                data = decode(bindings["evaluator_raw"])
                data[field] = 0
                with self.assertRaisesRegex(Refused, "reviewed-evaluator"):
                    c.validate(canonical(doc), **dict(bindings, evaluator_raw=canonical(data)))

        # Keep all outer hashes consistent while changing only the designated profile.
        doc, bindings = fixture(oracle_profile="e35f9f87" + "0" * 56)
        with self.assertRaisesRegex(Refused, "^oracle-profile$"):
            c.validate(canonical(doc), **bindings)

    def test_placeholders_replay_and_round_selection_refused(self):
        doc, bindings = fixture()
        for change in ({"schema": "posttran-beacon-commitment/3"}, {"reveal_round": 5},
                       {"round_rule": "next-available"}, {"pair": "f"*64}, {"execution_lock": "pending"},
                       {"seed_rule": "POSTTRAN-BEACON-SEED-v1"}, {"freeze_before": 19}):
            with self.subTest(change=change), self.assertRaises(Refused):
                c.validate(canonical(dict(doc, **change)), **bindings)
        with self.assertRaisesRegex(Refused, "approved-entitlement"):
            c.validate(canonical(doc), **dict(bindings, approved_entitlement_sha256="f"*64))


def signed(raw, scalar=1):
    # Public test scalar from the existing venue suite. No device or credentials.
    sig = ec.derive_private_key(scalar, ec.SECP256R1()).sign(DOMAIN + raw, ec.ECDSA(hashes.SHA256()))
    return canonical(dict(schema=ENVELOPE, statement_b64=base64.b64encode(raw).decode(),
                          signature_der_hex=sig.hex()))


class VenueTests(unittest.TestCase):
    def test_history_rejects_duplicate_even_at_another_path(self):
        doc, _ = fixture()
        raw = canonical(doc)
        key = ec.derive_private_key(1, ec.SECP256R1()).public_key()
        with TemporaryDirectory() as tmp:
            repo = Path(tmp)
            def git(*args):
                return subprocess.check_output(["git", "-C", tmp, "-c", "user.name=Public",
                    "-c", "user.email=public@example.invalid", "-c", "commit.gpgsign=false",
                    "-c", "core.autocrlf=false", *args]).decode().strip()
            git("init", "-b", "main")
            git("commit", "--allow-empty", "-m", "genesis")
            genesis = git("rev-parse", "HEAD")
            p = repo / "pairs" / doc["pair"]
            p.mkdir(parents=True)
            (p/"COMMITMENT.json").write_bytes(raw)
            (p/"COMMITMENT.json.signed.json").write_bytes(signed(raw))
            git("add", ".")
            git("commit", "-m", "dummy")
            def check():
                return history(History(repo), doc, raw, key, genesis, git("rev-parse","HEAD"), (), genesis)
            self.assertEqual(check(), f"pairs/{doc['pair']}/COMMITMENT.json")
            (repo/"other.json").write_bytes(signed(canonical(dict(doc, freeze_before=31))))
            git("add", "other.json")
            git("commit", "-m", "conflict")
            with self.assertRaisesRegex(Refused, "duplicate-commitment"):
                check()

    def test_wrong_publisher_and_relabelled_envelope(self):
        doc, _ = fixture()
        raw = canonical(doc)
        key = ec.derive_private_key(1, ec.SECP256R1()).public_key()
        self.assertIsNone(statement(signed(raw, 2), key, doc))
        env = decode(signed(raw))
        env["schema"] = "posttran-beacon-signed/1"
        with self.assertRaisesRegex(Refused, "signed-envelope"):
            statement(canonical(env), key, doc)

    def test_venue_cannot_supply_its_own_policy_pin(self):
        doc, bindings = fixture()
        with self.assertRaisesRegex(Refused, "review-pins"):
            audit(canonical(doc), bindings=bindings, repo_path=None, spki=b"", policy_raw=b"{}",
                  observations_raw=b"{}", observations_pin="e"*64, files={})


class SeedTests(unittest.TestCase):
    @unittest.skipUnless(os.environ.get("SYN1_PUBLIC_QUICKNET"), "native fixture is built by the SYN1 CI job")
    def test_real_native_verifier_and_syn1_vector(self):
        binary = Path(os.environ["SYN1_PUBLIC_QUICKNET"])
        sha = digest(binary.read_bytes())
        chain = dict(hash=c.QUICKNET, genesis=1692803367, period=3, scheme="bls-unchained-g1-rfc9380",
            public_key="83cf0f2896adee7eb8b5f01fcad3912212c437e0073e911fb90022d3e760183c8c4b450b6a0a6c3ac6a5776a2d1064510d1fec758c921cc22b0e17e63aaf4bcb5ed66304de9cf809bd274ca73bab4af5a6e9c76a4bc09e76eae8991ef5ece45a")
        pulse = dict(round=1, signature="b55e7cb2d5c613ee0b2e28d6750aabbb78c39dcc96bd9d38c2c2e12198df95571de8e8e402a0cc48871c7089a2b3af4b")
        self.assertEqual(verified_seed(binary, sha, chain, "0"*64, 1, pulse).hex(),
                         "ed4fe66c5073e7ae26edbcce3bc297bf4d4f9f014511f4c37c7d9df17fd5c0f8")
        for r, p in [(2, pulse), (2, dict(pulse, round=2)), (1, dict(pulse, randomness="0"*64))]:
            with self.assertRaises(Refused):
                verified_seed(binary, sha, chain, "0"*64, r, p)
