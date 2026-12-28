"""Trial only, never merged: find the Python files that a test or project check holds in place.

A comment does not change what code does. Add one to every file believed to be free, run the full
suite and the project checks, then narrow each new failure to the files that cause it.
"""
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'work/ci/source-lock-trial'
HELD = ROOT / 'tools/ci/source_lock_trial_held.txt'
MARK = b'# Source lock trial.\n'
START = time.monotonic()
TOTAL_SECONDS, CHECK_SECONDS, RUN_SECONDS = 130 * 60, 15 * 60, 8 * 60
IDENTITY = {f'GIT_{role}_{field}': value for role in ('AUTHOR', 'COMMITTER')
            for field, value in (('NAME', 'Source lock trial'), ('EMAIL', 'trial@invalid.example'))}


def git(*args, data=None):
    return subprocess.run(['git', *args], cwd=ROOT, input=data, check=True, stdout=subprocess.PIPE,
                          env={**os.environ, **IDENTITY}).stdout


class Checkout:
    """Commits each state locally, with the original parents, so the tree is always clean."""

    def __init__(self, files):
        self.plain = {name: (ROOT / name).read_bytes() for name in files}
        self.parents = [part for sha in git('show', '-s', '--format=%P', 'HEAD').decode().split()
                        for part in ('-p', sha)]
        self.marked = set()

    def mark(self, wanted):
        wanted = set(wanted)
        changed = sorted(self.marked ^ wanted)
        for name in changed:
            raw = self.plain[name]
            if name in wanted:
                raw += (b'' if not raw or raw.endswith(b'\n') else b'\n') + MARK
            (ROOT / name).write_bytes(raw)
        if changed:
            git('add', '--pathspec-from-file=-', '--pathspec-file-nul', data='\0'.join(changed).encode())
        self.marked = wanted
        tree = git('write-tree').decode().strip()
        commit = git('commit-tree', tree, *self.parents, '-m', 'Source lock trial').decode().strip()
        git('update-ref', '--no-deref', 'HEAD', commit)


def run(check, log=None):
    """Return code and skip count: a check that starts skipping has also changed."""
    if not check.startswith(('bash ', '-m ')):
        command = [sys.executable, '-B', '-m', 'unittest', '-v', check]
        env = {**os.environ, 'PYTHONPATH': os.pathsep.join(str(ROOT / part) for part in ('src', '.', 'tests'))}
    else:
        command, env = check.split(), {**os.environ, 'PYTHONPATH': str(ROOT / 'src')}
        if command[0] == '-m':
            command = [sys.executable, *command]
    try:
        done = subprocess.run(command, cwd=ROOT, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, encoding='utf-8', errors='replace', timeout=RUN_SECONDS)
    except subprocess.TimeoutExpired:
        return ['timeout', None]
    if log:
        log.write_text(done.stdout, encoding='utf-8')
    skipped = re.search(r'\((?:.*, )?skipped=(\d+)', done.stdout[-400:])
    return [done.returncode, int(skipped[1]) if skipped else 0]


def suite():
    """Full discovery through the normal runner. Returns the test classes that did not simply pass."""
    env = {key: value for key, value in os.environ.items() if key != 'GITHUB_STEP_SUMMARY'}
    env['PYTHONPATH'] = str(ROOT / 'src')
    with (OUT / 'suite.txt').open('w', encoding='utf-8') as log:
        subprocess.run([sys.executable, '-B', 'tools/ci_test_execution.py'], cwd=ROOT, env=env,
                       stdout=log, stderr=subprocess.STDOUT)
    report = json.loads((ROOT / 'work/ci/test-execution/report.json').read_text(encoding='utf-8'))
    (OUT / 'suite.json').write_text(json.dumps(report, indent=1), encoding='utf-8')
    if not report.get('tests'):
        raise SystemExit('The suite did not run: ' + str(report['errors']))
    bad = set()
    for row in report['tests']:
        if row['outcome'] not in ('passed', 'skipped') or any(not skip['allowed'] for skip in row['skips']):
            name = row['test_id'].rsplit('.', 1)
            bad.add(name[1] if name[0].startswith('unittest.loader') else name[0])
    return sorted(bad), report['counts']


def project_checks():
    text = (ROOT / 'verify.sh').read_text(encoding='utf-8')
    checks = ['bash ./' + ' '.join(match) for match in re.findall(r'^"\$project_dir/([\w-]+\.sh)" ([\w-]+)$', text, re.M)]
    checks += [f'-m lightyear_common {name} --project-root .' for name in
               re.findall(r'-m lightyear_common (\S+) --project-root', text)]
    if len(checks) < 40:
        raise SystemExit('verify.sh was not read correctly')
    return checks


def narrow(tree, check, plain, files):
    """Split a failing group until single files remain. Returns held files and groups not split in time."""
    limit = min(time.monotonic() + CHECK_SECONDS, START + TOTAL_SECONDS)

    def changed(group):
        tree.mark(group)
        return run(check) != plain

    held, together, groups = [], [], [files]
    while groups and time.monotonic() < limit:
        group = groups.pop(0)
        if len(group) == 1:
            if changed(group):  # Seen twice, so not a flaky result.
                held += group
            continue
        halves = [group[:len(group) // 2], group[len(group) // 2:]]
        failing = [half for half in halves if changed(half)]
        if failing:
            groups += failing
        else:
            together.append(group)
    return held, together + groups


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    known = {line.split('\t')[1] for line in HELD.read_text(encoding='utf-8').splitlines() if line}
    every = {name for name in git('ls-files', 'src/*.py', 'tools/*.py', 'extensions/*.py').decode().splitlines()}
    if not known <= every:
        raise SystemExit('Unknown path in the held list: ' + str(sorted(known - every)[:5]))
    files = sorted(every - known - {Path(__file__).resolve().relative_to(ROOT).as_posix()})
    tree = Checkout(files)
    tree.mark(files)
    failing, counts = suite()
    print('Suite with comments:', counts, 'classes to look at:', len(failing), flush=True)
    failing += [check for check in project_checks() if run(check)[0] != 0]
    tree.mark(())
    logs = {check: OUT / (re.sub(r'\W+', '-', check).strip('-') + '.txt') for check in failing}
    plain, took = {}, {}
    for check in failing:
        began = time.monotonic()
        plain[check] = run(check)
        took[check] = time.monotonic() - began
    failing.sort(key=took.get)  # Quick checks first: the files they find need no slow search later.
    rows, held, open_groups = [], {}, []
    for check in failing:
        live = [name for name in files if name not in held]
        tree.mark(live)
        result = run(check, logs[check])
        row = dict(check=check, without_comments=plain[check], with_comments=result, held=[], not_narrowed=[])
        if result != plain[check]:
            row['held'], row['not_narrowed'] = narrow(tree, check, plain[check], live)
            held.update(dict.fromkeys(row['held'], check))
            open_groups += [group for group in row['not_narrowed'] if len(group) <= 100]
        rows.append(row)
        print(json.dumps({**row, 'not_narrowed': [len(group) for group in row['not_narrowed']]}), flush=True)
    unsure = {name for group in open_groups for name in group} - set(held)
    free = [name for name in files if name not in held and name not in unsure]
    tree.mark(free)
    still = [check for check in failing if run(check) != plain[check]]
    tree.mark(())
    complete = not still and not any(row['not_narrowed'] for row in rows)
    report = dict(schema='source-lock-trial/1', complete=complete, tried=len(files), suite_counts=counts,
                  held=held, unsure=sorted(unsure), free=free, checks=rows, still_failing=still,
                  seconds=round(time.monotonic() - START))
    (OUT / 'report.json').write_text(json.dumps(report, indent=1) + '\n', encoding='utf-8')
    text = (f'# Source lock trial\n\nTried {len(files)} files. Free: {len(free)}. Held: {len(held)}. '
            f'Not settled: {len(unsure)}. Checks still failing with only the free files changed: {len(still)}.\n\n'
            + ''.join(f'- `{name}`: `{check}`\n' for name, check in sorted(held.items())))
    print(text)
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a', encoding='utf-8') as handle:
            handle.write(text)
    return 0 if complete else 1


if __name__ == '__main__':
    raise SystemExit(main())
