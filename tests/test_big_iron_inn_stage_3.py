"""Stage 3 of the Big Iron Inn pilot: the batch jobs, the demo story, and how the judge checks a job."""
from concurrent.futures import ThreadPoolExecutor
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
COBOL = judge.UPSTREAM / 'cobol-cics-vsam'
PUBLISHED = [f'AS-{number:03}' for number in range(90, 100)] + ['DEMO']
DERIVED = [f'SB-{job}{number:02}' for job, last in ((1, 9), (2, 13), (3, 6), (4, 5), (5, 2))
           for number in range(1, last + 1)]


class BigIronInnStage3Test(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.fields, cls.layouts = judge.load_fields(), judge.load_layouts()
        cls.cases = {case['id']: case for case in judge.load_stage(3)}
        cls.jobs = [(case, step) for case in cls.cases.values() for step in case['steps'] if 'job' in step]

    def replay(self, name, fault='none'):
        command = [sys.executable, '-B', str(REPLAY), name, fault]
        return judge.run_case(command, self.cases[name], self.fields, self.layouts)

    def test_stage_3_is_exactly_the_reviewed_cases(self):
        self.assertEqual(PUBLISHED + DERIVED, list(self.cases))
        # With the three stages, every scenario of the author is used except the one that contradicts the COBOL.
        used = {case['id'] for stage in (1, 2, 3) for case in judge.load_stage(stage)}
        self.assertEqual({'AS-002'}, set(judge.load_published()) - used)

    def test_correct_replay_passes_every_case(self):
        with ThreadPoolExecutor(4) as pool:
            for name, row in zip(self.cases, pool.map(self.replay, self.cases)):
                with self.subTest(name):
                    self.assertEqual(('passed', ''), (row['result'], row['note']))

    def test_judge_sends_the_requests_written_out_by_hand(self):
        nothing = '9 no BIPARM'
        wanted = {
            'AS-095': f'JOB BJ02 81 COMMIT=2,STOPAFTER=2; JOB BJ02 {nothing}; JOB BJ05 {nothing}',
            'SB-101': "JOB BJ01 81 'BUSDATE =20270514,'; START A; TYPE A 16 29 4; KEY A ENTER; TYPE A 4 21 28"
                      f'; KEY A ENTER; JOB BJ05 {nothing}',
            'SB-502': "JOB BJ05 81 ANYTHING AT ALL, EVEN THIS; JOB BJ05 81 ''; JOB BJ05 81 ",
        }
        for name, requests in wanted.items():
            with self.subTest(name), tempfile.TemporaryDirectory() as temp:
                log = Path(temp) / 'requests'
                command = [sys.executable, '-B', str(REPLAY), name, 'none', str(log)]
                row = judge.run_once(command, self.cases[name], self.fields, self.layouts)
                self.assertEqual(('passed', ''), (row['result'], row['note']))
                sent = [line for line in log.read_text('ascii').split('\n') if not line.startswith('SEED ')]
                asked = [line for line in sent if not line.startswith(('OPEN ', 'DUMP ', 'PROBE '))]
                self.assertEqual(requests.split('; '), asked)
                # The data is checked before and after every job.
                runs = [n for n, line in enumerate(sent) if line.startswith('JOB ')]
                self.assertEqual({'DUMP'}, {sent[n + step].split(' ')[0] for n in runs for step in (-1, 1)})

    def test_a_job_gets_its_parameter_record_and_seed_files(self):
        room, code = '102STD1SD0000000', 'ZZZZTour                          C08.00'
        seeds = judge.changed_seed([{'file': 'ROM', 'before': room, 'after': '102ZZZ1SD0000000'},
                                    {'file': 'CTL', 'before': '202704150000031000016 00000000', 'after': None},
                                    {'file': 'CHG', 'before': None, 'after': 'AAAA' + code[4:]}])
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp)
            judge.write_job(folder, 'BUSDATE=20270501', seeds)
            found = {path.name: path.read_bytes() for path in folder.iterdir()}
        self.assertEqual({'BIPARM', *('SEED' + file for file in judge.FILES)}, set(found))
        self.assertEqual(b'BUSDATE=20270501'.ljust(80) + b'\n', found['BIPARM'])
        self.assertEqual(b'', found['SEEDCTL'])
        # A changed record keeps its place, even where that breaks the order, and a new one comes last.
        self.assertEqual(['101', '102', '103'], [row[:3] for row in found['SEEDROM'].decode('ascii').split('\n')[:3]])
        self.assertIn(b'102ZZZ1SD0000000\n', found['SEEDROM'])
        self.assertTrue(found['SEEDCHG'].endswith(b'\nAAAA' + code[4:].encode() + b'\n'))
        with tempfile.TemporaryDirectory() as temp:
            judge.write_job(Path(temp), None, None)
            self.assertEqual([], list(Path(temp).iterdir()))

    def test_a_job_may_leave_only_its_own_files(self):
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp)
            (folder / 'SEEDCTL').touch()
            self.assertEqual({'JOBLOG': []}, judge.read_job(folder, 'BJ01'))
            for place, name in ((folder, 'BJ02'), (folder / 'gone', 'BJ01')):
                with self.subTest(name), self.assertRaises(judge.Failed):
                    judge.read_job(place, name)

    def test_each_fault_is_caught_for_its_own_reason(self):
        for fault, name, reason in (
                ('no-code', 'AS-092', "JOB was answered with 'DONE', not a return code"),
                ('wrong-code', 'AS-095', 'step 1: return code: expected 16, got 20'),
                ('lost-line', 'SB-202', "step 1: JOBLOG record 1: expected 'BI904I Night audit started"),
                ('short-record', 'AS-090', 'JOBLOG does not consist of records of 100 characters'),
                ('one-page', 'SB-208', "step 1: AUDRPT record 59: expected '1BJ02  BIG IRON INN"),
                ('wrong-total', 'AS-096', "expected ' *** End of report ***', got ' *** End of report ***?'"),
                ('lost-record', 'AS-092', "step 2: UNLDFOL record 1: expected '000000100120270317ROOM"),
                ('unload-anyway', 'SB-502', "step 1: UNLDCTL record 1: expected 'no record', got '20270415"),
                ('work-file', 'AS-096', "BJ03 left files that are not its own: ['SORTWK01']"),
                ('half-load', 'AS-091', 'step 1: the store is not empty; unexpected change: CHG + CARDPayment by card'),
                ('lost-change', 'AS-094', 'step 1: missing change: CTL - 202704150000031000016 00000000'),
                ('old-date', 'SB-211', "step 6: date: expected '2027-04-16', got '2027-04-15'"),
                ('old-date', 'DEMO', "step 26: date: expected '2027-04-17', got '2027-04-15'"),
                ('crash', 'DEMO', 'the program ended early')):
            with self.subTest(fault, name=name):
                row = self.replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, row['note'])

    def test_every_job_is_checked_in_full(self):
        for case, step in self.jobs:
            want = step['expect']
            with self.subTest(case['id'], job=step['job']):
                # Only an arrivals report that goes well and a job that stops on a technical error write no log.
                silent = (step['job'], want['return-code']) == ('BJ03', 0) or case['id'] in ('SB-306', 'SB-405')
                self.assertEqual(silent, not want['job-log'])
                self.assertTrue(all(len(line) <= 100 for line in want['job-log']))
                self.assertTrue(all(re.match(r'BI9\d\d[EIS] .', line) for line in want['job-log']))
                self.assertEqual(step['job'] in judge.REPORTS, 'report' in want)
                for page in want.get('report', []):
                    self.assertTrue(page[0] and len(page) <= 60 and max(map(len, page)) <= judge.COLS)

    def test_the_cases_reach_every_batch_message_and_every_reason_to_reject_a_record(self):
        def statements(path):
            return '\n'.join(line[6:72] for line in path.read_text('ascii').splitlines() if line[6:7] != '*')
        logs = '\n'.join(line for _, step in self.jobs for line in step['expect']['job-log'])
        batch = set(re.findall(r"'(BI9\d\d[EIS])'", '\n'.join(map(statements, (COBOL / 'cobol').glob('bivb0*.cbl')))))
        # Stores that are not loaded, and file errors, are outside the contract.
        reached = set(re.findall(r'BI9\d\d[EIS]', logs))
        self.assertLessEqual(reached, batch)
        self.assertEqual(13, len(reached))
        reasons = set(re.findall(r"MOVE '([a-z][a-z -]+)'\s+TO WS-REASON", statements(COBOL / 'cobol/bivb01.cbl')))
        self.assertEqual(51, len(reasons))
        self.assertEqual([], [reason for reason in sorted(reasons) if f': {reason}.' not in logs])

    def test_repeated_rows_are_written_out(self):
        row = {'from': 9, 'to': 11, 'row': {'after': '{n:07}X{n:3}'}}
        rows = [{'after': text} for text in ('0000009X  9', '0000010X 10', '0000011X 11')]
        self.assertEqual({'given': [*rows, 'end'], 'other': 1}, judge.write_out({'given': [row, 'end'], 'other': 1}))
        page = self.cases['SB-208']['steps'][0]['expect']['report'][0]
        self.assertEqual((58, 'Overdue     0000085'), (len(page), page[-1][:19]))
        self.assertEqual(56, len(self.cases['SB-208']['given']))

    def test_a_completed_job_cannot_contradict_the_author_or_expect_the_unknown(self):
        want, stage = {'return-code': 8, 'job-log': ['BI902E', 'BI901I Done.']}, {'reports': {'night': [['Top']]}}
        full = ['BI902E Record 1.', 'BI901I Done.']
        done = judge.complete(want, {'job-log': full, 'report': 'night'}, stage)
        self.assertEqual({'return-code': 8, 'job-log': full, 'report': [['Top']]}, done)
        for more in ({'return-code': 0}, {'job-log': full[:1]}, {'job-log': ['BI903E Record 1.', full[1]]},
                     {'job-log': [full[0], 'BI901I Done']}, {'job-log': ['BI902E2 x', full[1]]}):
            with self.subTest(more), self.assertRaises(ValueError):
                judge.complete(want, more, stage)

    def test_translator_pack_holds_the_stage_3_contract_and_no_answers(self):
        with tempfile.TemporaryDirectory() as temp:
            second, third = pack.build(Path(temp) / 'two', 2), pack.build(Path(temp) / 'three', 3)
            text = b'\n'.join(path.read_bytes() for path in (Path(temp) / 'three').rglob('*') if path.is_file())
        self.assertEqual(['CONTRACT.md'], [name for name in third if second.get(name) != third[name]])
        self.assertEqual(set(second), set(third))
        text = text.decode('utf-8')
        self.assertIn('## Stage 3 scope', text)
        self.assertEqual([], re.findall(r'\b(?:AS|SD|SB)-\d{2,3}\b', text))
        answers = {'Kowalczyk', 'Quill', 'Fenwold', 'Acceptance scenarios'}
        for _, step in self.jobs:
            want = step['expect']
            answers |= {change['after'] for change in want.get('changes', []) if change['after']} | set(want['job-log'])
            answers |= {line for page in want.get('report', []) for line in page if re.search(r'\d\.\d|20\d\d-', line)}
        self.assertEqual([], [answer for answer in sorted(answers) if answer in text])

    def test_each_file_names_its_sources(self):
        for path in sorted((judge.PILOT / 'stage-3').glob('*.json')):
            stage = json.loads(path.read_text(encoding='ascii'))
            with self.subTest(path.name):
                self.assertEqual(path.stem.upper(), stage['function'])
                self.assertEqual({}, stage['not-used'])
                self.assertTrue(all(case['basis'] for case in stage['source-derived']))


if __name__ == '__main__':
    unittest.main()
