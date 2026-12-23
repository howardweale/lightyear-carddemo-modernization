"""Stage 2 of the Big Iron Inn pilot: its cases, its contract pack, and tasks that send several screens."""
import json
from pathlib import Path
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
    'SD-001', 'SD-002', 'SD-101', 'SD-102', 'SD-103', 'SD-104', 'SD-105', 'SD-106', 'SD-107', 'SD-108', 'SD-201',
    'SD-202', 'SD-203', 'SD-204', 'SD-205', 'SD-206', 'SD-207', 'SD-208', 'SD-209', 'SD-210', 'SD-211', 'SD-212',
    'SD-301', 'SD-302', 'SD-303', 'SD-304', 'SD-305', 'SD-306', 'SD-307', 'SD-308', 'SD-309', 'SD-501', 'SD-502',
    'SD-503', 'SD-504', 'SD-505', 'SD-506', 'SD-507', 'SD-508', 'SD-509', 'SD-510', 'SD-601', 'SD-602', 'SD-603',
    'SD-604', 'SD-605', 'SD-606', 'SD-607', 'SD-608', 'SD-609', 'SD-701', 'SD-702', 'SD-703', 'SD-704', 'SD-705',
    'SD-706', 'SD-707', 'SD-708', 'SD-709', 'SD-710', 'SD-801', 'SD-802', 'SD-803', 'SD-804',
]
SCREENS = {'BI00A': 'MENU', 'BI01A': 'AV', 'BI02A': 'RS', 'BI03A': 'RL', 'BI04A': 'CI', 'BI05A': 'FO', 'BI06A': 'GM',
           'BI07A': 'RM', 'BI07B': 'RT', 'BI08A': 'HS'}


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
            # The stand-in shows a sweep's floors once, then each published screen.
            'AS-081': 'START A; TYPE A 16 29 8; KEY A ENTER; TYPE A 4 21 A; KEY A ENTER; WAIT A; WAIT A; WAIT A; WAIT A'
                      '; WAIT A',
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
                sent = [line for line in log.read_text('ascii').split('\n') if not line.startswith(('SEED ', 'OPEN '))]
                self.assertEqual(requests.split('; '), [line for line in sent if not line.startswith('DUMP ')])
                # The data is checked once after OPEN, then after every key and every WAIT.
                before = [sent[n - 1].split(' ')[0] for n, line in enumerate(sent) if n and line.startswith('DUMP ')]
                self.assertEqual([part.split(' ')[0] for part in requests.split('; ')
                                  if part.startswith(('KEY ', 'WAIT '))], before)

    def test_faults_in_a_task_that_sends_several_screens_are_caught(self):
        running = 'BI803I Sweep running: floor'
        for fault, name, reason in (
                ('never-busy', 'AS-081', f"step 2: progress: missing '{running} 1 done, 1 of 4 floors.'"),
                ('never-busy', 'SD-801', 'step 2: state: expected BUSY, got READY'),
                ('always-busy', 'SD-801', 'step 1: state: expected READY, got BUSY'),
                ('early-commit', 'AS-081', 'step 2: unexpected change: ROM'),
                ('lost-floor', 'AS-081', f"step 2: message: expected '{running} 2 done, 2 of 4 floors.'"),
                ('stuck', 'AS-081', 'state: expected READY, got BUSY'),
                ('lost-change', 'SD-801', 'step 4: missing change: ROM')):
            with self.subTest(fault, name=name):
                row = self.replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, row['note'])

    def test_every_derived_screen_is_checked_in_full(self):
        for case in self.cases.values():
            for number, step in enumerate(case['steps'], 1):
                want = step['expect']
                if case['origin'] == 'published' or case['id'] == 'SD-001' or 'ended' in want:
                    continue
                with self.subTest(case['id'], step=number):
                    every = {name if field['row'] == field['last'] else f'{name}.{line}'
                             for name, field in self.fields.items() if name.split('-')[0] == SCREENS[want['screen']]
                             for line in range(1, field['last'] - field['row'] + 2)}
                    self.assertEqual(every, set(want['fields']))
                    self.assertIn('message', want)
                    self.assertNotEqual('cursor' in want, want.get('busy', False))

    def test_translator_pack_holds_the_stage_2_contract_and_no_answers(self):
        with tempfile.TemporaryDirectory() as temp:
            first, second = pack.build(Path(temp) / 'one', 1), pack.build(Path(temp) / 'two', 2)
            text = b'\n'.join(path.read_bytes() for path in (Path(temp) / 'two').rglob('*') if path.is_file())
        self.assertEqual(['CONTRACT.md'], [name for name in second if first.get(name) != second[name]])
        self.assertEqual(set(first), set(second))
        text = text.decode('utf-8')
        self.assertIn('## Stage 2 scope', text)
        answers = {'AS-0', 'SD-', 'Kowalczyk', 'Brennick', 'Acceptance scenarios'}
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
