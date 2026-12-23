"""The Big Iron Inn judge must pass correct answers and catch each kind of wrong one."""
import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest

from tools import big_iron_inn_judge as judge
from tools import big_iron_inn_pack as pack

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / 'spec/modernization/big-iron-inn'
REPLAY = ROOT / 'tests/fixtures/big_iron_inn/replay.py'
CASES = ['AS-040', 'AS-041', 'AS-042', 'AS-043', 'AS-045'] + [f'SD-{n:02}' for n in range(1, 12)]


class BigIronInnJudgeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.fields, cls.layouts = judge.load_fields(), judge.load_layouts()
        cls.published = judge.load_published()
        cls.cases = {case['id']: case for case in judge.load_stage()}

    def replay(self, name, fault='none', timeout=20, log=None):
        command = [sys.executable, '-B', str(REPLAY), name, fault, *([str(log)] if log else [])]
        return judge.run_case(command, self.cases[name], self.fields, self.layouts, timeout)

    def test_upstream_bytes_match_their_checksums(self):
        listed = dict(reversed(line.split('  ', 1)) for line in (SPEC / 'SHA256SUMS').read_text().splitlines())
        actual = {path.relative_to(SPEC).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
                  for path in (SPEC / 'upstream').rglob('*') if path.is_file()}
        self.assertEqual(78, len(listed))
        self.assertEqual(listed, actual)

    def test_stage_1_is_exactly_the_reviewed_cases(self):
        self.assertEqual(60, len(self.published))
        self.assertEqual(CASES, list(self.cases))
        self.assertEqual([], [name for name, case in self.cases.items() if not judge.supported(case)])

    def test_field_positions_agree_with_the_bms_maps(self):
        names = {'RESNO': 'RESNO', 'GNAME': 'GNAME', 'TYPE': 'RTYPE', 'TDESC': 'TDESC', 'ARRIVAL': 'ARRIVAL',
                 'DEPART': 'DEPART', 'GUESTS': 'GUESTS', 'NIGHTS': 'NIGHTS', 'STATUS': 'RSTATUS',
                 'ROOM': 'ROOM', 'FREE': 'FREE'}
        for field, name in names.items():
            with self.subTest(field):
                self.assertEqual(self.layouts['BI04A']['named'][name], judge.place(self.fields, 'CI-' + field)[:3])
        self.assertEqual(self.layouts['BI00A']['named']['MENUSEL'], judge.place(self.fields, 'MENU-SEL')[:3])

    def test_map_reader_against_values_read_by_hand(self):
        named, fixed = self.layouts['BI04A']['named'], self.layouts['BI04A']['fixed']
        self.assertEqual({'RESNO': (4, 21, 7), 'ROOM': (12, 21, 3), 'FREE': (15, 2, 79), 'MSGLINE': (23, 2, 79),
                          'HDDATE': (1, 71, 10)},
                         {name: named[name] for name in ('RESNO', 'ROOM', 'FREE', 'MSGLINE', 'HDDATE')})
        self.assertEqual((13, 18), (len(named), len(fixed)))
        for text in ((1, 2, 'BI04A'), (1, 23, 'CHECK-IN'), (12, 2, 'Room number . .  :'), (24, 26, 'F10=Check in')):
            self.assertIn(text, fixed)
        self.assertIn((7, 12, '2  Reservations: new, change, cancel, inquire'), self.layouts['BI00A']['fixed'])

    def test_correct_replay_passes_every_case(self):
        for name in CASES:
            with self.subTest(name):
                row = self.replay(name)
                self.assertEqual(('passed', ''), (row['result'], row['note']))

    def test_judge_sends_the_requests_written_out_by_hand(self):
        idle, audit = '202704150000031000016 00000000', '202704150000031000016R10000000'
        start = ['DUMP dump-0', 'START A', 'TYPE A 16 29 4', 'KEY A ENTER', 'DUMP dump-1',
                 'TYPE A 4 21 0000019', 'KEY A ENTER', 'DUMP dump-2']
        wanted = {
            'AS-043': ['OPEN seed', 'CTL ' + idle, *start, 'KEY A F10', 'DUMP dump-3'],
            'AS-045': ['OPEN seed', 'CTL ' + audit, *start, 'KEY A F10', 'DUMP dump-3'],
            'SD-04': ['OPEN seed', 'CTL ' + idle, *start, 'TYPE A 12 21 105', 'KEY A F10', 'DUMP dump-3',
                      'KEY A F10', 'DUMP dump-4', 'TYPE A 12 21 1', 'KEY A F10', 'DUMP dump-5'],
            'SD-08': ['OPEN seed', 'CTL 202704150000032000016 00000000', 'DUMP dump-0', 'START A', 'TYPE A 16 29 4',
                      'KEY A ENTER', 'DUMP dump-1', 'START B', 'TYPE B 16 29 4', 'KEY B ENTER', 'DUMP dump-2',
                      'TYPE A 4 21 0000019', 'KEY A ENTER', 'DUMP dump-3', 'TYPE B 4 21 0000031', 'KEY B ENTER',
                      'DUMP dump-4', 'KEY A F10', 'DUMP dump-5', 'KEY B F10', 'DUMP dump-6'],
        }
        for name, requests in wanted.items():
            with self.subTest(name), tempfile.TemporaryDirectory() as temp:
                log = Path(temp) / 'requests'
                self.assertEqual('passed', self.replay(name, log=log)['result'])
                self.assertEqual(requests, log.read_text('ascii').split('\n'))

    def test_each_fault_is_caught_for_its_own_reason(self):
        faults = {
            'screen': ('AS-041', "screen: expected 'BI04A'"),
            'message': ('AS-043', 'message: expected'),
            'shifted-message': ('AS-043', 'message: expected'),
            'field': ('AS-041', 'CI-GNAME: expected'),
            'cursor': ('AS-041', 'cursor: expected (12, 21) in CI-ROOM, got (12, 22)'),
            'lost-heading': ('AS-041', 'fixed text at 1,9'),
            'stray-text': ('AS-041', "text outside the map on row 20: 'DEBUG'"),
            'wrong-date': ('AS-041', "date: expected '2027-04-15'"),
            'lost-change': ('AS-043', 'missing change: RSV'),
            'silent-write': ('AS-045', 'step 3: unexpected change: ROM'),
            'seed-loss': ('AS-041', 'the data changed between OPEN and DUMP'),
            'locked': ('AS-041', "TYPE was answered with 'LOCKED'"),
            'unlocked': ('SD-03', "TYPE was answered with 'OK', not 'LOCKED'"),
            'kept-menu': ('SD-01', 'session end: expected ENDED'),
            'ended-early': ('AS-041', 'the session ended unexpectedly'),
            'short-row': ('AS-041', 'not an 80-column screen row'),
            'extra-screen': ('AS-041', "DUMP was answered with 'SCREEN'"),
            'crash': ('AS-041', 'the program ended early'),
        }
        for fault, (name, reason) in faults.items():
            with self.subTest(fault):
                row = self.replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, row['note'])

    def test_silent_and_dripping_programs_run_out_of_time(self):
        for fault in ('hang', 'slow-lines'):
            with self.subTest(fault):
                row = self.replay('AS-041', fault, timeout=4)
                self.assertEqual(('failed', 'no complete answer in time'), (row['result'], row['note']))

    def test_later_stages_are_never_counted_as_passed(self):
        for name in ('AS-081', 'AS-090', 'AS-091', 'DEMO'):
            with self.subTest(name):
                row = judge.run_case(['false'], self.published[name], self.fields, self.layouts)
                self.assertEqual('not checked', row['result'])

    def test_translator_pack_is_the_exact_reviewed_inventory(self):
        listed = [line.split('  ', 1)[1] for line in (SPEC / 'SHA256SUMS').read_text().splitlines()]
        prefix = 'upstream/cobol-cics-vsam/'
        wanted = {'source/' + name.removeprefix(prefix) for name in listed
                  if name.startswith(prefix) and name != prefix + 'README.md'}
        with tempfile.TemporaryDirectory() as temp:
            target = Path(temp) / 'pack'
            pack.build(target)
            files = {path.relative_to(target).as_posix(): path.read_bytes()
                     for path in target.rglob('*') if path.is_file()}
        self.assertEqual(wanted | {'CONTRACT.md', 'LICENSE.md', 'layouts.json'}, set(files))
        changed = [name for name in wanted
                   if files[name] != (SPEC / 'upstream/cobol-cics-vsam' / name.removeprefix('source/')).read_bytes()]
        self.assertEqual(['source/cobol/bive00.cbl'], changed)
        text = b'\n'.join(files.values()).decode('utf-8')
        answers = {'AS-0', 'SD-0', 'Kowalczyk', 'Acceptance scenarios'}
        for case in self.cases.values():
            for step in case['steps']:
                answers |= {change['after'] for change in step['expect'].get('changes', [])}
        self.assertEqual([], [answer for answer in sorted(answers) if answer in text])

    def test_stage_file_explains_the_scenario_it_leaves_out(self):
        stage = json.loads((ROOT / 'factory/big-iron-inn/stage-1.json').read_text(encoding='utf-8'))
        self.assertEqual(['AS-002'], list(stage['not-used']))
        self.assertTrue(all(case['basis'] for case in stage['source-derived']))


if __name__ == '__main__':
    unittest.main()
