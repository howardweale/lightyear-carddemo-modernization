"""Public synthetic seeds only. CI must not retain the constructed cases."""
import unittest
from tools.posttran_private.generator import STRATA, WIDTHS, before_images, input_digest


class GeneratorTests(unittest.TestCase):
    def test_public_input_domain(self):
        seed = bytes(range(32))
        ids = set()
        for index in range(64):
            with self.subTest(index=index):
                case = before_images(seed, index)
                self.assertEqual(case, before_images(seed, index))
                self.assertNotEqual(case, before_images(bytes(32), index))
                self.assertEqual(set(case), set(WIDTHS) - ({"DALYTRAN"} if index >= 60 else set()))
                self.assertTrue(all(len(raw) % WIDTHS[name] == 0 for name, raw in case.items()))
                ids.add(input_digest(case))
                if index // 4 == 14:
                    self.assertEqual(case["DALYTRAN"][:350], case["DALYTRAN"][350:])
                self.assertTrue(case["XREFFILE"].decode("cp037").startswith("6"))
        self.assertEqual(len(ids), 64)
        self.assertEqual(len(STRATA), 16)

    def test_clean_new_and_existing_category_shapes(self):
        seed = bytes(range(32))
        for index in range(4, 16):
            with self.subTest(index=index):
                dd = before_images(seed, index)
                balances = dd["TCATBALF"].decode("cp037")
                tx = dd["DALYTRAN"].decode("cp037")
                self.assertEqual(len(tx), WIDTHS["DALYTRAN"])
                if index < 8:  # clean posting
                    self.assertEqual(balances, "")
                    continue
                self.assertEqual(len(balances), WIDTHS["TCATBALF"])
                self.assertEqual(balances[:11], dd["ACCTFILE"].decode("cp037")[:11])
                self.assertEqual(balances[11:13], tx[16:18])
                self.assertTrue(balances[13:17].isdecimal())
                if index < 12:  # new category
                    self.assertNotEqual(balances[13:17], tx[18:22])
                else:  # existing category
                    self.assertEqual(balances[13:17], tx[18:22])

    def test_seed_and_index_boundary(self):
        for seed, index in ((b"", 0), (bytes(32), -1), (bytes(32), 64), (bytes(32), True)):
            with self.assertRaisesRegex(ValueError, "input-domain"):
                before_images(seed, index)
