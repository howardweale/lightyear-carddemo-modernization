"""The Big Iron Inn judge must pass correct answers and catch each kind of wrong one."""
import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock

from tools import big_iron_inn_judge as judge
from tools import big_iron_inn_pack as pack

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / 'spec/modernization/big-iron-inn'
REPLAY = ROOT / 'tests/fixtures/big_iron_inn/replay.py'
CASES = ['AS-040', 'AS-041', 'AS-042', 'AS-043', 'AS-045'] + [f'SD-{n:02}' for n in range(1, 14)]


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

    def test_judge_sends_the_requests_and_data_written_out_by_hand(self):
        menu = 'START A; TYPE A 16 29 4; KEY A ENTER'
        show = menu + '; TYPE A 4 21 0000019; KEY A ENTER'
        wanted = {
            'AS-040': menu + '; TYPE A 4 21 0000022; KEY A ENTER',
            'AS-041': show,
            'AS-042': show + '; TYPE A 12 21 102; KEY A ENTER; TYPE A 12 21 203; KEY A ENTER'
                             '; TYPE A 12 21 101; KEY A ENTER',
            'AS-043': show + '; KEY A F10',
            'AS-045': show + '; KEY A F10',
            'SD-01': 'START A; KEY A F3; START A; KEY A ENTER',
            'SD-02': 'START A; TYPE A 16 29 9; KEY A ENTER; KEY A F7; TYPE A 16 29 ; KEY A ENTER',
            'SD-03': menu + '; TYPE A 12 21 1; TYPE A 4 21 0000019; KEY A ENTER; TYPE A 4 21 1; KEY A F12'
                            '; TYPE A 4 21 0000022; KEY A ENTER; TYPE A 12 21 1; KEY A F12',
            'SD-04': show + '; TYPE A 12 21 105; KEY A F10; KEY A F10; TYPE A 12 21 1; KEY A F10',
            'SD-05': menu + '; KEY A ENTER; TYPE A 4 21 19X; KEY A ENTER; TYPE A 4 21 9999999; KEY A ENTER'
                            '; TYPE A 4 21 19; KEY A ENTER',
            'SD-06': menu + '; TYPE A 4 21 0000013; KEY A ENTER',
            'SD-07': show + '; KEY A F3',
            'SD-08': menu + '; START B; TYPE B 16 29 4; KEY B ENTER; TYPE A 4 21 0000019; KEY A ENTER'
                            '; TYPE B 4 21 0000031; KEY B ENTER; KEY A F10; KEY B F10',
            'SD-09': show,
            'SD-10': show + '; KEY A CLEAR; KEY A F10',
            'SD-11': show + '; TYPE A 12 21 999; KEY A ENTER; TYPE A 12 21 205; KEY A ENTER'
                            '; TYPE A 12 21 ; KEY A ENTER',
            'SD-12': show + '; TYPE A 12 21 102; KEY A ENTER; TYPE A 6 21 1; TYPE A 4 21 0000019; TYPE A 12 21 203'
                            '; KEY A ENTER; TYPE A 12 21 101; KEY A ENTER',
            'SD-13': show + '; KEY A F10; TYPE A 4 21 1; KEY A F10',
        }
        usual = ['CTL 202704150000031000016 00000000', 'ROM 103STD1SC0000000', 'ROM 105STD1SC0000000',
                 'ROM 201STD2SC0000000']
        data = {
            'AS-045': ['CTL 202704150000031000016R10000000', *usual[1:]],
            'SD-13': ['CTL 202704150000031000016R10000000', *usual[1:]],
            'SD-08': ['CTL 202704150000032000016 00000000', *usual[1:],
                      'RSV 0000031000007STD20270415202704161B000+00089.5000+0000000.000000000020270415001N'],
            'SD-09': [usual[0], 'ROM 103STD1SD0000000', 'ROM 105STD1SD0000000', 'ROM 201STD2SD0000000'],
        }
        self.assertEqual(CASES, list(wanted))
        for name, requests in wanted.items():
            with self.subTest(name), tempfile.TemporaryDirectory() as temp:
                log = Path(temp) / 'requests'
                self.assertEqual('passed', self.replay(name, log=log)['result'])
                lines = log.read_text('ascii').split('\n')
                seed = [line[5:] for line in lines if line.startswith('SEED ')]
                sent = [line for line in lines if not line.startswith('SEED ')]
                self.assertEqual([], [row for row in data.get(name, usual) if row not in seed])
                self.assertEqual((20, 31 if name == 'SD-08' else 30),
                                 tuple(sum(row.startswith(code) for row in seed) for code in ('ROM ', 'RSV ')))
                self.assertEqual(requests.split('; '), [line for line in sent[1:] if not line.startswith('DUMP ')])
                self.assertEqual('OPEN seed', sent[0])
                before_dumps = [sent[n - 1].split(' ')[0] for n, line in enumerate(sent) if line.startswith('DUMP ')]
                self.assertEqual(['OPEN'] + ['KEY'] * requests.count('KEY '), before_dumps)

    def test_every_check_in_screen_is_checked_in_full(self):
        every = {'CI-' + name for name in ('RESNO', 'GNAME', 'TYPE', 'TDESC', 'ARRIVAL', 'DEPART', 'GUESTS', 'NIGHTS',
                                           'STATUS', 'ROOM', 'FREE')}
        steps = [step['expect'] for case in self.cases.values() if case['origin'] == 'source-derived'
                 for step in case['steps'] if step['expect'].get('screen') == 'BI04A']
        self.assertEqual(45, len(steps))
        for want in steps:
            self.assertEqual((every, True, True), (set(want['fields']), 'message' in want, 'cursor' in want))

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
            'farewell-moved': ('SD-01', 'session end: expected ENDED'),
            'farewell-split': ('SD-01', 'session end: expected ENDED'),
            'stale-guest': ('SD-03', "step 4: CI-GNAME: expected 'Okonkwo-Reyes, Damaris'"),
            'lost-details': ('SD-10', "step 4: CI-GNAME: expected 'Kowalczyk, Agata', got ''"),
            'lost-room': ('SD-13', "step 3: CI-ROOM: expected '103', got ''"),
            'no-line-feed': ('AS-041', 'an answer has no line feed'),
            'huge-dump': ('AS-041', 'ctl.txt is far larger than its data'),
            'last-words': ('AS-041', "output after the last answer: 'BYE'"),
            'bad-exit': ('AS-041', 'the program ended with status 3'),
            'ended-early': ('AS-041', 'state: expected READY, got ENDED'),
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
        late = 'no complete answer in time'
        for fault, reason in {'hang': late, 'slow-lines': late,
                              'lingers': 'the program did not end when its input closed'}.items():
            with self.subTest(fault):
                row = self.replay('AS-041', fault, timeout=4)
                self.assertEqual(('failed', reason), (row['result'], row['note']))

    def test_a_program_that_keeps_running_out_of_time_is_given_up(self):
        for fault in ('hang', 'lingers'):
            command = [sys.executable, '-B', str(REPLAY), 'AS-041', fault]
            with self.subTest(fault), mock.patch.object(judge, 'MOST_LATE', 2):
                rows = judge.run_cases(command, [self.cases['AS-041']] * 4, self.fields, self.layouts, 4)
                self.assertEqual(['failed', 'failed', 'not run', 'not run'], [row['result'] for row in rows])
                self.assertEqual('the program ran out of time in 2 earlier cases', rows[-1]['note'])

    def test_container_failures_and_program_failures_are_told_apart(self):
        def run(code, timeout=20):
            command = [sys.executable, '-c', 'import sys, time; ' + code, '{name}']
            return judge.run_case(command, self.cases['AS-041'], self.fields, self.layouts, timeout)

        started = "sys.stdout.buffer.write(b'STARTED\\n'); sys.stdout.flush(); "
        with mock.patch.object(judge, 'remove_container') as remove:
            with self.assertRaisesRegex(RuntimeError, 'the container did not start: .*no such image'):
                run("sys.stderr.write('no such image'); sys.exit(125)")
            with mock.patch.object(judge, 'CONTAINER_START', 1), self.assertRaises(RuntimeError):
                run('time.sleep(60)')
            for code, reason in {started + 'sys.exit(125)': 'the program ended early',
                                 'time.sleep(3); ' + started + 'time.sleep(60)': 'no complete answer in time'}.items():
                with self.subTest(code):
                    row = run(code, 1)
                    self.assertEqual(('failed', reason), (row['result'], row['note']))
        self.assertEqual(4, len({call.args[0] for call in remove.call_args_list}))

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
