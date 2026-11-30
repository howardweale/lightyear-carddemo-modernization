"""Synthetic review tests. Run only in the documented isolated Linux CI/reviewer fixture."""
from contextlib import redirect_stdout
from datetime import datetime, timezone
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import session6 as s
import test_stage2_dual_host as fixture


class MetadataTests(unittest.TestCase):
    def test_only_selected_leaf_and_only_digest_returned(self):
        bindings = dict.fromkeys(fixture.b.rx.writer.BINDINGS, "a"*64)
        bindings.update(source_commit="1"*40, source_tree="2"*40, input_commitment_sha256="b"*64)
        raw = fixture.raw(dict(schema="heldout-private-completion/1", count=64, cleanup=True,
                               bindings=bindings, sentinel="private-test")) + b"\n"
        with tempfile.TemporaryDirectory() as root:
            slot = Path(root) / ("answers-" + "a"*64)
            slot.mkdir(mode=0o700)
            vault = slot / "encrypted"
            vault.mkdir(mode=0o700)
            leaf = vault / "completion.json"
            leaf.write_bytes(raw)
            leaf.chmod(0o600)
            # No ciphertext exists. Hash only needs the exact original metadata file.
            output = io.StringIO()
            with redirect_stdout(output):
                data = s.completion_leaf(root, "a"*64)
                self.assertEqual(s.extract_digests(data, s.sha(raw)),
                                 dict(input_sha256="b"*64, bindings_sha256=s.sha(fixture.raw(bindings))))
            self.assertEqual(output.getvalue(), "")
            leaf.unlink()
            with self.assertRaises(FileNotFoundError):
                s.completion_leaf(root, "a"*64)
            leaf.symlink_to("/dev/null")
            with self.assertRaises(OSError):
                s.completion_leaf(root, "a"*64)

    def test_hash_checked_before_parse_including_trailing_lf(self):
        raw = b"synthetic bytes\n"
        with patch.object(s.json, "loads") as parse, self.assertRaises(ValueError):
            s.extract_digests(raw.rstrip(), s.sha(raw))
        parse.assert_not_called()

    def test_guard_absence_counts_dangling_entries(self):
        with tempfile.TemporaryDirectory() as folder:
            parent = Path(folder)
            keys = ("a"*64, "b"*64)
            s.guard_absence(parent, keys)
            (parent / ("public-repair-" + keys[1])).symlink_to("absent")
            with self.assertRaises(ValueError):
                s.guard_absence(parent, keys)


class LaunchTests(unittest.TestCase):
    def setUp(self):
        f = self.f = fixture.DualHostTests()
        self.addCleanup(f.doCleanups)
        f.setUp()
        f.e["custody"] = fixture.raw(dict(f.custody, operation_id=f.row["operation_id"]))
        f.row["pins"] = {k: s.sha(v) for k, v in f.e.items()}
        self.raw = fixture.raw(f.row)
        self.digest = s.sha(self.raw)
        # Synthetic command configuration is only for constructing the host. Preserve
        # the original measured profile and its authenticated receipt on f.host.
        self.command_profile = dict(f.host.p, binaries={})
        self.enterContext(patch.object(fixture.b.h1, "Commands", return_value=f.host.commands))
        self.enterContext(patch.object(fixture.b.h1, "Host", return_value=f.host))
        self.metadata = s.extract_digests(fixture.raw(f.complete)+b"\n", f.row["receiver"]["completion_sha256"])
        self.enterContext(patch.object(s, "mounted_pair", return_value=True))
        self.enterContext(patch.object(s, "guard_absence"))
        self.enterContext(patch.object(s, "AGE", s.sha(b"synthetic-age")))
        tmp = self.enterContext(tempfile.TemporaryDirectory())
        self.age = Path(tmp).resolve() / "synthetic-age"
        self.age.write_bytes(b"synthetic-age")
        self.age.chmod(0o500)
        f.read.side_effect = lambda path, *args: (b"synthetic-age" if path == self.age else
                                                  fixture.raw(f.complete) + b"\n")
        self.start = datetime.now(timezone.utc)

    def invoke(self, answer):
        f = self.f
        def type_digest():
            f.stores.assert_not_called()
            f.cipher.assert_not_called()
            return answer
        with patch.object(s, "terminal_input", side_effect=type_digest) as prompt, redirect_stdout(io.StringIO()):
            try:
                return s.attended(self.raw, self.digest, f.e, f.intent, self.command_profile, fixture.b,
                                  fixture.route, self.age, self.start, self.metadata)
            finally:
                self.prompts = prompt.call_count

    def test_changed_origin_with_self_consistent_receiver_refuses_before_prompt(self):
        f = self.f
        f.row["h2_origin_bindings"]["generator_sha256"] = "d"*64
        f.row["receiver"]["bindings_sha256"] = fixture.b.rx.writer.checked_binding(f.row["h2_origin_bindings"])
        self.assertNotEqual(f.row["receiver"]["bindings_sha256"], self.metadata["bindings_sha256"])
        self.raw = fixture.raw(f.row)
        self.digest = s.sha(self.raw)
        with self.assertRaises(ValueError):
            self.invoke(self.digest)
        self.assertEqual(self.prompts, 0)
        f.stores.assert_not_called()
        f.cipher.assert_not_called()

    def test_wrong_typed_digest_never_claims(self):
        with self.assertRaises(ValueError):
            self.invoke("0"*64)
        self.assertEqual(self.prompts, 1)
        self.f.stores.assert_not_called()
        self.f.cipher.assert_not_called()

    def test_changed_evidence_or_intent_refuses_before_prompt(self):
        for key in self.f.e:
            with self.subTest(role=key), patch.dict(self.f.e, {key: self.f.e[key]+b"X"}):
                with self.assertRaises(ValueError):
                    self.invoke(self.digest)
                self.assertEqual(self.prompts, 0)
        self.f.intent += b" "
        with self.assertRaises(ValueError):
            self.invoke(self.digest)
        self.assertEqual(self.prompts, 0)
        self.f.stores.assert_not_called()

    def test_issued_digest_enters_frozen_path_once_and_fault_is_terminal(self):
        with patch.object(fixture.route, "evaluate_private", wraps=fixture.route.evaluate_private) as run:
            with self.assertRaises(fixture.b.Refused):
                self.invoke(self.digest)
            self.assertEqual(self.prompts, 1)
            run.assert_called_once()
            self.assertEqual(run.call_args.kwargs["paid_intent"], self.f.intent)
            self.assertEqual(len(self.f.guards), 2)
            self.f.cipher.assert_called_once()  # Mock side effect, never a real open.


if __name__ == "__main__":
    unittest.main()
