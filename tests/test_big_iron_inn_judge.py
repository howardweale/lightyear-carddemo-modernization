"""The Big Iron Inn judge must pass correct answers and catch each kind of wrong one."""
import hashlib
import importlib.util
from pathlib import Path
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / 'spec/modernization/big-iron-inn'
REPLAY = ROOT / 'tests/fixtures/big_iron_inn/replay.py'


def load(name):
    spec = importlib.util.spec_from_file_location('big_iron_inn_' + name, ROOT / f'factory/big-iron-inn/{name}.py')
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


judge, pack = load('judge'), load('pack')


class BigIronInnJudgeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.fields, cls.scenarios = judge.load_fields(), judge.load_scenarios()

    def run_replay(self, name, fault='none', timeout=20):
        command = [sys.executable, '-B', str(REPLAY), name, fault]
        return judge.run_scenario(command, self.scenarios[name], self.fields, timeout)

    def test_upstream_bytes_match_their_checksums(self):
        listed = dict(reversed(line.split('  ', 1)) for line in (SPEC / 'SHA256SUMS').read_text().splitlines())
        actual = {path.relative_to(SPEC).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
                  for path in (SPEC / 'upstream').rglob('*') if path.is_file()}
        self.assertEqual(listed, actual)

    def test_all_sixty_scenarios_load_and_name_known_fields(self):
        self.assertEqual(60, len(self.scenarios))
        for scenario in self.scenarios.values():
            for step in scenario['steps']:
                expect = step['expect']
                names = [*step.get('input', {}), *expect.get('fields', {})]
                names += [expect['cursor']] if 'cursor' in expect else []
                for name in names:
                    judge.place(self.fields, name)

    def test_correct_replay_passes_every_stage_1_scenario(self):
        for name in judge.STAGE_1:
            with self.subTest(name):
                row = self.run_replay(name)
                self.assertEqual('passed', row['result'], row)

    def test_each_fault_is_caught_for_its_own_reason(self):
        faults = {
            'screen': ('AS-041', "screen: expected 'BI04A'"),
            'message': ('AS-043', 'message: expected'),
            'field': ('AS-041', 'CI-GNAME: expected'),
            'cursor': ('AS-041', 'cursor: expected in CI-ROOM'),
            'lost-change': ('AS-043', 'missing change: RSV'),
            'extra-change': ('AS-043', 'unexpected change: CHG'),
            'locked': ('AS-041', "TYPE was answered with 'LOCKED'"),
            'short-row': ('AS-041', 'not an 80-column screen row'),
            'extra-screen': ('AS-041', 'expected one screen, got 2'),
            'crash': ('AS-041', 'the program ended early'),
        }
        for fault, (name, reason) in faults.items():
            with self.subTest(fault):
                row = self.run_replay(name, fault)
                self.assertEqual('failed', row['result'], row)
                self.assertIn(reason, ' '.join(row['notes']))

    def test_a_hanging_program_fails(self):
        row = self.run_replay('AS-041', 'hang', timeout=3)
        self.assertEqual(('failed', ['no answer in time']), (row['result'], row['notes']))

    def test_unsupported_scenarios_are_never_counted_as_passed(self):
        for name in ('AS-081', 'AS-090', 'AS-091', 'DEMO'):
            with self.subTest(name):
                self.assertEqual('not checked', self.run_replay(name)['result'])

    def test_edited_amounts_ignore_inner_spaces_but_text_does_not(self):
        rows = [' ' * 80 for _ in range(24)]
        row, col, _, _ = judge.place(self.fields, 'FO-BALANCE')
        rows[row - 1] = (' ' * (col - 1) + '-       50.00').ljust(80)
        rows[5] = (' ' * 20 + 'Kowalczyk,  Agata').ljust(80)
        frame = judge.Frame(rows, (1, 1))
        self.assertEqual([], judge.compare(frame, {'fields': {'FO-BALANCE': '-50.00'}}, self.fields))
        self.assertEqual(1, len(judge.compare(frame, {'fields': {'CI-GNAME': 'Kowalczyk, Agata'}}, self.fields)))

    def test_translator_pack_holds_source_but_no_expected_results(self):
        with tempfile.TemporaryDirectory() as temp:
            target = Path(temp) / 'pack'
            pack.build(target)
            files = [path for path in target.rglob('*') if path.is_file()]
            names = {path.relative_to(target).as_posix() for path in files}
            self.assertIn('source/cobol/bivo04.cbl', names)
            self.assertFalse([name for name in names if 'scenario' in name or 'data' in name or 'spec' in name])
            text = '\n'.join(path.read_text(encoding='utf-8') for path in files)
        for answer in ('AS-04', 'Kowalczyk', '103STD1SC'):
            self.assertNotIn(answer, text)


if __name__ == '__main__':
    unittest.main()
