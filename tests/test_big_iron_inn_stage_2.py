"""Stage 2 of the Big Iron Inn pilot: its cases, its contract pack, and tasks that send several screens."""
import json
from pathlib import Path
import re
import sys
import tempfile
import unittest

from tools import big_iron_inn_judge as judge
from tools import big_iron_inn_pack as pack

ROOT = Path(__file__).resolve().parents[1]
REPLAY = ROOT / 'tests/fixtures/big_iron_inn/replay.py'
PUBLISHED = [
    'AS-001', 'AS-044', 'AS-003', 'AS-004', 'AS-005', 'AS-006', 'AS-007', 'AS-008', 'AS-010', 'AS-011', 'AS-012',
    'AS-013', 'AS-014', 'AS-015', 'AS-016', 'AS-017', 'AS-018', 'AS-019', 'AS-020', 'AS-030', 'AS-031', 'AS-032',
    'AS-033', 'AS-034', 'AS-050', 'AS-051', 'AS-052', 'AS-053', 'AS-054', 'AS-055', 'AS-060', 'AS-061', 'AS-062',
    'AS-063', 'AS-070', 'AS-071', 'AS-072', 'AS-073', 'AS-074', 'AS-080', 'AS-081', 'AS-082', 'AS-083',
]
DERIVED = [
    'SD-001', 'SD-002', 'SD-101', 'SD-102', 'SD-103', 'SD-104', 'SD-105', 'SD-106', 'SD-107', 'SD-108', 'SD-109',
    'SD-110', 'SD-201', 'SD-202', 'SD-203', 'SD-204', 'SD-205', 'SD-206', 'SD-207', 'SD-208', 'SD-209', 'SD-210',
    'SD-211', 'SD-212', 'SD-213', 'SD-214', 'SD-215', 'SD-301', 'SD-302', 'SD-303', 'SD-304', 'SD-305', 'SD-306',
    'SD-307', 'SD-308', 'SD-309', 'SD-310', 'SD-311', 'SD-501', 'SD-502', 'SD-503', 'SD-504', 'SD-505', 'SD-506',
    'SD-507', 'SD-508', 'SD-509', 'SD-510', 'SD-511', 'SD-512', 'SD-513', 'SD-601', 'SD-602', 'SD-603', 'SD-604',
    'SD-605', 'SD-606', 'SD-607', 'SD-608', 'SD-609', 'SD-610', 'SD-611', 'SD-701', 'SD-702', 'SD-703', 'SD-704',
    'SD-705', 'SD-706', 'SD-707', 'SD-708', 'SD-709', 'SD-710', 'SD-711', 'SD-712', 'SD-713', 'SD-714', 'SD-801',
    'SD-802', 'SD-803', 'SD-804',
]


class BigIronInnStage2Test(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.fields, cls.layouts = judge.load_fields(), judge.load_layouts()
        cls.cases = {case['id']: case for case in judge.load_stage(2)}

    def replay(self, name, fault='none', log=None):
        command = [sys.executable, '-B', str(REPLAY), name, fault, *([str(log)] if log else [])]
        return judge.run_case(command, self.cases[name], self.fields, self.layouts)

    def test_stage_2_is_exactly_the_reviewed_cases(self):
        self.assertEqual(PUBLISHED + DERIVED, list(self.cases))
        first = {case['id'] for case in judge.load_stage(1)}
        self.assertEqual(set(), first & set(self.cases))
        online = {name for name, case in judge.load_published().items() if judge.supported(case)}
        self.assertEqual(online, {name for name in first | set(PUBLISHED) if name.startswith('AS-')} | {'AS-002'})

    def test_correct_replay_passes_every_case(self):
        for name in self.cases:
            with self.subTest(name):
                row = self.replay(name)
                self.assertEqual(('passed', ''), (row['result'], row['note']))

    def test_judge_sends_the_requests_written_out_by_hand(self):
        wanted = {
            # The floors waiting, then two screens for each of the four floors, then the result.
            'AS-081': 'START A; TYPE A 16 29 8; KEY A ENTER; TYPE A 4 21 A; KEY A ENTER; WAIT A; WAIT A; WAIT A; WAIT A'
                      '; WAIT A; WAIT A; WAIT A; WAIT A; WAIT A',
            'AS-019': 'START A; TYPE A 16 29 2; KEY A ENTER; START B; TYPE B 16 29 2; KEY B ENTER; TYPE A 4 21 C'
                      '; TYPE A 5 21 0000025; KEY A ENTER; TYPE B 4 21 C; TYPE B 5 21 0000025; KEY B ENTER'
                      '; TYPE A 10 59 2027-04-23; KEY A ENTER; TYPE B 11 21 1; KEY B ENTER; KEY A F10; KEY B F10',
            'SD-803': 'START B; TYPE B 16 29 4; KEY B ENTER; TYPE B 4 21 0000019; KEY B ENTER; START A; TYPE A 16 29 8'
                      '; KEY A ENTER; TYPE A 4 21 A; KEY A ENTER; KEY B F10; WAIT A; WAIT A; TYPE B 4 21 20'
                      '; KEY B ENTER; WAIT A; WAIT A; WAIT A; WAIT A; KEY B ENTER; WAIT A; WAIT A; WAIT A; KEY B F10',
        }
        for name, requests in wanted.items():
            with self.subTest(name), tempfile.TemporaryDirectory() as temp:
                log = Path(temp) / 'requests'
                self.assertEqual('passed', self.replay(name, log=log)['result'])
                sent = [line for line in log.read_text('ascii').split('\n')
                        if not line.startswith(('SEED ', 'OPEN ', 'PROBE '))]
                self.assertEqual(requests.split('; '), [line for line in sent if not line.startswith('DUMP ')])
                # The data is checked once after OPEN, then after every key and every WAIT.
                before = [sent[n - 1].split(' ')[0] for n, line in enumerate(sent) if n and line.startswith('DUMP ')]
                self.assertEqual([part.split(' ')[0] for part in requests.split('; ')
                                  if part.startswith(('KEY ', 'WAIT '))], before)

    def test_judge_tries_every_locked_field_and_no_open_one(self):
        with tempfile.TemporaryDirectory() as temp:
            log = Path(temp) / 'requests'
            self.assertEqual('passed', self.replay('AS-044', log=log)['result'])
            sent = [line for line in log.read_text('ascii').split('\n') if not line.startswith('DUMP ')]
        # Check-in, session B: the entry screen, the confirm state, then the room taken by the other terminal.
        first, confirm, taken = (n for n, line in enumerate(sent) if line.startswith('KEY B '))
        number, room, last = ['4 21'], ['12 21'], ['15 2']
        shown = ['6 21', '7 21', '7 30', '8 21', '8 59', '9 21', '9 59', '10 21']
        for part, wanted in ((sent[first:confirm], shown + room + last), (sent[confirm:taken], number + shown + last),
                             (sent[taken:], shown + last)):
            self.assertEqual([f'PROBE B {spot} 1' for spot in wanted], [line for line in part if line.startswith('PROBE B')])

    def test_wrong_alignment_dates_and_open_fields_are_caught(self):
        for fault, name, reason in (
                ('unaligned', 'SD-801', "step 2: HS-TROOMS: expected '  0', got '0'"),
                ('wrong-date', 'SD-701', "step 1: date: expected '2027-04-15', got '2027-01-01'"),
                ('unlocked', 'AS-044', "step 1: RS-GNAME: TYPE was answered with 'OK', not 'LOCKED'"),
                ('unlocked-deposit', 'AS-044', "step 2: RS-DEPOSIT: TYPE was answered with 'OK', not 'LOCKED'")):
            with self.subTest(fault):
                row = self.replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, row['note'])

    def test_numbers_dates_and_continued_headings_are_read_as_the_source_shows_them(self):
        for wanted, value, length, edited in (
                ('-    150.50', '-150.50', 11, 'sign first'), ('     150.50', '150.50', 11, 'sign first'),
                ('        -9.47', '-9.47', 13, True), (' 25%', '25%', 4, True), ('', '', 13, True), ('7', '7', 3, False)):
            self.assertEqual(wanted, judge.exact(value, length, edited))
        self.assertEqual('sign first', self.fields['RS-BALANCE']['edited'])
        for screen, layout in self.layouts.items():
            with self.subTest(screen):
                self.assertEqual([(1, 71, 10)], [layout['named'][name] for name in judge.DATES if name in layout['named']])
        heading = next(text for row, col, text in self.layouts['BI01A']['fixed'] if (row, col) == (7, 2))
        self.assertEqual('S Type Description                    Beds Max      Rate  Free  Stay total', heading)

    def test_a_completion_cannot_contradict_the_author(self):
        stage = {'shown': {'set': {'HS-SCOPE': 'A', 'HS-PCT': '25%'}}, 'open': {'scope': ['HS-SCOPE']}}
        want = {'screen': 'BI08A', 'message': '', 'fields': {'HS-PCT': '25%'}}
        full = judge.complete(want, {'cursor': 'HS-SCOPE', 'shown': 'set', 'open': 'scope'}, stage)
        self.assertEqual({'screen': 'BI08A', 'message': '', 'cursor': 'HS-SCOPE', 'open': ['HS-SCOPE'],
                          'fields': {'HS-SCOPE': 'A', 'HS-PCT': '25%'}}, full)
        for more in ({'shown': 'set', 'fields': {'HS-PCT': '50%'}}, {'message': 'x'}, {'fields': {'HS-SCOPE': 'A'}}):
            with self.subTest(more), self.assertRaises(ValueError):
                judge.complete(want, more, stage)
        sweep = {**want, 'progress': [{'message': 'one'}, {'message': 'two'}]}
        done = judge.complete(sweep, {'progress': [{'message': ''}, {'message': 'one'}, {'message': 'two'}]}, stage)
        self.assertEqual(['', 'one', 'two'], [part['message'] for part in done['progress']])
        for sends in ([], ['one'], ['', 'two', 'one'], ['one', 'two', 'three']):
            with self.subTest(sends), self.assertRaises(ValueError):
                judge.complete(sweep, {'progress': [{'message': text} for text in sends]}, stage)

    def test_faults_in_a_task_that_sends_several_screens_are_caught(self):
        for fault, name, reason in (
                ('never-busy', 'AS-081', 'step 2: state: expected BUSY, got READY'),
                ('never-busy', 'SD-801', 'step 2: state: expected BUSY, got READY'),
                ('always-busy', 'SD-801', 'step 1: state: expected READY, got BUSY'),
                ('early-commit', 'AS-081', 'step 2: unexpected change: ROM'),
                ('lost-send', 'AS-081', "step 2: message: expected '', got 'BI803I Sweep running: floor 1 done"),
                ('stuck', 'AS-081', "step 2: HS-STATE.1: expected 'In progress', got 'Waiting'"),
                ('lost-change', 'SD-801', 'step 4: missing change: ROM')):
            with self.subTest(fault, name=name):
                row = self.replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, row['note'])

    def test_every_screen_is_checked_in_full(self):
        for case in self.cases.values():
            for number, step in enumerate(case['steps'], 1):
                want = step['expect']
                sends = [{**part, 'screen': want['screen'], 'busy': True} for part in want.get('progress', [])]
                for shown in [*sends, want] if 'ended' not in want else []:
                    with self.subTest(case['id'], step=number):
                        self.assertEqual(set(judge.on_screen(self.fields, shown['screen'])), set(shown['fields']))
                        self.assertIn('message', shown)
                        for key in ('cursor', 'open'):
                            self.assertNotEqual(key in shown, shown.get('busy', False))
                        for name in shown.get('open', []):
                            self.assertTrue(self.fields[name.split('.')[0]]['input'], name)

    def test_translator_pack_holds_the_stage_2_contract_and_no_answers(self):
        with tempfile.TemporaryDirectory() as temp:
            first, second = pack.build(Path(temp) / 'one', 1), pack.build(Path(temp) / 'two', 2)
            text = b'\n'.join(path.read_bytes() for path in (Path(temp) / 'two').rglob('*') if path.is_file())
        self.assertEqual(['CONTRACT.md'], [name for name in second if first.get(name) != second[name]])
        self.assertEqual(set(first), set(second))
        text = text.decode('utf-8')
        self.assertIn('## Stage 2 scope', text)
        self.assertEqual([], re.findall(r'\b(?:AS|SD)-\d{2,3}\b', text))
        answers = {'Kowalczyk', 'Brennick', 'Acceptance scenarios'}
        for case in self.cases.values():
            for step in case['steps']:
                answers |= {change['after'] for change in step['expect'].get('changes', []) if change['after']}
        self.assertEqual([], [answer for answer in sorted(answers) if answer in text])

    def test_each_file_names_its_sources_and_explains_what_it_leaves_out(self):
        for path in sorted((ROOT / 'factory/big-iron-inn/stage-2').glob('*.json')):
            stage = json.loads(path.read_text(encoding='utf-8'))
            with self.subTest(path.name):
                self.assertEqual(path.stem.upper(), stage['function'])
                self.assertTrue(all(stage['not-used'].values()))
                self.assertTrue(all(case['basis'] for case in stage['source-derived']))


if __name__ == '__main__':
    unittest.main()
