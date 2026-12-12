from copy import deepcopy
from hashlib import sha256
from pathlib import Path
import tempfile
import unittest

from lightyear_spectrum.gen.claims import build_claims
from lightyear_spectrum.gen.coverage import catalog_coverage
from lightyear_spectrum.gen.guards import return_assignments, source_line_map
from lightyear_spectrum.gen.model import build_model, write_json
from lightyear_spectrum.gen.targets import build_targets
from spectrum_gen.test_model import program


SOURCE = b'''identification division.
program-id. P.
environment division.
input-output section.
file-control.
 select I assign to INFILE organization sequential.
 select O assign to OUTFILE organization sequential.
data division.
file section.
fd I.
01 INREC pic 99.
fd O.
01 OUTREC pic 99.
procedure division.
MAIN.
 open input I
 open output O
 read I
 move INREC to OUTREC
 write OUTREC
 move INREC to RETURN-CODE
 close I O
 goback.
'''


def fixture(root):
    files = {"p.cbl": SOURCE}
    model = build_model(files)
    targets = build_targets(model)
    probes = {"baselines": {"P": "base"}, "probes": []}
    runs = {"runs": []}
    for key, value in (("base", b"00"), ("variant", b"16")):
        probes["probes"].append({"probe_id": key, "program": "P", "kind": "kit-example",
                                 "mutation": {"field": "INREC", "value": int(value)}})
        pair = {"probe_id": key}
        for mode in ("reference", "trace"):
            folder = root / "runs" / key / mode
            (folder / "captures").mkdir(parents=True)
            (folder / "captures/DD_OUTFILE").write_bytes(value)
            (folder / "trace.txt").write_text("Program-Id: P Paragraph: MAIN Line: 15\nProgram-Id: P WRITE Line: 20\nProgram-Id: P MOVE Line: 21\n")
            receipt = {"probe_id": key, "build": mode, "program": "P", "executed": True,
                       "inputs": {"DD_INFILE": {"sha256": sha256(value).hexdigest(), "present": True}},
                       "outputs": {"DD_OUTFILE": {"sha256": sha256(value).hexdigest(), "bytes": 2}},
                       "exit": int(value), "profile_sha256": "a" * 64, "image": "pinned-test-image", "reached": [["P", "MAIN"]]}
            write_json(folder / "receipt.json", receipt)
            pair[mode] = receipt
        runs["runs"].append(pair)
    return files, model, targets, probes, runs


class ClaimTests(unittest.TestCase):
    def test_real_r1_admission_and_independent_coverage(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            files, model, targets, probes, runs = fixture(root)
            result = build_claims(files, model, targets, probes, runs, root)
            self.assertEqual(result["refused"], [])
            self.assertTrue(result["claims"])
            self.assertTrue(all(r["state"] == "confirmed" for r in result["claims"]))
            coverage = catalog_coverage(files, {"claims": result["claims"]})
            self.assertTrue(coverage["C1"]["passed"])
            self.assertTrue(coverage["C2"]["passed"])
            forged = deepcopy(result["claims"])
            forged[0]["claim"] += " changed"
            self.assertTrue(catalog_coverage(files, {"claims": forged})["invalid_confirmed_claims"])

    def test_stale_capture_never_confirmed(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            files, model, targets, probes, runs = fixture(root)
            (root / "runs/variant/reference/captures/DD_OUTFILE").write_bytes(b"99")
            result = build_claims(files, model, targets, probes, runs, root)
            self.assertEqual(result["claims"], [])
            self.assertIn("stale-capture", result["refused"][0]["reason"])

    def test_return_branch_dataflow_and_ambiguity(self):
        raw = program("01 X pic 9.\n01 RC pic 99.", "MAIN.\n if X = 0\n move 16 to RC\n else\n move 4 to RC\n end-if\n move RC to RETURN-CODE\n goback.")
        p = build_model({"p.cbl": raw})["programs"][0]
        assignments = return_assignments(p)
        self.assertEqual({x["code"] for x in assignments}, {4, 16})
        self.assertIn("ELSE OF IF X = 0", next(x for x in assignments if x["code"] == 4)["guards"])

    def test_preprocessor_line_map_skips_inserted_sql_calls(self):
        original = b'       MAIN.\n           EXEC SQL COMMIT END-EXEC\n           MOVE 16 TO RC.\n'
        processed = b'       MAIN.\nGIXSQL*    EXEC SQL COMMIT END-EXEC\nGIXSQL     CALL STATIC "GIXSQLCommit"\n           MOVE 16 TO RC.\n'
        mapping = source_line_map(original, processed)
        self.assertEqual(mapping[3], 2)
        self.assertEqual(mapping[4], 3)
