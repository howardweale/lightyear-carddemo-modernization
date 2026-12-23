"""Check a translated Big Iron Inn against expected terminal and data results.

A pass means the translation gives the results the author published or the
COBOL source implies. It says nothing about z/OS: the original has not run there.
"""
import argparse
from collections import Counter, deque
import json
import os
from pathlib import Path
import queue
import re
import signal
import stat
import subprocess
import sys
import tempfile
import threading
import time
import uuid

ROOT = Path(__file__).resolve().parents[1]
PILOT = ROOT / 'factory/big-iron-inn'
UPSTREAM = ROOT / 'spec/modernization/big-iron-inn/upstream'
FILES = ('CTL', 'RTY', 'ROM', 'GST', 'RSV', 'FOL', 'CHG')
ROWS, COLS, LONGEST_LINE, LARGEST_FILE = 24, 80, 400, 100_000
CONTAINER_START = 120
MOST_SENDS = 50
CHECKED = {'screen', 'message', 'cursor', 'fields', 'changes', 'ended', 'progress', 'busy'}
LIMIT = ("Compared with the author's published expectations and with checks read from the COBOL "
         'and BMS source. Not compared with a run on CICS or z/OS. Attributes and colours are not checked.')


class Failed(Exception):
    """The candidate broke the contract or gave a wrong result."""


class Frame:
    def __init__(self, rows, cursor, state):
        self.rows, self.cursor, self.state = rows, cursor, state
        self.ended = state == 'ENDED'

    def text(self, row, col, length):
        return self.rows[row - 1][col - 1:col - 1 + length]


class Candidate:
    """The translated program, driven through the terminal contract."""

    def __init__(self, command, timeout):
        self.timeout, self.deadline = timeout, 0
        self.lines = queue.Queue(maxsize=1000)
        self.errors = deque(maxlen=5)
        self.process = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.PIPE, start_new_session=True)
        self.reader = threading.Thread(target=self._read, daemon=True)
        self.reader.start()
        self.error_reader = threading.Thread(target=self._read_errors, daemon=True)
        self.error_reader.start()

    def _read(self):
        while line := self.process.stdout.readline(LONGEST_LINE):
            self.lines.put(line)
        self.lines.put(None)

    def _read_errors(self):
        while line := self.process.stderr.readline(LONGEST_LINE):
            self.errors.append(line.decode('ascii', 'replace').strip())

    def line(self):
        """Return the next line; the deadline covers the whole answer, not each line."""
        try:
            value = self.lines.get(timeout=max(0, self.deadline - time.monotonic()))
        except queue.Empty:
            raise Failed('no complete answer in time') from None
        if value is None:
            raise Failed('the program ended early')
        if not value.endswith(b'\n'):
            raise Failed(f'an answer has no line feed within {LONGEST_LINE} characters')
        return value[:-1].decode('ascii', 'replace')

    def wait_for_container(self):
        """The container says STARTED before it runs the program, so a slow or broken start is not a wrong answer."""
        self.deadline = time.monotonic() + CONTAINER_START
        try:
            started = self.line() == 'STARTED'
        except Failed:
            started = False
        if not started:
            self.error_reader.join(1)
            raise RuntimeError(f'the container did not start: {list(self.errors)}')

    def send(self, text):
        self.deadline = time.monotonic() + self.timeout
        try:
            self.process.stdin.write(text.encode('ascii') + b'\n')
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
        if (line := self.line()) not in ('READY', 'BUSY', 'ENDED'):
            raise Failed(f'expected READY, BUSY or ENDED, got {line[:80]!r}')
        return Frame(rows, cursor, line)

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

    def finish(self):
        """Closing input must end the program, with nothing more to say and exit status 0."""
        self.deadline = time.monotonic() + self.timeout
        self.process.stdin.close()
        try:
            if (extra := self.lines.get(timeout=self.timeout)) is not None:
                raise Failed(f'output after the last answer: {extra[:80].decode("ascii", "replace").strip()!r}')
            status = self.process.wait(max(1, self.deadline - time.monotonic()))
        except (queue.Empty, subprocess.TimeoutExpired):
            raise Failed('the program did not end when its input closed') from None
        if status:
            raise Failed(f'the program ended with status {status}')

    def close(self):
        """Kill whatever is left and release the pipes."""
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
        self.error_reader.join(1)
        self.process.stdout.close()
        if not self.error_reader.is_alive():
            self.process.stderr.close()


def remove_container(name):
    """Remove exactly this container; killing the Docker client does not stop it."""
    for _ in range(20):
        subprocess.run(['docker', 'rm', '--force', name], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                       timeout=60)
        left = subprocess.run(['docker', 'ps', '--all', '--quiet', '--filter', f'name=^/?{name}$'],
                              stdout=subprocess.PIPE, check=True, timeout=60).stdout
        if not left.strip():
            return
        time.sleep(0.5)
    raise RuntimeError('could not remove container ' + name)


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
    """Return the stage's cases: selected published scenarios, then source-derived ones.

    A stage is one file, or a folder with one file for each function. The author wrote some numbers
    without the leading space the program shows; a file names those fields as right-justified.
    """
    paths = [path for path in [PILOT / f'stage-{number}.json'] if path.exists()]
    paths += sorted((PILOT / f'stage-{number}').glob('*.json'))
    published, places, chosen, derived = load_published(), load_fields(), [], []
    for stage in map(read_json, paths):
        for name in stage['published']:
            chosen.append({**published[name], 'origin': 'published'})
            for values in (step['expect'].get('fields', {}) for step in published[name]['steps']):
                for field in values.keys() & set(stage.get('right-justified', ())):
                    values[field] = values[field].rjust(places[field]['length'])
        for case in stage['source-derived']:
            derived.append({**case, 'origin': 'source-derived'})
            for want in (step['expect'] for step in case['steps']):
                if 'shown' in want:
                    want['fields'] = {**stage['shown'][want.pop('shown')], **want.get('fields', {})}
    cases = chosen + derived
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


def read_limited(path):
    """Read a file a candidate may still be changing: never through a link, never without a limit."""
    flags = os.O_RDONLY | getattr(os, 'O_NOFOLLOW', 0) | getattr(os, 'O_NONBLOCK', 0) | getattr(os, 'O_BINARY', 0)
    try:
        with open(os.open(path, flags), 'rb') as file:
            data = file.read(LARGEST_FILE + 1) if stat.S_ISREG(os.fstat(file.fileno()).st_mode) else None
    except OSError:
        data = None
    if data is None:
        raise Failed(f'DUMP did not write {path.name}')
    if len(data) > LARGEST_FILE:
        raise Failed(f'{path.name} is far larger than its data')
    return data


def read_store(folder):
    if folder.is_symlink():
        raise Failed(f'{folder.name} was replaced by a link')
    store = {}
    for code in FILES:
        path = folder / f'{code.lower()}.txt'
        text = read_limited(path).decode('ascii', 'replace')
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
        shown = {n: row.rstrip() for n, row in enumerate(frame.rows, 1) if row.strip()}
        if frame.ended and shown == {1: ' ' + want['ended']}:
            return []
        return [f'session end: expected ENDED with only {want["ended"]!r} at row 1, column 2, '
                f'got {frame.state} with {str(shown)[:200]}']
    state = 'BUSY' if want.get('busy') else 'READY'
    problems = [f'state: expected {state}, got {frame.state}'] if frame.state != state else []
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


def drive(candidate, case, fields, layouts, work, store):
    date = '-'.join((store['CTL'][0][:4], store['CTL'][0][4:6], store['CTL'][0][6:8]))
    candidate.expect('OK', f'OPEN {work / "seed"}')

    def dump():
        folder = work / 'out' / f'dump-{len(list((work / "out").iterdir()))}'
        try:
            folder.mkdir()
        except OSError as error:
            # Only the candidate writes here, so it took the name or filled the disk.
            raise Failed(f'no room for {folder.name}: {error.strerror}') from None
        candidate.expect('OK', f'DUMP {folder}')
        return read_store(folder)

    def check(number, frame, want, problems=()):
        """Compare one screen and the data behind it with what the step expects."""
        nonlocal store
        problems = [*problems, *compare(frame, want, fields, layouts, date)]
        before, store = store, dump()
        found, wanted = actual_changes(before, store), expected_changes(want.get('changes', []))
        problems += [f'missing change: {row}' for row in (wanted - found).elements()]
        problems += [f'unexpected change: {row}' for row in (found - wanted).elements()]
        if problems:
            raise Failed(f'step {number}: ' + '; '.join(problems))

    if actual := actual_changes(store, dump()):
        raise Failed(f'the data changed between OPEN and DUMP: {sorted(actual)[:4]}')
    screens = {}
    for number, step in enumerate(case['steps'], 1):
        session, waiting = step.get('session', 'A'), step.get('wait', False)
        problems = []
        if session not in screens:
            screens[session] = candidate.frame(f'START {session}')
            problems = compare(screens[session], {'screen': 'BI00A', 'message': '', 'cursor': 'MENU-SEL',
                                                  'fields': {'MENU-SEL': ''}}, fields, layouts, date)
        problems += compare(screens[session], {'screen': step['screen'], 'busy': waiting}, fields, layouts, date)
        for name in step.get('locked', []):
            row, col, _, _ = place(fields, name)
            candidate.expect('LOCKED', f'TYPE {session} {row} {col} 1')
        for name, value in step.get('input', {}).items():
            row, col, _, _ = place(fields, name)
            candidate.expect('OK', f'TYPE {session} {row} {col} {value}')
        frame = candidate.frame(f'WAIT {session}' if waiting else f'KEY {session} {step["key"]}')
        want = step['expect']
        if 'progress' in want:
            # The published lists name only the screens with a message. The others must leave the data alone.
            floors = list(want['progress'])
            for _ in range(MOST_SENDS):
                if frame.state != 'BUSY':
                    break
                silent = not frame.text(23, 2, 79).strip()
                if not silent and not floors:
                    problems.append(f'progress: not expected {frame.text(23, 2, 79).strip()!r}')
                part = {} if silent or not floors else floors.pop(0)
                check(number, frame, {'screen': want['screen'], 'busy': True, **part}, problems)
                frame = candidate.frame(f'WAIT {session}')
            problems += [f'progress: missing {part["message"]!r}' for part in floors]
        screens[session] = frame
        check(number, frame, want, problems)
        if frame.ended:
            del screens[session]
    candidate.finish()


def supported(case):
    return case.get('start', 'loaded') == 'loaded' and all(
        'job' not in step and step['expect'].get('screen', '') is not None
        and set(step['expect']) <= CHECKED for step in case['steps'])


def run_case(command, case, fields, layouts, timeout=20, disk=None):
    """Run one case in a fresh process, with its data in a new folder on DISK.

    In the command, {work} becomes that folder, with seed/ and out/ inside. {name} becomes
    the name of the container the command starts, which must print STARTED first.
    """
    row = {'id': case['id'], 'origin': case.get('origin', 'published'), 'summary': case['summary'],
           'result': 'not checked', 'note': 'batch jobs belong to a later stage'}
    if not supported(case):
        return row
    name = f'big-iron-inn-{uuid.uuid4().hex}' if '{name}' in command else None
    with tempfile.TemporaryDirectory(dir=disk, ignore_cleanup_errors=True) as temp:
        work = Path(temp).resolve()
        if not str(work).isascii():
            raise ValueError('the temporary folder needs an ASCII path')
        store = make_seed(case.get('given', []))
        write_store(work / 'seed', store)
        (work / 'out').mkdir()
        candidate = Candidate([name if part == '{name}' else part.replace('{work}', str(work))
                               for part in command], timeout)
        try:
            if name:
                candidate.wait_for_container()
            drive(candidate, case, fields, layouts, work, store)
            row.update(result='passed', note='')
        except Failed as error:
            row.update(result='failed', note=str(error))
        finally:
            candidate.close()
            if name:
                remove_container(name)
    errors = list(candidate.errors)
    return row if row['result'] == 'passed' or not errors else {**row, 'stderr': errors}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--stage', type=int, default=1)
    parser.add_argument('--case', help='run only this case')
    parser.add_argument('--timeout', type=int, default=20, help='seconds allowed per answer')
    parser.add_argument('--disk', help='folder for the case data; default: the system\'s')
    parser.add_argument('--out', type=Path)
    parser.add_argument('command', nargs='+', help='candidate command, after --')
    args = parser.parse_args()
    fields, layouts = load_fields(), load_layouts()
    cases = [case for case in load_stage(args.stage) if args.case in (None, case['id'])]
    rows = [run_case(args.command, case, fields, layouts, args.timeout, args.disk) for case in cases]
    counts = Counter(f'{row["origin"]} {row["result"]}' for row in rows)
    text = json.dumps({'limit': LIMIT, 'selected': len(rows), 'counts': dict(counts), 'cases': rows}, indent=2) + '\n'
    if args.out:
        args.out.write_text(text, encoding='utf-8')
    print(text)
    # Status 1 is left to a judge that crashed, which says nothing about the candidate.
    return 0 if rows and all(row['result'] == 'passed' for row in rows) else 3


if __name__ == '__main__':
    sys.exit(main())
