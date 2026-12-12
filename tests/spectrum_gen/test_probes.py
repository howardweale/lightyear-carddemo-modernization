from copy import deepcopy
from hashlib import sha256
import unittest

from lightyear_spectrum.gen.model import ModelError, build_model, canonical
from lightyear_spectrum.gen.probes import build_probes, encode_number, mutate
from lightyear_spectrum.gen.targets import build_targets
from spectrum_gen.test_model import program


class ProbeTests(unittest.TestCase):
    def test_display_repeat_counts_are_not_editing_symbols(self):
        field = {"digits": 6, "size_max": 6, "effective_usage": "DISPLAY", "signed": False,
                 "picture": "9(06)", "separate_sign": False}
        self.assertEqual(encode_number(field, 123), b"000123")
        with self.assertRaises(ModelError):
            encode_number(field, -1)

    def test_packed_and_binary(self):
        for usage, digits, width, value, expected in (
                ("COMP-3", 5, 3, 123, "00123c"), ("COMP-3", 5, 3, -123, "00123d"),
                ("COMP-5", 4, 2, -2, "feff")):
            field = {"digits": digits, "size_max": width, "effective_usage": usage, "signed": True}
            self.assertEqual(encode_number(field, value).hex(), expected)

    def test_framing_and_layout_escape_refused(self):
        for raw, change in ((b"abc", {"record_bytes": 2, "offset": 0, "hex": "00"}),
                            (b"abcd", {"record_bytes": 4, "offset": 4, "hex": "00"})):
            with self.assertRaises(ModelError):
                mutate(raw, {"operation": "field-value", **change})

    def test_missing_empty_and_duplicate_are_distinct(self):
        self.assertIsNone(mutate(b"abcd", {"operation": "missing-input"}))
        self.assertEqual(mutate(b"abcd", {"operation": "empty-input"}), b"")
        self.assertEqual(mutate(b"abcd", {"operation": "duplicate-record", "record_bytes": 2}), b"abcdab")

    def test_kit_seed_is_pinned_before_mutation(self):
        import json
        model = build_model({"p.cbl": program("01 R PIC 9.")})
        receipt = {"program": "P", "exit": 0, "inputs": {"DD_A": {
            "path": "witnesses/a/inputs/DD_A", "sha256": sha256(b"0").hexdigest()}}}
        kit = {"witnesses/a/receipt.json": json.dumps(receipt).encode(),
               "witnesses/a/bindings.tsv": b"DD_A\t/run/A\n", "witnesses/a/inputs/DD_A": b"1"}
        with self.assertRaisesRegex(ModelError, "stale-seed"):
            build_probes(model, build_targets(model), kit)

    def test_seed_reproducibility_and_source_generated_baseline(self):
        model = build_model({"p.cbl": program("01 R PIC 9.")})
        first = build_probes(model, build_targets(model), {}, 123)
        self.assertEqual(canonical(first), canonical(build_probes(deepcopy(model), build_targets(model), {}, 123)))
        self.assertEqual(first["unavailable"], [])
        self.assertEqual(first["probes"][0]["kind"], "source-baseline")
        self.assertIn("P", first["baselines"])
