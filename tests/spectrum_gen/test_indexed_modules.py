import unittest

from lightyear_spectrum.gen.indexed import converter, indexed_layouts
from lightyear_spectrum.gen.model import build_model
from lightyear_spectrum.gen.modules import caller, initial_parameters, module_probes
from lightyear_spectrum.gen.targets import build_targets


class ContractTests(unittest.TestCase):
    def test_index_keys_use_model_offsets_and_duplicate_policy(self):
        raw = b'''identification division.
program-id. P.
environment division.
input-output section.
file-control.
 select A assign to DATA organization indexed record key K alternate record key AK with duplicates.
data division.
file section.
fd A.
01 REC.
 05 K pic 9(3).
 05 AK pic x(2).
 05 PAYLOAD pic x(4).
procedure division.
MAIN.
 goback.
'''
        p = build_model({"p.cbl": raw})["programs"][0]
        layout = indexed_layouts(p)["DD_DATA"]
        self.assertEqual(layout["record_bytes"], 9)
        self.assertEqual(layout["keys"][1], {"offset": 3, "bytes": 2, "alternate": True, "duplicates": True})
        text = converter(layout)
        self.assertIn("alternate record key is OUT-K-1 with duplicates", text)
        self.assertNotIn("alternate record key is IN-", text)

    def test_linkage_baseline_has_real_numeric_encodings(self):
        raw = b'''identification division.
program-id. P.
data division.
linkage section.
01 PARAMS.
 05 FN pic x.
  88 RESET-FN value "R".
  88 QUERY-FN value "Q".
 05 AMOUNT pic s9(5) comp-3.
procedure division using PARAMS.
MAIN.
 if AMOUNT > 10 move 0 to AMOUNT end-if
 goback.
'''
        model = build_model({"p.cbl": raw})
        program = model["programs"][0]
        baseline, fields, function, choices = initial_parameters(program)
        self.assertEqual(baseline.hex(), "5200000c")
        name, text = caller(program)
        self.assertEqual(name, "SPECTRUM-CALL-P")
        self.assertIn("call 'P' using PARAMS", text)
        probes = module_probes(program, build_targets(model)["targets"], 0)
        self.assertEqual(probes[0]["kind"], "module-baseline")
        self.assertTrue(any(p["parameter_change"].get("value") == 11 for p in probes[1:]))
