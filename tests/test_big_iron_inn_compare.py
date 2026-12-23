"""The comparison must find each kind of difference between two programs, and none between equal ones."""
import datetime
from pathlib import Path
import random
import sys
import unittest

from tools import big_iron_inn_compare as compare
from tools import big_iron_inn_judge as judge

ECHO = Path(__file__).resolve().parent / 'fixtures/big_iron_inn/echo.py'
KEYS = 60


class BigIronInnCompareTest(unittest.TestCase):
    def compare(self, left, right, walks=16, timeout=30):
        command = [sys.executable, '-B', str(ECHO), '{side}']
        done = compare.run_walks(range(1, walks + 1), 7, KEYS, command, (left, right), timeout)
        return done, compare.report(done, 7)

    def signatures(self, left, right, **options):
        return {row['signature'] for row in self.compare(left, right, **options)[1]['findings']}

    def test_equal_programs_agree_and_a_seed_repeats_its_walks(self):
        first, report = self.compare('none', 'none')
        again, _ = self.compare('none', 'none')
        self.assertEqual(([], 16), (report['findings'], report['walks without a difference']))
        self.assertEqual([walk.seen for walk in first], [walk.seen for walk in again])
        self.assertEqual(16 * KEYS, report['agreed']['screens'])
        for name in ('START: no message', 'BI00A F3: BI003I', 'BI04A F10: BI410I', 'BI04A ENTER: BI402E',
                     'typed: OK', 'typed: LOCKED', 'data changes'):
            self.assertIn(name, report['agreed'])

    def test_each_kind_of_difference_is_found_and_named(self):
        broke = 'right broke the protocol: the program ended'
        for fault, wanted in {
            'screen': {'BI04A ENTER, BI402E: row 10', 'BI00A ENTER, BI402E: row 10'},
            'cursor': {'BI00A ENTER, no message: cursor'},
            'ended': {'BI00A F3, BI003I: session'},
            'data': {'BI04A F10: data in ROM'},
            'crash': {f'BI04A F10: {broke} early'},
            'bad-exit': {f'close input: {broke} with status 3'},
        }.items():
            with self.subTest(fault):
                self.assertEqual(wanted, self.signatures('none', fault))
        with self.subTest('locked'):
            found = self.signatures('none', 'locked')
            self.assertIn('BI04A ENTER: field at 12,21 is locked on one side only', found)
            self.assertEqual({'field at 12,21 is locked on one side only'}, {name.split(': ')[1] for name in found})

    def test_a_silent_program_and_two_broken_ones_are_findings(self):
        self.assertEqual({'BI04A F10: left broke the protocol: no complete answer in time'},
                         self.signatures('silent', 'none', walks=2, timeout=5))
        self.assertEqual({'BI04A F10: both programs broke the protocol: the program ended early'},
                         self.signatures('crash', 'crash', walks=2))

    def test_a_difference_retires_its_terminal_but_not_the_walk(self):
        walks = [walk for walk in self.compare('none', 'cursor')[0] if walk.found]
        self.assertGreater(len(walks), 8)
        for walk in walks:
            self.assertEqual((1, KEYS - 1), (len(walk.found), walk.seen['screens']))
            self.assertEqual('KEY A ENTER', walk.found[0]['requests'][-1])

    def test_the_report_keeps_the_shortest_examples_with_all_they_need(self):
        walks, report = self.compare('none', 'data')
        finding, = report['findings']
        shortest = sorted(len(row['requests']) for walk in walks for row in walk.found)
        self.assertEqual((len(shortest), len(shortest)), (finding['times'], finding['walks']))
        self.assertEqual(shortest[:2], [len(example['requests']) for example in finding['examples']])
        example = finding['examples'][0]
        self.assertEqual(['OPEN', 'DUMP'], example['requests'][:2])
        self.assertEqual({'left', 'right'}, {row['only'] for row in example['shown']})
        self.assertEqual(compare.Walk(example['walk'], 7, KEYS, judge.load_fields()).given, example['given'])

    def test_varied_data_would_still_load(self):
        plain, free, states = judge.make_seed([]), set(), set()
        types = {row[:3] for row in plain['RTY']}
        for number in range(1500):
            store = judge.make_seed(compare.variant(random.Random(number)))
            states.add(store['CTL'][0][21])
            for code, rows in plain.items():
                self.assertEqual({len(row) for row in rows}, {len(row) for row in store[code]})
            numbers = [row[:3] for row in store['ROM']]
            self.assertEqual(sorted(set(numbers)), numbers)
            for row in store['ROM']:
                self.assertTrue(row[3:6] in types and row[6] == row[0] and row[7] in 'SO' and row[8] in 'CD')
                self.assertTrue(row[9:] == '0000000' or row in plain['ROM'])
            free.add(sum(row[3:6] == 'STD' and row[7:] == 'SC0000000' for row in store['ROM']))
            for row, old in zip(store['RSV'], plain['RSV'], strict=True):
                self.assertEqual((old[:16], old[32:]), (row[:16], row[32:]))
                if row != old:
                    self.assertEqual(('B', store['CTL'][0][:8]), (row[33], row[16:24]))
                    self.assertLess(datetime.date.fromisoformat(row[16:24]), datetime.date.fromisoformat(row[24:32]))
        self.assertEqual({' ', 'R'}, states)
        # No free room, exactly the 19 that fit on the line, and one more.
        self.assertLessEqual({0, 19, 20}, free)

    def test_typed_text_fits_its_field_and_varies(self):
        rng, store, fields, texts = random.Random(5), judge.make_seed([]), judge.load_fields(), {}
        for screen in ('BI00A', 'BI04A') * 10_000:
            rows = [' ' * 80 for _ in range(24)]
            rows[0], rows[14] = f' {screen}'.ljust(80), ' 101 103 105'.ljust(80)
            typed, key = compare.move(rng, judge.Frame(rows, (1, 1), False), store, fields)
            self.assertIn(key, ['ENTER', *compare.FUNCTION_KEYS, *compare.OTHER_KEYS])
            for row, col, text in typed:
                self.assertTrue(text.isascii() and text.isprintable())
                texts.setdefault((row, col), set()).add(text)
        for name in ('MENU-SEL', 'CI-RESNO', 'CI-ROOM'):
            row, col, length, _ = judge.place(fields, name)
            self.assertLessEqual(max(map(len, texts[row, col])), length)
            self.assertIn('', texts[row, col])
        self.assertLessEqual({'0000019', '19', ' 19', '19 ', '1 9', '_____19', '0000000', '9999999'}, texts[4, 21])
        self.assertLessEqual({'101', '205', '___', '000', '999'}, texts[12, 21])


if __name__ == '__main__':
    unittest.main()
