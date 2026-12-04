from hashlib import sha256
from pathlib import Path
import tempfile
import unittest

from tools.posttran_private.admission import MEMBERS, canonical, verified_members


def digest(data):
    return sha256(data).hexdigest()


class AdmissionTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.members = {}
        for role in MEMBERS:
            raw = ("public-test/" + role + "/v1\n").encode()
            (self.root / role).write_bytes(raw)
            self.members[role] = {"bytes": len(raw), "sha256": digest(raw)}
        self.lock = self.encode()

    def encode(self):
        return canonical({"schema": "posttran-execution-lock/1", "domain": "public-test", "members": self.members})

    def enter(self, lock, domain="public-test"):
        return verified_members(self.root, lock, digest(self.lock), domain=domain)

    def test_exact_lock(self):
        with self.enter(self.lock) as opened:
            self.assertEqual(set(opened), set(MEMBERS))

    def test_each_changed_role_stops_before_use(self):
        effects = []
        for role in MEMBERS:
            with self.subTest(role=role):
                path = self.root / role
                original = path.read_bytes()
                path.write_bytes(original.replace(b"/v1", b"/v2"))
                with self.assertRaisesRegex(ValueError, role + "-pin"):
                    with self.enter(self.lock):
                        effects.append("seed-oracle-output")
                path.write_bytes(original)
        self.assertEqual(effects, [])

    def test_recomputed_lock(self):
        self.members["coverage"]["sha256"] = "0" * 64
        with self.assertRaisesRegex(ValueError, "lock-pin"):
            with self.enter(self.encode()):
                self.fail("seed reachable")

    def test_synthetic_lock_at_private_entry(self):
        with self.assertRaisesRegex(ValueError, "lock-domain"):
            with self.enter(self.lock, "private"):
                self.fail("claim reachable")


    def test_operator_output_uses_only_public_codes(self):
        import io
        from contextlib import redirect_stderr
        from tools.posttran_pair.cli import Arguments, Refusal, command
        from tools.posttran_private.admission import require

        def fail(error):
            raise error

        for action, code in (
            (lambda: require(False, "generator-pin"), "generator-pin"),
            (lambda: Arguments().parse_args(["--unreviewed-value"]), "arguments"),
            (lambda: fail(Refusal("unreviewed-value")), "operation-fault"),
            (lambda: fail(ValueError("generator-pin")), "operation-fault"),
            (lambda: fail(OSError("/private/unreviewed-value")), "operation-fault"),
        ):
            stderr = io.StringIO()
            with self.subTest(code=code), redirect_stderr(stderr):
                self.assertEqual(command("INTEL-GENERATION-REFUSED", action), 2)
                self.assertEqual(stderr.getvalue(), f"INTEL-GENERATION-REFUSED {code}\n")
