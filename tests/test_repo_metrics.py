"""CI fixtures show measurements respond to changed source, not typed totals."""
import unittest
from tools.ci.check_layers import problems
from tools.ci.repo_metrics import analyze


class RepositoryMetricsTests(unittest.TestCase):
    def test_import_and_size_changes_change_measurements(self):
        known = {'lightyear_judge', 'lightyear_common', 'lightyear_factory'}
        path = 'src/lightyear_judge/example.py'
        base = b'from .contracts import Value\nfrom lightyear_common import value\n'
        before, short = analyze(path, base, known)
        after, long = analyze(path, base + b'import lightyear_factory\n'
                              + b'def long_function():\n' + b'    pass\n' * 151, known)
        self.assertEqual(['lightyear_common'], [row['to'] for row in before])
        self.assertEqual(['lightyear_common', 'lightyear_factory'], [row['to'] for row in after])
        self.assertEqual([], short)
        self.assertEqual(152, long[0]['lines'])


def report(*imports, unclassified=()):
    return {'layer_violations': [{'path': path, 'to': to, 'line': line} for path, to, line in imports],
            'layer_violation_count': len(imports), 'unclassified_packages': list(unclassified)}


class LayerGrowthTests(unittest.TestCase):
    old = ('src/lightyear_judge/a.py', 'lightyear_control_tower', 3)

    def test_existing_imports_may_stay_move_lines_or_go(self):
        self.assertEqual([], problems(report(self.old), report(self.old)))
        self.assertEqual([], problems(report(self.old), report((*self.old[:2], 90))))
        self.assertEqual([], problems(report(self.old), report()))

    def test_an_added_import_fails_and_is_named(self):
        for added in (('src/lightyear_judge/b.py', 'lightyear_factory', 5), (*self.old[:2], 8)):
            with self.subTest(added=added):
                found = problems(report(self.old), report(self.old, added))
                self.assertEqual(2, len(found))
                self.assertIn('from 1 to 2', found[0])
                self.assertIn(added[0] + ' imports ' + added[1], found[1])

    def test_a_moved_file_does_not_fail(self):
        self.assertEqual([], problems(report(self.old), report(('src/lightyear_judge/new.py', *self.old[1:]))))

    def test_a_new_package_needs_a_layer(self):
        before = report(unclassified=['lightyear_data'])
        self.assertEqual([], problems(before, before))
        found = problems(before, report(unclassified=['lightyear_data', 'lightyear_new']))
        self.assertEqual(1, len(found))
        self.assertIn('lightyear_new', found[0])
