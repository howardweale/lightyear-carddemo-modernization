"""Operator export rehearsal. No customer files or native database connections."""
from contextlib import redirect_stdout
from hashlib import file_digest, sha256
from io import StringIO
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

from lightyear_judge import export_probe as probe


def token(text):
    return sha256(text.encode()).hexdigest()


def save(path, obj):
    data = json.dumps(obj).encode()
    path.write_bytes(data)
    return sha256(data).hexdigest()


def details(path, rows):
    with path.open("rb") as stream:
        checksum = file_digest(stream, "sha256").hexdigest()
    return dict(rows=rows, bytes=path.stat().st_size, sha256=checksum, control_total=rows)


class Exports(unittest.TestCase):
    def setUp(self):
        root = tempfile.TemporaryDirectory()
        self.addCleanup(root.cleanup)
        self.root = Path(root.name).resolve()

    def setup_files(self, cases, *, minimum=1, byte_floor=0):
        environments = {s: token(s) for s in probe.SIDES}
        datasets = [dict(profile=p, fields=2, min_rows=minimum, min_bytes=byte_floor,
                         schema=token(str(i))) for i, (p, _, _) in enumerate(cases)]
        plan = dict(format="prism-exports/1", snapshot=token("snapshot"),
                    environments=environments, datasets=datasets)
        self.plan = save(self.root / "plan.json", plan)
        self.inventory = dict(plan=self.plan)
        for n, side in enumerate(probe.SIDES):
            run = token("run-" + side)
            files = []
            for i, (profile, *sources) in enumerate(cases):
                path = self.root / f"{side}-{i:03d}.prx"
                count = 0
                with path.open("wb") as stream:
                    stream.write(probe.header(self.plan, side, run, i))
                    source = sources[n]
                    if callable(source):
                        count = source(stream)
                    else:
                        for key, fields in source:
                            probe.write_record(stream, profile, key, fields)
                            count += 1
                files.append(details(path, count))
            self.inventory[side] = dict(environment=environments[side], run=run,
                                        snapshot=plan["snapshot"], files=files)
        self.seal()

    def seal(self):
        self.pin = save(self.root / "inventory.json", self.inventory)

    def evaluate(self, code):
        output = StringIO()
        with redirect_stdout(output):
            self.assertEqual(probe.main([str(self.root), self.plan, self.pin]), code)
        self.assertNotIn("private", output.getvalue())
        return json.loads(output.getvalue())

    def test_invalid_plan_refused_before_extraction(self):
        rows = [(b"part5", [b"3", None])]
        self.setup_files([("generic", rows, rows)])
        path = self.root / "target-000.prx"
        path.unlink()
        plan_file = self.root / "plan.json"
        plan = json.loads(plan_file.read_bytes())
        del plan["datasets"][0]["schema"]
        self.plan = save(plan_file, plan)
        source = iter(rows)
        with self.assertRaises(ValueError):
            probe.capture(self.root, self.plan, "target", token("capture"), 0, source, 1)
        self.assertFalse(path.exists())
        self.assertEqual(list(source), rows)

    def test_capture_with_external_counts(self):
        rows = [(b"part5", [b"3", None])]
        self.setup_files([("generic", rows, rows)])
        path = self.root / "target-000.prx"
        path.unlink()
        record = self.inventory["target"]
        entry = probe.capture(self.root, self.plan, "target", record["run"], 0, iter(rows), 1)
        self.assertEqual(entry, record["files"][0])
        self.evaluate(0)
        with self.assertRaises(FileExistsError):
            probe.capture(self.root, self.plan, "target", record["run"], 0, rows, 1)
        entry["control_total"] = 2
        record["files"][0] = entry
        self.seal()
        self.assertEqual(self.evaluate(2)["gaps"], [[0, "capture"]])
        path.unlink()
        with self.assertRaises(ValueError):
            probe.capture(self.root, self.plan, "target", record["run"], 0, rows, 2)

    def test_ordered_merge_and_null(self):
        left = [(b"a", [None, b"private"]), (b"c", [None, b"x"]), (b"z", [b"end", None])]
        right = [(b"b", [None, b"y"]), (b"c", [b"", b"X"]), (b"z", [b"end", None])]
        self.setup_files([("db2", left, right)])
        pair = self.evaluate(1)["pairs"][0]
        self.assertEqual([pair[k] for k in ("missing", "extra", "changed")], [1, 1, 1])
        self.assertEqual(pair["field_changes"], [1, 1])

    def test_parentage_binary_keys_positions_and_nonbank_output(self):
        parent = probe.ims_path(b"root1", b"child2")
        moved = probe.ims_path(b"root2", b"child2")
        position = (42).to_bytes(8, "big")
        raw = [b"\x00\xff", None]
        first = [((1).to_bytes(8, "big"), raw)]
        seat = [(position, raw)]
        product = [(b"part-1", [b"warehouse", b"stock"])]
        self.setup_files([("ims", [(parent, raw)], [(moved, raw)]),
                          ("ksds", [(b"\x00", raw)], [(b"\xff", raw)]),
                          ("esds", first, first), ("rrds", seat, seat),
                          ("generic", product, product)])
        pairs = self.evaluate(1)["pairs"]
        self.assertEqual([p["missing"] for p in pairs], [1, 1, 0, 0, 0])
        self.assertEqual([p["extra"] for p in pairs], [1, 1, 0, 0, 0])

    def test_many_rows_chunked_lob_and_last_byte(self):
        def source(last):
            def generate(stream):
                for i in range(10001):
                    probe.write_record(stream, "db2", i.to_bytes(8, "big"), [b"x", None])
                stream.write(b"\x00\x00\x00\x01\xff")
                stream.write((160 * probe.CHUNK + 1).to_bytes(8, "big"))
                for _ in range(160):
                    stream.write(b"a" * probe.CHUNK)
                stream.write(last + b"\xff" * 8)
                return 10002
            return generate
        self.setup_files([("db2", source(b"x"), source(b"y"))],
                         minimum=10002, byte_floor=10 * 1024**2)
        original = probe._Reader.take

        def bounded(reader, count):
            self.assertLessEqual(count, 65536)
            return original(reader, count)
        with patch.object(probe._Reader, "take", bounded):
            pair = self.evaluate(1)["pairs"][0]
        self.assertEqual(pair["legacy_rows"], 10002)
        self.assertEqual(pair["field_changes"], [1, 0])
        self.assertTrue(pair["volume_met"])

    def test_gaps_do_not_erase_completed_differences(self):
        base = [(b"k", [b"private", b"original"])]
        other = [(b"k", [b"private", b"edited"])]
        self.setup_files([("generic", base, other), ("ksds", base, base)])
        (self.root / "target-001.prx").unlink()
        result = self.evaluate(2)
        self.assertEqual(result["pairs"][0]["field_changes"], [0, 1])
        self.assertEqual(result["gaps"], [[1, "capture"]])

    def test_last_digest_failure_keeps_first_pair_difference(self):
        base = [(b"k", [b"private", b"original"])]
        other = [(b"k", [b"private", b"edited"])]
        self.setup_files([("generic", base, other), ("ksds", base, base)])
        self.inventory["target"]["files"][1]["sha256"] = token("wrong file digest")
        self.seal()
        result = self.evaluate(2)
        self.assertEqual(result["status"], "indeterminate")
        self.assertEqual(result["gaps"], [[1, "capture"]])
        self.assertEqual(len(result["pairs"]), 1)
        self.assertEqual(result["pairs"][0]["index"], 0)
        self.assertEqual(result["pairs"][0]["field_changes"], [0, 1])

    def test_independent_pins_counts_and_floor(self):
        rows = [(b"k", [b"", None])]
        self.setup_files([("generic", rows, rows)])
        self.assertEqual(self.evaluate(0)["status"], "matched")
        for args in ((self.plan, "a" * 64), ("f" * 64, self.pin)):
            self.assertEqual(probe.compare(self.root, *args)["gaps"], ["metadata"])
        self.inventory["legacy"]["files"][0]["rows"] = 2
        self.seal()
        self.assertEqual(self.evaluate(2)["pairs"], [])
        self.setup_files([("generic", rows, rows)], minimum=2)
        self.assertEqual(self.evaluate(2)["gaps"], [[0, "volume"]])
        self.setup_files([("generic", rows, rows)], byte_floor=1000)
        self.assertEqual(self.evaluate(2)["gaps"], [[0, "volume"]])
        self.inventory["target"]["snapshot"] = token("later")
        self.seal()
        self.assertEqual(self.evaluate(2)["gaps"], ["metadata"])

    def test_duplicate_descending_malformed_and_wrong_side(self):
        base = [(b"a", [None, None])]
        for rows in (base + base, [(b"b", [None, None])] + base):
            self.setup_files([("db2", rows, rows)])
            self.assertEqual(self.evaluate(2)["pairs"], [])
        for profile, key in (("ims", b"\x00\x03a"), ("esds", b"\x00" * 8), ("rrds", b"x")):
            with self.assertRaises(ValueError):
                probe._key(profile, key)
        gap = [((2).to_bytes(8, "big"), [None, b"row"])]
        self.setup_files([("esds", gap, gap)])
        self.assertEqual(self.evaluate(2)["gaps"], [[0, "capture"]])
        for mutation in ("swapped", "partial", "trailing", "length", "corrupt"):
            self.setup_files([("db2", base, base)])
            path = self.root / "target-000.prx"
            data = path.read_bytes()
            changes = dict(swapped=(self.root / "legacy-000.prx").read_bytes(),
                           partial=data[:-1], trailing=data + b"x",
                           length=data[:-8] + (2**64 - 2).to_bytes(8, "big"),
                           corrupt=data.replace(b"a", b"z"))
            path.write_bytes(changes[mutation])
            if mutation != "corrupt":
                self.inventory["target"]["files"][0] = details(path, 1)
                self.seal()
            self.assertEqual(self.evaluate(2)["pairs"], [], mutation)
