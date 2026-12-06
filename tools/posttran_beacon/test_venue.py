"""Public, offline fixtures. Test scalars 1 and 2 are public constants."""
import base64
from datetime import datetime, timezone
from pathlib import Path
import subprocess
import tempfile
import unittest

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from opentimestamps.core.notary import BitcoinBlockHeaderAttestation, PendingAttestation
from opentimestamps.core.op import OpSHA256
from opentimestamps.core.serialize import BytesSerializationContext
from opentimestamps.core.timestamp import DetachedTimestampFile, Timestamp

from .evidence import archive, ots_status
from .history import DOMAIN, History, publisher
from .schema import ENVELOPE, FUNDING, PIN_FIELDS, PLAN, FREEZE, Refused, canonical, digest, freeze, pair_key, plan


def document():
    return dict(schema=PLAN, funding=FUNDING, pair=pair_key(FUNDING), venue_id=100, case_count=64,
                chain=dict(hash="b"*64, public_key="aa"*48, scheme="bls-unchained-g1-rfc9380",
                           genesis=1700000000, period=30), order_round=5, freeze_before=1700000900,
                reveal_round=4000, pins={k:"c"*64 for k in PIN_FIELDS}, disclosure="digest-only",
                seed_rule="POSTTRAN-BEACON-SEED-v1", order_rule="O-last-byte-low-bit-1-on-first")


def envelope(raw, scalar=1):
    key = ec.derive_private_key(scalar, ec.SECP256R1())
    signature = key.sign(DOMAIN + raw, ec.ECDSA(hashes.SHA256()))
    return canonical(dict(schema=ENVELOPE, statement_b64=base64.b64encode(raw).decode(),
                          signature_der_hex=signature.hex()))


class VenueTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.repo = Path(temporary.name)
        self.git("init", "-b", "main")
        self.genesis = self.commit("genesis")
        self.raw = canonical(document())
        spki = ec.derive_private_key(1, ec.SECP256R1()).public_key().public_bytes(
            serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
        self.key = publisher(spki, digest(spki))
        self.folder = self.repo/"pairs"/pair_key(FUNDING)
        self.folder.mkdir(parents=True)
        (self.folder/"COMMITMENT.json").write_bytes(self.raw)
        (self.folder/"COMMITMENT.json.signed.json").write_bytes(envelope(self.raw))
        self.first = self.commit("publication")

    def git(self, *args):
        return subprocess.check_output(["git", "-c", "user.name=Fixture", "-c",
            "user.email=fixture@example.invalid", "-c", "commit.gpgsign=false",
            "-c", "core.autocrlf=false", "-C", str(self.repo), *args])

    def commit(self, message):
        self.git("add", ".")
        self.git("commit", "--allow-empty", "-m", message)
        return self.git("rev-parse", "HEAD").decode().strip()

    def audit(self, prior=None, external=()):
        return History(self.repo).audit(branch="main", genesis=self.genesis, prior=prior or self.first,
            tip=self.git("rev-parse","HEAD").decode().strip(), key=self.key, expected={PLAN:self.raw},
            external=external)

    def test_identical_redelivery_and_foreign_forgery(self):
        self.assertEqual(self.audit(external=[envelope(self.raw), envelope(
            canonical(dict(document(), order_round=6)),2)]), {PLAN:digest(self.raw)})

    def test_second_plan_removed_alias_and_external(self):
        second = envelope(canonical(dict(document(), order_round=6)))
        with self.assertRaisesRegex(Refused, "duplicate"):
            self.audit(external=[second])
        path = self.repo/"other-name"
        path.write_bytes(second)
        self.commit("second")
        path.unlink()
        self.commit("removed")
        with self.assertRaisesRegex(Refused, "duplicate"):
            self.audit()

    def test_history_rewrite_and_wrong_publisher(self):
        with self.assertRaisesRegex(Refused, "history-replaced"):
            self.audit("0"*40)
        (self.folder/"COMMITMENT.json.signed.json").write_bytes(envelope(self.raw,2))
        self.commit("replaced")
        with self.assertRaisesRegex(Refused, "pair-path-replaced"):
            self.audit()

    def test_plan_schedule_canonical_and_freeze(self):
        self.assertEqual(pair_key(FUNDING), "9e2864868605673b9a8c70e674d4c02b98a2f6664d6801dd2f1c16359fd4125e")
        self.assertEqual(digest(self.raw), "86a9903593007a904a64533681becf45de3cc4f48b24e62a047b598928e6f7b7")
        self.assertEqual(plan(self.raw)[1],1700000120)
        for bad in (self.raw.rstrip(), canonical(dict(document(),reveal_round=100)),
                    canonical(dict(document(),pair="a"*64)), canonical(dict(document(),order_round=True))):
            with self.assertRaises(Refused):
                plan(bad)
        arm = dict(operation="0"*64, status="PUBLIC_COMPLETE_HIDDEN_PENDING", jar="a"*64,
                   build="b"*64,lineage="c"*64,public_result="d"*64,models_closed="e"*64,
                   provider_closed="f"*64,spend="1"*64)
        off = dict(arm,operation="2"*64,status="PUBLIC_FAIL",jar=None,build=None,lineage=None)
        row = dict(schema=FREEZE,commitment_sha256=digest(self.raw),pair=pair_key(FUNDING),
                   funding=FUNDING,tower_closure="3"*64,arms={"graph-on":arm,"graph-off":off})
        self.assertEqual(freeze(canonical(row), self.raw),row)
        with self.assertRaises(Refused):
            freeze(canonical(dict(row,commitment_sha256="0"*64)),self.raw)

    def test_wayback_original_and_exclusive_cutoff(self):
        url = "https://raw.githubusercontent.com/example/venue/main/pairs/fixture/COMMITMENT.json"
        observation = dict(live_url=url, replay_url="https://web.archive.org/web/20261201090000id_/"+url,
                           live_status=200,replay_status=200,live_redirects=[],replay_redirects=[])
        t = int(datetime(2026,12,1,9,tzinfo=timezone.utc).timestamp())
        self.assertEqual(archive(self.raw,self.raw,self.raw,observation,url,t+3),observation["replay_url"])
        for body, obs, cutoff in ((b"<html>",observation,t+3), (self.raw,observation,t),
               (self.raw,dict(observation,replay_redirects=[url]),t+3),
               (self.raw,dict(observation,replay_status=404),t+3)):
            with self.assertRaises(Refused):
                archive(self.raw,self.raw,body,obs,url,cutoff)

    def test_pending_vs_confirmed_and_wrong_merkle_root(self):
        leaf = bytes.fromhex(digest(self.raw))
        stamp = Timestamp(leaf)
        calendar = "https://calendar.example.invalid"
        stamp.attestations.add(PendingAttestation(calendar))
        def encode():
            ctx = BytesSerializationContext()
            DetachedTimestampFile(OpSHA256(),stamp).serialize(ctx)
            return ctx.getbytes()
        self.assertEqual(ots_status(self.raw,encode(),{},[calendar],False),"calendar-pending")
        with self.assertRaisesRegex(Refused,"ots-unconfirmed"):
            ots_status(self.raw,encode(),{},[calendar],True)
        with self.assertRaisesRegex(Refused,"ots-imprint"):
            ots_status(b"other",encode(),{},[calendar],False)
        stamp.attestations.add(BitcoinBlockHeaderAttestation(25))
        # Offline synthetic header supplied as an independent test trust input.
        header = bytes(36) + leaf + bytes(12)
        self.assertEqual(ots_status(self.raw,encode(),{"25":header.hex()},[calendar],True),"bitcoin-verified")
        with self.assertRaisesRegex(Refused,"ots-merkle-root"):
            ots_status(self.raw,encode(),{"25":"00"*80},[calendar],True)

    def test_offline_reservation_command_and_capture_tamper(self):
        from types import SimpleNamespace
        from .audit import audit
        from .test_rfc3161 import fixture
        with tempfile.TemporaryDirectory() as temp:
            evidence = Path(temp)
            name = "COMMITMENT.json"
            spki = self.key.public_bytes(serialization.Encoding.DER,
                                        serialization.PublicFormat.SubjectPublicKeyInfo)
            (evidence/"publisher.spki").write_bytes(spki)
            sec = int(datetime.now(timezone.utc).timestamp())
            # Schedule in the future relative to the synthetic TSA clock.
            data = document()
            data["chain"]["genesis"] = sec + 86400
            data["freeze_before"] = sec + 87000
            raw = canonical(data)
            (evidence/name).write_bytes(raw)
            # Fresh entitled history for this independent fixture.
            self.git("checkout","--detach",self.genesis)
            self.git("switch","-c","fixture")
            self.folder.mkdir(parents=True,exist_ok=True)
            (self.folder/name).write_bytes(raw)
            (self.folder/(name+".signed.json")).write_bytes(envelope(raw))
            tip = self.commit("fixture publication")
            self.git("branch","-f","main",tip)
            proof_dir = evidence/(name+".proof")
            proof_dir.mkdir()
            query, response, roots, tsa = fixture(proof_dir, raw)
            (evidence/"tsa-ca.pem").write_bytes(roots)
            cal = "https://calendar.example.invalid"
            stamp = Timestamp(bytes.fromhex(digest(raw)))
            stamp.attestations.add(PendingAttestation(cal))
            ctx = BytesSerializationContext()
            DetachedTimestampFile(OpSHA256(), stamp).serialize(ctx)
            ots = ctx.getbytes()
            for dest, blob in (("request.tsq",query),("response.tsr",response),("proof.ots",ots),
                               ("live.bin",raw),("wayback.bin",raw)):
                (proof_dir/dest).write_bytes(blob)
            repo = "example/venue"
            url = f"https://raw.githubusercontent.com/{repo}/main/pairs/{pair_key(FUNDING)}/{name}"
            capture = datetime.fromtimestamp(sec, timezone.utc).strftime("%Y%m%d%H%M%S")
            http = dict(live_url=url,replay_url=f"https://web.archive.org/web/{capture}id_/{url}",
                        live_status=200,replay_status=200,live_redirects=[],replay_redirects=[])
            policy = canonical(dict(repository=repo,repository_id=100,branch="main",genesis=self.genesis,
                publisher_spki_sha256=digest(spki),tsa=tsa,calendars=[cal]))
            obs = canonical(dict(repository=repo,repository_id=100,branch="main",anonymous=True,
                protected=True,force_push_blocked=True,deletion_blocked=True,admins_enforced=True,
                tip=tip,previously_retained_tip=self.genesis,bitcoin_headers={},files={name:{
                    "tsa_status_at_issuance":"verified-good","wayback_body_sha256":digest(raw),
                    "live_body_sha256":digest(raw),"ots_proof_sha256":digest(ots),"http":http}}))
            args = SimpleNamespace(repository=self.repo,evidence=evidence,policy=evidence/"policy",
                policy_sha256=digest(policy),observations=evidence/"observed",observations_sha256=digest(obs),
                plan_sha256=digest(raw),phase="reservation",extra_signed=[])
            args.policy.write_bytes(policy)
            args.observations.write_bytes(obs)
            self.assertEqual(audit(args)["files"][name]["ots"],"calendar-pending")
            (proof_dir/"wayback.bin").write_bytes(b"rewritten")
            with self.assertRaisesRegex(Refused,"archive-payload"):
                audit(args)

    def test_unsigned_tower_freeze_at_canonical_path(self):
        from .mandate import mandate
        from .schema import FREEZE_V2, PLAN_V2
        from .test_mandate import example
        # Isolate the v2 entitlement from this class's historical v1 fixture.
        self.git("checkout", "--detach", self.genesis)
        self.git("switch", "-c", "unsigned-freeze")
        self.folder.mkdir(parents=True)
        raw = canonical(example())
        mandate(raw)
        (self.folder/"COMMITMENT.json").write_bytes(raw)
        (self.folder/"COMMITMENT.json.signed.json").write_bytes(envelope(raw))
        first = self.commit("mandate")
        freeze_bytes = b"independent projection under test\n"
        (self.folder/"PAIR-FREEZE.json").write_bytes(freeze_bytes)
        tip = self.commit("automatic freeze")
        self.git("branch", "-f", "main", tip)
        def read(external=()):
            return History(self.repo).audit(branch="main", genesis=self.genesis, prior=first,
                tip=tip, key=self.key, expected={PLAN_V2:raw, FREEZE_V2:freeze_bytes}, external=external)
        self.assertEqual(read()[FREEZE_V2], digest(freeze_bytes))
        with self.assertRaisesRegex(Refused, "duplicate"):
            read([envelope(self.raw)])

        with self.assertRaisesRegex(Refused, "unexpected-human-freeze"):
            read([envelope(canonical({"schema":FREEZE, "funding":FUNDING, "pair":pair_key(FUNDING)}))])
