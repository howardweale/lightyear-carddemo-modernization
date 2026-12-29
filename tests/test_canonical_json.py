"""The bytes behind hashes and signatures must not change, and must come from one place."""

from __future__ import annotations

import ast
import hashlib
import json
import math
import unittest
from collections import Counter
from collections.abc import Callable
from pathlib import Path
from types import MappingProxyType
from typing import Any

from lightyear_audit import contracts as audit_contracts
from lightyear_common.canonical_json import canonical_bytes, canonical_digest
from lightyear_control_tower import operational
from lightyear_data import cloudbank_production_qualification, cloudbank_publication
from lightyear_knowledge_graph import capability, developer, evidence_pack, inputs, model, ontology
from lightyear_pilot import analysis, pilot
from lightyear_readiness import asm, cics_vsam, ims
from lightyear_runtime import adapters
from lightyear_runtime import contracts as runtime_contracts


ROOT = Path(__file__).resolve().parents[1]
COPIES = ROOT / "tests/fixtures/canonical-json-copies.json"
SCANNED = ("src", "tools", "extensions")

SAMPLE = {"é": "\u2028", "b": [1.5, True, None], "a": {"z": -0.0, "y": "/<"}}
ESCAPED = b'{"a":{"y":"/<","z":-0.0},"b":[1.5,true,null],"\\u00e9":"\\u2028"}'
UNESCAPED = b'{"a":{"y":"/<","z":-0.0},"b":[1.5,true,null],"\xc3\xa9":"\xe2\x80\xa8"}'

RECORD = {
    **SAMPLE,
    "nodes": [],
    "edges": [],
    "limit": math.inf,
    "content_sha256": "0" * 64,
    "signature": {"value": "é"},
    "extra": 1,
}
HASH, SIGNED = ("content_sha256",), ("content_sha256", "signature")

# Helpers with one shared formula, and the keys each one leaves out. Some call the shared
# function already. The others are pinned here, so that switching them later is safe.
WHOLE: tuple[Callable[[Any], str], ...] = (
    cloudbank_production_qualification._stable_hash,
    ontology.ontology_hash,
    asm._json_sha,
    cics_vsam._json_sha,
    ims._json_sha,
    adapters._receipt_identity,
)
FIXED: tuple[tuple[Callable[[Any], str], tuple[str, ...]], ...] = (
    (cloudbank_publication._digest, SIGNED),
    (capability._canonical_hash, HASH),
    (capability._unsigned_hash, SIGNED),
    (developer._canonical_hash, HASH),
    (inputs.canonical_hash, HASH),
    (analysis._canonical_hash, HASH),
)
CHOSEN: tuple[Callable[..., str], ...] = (
    audit_contracts.canonical_hash,
    operational._canonical_hash,
    pilot.canonical_hash,
    cics_vsam.canonical_hash,
    runtime_contracts.canonical_hash,
)


def earlier_digest(value: Any, without: tuple[str, ...] = ()) -> str:
    """The formula these helpers used before the shared function, kept here on purpose."""
    if without:
        value = {key: item for key, item in value.items() if key not in without}
    return hashlib.sha256(json.dumps(value, sort_keys=True, separators=(",", ":")).encode("utf-8")).hexdigest()


def copies() -> Counter[str]:
    """Count direct calls that build sorted, compact JSON, outside the shared function."""
    found: Counter[str] = Counter()
    for folder in SCANNED:
        for path in sorted((ROOT / folder).rglob("*.py")):
            name = path.relative_to(ROOT).as_posix()
            if name == "src/lightyear_common/canonical_json.py":
                continue
            source = path.read_text(encoding="utf-8")
            if "sort_keys" not in source:
                continue
            for call in ast.walk(ast.parse(source)):
                if not isinstance(call, ast.Call):
                    continue
                if "dumps" in (getattr(call.func, "attr", None), getattr(call.func, "id", None)):
                    options = {item.arg: ast.unparse(item.value) for item in call.keywords}
                    if options.get("sort_keys") == "True" and options.get("separators") == "(',', ':')":
                        found[name] += 1
    return found


class CanonicalJsonTests(unittest.TestCase):
    def test_every_option_has_exact_bytes(self) -> None:
        for ascii_only, body in ((True, ESCAPED), (False, UNESCAPED)):
            for newline, end in ((False, b""), (True, b"\n")):
                for allow_nan in (False, True):
                    with self.subTest(ascii_only=ascii_only, newline=newline, allow_nan=allow_nan):
                        self.assertEqual(
                            body + end,
                            canonical_bytes(SAMPLE, ascii_only=ascii_only, newline=newline, allow_nan=allow_nan),
                        )

    def test_numbers_outside_json_are_refused_unless_a_record_already_has_them(self) -> None:
        for value in (math.nan, math.inf, -math.inf):
            with self.subTest(value=value), self.assertRaises(ValueError):
                canonical_bytes({"n": value})
        self.assertEqual(b'{"n":NaN}', canonical_bytes({"n": math.nan}, allow_nan=True))

    def test_digest_leaves_out_only_the_named_top_level_keys(self) -> None:
        value = {"keep": {"signature": 1}, "signature": 2}
        self.assertEqual(hashlib.sha256(b'{"keep":{"signature":1}}').hexdigest(),
                         canonical_digest(value, without=("signature",)))
        self.assertEqual({"keep": {"signature": 1}, "signature": 2}, value)

    def test_helpers_keep_their_earlier_digests(self) -> None:
        for helper in WHOLE:
            with self.subTest(helper=f"{helper.__module__}.{helper.__name__}"):
                self.assertEqual(earlier_digest(RECORD), helper(RECORD))
        for helper, without in FIXED:
            with self.subTest(helper=f"{helper.__module__}.{helper.__name__}"):
                self.assertEqual(earlier_digest(RECORD, without), helper(RECORD))
        for helper in CHOSEN:
            with self.subTest(helper=f"{helper.__module__}.{helper.__name__}"):
                self.assertEqual(earlier_digest(RECORD), helper(RECORD))
                self.assertEqual(earlier_digest(RECORD, SIGNED), helper(RECORD, set(SIGNED)))
                self.assertEqual(earlier_digest(RECORD), helper(MappingProxyType(RECORD)))

    def test_graph_helpers_keep_their_earlier_digests(self) -> None:
        body = {key: value for key, value in RECORD.items() if key != "content_sha256"}
        expected = earlier_digest(model.semantic_content(body))
        self.assertEqual(expected, model.graph_hash(RECORD))
        self.assertEqual(expected, evidence_pack.evidence_pack_hash(RECORD))
        item = {"confidence": 1.0, "line_end": 2, "line_start": 1, "method": "é", "path": "a", "source_id": "s"}
        self.assertEqual(earlier_digest(item), evidence_pack.evidence_key({**item, "other": 1}))

    def test_no_new_private_copies(self) -> None:
        allowed = json.loads(COPIES.read_text(encoding="utf-8"))
        added = {name: count for name, count in copies().items() if count > allowed.get(name, 0)}
        self.assertEqual(
            {}, added,
            "Use lightyear_common.canonical_json for new hashes and signatures. "
            "If a file only moved, move its line in tests/fixtures/canonical-json-copies.json.",
        )


if __name__ == "__main__":
    unittest.main()
