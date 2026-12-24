"""The comparison must find each kind of difference between two programs, and none between equal ones."""
from collections import Counter
import datetime
from pathlib import Path
import random
import string
import sys
import unittest
from unittest import mock

from tools import big_iron_inn_compare as compare
from tools import big_iron_inn_forms as forms
from tools import big_iron_inn_jobs as jobs
from tools import big_iron_inn_judge as judge

ECHO = Path(__file__).resolve().parent / 'fixtures/big_iron_inn/echo.py'
KEYS = 60


class BigIronInnCompareTest(unittest.TestCase):
    def compare(self, left, right, walks=16, timeout=30, stage=1):
        command = [sys.executable, '-B', str(ECHO), '{side}', str(stage)]
        done = compare.run_walks(range(1, walks + 1), 7, KEYS, command, (left, right), timeout, stage=stage)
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
            'ended': {'BI00A F3, BI003I: state'},
            'busy': {'BI04A F10, BI410I: state'},
            'data': {'BI04A F10: data in ROM'},
            'crash': {f'BI04A F10: {broke} early'},
            'bad-exit': {f'close input: {broke} with status 3'},
            'bytes': {'OPEN, DUMP: right broke the protocol: the dump is not ASCII'},
            'locked': {'BI04A TYPE at 12,21: locked on one side only'},
            'last-cursor': set(),
        }.items():
            with self.subTest(fault):
                self.assertEqual(wanted, self.signatures('none', fault))

    def test_stage_2_walks_reach_every_screen_and_find_a_difference_there(self):
        _, report = self.compare('none', 'none', walks=40, stage=2)
        self.assertEqual(([], 40 * KEYS), (report['findings'], report['agreed']['screens']))
        for screen in judge.SCREENS:
            self.assertTrue([name for name in report['agreed'] if name.startswith(screen + ' ENTER')], screen)
        for name in ('BI08A WAIT: BI409I', 'BI07A F4: no message', 'BI02A F10: BI410I', 'typed: OK', 'typed: LOCKED'):
            self.assertIn(name, report['agreed'])
        found = self.signatures('none', 'data', walks=40, stage=2)
        self.assertLessEqual({f'{screen} F10: data in ROM' for screen in ('BI02A', 'BI05A')}, found)
        self.assertEqual({' F10: data in ROM'}, {signature[5:] for signature in found})

    def test_stage_3_walks_run_every_job_and_find_a_difference_there(self):
        walks, report = self.compare('none', 'none', walks=40, stage=3)
        self.assertEqual([], report['findings'])
        self.assertEqual(40 * KEYS, report['agreed']['screens'] + report['agreed']['jobs'])
        for name in ('JOB BJ01: BI910I', 'JOB BJ01: BI902E', 'JOB BJ01: BI903S', 'JOB BJ02: BI910I', 'JOB BJ03: BI910I',
                     'JOB BJ04: BI910I', 'JOB BJ05: BI910I', 'BI08A WAIT: BI409I'):
            self.assertIn(name, report['agreed'])
        self.assertTrue([name for name in report['agreed'] if name.endswith(': BI909E')])
        # Some walks start with an application that was never loaded, and load it before any screen.
        empty = [walk for walk in walks if walk.given == 'empty files']
        self.assertTrue(2 < len(empty) < 16)
        self.assertTrue(all(walk.seen['screens'] for walk in empty))
        for fault, wanted in {'job-code': {'JOB BJ04: return code'}, 'job-log': {'JOB BJ01: JOBLOG'}}.items():
            with self.subTest(fault):
                self.assertEqual(wanted, self.signatures('none', fault, stage=3))
        report = self.compare('none', 'data', walks=20, stage=3)[1]
        found = {row['signature'] for row in report['findings']}
        self.assertIn('JOB BJ02: data in ROM', found)
        # A job that says the same but leaves other data does not count as the same.
        self.assertNotIn('JOB BJ02: BI910I', report['agreed'])
        self.assertEqual({'data in ROM'}, {signature.split(': ')[1] for signature in found})

    def test_a_job_that_wrote_something_else_is_shown_and_the_walk_goes_on(self):
        walks, report = self.compare('none', 'job-report', walks=10, stage=3)
        self.assertTrue(all(walk.seen['screens'] + walk.seen['jobs'] + len(walk.found) == KEYS for walk in walks))
        example = report['findings'][0]['examples'][0]
        self.assertEqual([{'where': 'ARRRPT record 2', 'left': ' Total 1', 'right': ' Total 2'}], example['shown'])
        self.assertRegex(example['requests'][-1], r'^JOB BJ03 (without a parameter|\S)')

    def test_no_job_runs_after_a_terminal_was_left_busy(self):
        run_job, before = compare.Walk.run_job, []

        def watched(walk, pair):
            before.append(walk.left_busy)
            return run_job(walk, pair)
        with mock.patch.object(compare.Walk, 'run_job', watched):
            walks, _ = self.compare('none', 'busy', stage=3)
        self.assertIn(True, [walk.left_busy for walk in walks])
        self.assertEqual({False}, set(before))

    def test_a_dump_that_no_correct_program_can_write_is_refused(self):
        seed, empty = judge.make_seed([]), {code: [] for code in judge.FILES}
        self.assertEqual([seed, seed, empty], [compare.check_store(seed, True), compare.check_store(seed, False),
                                               compare.check_store(empty, False)])
        short, *dates = {'ROM': ['101STD1SC000000']}, *({'CTL': [day + seed['CTL'][0][8:]]}
                                                        for day in ('20270230', '99991231', '00010101'))
        for store, reason in ((empty, 'lost every record'), ({**seed, 'ROM': []}, 'lost every record'),
                              ({**seed, **short}, 'wrong length'),
                              *(({**seed, **date}, 'no possible business date') for date in dates)):
            with self.subTest(reason), self.assertRaisesRegex(judge.Failed, reason):
                compare.check_store(store, True)

    def test_random_jobs_are_mostly_good_and_fit_their_files(self):
        rng, seed, names, damaged = random.Random(5), judge.make_seed([]), Counter(), Counter()
        self.assertRegex(jobs.near(rng, {'CTL': ['00270415']}), '^002704[0-9]{2}$|^002705[0-9]{2}$')
        for _ in range(3000):
            name, parameters, changes = jobs.choose(rng, seed)
            names[name] += 1
            self.assertTrue(parameters is None or 0 < len(parameters) <= 80 and parameters.isascii())
            self.assertEqual('BJ01', jobs.choose(rng, {**seed, 'CTL': []})[0])
            if name == 'BJ01':
                damaged[len(changes)] += 1
                for code, rows in judge.changed_seed(changes).items():
                    self.assertEqual({judge.LENGTHS[code]}, {len(row) for row in rows} or {judge.LENGTHS[code]})
        self.assertEqual(set(jobs.NAMES), set(names))
        self.assertGreater(names['BJ02'], 1000)
        self.assertEqual({0, 1, 2, 3}, set(damaged))

    def test_a_task_that_runs_on_gets_only_a_wait(self):
        walks, report = self.compare('busy', 'busy')
        self.assertEqual([], report['findings'])
        self.assertGreater(report['agreed']['BI04A WAIT: BI409I'], 20)
        # At most the last key of a walk leaves a terminal waiting.
        waits, busy = (report['agreed'][name] for name in ('BI04A WAIT: BI409I', 'BI04A F10: BI410I'))
        self.assertLessEqual(0, busy - waits)
        self.assertLessEqual(busy - waits, 3 * len(walks))
        # The cursor of a screen that is still running does not count.
        self.assertEqual(set(), self.signatures('busy', 'busy-cursor'))

    def test_a_silent_program_and_two_broken_ones_are_findings(self):
        self.assertEqual({'BI04A F10: left broke the protocol: no complete answer in time'},
                         self.signatures('silent', 'none', walks=2, timeout=5))
        self.assertEqual({'BI04A F10: both programs broke the protocol: the program ended early'},
                         self.signatures('crash', 'crash', walks=2))
        self.assertEqual({'BI04A F10: the programs broke the protocol in different ways: the program ended early, '
                          'against no complete answer in time'}, self.signatures('crash', 'silent', walks=2, timeout=5))

    def test_a_difference_retires_its_terminal_but_not_the_walk(self):
        walks = [walk for walk in self.compare('none', 'cursor')[0] if walk.found]
        self.assertGreater(len(walks), 8)
        for walk in walks:
            self.assertEqual((1, KEYS - 1), (len(walk.found), walk.seen['screens']))
            self.assertEqual('KEY A ENTER', walk.found[0]['requests'][-1])

    def test_a_walk_ends_when_every_terminal_is_retired_and_still_compares_the_data(self):
        for walk in self.compare('none', 'start', walks=2)[0]:
            self.assertEqual(['START, no message: row 3'] * 26 + ['START: data in ROM'],
                             [row['signature'] for row in walk.found])
            self.assertEqual({*(f'START {letter}' for letter in string.ascii_uppercase), 'DUMP'},
                             {row['requests'][-1] for row in walk.found})
            self.assertEqual(KEYS - 26, walk.keys)

    def test_empty_or_one_sided_runs_are_refused(self):
        sides = ['compare', '--left', 'none', '--right', 'none']
        runs = [[option, value, '--', 'x', '{side}'] for option in ('--walks', '--keys', '--workers', '--timeout')
                for value in ('0', '-1')]
        for run in [*runs, ['--', 'x', 'none']]:
            with self.subTest(run), mock.patch('sys.argv', sides + run), mock.patch('sys.stderr'), \
                    self.assertRaises(SystemExit) as stopped:
                compare.main()
            self.assertEqual(2, stopped.exception.code)

    def test_a_full_disk_is_a_broken_harness_and_not_a_finding(self):
        with mock.patch.object(compare, 'LOW_DISK', 10 ** 18), self.assertRaisesRegex(RuntimeError, 'almost full'):
            self.compare('none', 'crash', walks=1)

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
            typed, key = compare.move(rng, judge.Frame(rows, (1, 1), 'READY'), store, fields)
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
        for screen, layout in judge.load_layouts().items():
            self.assertLessEqual(set(compare.PROTECTED), {spot[:2] for spot in layout['named'].values()}, screen)
            self.assertFalse(set(compare.PROTECTED) & {judge.place(fields, name)[:2] for name in self.inputs(screen)})

    def inputs(self, screen):
        fields = judge.load_fields()
        return [name for name in judge.on_screen(fields, screen) if fields[name.partition('.')[0]]['input']]

    def fill(self, rng, screen, message='', shown=()):
        fields = judge.load_fields()
        rows = [[' '] * 80 for _ in range(24)]
        for row, col, text in ((1, 2, screen), (23, 2, message), *((*judge.place(fields, name)[:2], text)
                                                                  for name, text in shown)):
            rows[row - 1][col - 1:col - 1 + len(text)] = text
        frame, store = judge.Frame([''.join(row) for row in rows], (1, 1), 'READY'), judge.make_seed([])
        return [forms.fill(rng, frame, store, fields) for _ in range(3000)]

    def test_stage_2_forms_fill_every_input_field_and_fit(self):
        self.assertEqual(set(judge.SCREENS), set(forms.SCREENS))
        for screen in judge.SCREENS:
            texts = {name: set() for name in self.inputs(screen)}
            for typed, keys in self.fill(random.Random(5), screen):
                self.assertLessEqual({*keys}, {'ENTER', 'other', *compare.FUNCTION_KEYS})
                for name, text in typed.items():
                    self.assertTrue(text.isascii() and text.isprintable())
                    # A name that is no input field of this screen would stop the test here.
                    texts[name].add(text)
            for name, found in texts.items():
                self.assertGreater(len(found), 2, name)
                self.assertLessEqual(max(map(len, found)), judge.place(judge.load_fields(), name)[2], name)

    def test_what_was_checked_is_mostly_confirmed_as_it_stands(self):
        fills = self.fill(random.Random(5), 'BI02A', 'BI213I Booking checked. Press F10 to confirm it.')
        self.assertGreater(sum(not typed and keys['F10'] == 88 for typed, keys in fills), 1900)
        # The amount due includes nights that the balance on the screen does not show yet.
        for told, due in (('BI506I Adds 3 nights; due -19.97. Enter the payment and press F10.', '-19.97'),
                          ('BI508E The payment must equal the balance due of 1,240.00.', '1240.00')):
            fills = self.fill(random.Random(5), 'BI05A', told, [('FO-BALANCE', '-150.00')])
            self.assertGreater(sum(typed.get('FO-PAYAMT') == due and keys['F10'] == 88 for typed, keys in fills), 1800)

    def test_stage_2_adds_a_free_room_type_and_a_long_folio(self):
        plain, seen, longest = judge.make_seed([]), set(), 0
        for number in range(200):
            given = forms.more_data(random.Random(number), plain)
            store = judge.make_seed(given)
            seen.add(tuple(sorted({change['file'] for change in given})))
            for code, rows in plain.items():
                self.assertEqual({len(row) for row in rows}, {len(row) for row in store[code]})
            self.assertEqual(len({row[:10] for row in store['FOL']}), len(store['FOL']))
            self.assertFalse([row for row in store['ROM'] + store['RSV'] if 'DLX' in row])
            longest = max(longest, *Counter(row[:7] for row in store['FOL']).values())
            following = {row[:7]: int(row[75:78]) for row in store['RSV']}
            for row in set(store['FOL']) - set(plain['FOL']):
                self.assertLess(int(row[7:10]), following[row[:7]])
                datetime.date.fromisoformat(row[10:18])
                self.assertEqual(8 * int(row[53:60] + row[61:63]), 100 * int(row[64:71] + row[72:74]))
        self.assertEqual({(), ('RTY',), ('FOL', 'RSV'), ('FOL', 'RSV', 'RTY')}, seen)
        # Three pages of eight lines.
        self.assertGreater(longest, 16)

    def test_terminals_of_stage_2_often_do_the_same_at_once(self):
        frame = judge.Frame([' BI02A'.ljust(80), *[' ' * 80] * 23], (1, 1), 'READY')
        for stage, least, most in ((1, 0, 3), (2, 60, 140)):
            walk, repeated, before = compare.Walk(1, 7, KEYS, judge.load_fields(), stage), 0, None
            for number in range(300):
                chosen = walk.choose('AB'[number % 2], frame)
                repeated += chosen[0] != [] and chosen == before
                before = chosen
            self.assertTrue(least <= repeated <= most, repeated)


if __name__ == '__main__':
    unittest.main()
