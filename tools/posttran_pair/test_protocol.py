import unittest
from tools.posttran_pair.protocol import CAPS, canonical, hold, publication_order, sha
from tools.posttran_pair.isolation import admit_lineage, admit_static


class PairTests(unittest.TestCase):
    def test_exact_holds(self):
        self.assertEqual(sum(map(hold, CAPS)), 37664000)
        self.assertEqual(2 * sum(map(hold, CAPS)), 75328000)

    def test_draw(self):
        observed = set()
        for i in range(64):
            raw = canonical({"schema":"heldout-public-commitment/1","commitment_sha256":f"{i:064x}"})
            order = publication_order(raw, sha(raw))
            self.assertEqual(order[0], ("graph-off","graph-on")[bytes.fromhex(sha(raw))[-1] & 1])
            observed.add(order)
            with self.assertRaises(ValueError):
                publication_order(raw + b" ", sha(raw))
        self.assertEqual(len(observed), 2)

    def test_all_exclusions_both_arms_and_all_ingress(self):
        for arm in ("graph-on", "graph-off"):
            for label in ("generator","coverage","exporter","receiver","tests","fixtures",
                          "positive-qualification","heldout-answer","heldout-input"):
                raw = ("public synthetic " + label).encode()
                blocked = {sha(raw)}
                for channel in ("model-context", "graph-retrieval"):
                    with self.assertRaises(ValueError):
                        admit_static(channel, raw, blocked)
                op = "a" * 64
                a = dict(operation=op, arm=arm, kind="provider-source", content=sha(raw), parents=[])
                a_id = sha(canonical(a))
                b = dict(operation=op, arm=arm, kind="worker-build", content=sha(b"jar"), parents=[a_id])
                b_id = sha(canonical(b))
                nodes = {a_id:a, b_id:b}
                with self.assertRaisesRegex(ValueError, "lineage-join"):
                    admit_lineage(b_id, arm, op, nodes, set(nodes), blocked)
                self.assertEqual(admit_lineage(b_id, arm, op, nodes, set(nodes), set()), sha(b"jar"))
                with self.assertRaises(ValueError):
                    admit_lineage(b_id, arm, op, nodes, {b_id}, set())


    def test_real_exclusion_catalog_rejects_all_member_bytes_and_derived_lineage(self):
        from pathlib import Path
        import json
        from tools.posttran_pair.wire import exclusions
        denied = exclusions()
        catalog = json.loads(Path(__file__).with_name("exclusions.json").read_bytes())
        repo = Path(__file__).resolve().parents[2]
        for name, content in catalog["members"].items():
            if name.startswith("qualification-fixtures/"):
                self.assertIn(content, denied)
                continue
            raw = (repo / name).read_bytes()
            self.assertEqual(sha(raw), content)
            self.assertIn(content, denied)
            for channel in ("model-context", "graph-retrieval"):
                with self.assertRaises(ValueError):
                    admit_static(channel, raw, denied)
        for arm in ("graph-off", "graph-on"):
            for content in denied:
                source = dict(operation="a"*64, arm=arm, kind="provider-source", content=content, parents=[])
                parent = sha(canonical(source))
                candidate = dict(operation="a"*64, arm=arm, kind="worker-build", content=sha(b"derived"), parents=[parent])
                tip = sha(canonical(candidate))
                nodes = {parent:source, tip:candidate}
                with self.assertRaisesRegex(ValueError, "lineage-join"):
                    admit_lineage(tip, arm, "a"*64, nodes, set(nodes), denied)
