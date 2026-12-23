"""Check a translated Big Iron Inn against its author's published scenarios.

A pass means the translation gives the results the author expects. It says
nothing about z/OS: the original COBOL has not been run there.
"""
import argparse
from collections import Counter
import json
from pathlib import Path
import queue
import subprocess
import sys
import tempfile
import threading

ROOT = Path(__file__).resolve().parents[2]
UPSTREAM = ROOT / 'spec/modernization/big-iron-inn/upstream'
FILES = ('CTL', 'RTY', 'ROM', 'GST', 'RSV', 'FOL', 'CHG')
ROWS, COLS, MAX_FRAMES = 24, 80, 100
STAGE_1 = ('AS-002', 'AS-040', 'AS-041', 'AS-042', 'AS-043', 'AS-045')
CHECKED = {'screen', 'message', 'cursor', 'fields', 'changes'}
LIMIT = ("Compared with the author's published expectations only. Not compared with "
         'the original COBOL, CICS or z/OS. Fields a scenario does not list are not checked.')


class Failed(Exception):
    """The candidate broke the contract or gave a wrong result."""


class Frame:
    def __init__(self, rows, cursor):
        self.rows, self.cursor = rows, cursor

    def text(self, row, col, length):
        return self.rows[row - 1][col - 1:col - 1 + length]


class Candidate:
    """The translated program, driven through the terminal contract."""

    def __init__(self, command, timeout):
        self.timeout, self.lines = timeout, queue.Queue()
        self.process = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.DEVNULL, encoding='ascii', errors='replace')
        self.reader = threading.Thread(target=self._read, daemon=True)
        self.reader.start()

    def _read(self):
        for line in self.process.stdout:
            self.lines.put(line.rstrip('\n'))
        self.lines.put(None)

    def line(self):
        try:
            value = self.lines.get(timeout=self.timeout)
        except queue.Empty:
            raise Failed('no answer in time') from None
        if value is None:
            raise Failed('the program ended early')
        return value

    def send(self, text):
        try:
            self.process.stdin.write(text + '\n')
            self.process.stdin.flush()
        except OSError:
            raise Failed('the program ended early') from None

    def ok(self, text):
        self.send(text)
        answer = self.line()
        if answer != 'OK':
            raise Failed(f'{text.split(" ")[0]} was answered with {answer[:80]!r}')

    def frame(self, text):
        """Send a request that must be answered with exactly one screen."""
        self.send(text)
        frames = []
        while (line := self.line()) != 'READY':
            if line != 'SCREEN' or len(frames) == MAX_FRAMES:
                raise Failed(f'expected SCREEN or READY, got {line[:80]!r}')
            frames.append(Frame([self._row() for _ in range(ROWS)], self._cursor()))
        if len(frames) != 1:
            raise Failed(f'expected one screen, got {len(frames)}')
        return frames[0]

    def _row(self):
        line = self.line()
        if len(line) != COLS + 2 or line[0] + line[-1] != '||' or not (line.isascii() and line.isprintable()):
            raise Failed(f'not an {COLS}-column screen row: {line[:90]!r}')
        return line[1:-1]

    def _cursor(self):
        word, *numbers = self.line().split(' ')
        if word != 'CURSOR' or len(numbers) != 2 or not all(n.isdecimal() for n in numbers):
            raise Failed('the cursor line is missing or malformed')
        row, col = map(int, numbers)
        if not (1 <= row <= ROWS and 1 <= col <= COLS):
            raise Failed(f'the cursor is off the screen: {row},{col}')
        return row, col

    def close(self):
        self.process.kill()
        self.process.wait()
        self.reader.join(5)
        for pipe in (self.process.stdin, self.process.stdout):
            try:
                pipe.close()
            except OSError:
                pass


def load_fields():
    return json.loads(Path(__file__).with_name('fields.json').read_text(encoding='utf-8'))


def load_scenarios():
    found = {}
    for path in sorted((UPSTREAM / 'common/scenarios').glob('*.json')):
        for scenario in json.loads(path.read_text(encoding='utf-8'))['scenarios']:
            if scenario['id'] in found:
                raise ValueError('duplicate scenario ' + scenario['id'])
            found[scenario['id']] = scenario
    return found


def place(fields, name):
    """Return row, column, length and edited flag; NAME.n is line n of a repeated field."""
    base, _, line = name.partition('.')
    field = fields[base]
    row = field['row'] + (int(line) - 1 if line else 0)
    if not field['row'] <= row <= field['last']:
        raise ValueError('no such field line: ' + name)
    return row, field['col'], field['length'], field['edited']


def write_seed(folder, given):
    folder.mkdir()
    store = {}
    for code in FILES:
        raw = (UPSTREAM / f'common/data/{code.lower()}.txt').read_bytes()
        store[code] = raw.decode('ascii').split('\n')[:-1]
    for change in given:
        if change['before'] is not None:
            store[change['file']].remove(change['before'])
        if change['after'] is not None:
            store[change['file']].append(change['after'])
    for code, lines in store.items():
        text = ''.join(line + '\n' for line in sorted(lines))
        (folder / f'{code.lower()}.txt').write_bytes(text.encode('ascii'))


def read_store(folder):
    store = {}
    for code in FILES:
        path = folder / f'{code.lower()}.txt'
        if not path.is_file():
            raise Failed(f'DUMP did not write {path.name}')
        text = path.read_bytes().decode('ascii', 'replace')
        if text and not text.endswith('\n'):
            raise Failed(f'{path.name} does not end with a line feed')
        store[code] = text.split('\n')[:-1]
        if store[code] != sorted(store[code]):
            raise Failed(f'{path.name} is not in key order')
    return store


def actual_changes(before, after):
    found = Counter()
    for code in FILES:
        old, new = Counter(before[code]), Counter(after[code])
        for sign, records in (('-', old - new), ('+', new - old)):
            for record, count in records.items():
                found[f'{code} {sign} {record}'] += count
    return found


def expected_changes(rows):
    wanted = Counter()
    for row in rows:
        for sign, side in (('-', 'before'), ('+', 'after')):
            if row[side] is not None:
                wanted[f'{row["file"]} {sign} {row[side]}'] += 1
    return wanted


def compare(frame, want, fields):
    """List every difference between a screen and what the scenario expects of it."""
    problems = []

    def check(what, expected, shown):
        if expected != shown:
            problems.append(f'{what}: expected {expected!r}, got {shown!r}')

    if 'screen' in want:
        if want['screen'] is None:
            check('cleared terminal', True, not any(row.strip() for row in frame.rows))
        else:
            check('screen', want['screen'], frame.text(1, 2, 5))
    if 'message' in want:
        check('message', want['message'].strip(), frame.text(23, 2, 79).strip())
    for name, value in want.get('fields', {}).items():
        row, col, length, edited = place(fields, name)
        shown = frame.text(row, col, length)
        if edited:
            value, shown = value.replace(' ', ''), shown.replace(' ', '')
        check(name, value.strip(), shown.strip())
    if 'cursor' in want:
        row, col, length, _ = place(fields, want['cursor'])
        if frame.cursor[0] != row or not col <= frame.cursor[1] < col + length:
            problems.append(f'cursor: expected in {want["cursor"]}, got {frame.cursor}')
    return problems


def drive(candidate, scenario, fields, work, notes):
    write_seed(work / 'seed', scenario.get('given', []))
    candidate.ok(f'OPEN {work / "seed"}')

    def dump(number):
        folder = work / f'dump-{number}'
        folder.mkdir()
        candidate.ok(f'DUMP {folder}')
        return read_store(folder)

    store = dump(0)
    if store != read_store(work / 'seed'):
        raise Failed('the data changed between OPEN and DUMP')
    screens = {}
    for number, step in enumerate(scenario['steps'], 1):
        session = step.get('session', 'A')
        if session not in screens:
            screens[session] = candidate.frame(f'START {session}')
        problems = compare(screens[session], {'screen': step['screen']}, fields)
        for name, value in step.get('input', {}).items():
            row, col, _, _ = place(fields, name)
            candidate.ok(f'TYPE {session} {row} {col} {value}')
        screens[session] = candidate.frame(f'KEY {session} {step["key"]}')
        problems += compare(screens[session], step['expect'], fields)
        before, store = store, dump(number)
        found = actual_changes(before, store)
        if 'changes' in step['expect']:
            wanted = expected_changes(step['expect']['changes'])
            problems += [f'missing change: {row}' for row in (wanted - found).elements()]
            problems += [f'unexpected change: {row}' for row in (found - wanted).elements()]
        elif found:
            notes.append(f'step {number}: data changed but the scenario lists no changes: {sorted(found)}')
        if problems:
            raise Failed(f'step {number}: ' + '; '.join(problems))


def supported(scenario):
    return scenario.get('start', 'loaded') == 'loaded' and all(
        'job' not in step and set(step['expect']) <= CHECKED for step in scenario['steps'])


def run_scenario(command, scenario, fields, timeout=20):
    row = {'id': scenario['id'], 'summary': scenario['summary'], 'result': 'not checked', 'notes': []}
    if not supported(scenario):
        row['notes'].append('batch and self-continuing steps belong to a later stage')
        return row
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as temp:
        candidate = Candidate(command, timeout)
        try:
            drive(candidate, scenario, fields, Path(temp), row['notes'])
            row['result'] = 'passed'
        except Failed as error:
            row['result'] = 'failed'
            row['notes'].append(str(error))
        finally:
            candidate.close()
    return row


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--scenarios', default=','.join(STAGE_1), help='comma-separated scenario ids')
    parser.add_argument('--out', type=Path)
    parser.add_argument('command', nargs='+', help='candidate command, after --')
    args = parser.parse_args()
    known, fields = load_scenarios(), load_fields()
    rows = [run_scenario(args.command, known[name], fields) for name in args.scenarios.split(',')]
    counts = Counter(row['result'] for row in rows)
    report = {'limit': LIMIT, 'selected': len(rows), 'counts': dict(counts), 'scenarios': rows}
    text = json.dumps(report, indent=2) + '\n'
    if args.out:
        args.out.write_text(text, encoding='utf-8')
    print(text)
    return 0 if counts['passed'] == len(rows) else 1


if __name__ == '__main__':
    sys.exit(main())
