"""Public synthetic inputs; no private oracle, seed port, age invocation or output."""
import unittest
from unittest.mock import Mock
from tools.posttran_private import generator
from tools.posttran_private.receiver import records
from tools.posttran_private.exporter import RC, ABEND_STREAMS


class CaptureContractTests(unittest.TestCase):
    def test_counts_and_repeat(self):
        self.assertEqual(RC[-2:],(12,12))
        self.assertEqual(set(ABEND_STREAMS),{14,15})
        observed = Mock(return_value={"fixture":"public"})
        rows = list(records(bytes(32),set(),observed))
        self.assertEqual((len(rows),observed.call_count),(64,128))

    def test_nondeterminism(self):
        with self.assertRaisesRegex(ValueError,"nondeterminism"):
            next(records(bytes(32),set(),Mock(side_effect=[{},{"different":True}])))

    def test_overlap_precedes_oracle(self):
        case = generator.before_images(bytes(32),0)
        observe = Mock()
        with self.assertRaisesRegex(ValueError,"repeated-input"):
            next(records(bytes(32),{generator.input_digest(case)},observe))
        observe.assert_not_called()
