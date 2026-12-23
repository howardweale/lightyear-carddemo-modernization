"""Check a translated Big Iron Inn against expected terminal and data results.

A pass means the translation gives the results the author published or the
COBOL source implies. It says nothing about z/OS: the original has not run there.
"""
import argparse
from collections import Counter
import json
import os
from pathlib import Path
import queue
import re
import signal
import subprocess
import sys
import tempfile
import threading
import time

ROOT = Path(__file__).resolve().parents[1]
PILOT = ROOT / 'factory/big-iron-inn'
UPSTREAM = ROOT / 'spec/modernization/big-iron-inn/upstream'
FILES = ('CTL', 'RTY', 'ROM', 'GST', 'RSV', 'FOL', 'CHG')
ROWS, COLS, LONGEST_LINE = 24, 80, 400
CHECKED = {'screen', 'message', 'cursor', 'fields', 'changes', 'ended'}
LIMIT = ("Compared with the author's published expectations and with checks read from the COBOL "
         'and BMS source. Not compared with a run on CICS or z/OS. Attributes and colours are not checked.')


class Failed(Exception):
    """The candidate broke the contract or gave a wrong result."""


class Frame:
    def __init__(self, rows, cursor, ended):
        self.rows, self.cursor, self.ended = rows, cursor, ended

    def text(self, row, col, length):
        return self.rows[row - 1][col - 1:col - 1 + length]


class Candidate:
    """The translated program, driven through the terminal contract."""

    def __init__(self, command, timeout):
        self.timeout, self.deadline = timeout, 0
        self.lines = queue.Queue(maxsize=1000)
        self.process = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.DEVNULL, encoding='ascii', errors='replace',
                                        start_new_session=True)
        self.reader = threading.Thread(target=self._read, daemon=True)
        self.reader.start()

    def _read(self):
        while line := self.process.stdout.readline(LONGEST_LINE):
            self.lines.put(line.rstrip('\n'))
        self.lines.put(None)

    def line(self):
        """Return the next line; the deadline covers the whole answer, not each line."""
        try:
            value = self.lines.get(timeout=max(0, self.deadline - time.monotonic()))
        except queue.Empty:
            raise Failed('no complete answer in time') from None
        if value is None:
            raise Failed('the program ended early')
        return value

    def send(self, text):
        self.deadline = time.monotonic() + self.timeout
        try:
            self.process.stdin.write(text + '\n')
            self.process.stdin.flush()
        except OSError:
            raise Failed('the program ended early') from None

    def expect(self, answer, text):
        self.send(text)
        shown = self.line()
        if shown != answer:
            raise Failed(f'{text.split(" ")[0]} was answered with {shown[:80]!r}, not {answer!r}')

    def frame(self, text):
        """Send a request that must be answered with exactly one screen."""
        self.send(text)
        if (line := self.line()) != 'SCREEN':
            raise Failed(f'expected SCREEN, got {line[:80]!r}')
        rows, cursor = [self._row() for _ in range(ROWS)], self._cursor()
        if (line := self.line()) not in ('READY', 'ENDED'):
            raise Failed(f'expected READY or ENDED, got {line[:80]!r}')
        return Frame(rows, cursor, line == 'ENDED')

    def _row(self):
        line = self.line()
        if len(line) != COLS + 2 or line[0] + line[-1] != '||' or not (line.isascii() and line.isprintable()):
            raise Failed(f'not an {COLS}-column screen row: {line[:90]!r}')
        return line[1:-1]

    def _cursor(self):
        found = re.fullmatch(r'CURSOR (\d{1,2}) (\d{1,2})', self.line(), re.ASCII)
        if not found or not (1 <= int(found[1]) <= ROWS and 1 <= int(found[2]) <= COLS):
            raise Failed('the cursor line is missing, malformed or off the screen')
        return int(found[1]), int(found[2])

    def close(self):
        """Closing input ends a well-behaved program; anything left is killed."""
        try:
            self.process.stdin.close()
        except OSError:
            pass
        try:
            self.process.wait(1)
        except subprocess.TimeoutExpired:
            pass
        if hasattr(os, 'killpg'):
            try:
                os.killpg(self.process.pid, signal.SIGKILL)
            except (ProcessLookupError, PermissionError):
                pass
        self.process.kill()
        self.process.wait()
        while self.reader.is_alive():
            try:
                if self.lines.get(timeout=1) is None:
                    break
            except queue.Empty:
                return
        self.reader.join(1)
        self.process.stdout.close()


def read_json(path):
    return json.loads(path.read_text(encoding='utf-8'))


def load_fields():
    return read_json(PILOT / 'fields.json')


def load_published():
    found = {}
    for path in sorted((UPSTREAM / 'common/scenarios').glob('*.json')):
        for scenario in read_json(path)['scenarios']:
            if scenario['id'] in found:
                raise ValueError('duplicate scenario ' + scenario['id'])
            found[scenario['id']] = scenario
    return found


def load_stage(number=1):
    """Return the stage's cases: selected published scenarios, then source-derived ones."""
    stage, published = read_json(PILOT / f'stage-{number}.json'), load_published()
    cases = [{**published[name], 'origin': 'published'} for name in stage['published']]
    cases += [{**case, 'origin': 'source-derived'} for case in stage['source-derived']]
    if not cases or len({case['id'] for case in cases}) != len(cases):
        raise ValueError('a stage needs distinct cases')
    return cases


def load_layouts():
    """Read each screen's fixed text and named fields from the BMS maps."""
    layouts = {}
    for path in sorted((UPSTREAM / 'cobol-cics-vsam/bms').glob('*.bms')):
        text, screen = '', None
        for line in path.read_text(encoding='ascii').splitlines():
            if line.startswith('*'):
                continue
            text += line[:71].strip() if text else line[:71].rstrip()
            if len(line) > 71 and line[71] != ' ':
                continue
            statement, text = text, ''
            if found := re.match(r'(\w+)\s+DFHMDI\b', statement):
                screen = layouts.setdefault(found[1], {'fixed': [], 'named': {}})
            elif found := re.match(r'(\w*)\s+DFHMDF\s+POS=\((\d+),(\d+)\),LENGTH=(\d+)', statement):
                row, col, length = int(found[2]), int(found[3]) + 1, int(found[4])
                initial = re.search(r"INITIAL='((?:[^']|'')*)'", statement)
                if found[1]:
                    screen['named'][found[1]] = (row, col, length)
                elif initial:
                    fixed = initial[1].replace("''", "'").replace('&&', '&')
                    screen['fixed'].append((row, col, fixed.ljust(length)))
    return layouts


def place(fields, name):
    """Return row, column, length and edited flag; NAME.n is line n of a repeated field."""
    base, _, line = name.partition('.')
    field = fields[base]
    row = field['row'] + (int(line) - 1 if line else 0)
    if not field['row'] <= row <= field['last']:
        raise ValueError('no such field line: ' + name)
    return row, field['col'], field['length'], field['edited']


def make_seed(given):
    store = {}
    for code in FILES:
        raw = (UPSTREAM / f'common/data/{code.lower()}.txt').read_bytes()
        store[code] = raw.decode('ascii').split('\n')[:-1]
    for change in given:
        if change['before'] is not None:
            store[change['file']].remove(change['before'])
        if change['after'] is not None:
            store[change['file']].append(change['after'])
    return {code: sorted(lines) for code, lines in store.items()}


def write_store(folder, store):
    folder.mkdir()
    for code, lines in store.items():
        (folder / f'{code.lower()}.txt').write_bytes(''.join(line + '\n' for line in lines).encode('ascii'))


def read_store(folder):
    store = {}
    for code in FILES:
        path = folder / f'{code.lower()}.txt'
        if path.is_symlink() or not path.is_file():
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


def check_layout(frame, layout, date):
    """Fixed text and the date must match the BMS map, with nothing outside its fields."""
    problems, rest = [], [list(row) for row in frame.rows]
    for row, col, text in layout['fixed']:
        if frame.text(row, col, len(text)) != text:
            problems.append(f'fixed text at {row},{col}: expected {text!r}, got {frame.text(row, col, len(text))!r}')
        rest[row - 1][col - 1:col - 1 + len(text)] = ' ' * len(text)
    for name, (row, col, length) in layout['named'].items():
        if name == 'HDDATE' and frame.text(row, col, length) != date:
            problems.append(f'date: expected {date!r}, got {frame.text(row, col, length)!r}')
        rest[row - 1][col - 1:col - 1 + length] = ' ' * length
    stray = [f'{n}: {"".join(row).strip()!r}' for n, row in enumerate(rest, 1) if ''.join(row).strip()]
    return problems + [f'text outside the map on row {row}' for row in stray]


def compare(frame, want, fields, layouts, date):
    """List every difference between a screen and what the case expects of it."""
    if 'ended' in want:
        shown = ' '.join(row.strip() for row in frame.rows if row.strip())
        if frame.ended and shown == want['ended']:
            return []
        return [f'session end: expected ENDED with only {want["ended"]!r}, '
                f'got {"ENDED" if frame.ended else "READY"} with {shown[:200]!r}']
    problems = ['the session ended unexpectedly'] if frame.ended else []
    screen = frame.text(1, 2, 5)
    if screen != want['screen']:
        return problems + [f'screen: expected {want["screen"]!r}, got {screen!r}']
    problems += check_layout(frame, layouts[screen], date)
    if 'message' in want and frame.text(23, 2, 79).rstrip() != want['message']:
        problems.append(f'message: expected {want["message"]!r}, got {frame.text(23, 2, 79).rstrip()!r}')
    for name, value in want.get('fields', {}).items():
        row, col, length, edited = place(fields, name)
        shown = frame.text(row, col, length).rstrip()
        if edited:
            shown = re.sub(r'^-\s+', '-', shown.lstrip())
        if shown != value:
            problems.append(f'{name}: expected {value!r}, got {shown!r}')
    if 'cursor' in want and frame.cursor != place(fields, want['cursor'])[:2]:
        problems.append(f'cursor: expected {place(fields, want["cursor"])[:2]} in {want["cursor"]}, got {frame.cursor}')
    return problems


def drive(candidate, case, fields, layouts, work):
    store = make_seed(case.get('given', []))
    date = '-'.join((store['CTL'][0][:4], store['CTL'][0][4:6], store['CTL'][0][6:8]))
    write_store(work / 'seed', store)
    candidate.expect('OK', f'OPEN {work / "seed"}')

    def dump(number):
        folder = work / f'dump-{number}'
        folder.mkdir()
        folder.chmod(0o777)
        candidate.expect('OK', f'DUMP {folder}')
        return read_store(folder)

    if actual := actual_changes(store, dump(0)):
        raise Failed(f'the data changed between OPEN and DUMP: {sorted(actual)[:4]}')
    screens = {}
    for number, step in enumerate(case['steps'], 1):
        session = step.get('session', 'A')
        problems = []
        if session not in screens:
            screens[session] = candidate.frame(f'START {session}')
            problems = compare(screens[session], {'screen': 'BI00A', 'message': '', 'cursor': 'MENU-SEL',
                                                  'fields': {'MENU-SEL': ''}}, fields, layouts, date)
        problems += compare(screens[session], {'screen': step['screen']}, fields, layouts, date)
        for name in step.get('locked', []):
            row, col, _, _ = place(fields, name)
            candidate.expect('LOCKED', f'TYPE {session} {row} {col} 1')
        for name, value in step.get('input', {}).items():
            row, col, _, _ = place(fields, name)
            candidate.expect('OK', f'TYPE {session} {row} {col} {value}')
        screens[session] = candidate.frame(f'KEY {session} {step["key"]}')
        problems += compare(screens[session], step['expect'], fields, layouts, date)
        before, store = store, dump(number)
        found, wanted = actual_changes(before, store), expected_changes(step['expect'].get('changes', []))
        problems += [f'missing change: {row}' for row in (wanted - found).elements()]
        problems += [f'unexpected change: {row}' for row in (found - wanted).elements()]
        if problems:
            raise Failed(f'step {number}: ' + '; '.join(problems))
        if screens[session].ended:
            del screens[session]


def supported(case):
    return case.get('start', 'loaded') == 'loaded' and all(
        'job' not in step and step['expect'].get('screen', '') is not None
        and set(step['expect']) <= CHECKED for step in case['steps'])


def run_case(command, case, fields, layouts, timeout=20):
    """Run one case in a fresh process; {work} in the command becomes the case's data folder."""
    row = {'id': case['id'], 'origin': case.get('origin', 'published'), 'summary': case['summary'],
           'result': 'not checked', 'note': 'batch and self-continuing steps belong to a later stage'}
    if not supported(case):
        return row
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as temp:
        work = Path(temp).resolve()
        if not str(work).isascii():
            raise ValueError('the temporary folder needs an ASCII path')
        work.chmod(0o755)
        candidate = Candidate([part.replace('{work}', str(work)) for part in command], timeout)
        try:
            drive(candidate, case, fields, layouts, work)
            row.update(result='passed', note='')
        except Failed as error:
            row.update(result='failed', note=str(error))
        finally:
            candidate.close()
    return row


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--stage', type=int, default=1)
    parser.add_argument('--out', type=Path)
    parser.add_argument('command', nargs='+', help='candidate command, after --')
    args = parser.parse_args()
    fields, layouts = load_fields(), load_layouts()
    rows = [run_case(args.command, case, fields, layouts) for case in load_stage(args.stage)]
    counts = Counter(f'{row["origin"]} {row["result"]}' for row in rows)
    text = json.dumps({'limit': LIMIT, 'selected': len(rows), 'counts': dict(counts), 'cases': rows}, indent=2) + '\n'
    if args.out:
        args.out.write_text(text, encoding='utf-8')
    print(text)
    return 0 if all(row['result'] == 'passed' for row in rows) else 1


if __name__ == '__main__':
    sys.exit(main())
