"""Check a translated Big Iron Inn against expected terminal and data results.

A pass means the translation gives the results the author published or the
COBOL source implies. It says nothing about z/OS: the pilot has not run the original there.
"""
import argparse
from collections import Counter, deque
import itertools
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
LENGTHS = {'CTL': 30, 'RTY': 44, 'ROM': 16, 'GST': 200, 'RSV': 79, 'FOL': 74, 'CHG': 40}
ROWS, COLS, LONGEST_LINE, LARGEST_FILE = 24, 80, 400, 100_000
CONTAINER_START = 120
NO_ANSWER, NO_END = 'no complete answer in time', 'the program did not end when its input closed'
MOST_LATE = 10
# What a case can expect of a screen, and of a batch job.
CHECKED = {'screen', 'message', 'cursor', 'fields', 'changes', 'ended', 'progress', 'busy', 'open'}
JOB_CHECKED = {'return-code', 'job-log', 'report', 'report-contains', 'changes', 'unload', 'store-empty'}
REPORTS = {'BJ02': 'AUDRPT', 'BJ03': 'ARRRPT', 'BJ04': 'INVPRT'}
SCREENS = {'BI00A': 'MENU', 'BI01A': 'AV', 'BI02A': 'RS', 'BI03A': 'RL', 'BI04A': 'CI', 'BI05A': 'FO', 'BI06A': 'GM',
           'BI07A': 'RM', 'BI07B': 'RT', 'BI08A': 'HS'}
DATES = ('HDDATE', 'ADATE', 'BDATE')
LIMIT = ("Compared with the author's published expectations and with checks read from the COBOL and BMS "
         'source. Not compared with a run on CICS or z/OS. Of the attributes only protection is checked, not colours.')


class Failed(Exception):
    """The candidate broke the contract or gave a wrong result."""


class Frame:
    def __init__(self, rows, cursor, state):
        self.rows, self.cursor, self.state = rows, cursor, state
        self.ended = state == 'ENDED'
        self.date = None  # the business date when the screen was sent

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
            raise Failed(NO_ANSWER) from None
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

    def job(self, name, folder):
        """Run a batch job to its end and return its return code."""
        self.send(f'JOB {name} {folder}')
        line = self.line()
        if not (found := re.fullmatch(r'RC (\d{1,4})', line, re.ASCII)):
            raise Failed(f'JOB was answered with {line[:80]!r}, not a return code')
        return int(found[1])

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
            raise Failed(NO_END) from None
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
        self.reader.join(0.1)
        while self.reader.is_alive():
            try:
                if self.lines.get(timeout=1) is None:
                    break
            except queue.Empty:
                if self.reader.is_alive():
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


def write_out(value):
    """Replace each list item {"from": a, "to": b, "row": item} by one item per number, written at {n:0width}."""
    if isinstance(value, dict):
        return {key: write_out(part) for key, part in value.items()}
    if not isinstance(value, list):
        return value
    rows = []
    for item in value:
        if isinstance(item, dict) and 'from' in item:
            text = json.dumps(item['row'])
            rows += [json.loads(re.sub(r'\{n:(\d+)\}', lambda found: format(number, found[1]), text))
                     for number in range(item['from'], item['to'] + 1)]
        else:
            rows.append(write_out(item))
    return rows


def spell_out(want, stage):
    """Replace the names of shared field values, lists of open fields and reports by what they stand for."""
    want = dict(want)
    if 'shown' in want:
        want['fields'] = {**stage['shown'][want.pop('shown')], **want.get('fields', {})}
    if 'open' in want:
        want['open'] = stage['open'][want['open']]
    if isinstance(want.get('report'), str):
        want['report'] = stage['reports'][want['report']]
    return want


def agrees(key, value, given):
    if key == 'fields':
        return value.items() <= given.items()
    if key == 'job-log':
        # The author sometimes gives only the number of a message.
        return len(value) == len(given) and all(full == line or full.startswith(line + ' ')
                                                for line, full in zip(value, given))
    return value == given


def complete(want, more, stage):
    """Add to a published expectation what its author left out. It may never contradict the author."""
    more = spell_out(more, stage)
    if 'progress' in more:
        # The author lists only the screens with a message.
        theirs = list(want['progress'])
        if len(theirs) != sum(bool(send['message']) for send in more['progress']):
            raise ValueError('a completion needs every published progress message')
        more['progress'] = [complete(theirs.pop(0) if send['message'] else {}, send, stage)
                            for send in more['progress']]
        want = {**want, 'progress': more['progress']}
    for key, value in want.items():
        given = more.get(key, value)
        if not agrees(key, value, given):
            raise ValueError(f'a completion contradicts the published {key}: {value} against {given}')
    return {**want, **more}


def load_stage(number=1):
    """Return the stage's cases: selected published scenarios, then source-derived ones.

    A stage is one file, or a folder with one file for each function. A file can complete its published
    scenarios, step by step, with results read from the source.
    """
    paths = [path for path in [PILOT / f'stage-{number}.json'] if path.exists()]
    paths += sorted((PILOT / f'stage-{number}').glob('*.json'))
    published, chosen, derived = load_published(), [], []
    for stage in map(write_out, map(read_json, paths)):
        for name in stage['published']:
            steps = published[name]['steps']
            chosen.append({**published[name], 'origin': 'published'})
            for step, more in zip(steps, stage.get('completes', {}).get(name, [{}] * len(steps)), strict=True):
                step['expect'] = complete(step['expect'], more, stage)
        for case in stage['source-derived']:
            derived.append({**case, 'origin': 'source-derived'})
            for step in case['steps']:
                step['expect'] = spell_out(step['expect'], stage)
    cases = chosen + derived
    if not cases or len({case['id'] for case in cases}) != len(cases):
        raise ValueError('a stage needs distinct cases')
    for case in cases:
        for step in case['steps']:
            if unknown := set(step['expect']) - (JOB_CHECKED if 'job' in step else CHECKED):
                raise ValueError(f'{case["id"]} expects what the judge does not check: {sorted(unknown)}')
    return cases


def load_layouts():
    """Read each screen's fixed text and named fields from the BMS maps."""
    layouts = {}
    for path in sorted((UPSTREAM / 'cobol-cics-vsam/bms').glob('*.bms')):
        text, screen = '', None
        for line in path.read_text(encoding='ascii').splitlines():
            if line.startswith('*'):
                continue
            # A statement goes on in column 16 of the next line, and a text keeps every space up to column 71.
            text += line[15:71] if text else line[:71]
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


def on_screen(fields, screen):
    """Return the name of every field of a screen, with each line of the repeated ones."""
    return [name if field['row'] == field['last'] else f'{name}.{line}' for name, field in fields.items()
            if name.split('-')[0] == SCREENS[screen] for line in range(1, field['last'] - field['row'] + 2)]


def exact(value, length, edited):
    """Return the characters a field shows. Cases give an edited number without its leading spaces."""
    if edited == 'sign first' and value.startswith('-'):
        return '-' + value[1:].rjust(length - 1)
    return value.rjust(length) if edited and value else value


def changed_seed(given):
    """Return the author's data with changes. A changed record keeps its place, and a new one comes last."""
    store = {}
    for code in FILES:
        raw = (UPSTREAM / f'common/data/{code.lower()}.txt').read_bytes()
        store[code] = raw.decode('ascii').split('\n')[:-1]
    for change in given:
        rows, before, after = store[change['file']], change['before'], change['after']
        spot = slice(len(rows), None) if before is None else slice(rows.index(before), rows.index(before) + 1)
        rows[spot] = [] if after is None else [after]
    return store


def make_seed(given):
    return {code: sorted(lines) for code, lines in changed_seed(given).items()}


def write_records(path, lines):
    path.write_bytes(''.join(line + '\n' for line in lines).encode('ascii'))


def write_store(folder, store):
    folder.mkdir()
    for code, lines in store.items():
        write_records(folder / f'{code.lower()}.txt', lines)


def write_job(folder, parameters, seeds):
    """Write what a job reads: its parameter record, if any, and for BJ01 the seven seed files."""
    if parameters is not None:
        write_records(folder / 'BIPARM', [parameters.ljust(80)])
    for code, lines in (seeds or {}).items():
        write_records(folder / f'SEED{code}', lines)


def read_limited(path):
    """Read a file a candidate may still be changing: never through a link, never without a limit."""
    flags = os.O_RDONLY | getattr(os, 'O_NOFOLLOW', 0) | getattr(os, 'O_NONBLOCK', 0) | getattr(os, 'O_BINARY', 0)
    try:
        with open(os.open(path, flags), 'rb') as file:
            data = file.read(LARGEST_FILE + 1) if stat.S_ISREG(os.fstat(file.fileno()).st_mode) else None
    except OSError:
        data = None
    if data is None:
        raise Failed(f'{path.name} is missing or not a plain file')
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


def read_job(folder, name):
    """Return the records of every file a job may write. One that is missing counts as empty."""
    lengths = {'JOBLOG': 100}
    if name in REPORTS:
        lengths[REPORTS[name]] = COLS + 1
    if name == 'BJ05':
        lengths.update({'UNLD' + code: LENGTHS[code] for code in FILES})
    if folder.is_symlink():
        raise Failed(f'{folder.name} was replaced by a link')
    try:
        present, found = set(os.listdir(folder)), {}
    except OSError as error:
        raise Failed(f'{folder.name} cannot be read: {error.strerror}') from None
    given = {'BIPARM', *('SEED' + code for code in FILES if name == 'BJ01')}
    if extra := sorted(present - set(lengths) - given):
        raise Failed(f'{name} left files that are not its own: {extra[:4]}')
    for file, length in lengths.items():
        *rows, rest = read_limited(folder / file).decode('ascii', 'replace').split('\n') if file in present else ['']
        if rest or any(len(row) != length or not (row.isascii() and row.isprintable()) for row in rows):
            raise Failed(f'{file} does not consist of records of {length} characters')
        found[file] = rows
    return found


def job_problems(name, want, store, found):
    """List every difference between the files a job wrote and what the case expects of them."""
    wanted = {'JOBLOG': [line.ljust(100) for line in want['job-log']]}
    if name in REPORTS:
        wanted[REPORTS[name]] = [(' ' if number else '1') + line.ljust(COLS)
                                 for page in want['report'] for number, line in enumerate(page)]
    if name == 'BJ05':
        wanted.update({'UNLD' + code: store[code] if want['return-code'] == 0 else [] for code in FILES})
    problems = []
    for file, rows in wanted.items():
        pairs = enumerate(itertools.zip_longest(rows, found[file], fillvalue='no record'), 1)
        wrong = [f'{file} record {number}: expected {row.rstrip()!r}, got {shown.rstrip()!r}'
                 for number, (row, shown) in pairs if row != shown]
        problems += wrong[:3] + ([f'{file}: {len(wrong) - 3} more records differ'] if len(wrong) > 3 else [])
    # What the author published about the job, apart from the log and the changes.
    for text in want.get('report-contains', []):
        if not any(text in row for row in found[REPORTS[name]]):
            problems.append(f'{REPORTS[name]} lacks {text!r}')
    if want.get('unload') == 'seed' and store != make_seed([]):
        problems.append('the data are not the seed')
    if want.get('store-empty') and any(store.values()):
        problems.append('the store is not empty')
    return problems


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


def change_problems(before, after, rows):
    found, wanted = actual_changes(before, after), expected_changes(rows)
    return ([f'missing change: {row}' for row in (wanted - found).elements()]
            + [f'unexpected change: {row}' for row in (found - wanted).elements()])


def check_layout(frame, layout):
    """Fixed text and the date must match the BMS map, with nothing outside its fields."""
    problems, rest = [], [list(row) for row in frame.rows]
    for row, col, text in layout['fixed']:
        if frame.text(row, col, len(text)) != text:
            problems.append(f'fixed text at {row},{col}: expected {text!r}, got {frame.text(row, col, len(text))!r}')
        rest[row - 1][col - 1:col - 1 + len(text)] = ' ' * len(text)
    for name, (row, col, length) in layout['named'].items():
        if name in DATES and frame.text(row, col, length) != frame.date:
            problems.append(f'date: expected {frame.date!r}, got {frame.text(row, col, length)!r}')
        rest[row - 1][col - 1:col - 1 + length] = ' ' * length
    stray = [f'{n}: {"".join(row).strip()!r}' for n, row in enumerate(rest, 1) if ''.join(row).strip()]
    return problems + [f'text outside the map on row {row}' for row in stray]


def compare(frame, want, fields, layouts):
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
    problems += check_layout(frame, layouts[screen])
    if 'message' in want and frame.text(23, 2, 79).rstrip() != want['message']:
        problems.append(f'message: expected {want["message"]!r}, got {frame.text(23, 2, 79).rstrip()!r}')
    for name, value in want.get('fields', {}).items():
        row, col, length, edited = place(fields, name)
        shown, wanted = frame.text(row, col, length).rstrip(), exact(value, length, edited)
        if shown != wanted:
            problems.append(f'{name}: expected {wanted!r}, got {shown!r}')
    if 'cursor' in want and frame.cursor != place(fields, want['cursor'])[:2]:
        problems.append(f'cursor: expected {place(fields, want["cursor"])[:2]} in {want["cursor"]}, got {frame.cursor}')
    return problems


def names_open_fields(case):
    return any('open' in step['expect'] for step in case['steps'])


def drive(candidate, case, fields, layouts, work, store, retype):
    candidate.expect('OK', f'OPEN {work / "seed"}')

    def new_folder(kind):
        folder = work / 'out' / f'{kind}-{len(list((work / "out").iterdir()))}'
        try:
            folder.mkdir()
        except OSError as error:
            # Only the candidate writes here, so it took the name or filled the disk.
            raise Failed(f'no room for {folder.name}: {error.strerror}') from None
        return folder

    def dump():
        folder = new_folder('dump')
        candidate.expect('OK', f'DUMP {folder}')
        return read_store(folder)

    def show(request):
        frame, date = candidate.frame(request), store['CTL'][0]
        frame.date = f'{date[:4]}-{date[4:6]}-{date[6:8]}'
        return frame

    def run_job(number, step):
        nonlocal store
        name, want, folder = step['job'], step['expect'], new_folder('job')
        seeds = changed_seed(step.get('seed-changes', [])) if name == 'BJ01' else None
        write_job(folder, step.get('parameters'), seeds)
        code, found = candidate.job(name, folder), read_job(folder, name)
        before, store = store, dump()
        problems = [] if code == want['return-code'] else [f'return code: expected {want["return-code"]}, got {code}']
        problems += job_problems(name, want, store, found)
        # A load that ends well leaves the seed files it was given, with the changes the case names.
        loaded = seeds is not None and want['return-code'] == 0
        problems += change_problems(seeds if loaded else before, store, want.get('changes', []))
        if problems:
            raise Failed(f'step {number}: ' + '; '.join(problems))

    def check(number, session, frame, want, problems=()):
        """Compare one screen, the data behind it and its open fields with what the step expects."""
        nonlocal store
        problems = [*problems, *compare(frame, want, fields, layouts)]
        before, store = store, dump()
        problems += change_problems(before, store, want.get('changes', []))
        if problems:
            raise Failed(f'step {number}: ' + '; '.join(problems))
        if 'open' in want:
            probe(number, session, frame, want['open'])

    def probe(number, session, frame, opened):
        """Type into each field: a locked one must refuse, and with RETYPE an open one must take its own text."""
        spots = {place(fields, name)[:2] for name in opened}
        for name, (row, col, length) in layouts[frame.text(1, 2, 5)]['named'].items():
            if (row, col) in spots and not retype:
                continue
            answer, text = ('OK', frame.text(row, col, length)) if (row, col) in spots else ('LOCKED', '1')
            try:
                candidate.expect(answer, f'TYPE {session} {row} {col} {text}')
            except Failed as error:
                raise Failed(f'step {number}: field {name} at {row},{col}: {error}') from None

    def check_typing(number):
        """Only a key may change the data."""
        if careful and (found := actual_changes(store, dump())):
            raise Failed(f'step {number}: typing changed the data: {sorted(found)[:4]}')

    if actual := actual_changes(store, dump()):
        raise Failed(f'the data changed between OPEN and DUMP: {sorted(actual)[:4]}')
    screens, careful = {}, names_open_fields(case)
    for number, step in enumerate(case['steps'], 1):
        if 'job' in step:
            check_typing(number)
            run_job(number, step)
            continue
        session, waiting = step.get('session', 'A'), step.get('wait', False)
        problems = []
        if session not in screens:
            screens[session] = show(f'START {session}')
            problems = compare(screens[session], {'screen': 'BI00A', 'message': '', 'cursor': 'MENU-SEL',
                                                  'fields': {'MENU-SEL': ''}}, fields, layouts)
            if careful and not problems:
                probe(number, session, screens[session], ['MENU-SEL'])
        problems += compare(screens[session], {'screen': step['screen'], 'busy': waiting}, fields, layouts)
        for name in step.get('locked', []):
            row, col, _, _ = place(fields, name)
            candidate.expect('LOCKED', f'TYPE {session} {row} {col} 1')
        check_typing(number)
        for name, value in step.get('input', {}).items():
            row, col, _, _ = place(fields, name)
            candidate.expect('OK', f'TYPE {session} {row} {col} {value}')
            check_typing(number)
        frame = show(f'WAIT {session}' if waiting else f'KEY {session} {step["key"]}')
        want = step['expect']
        for part in want.get('progress', ()):
            check(number, session, frame, {'screen': want['screen'], 'busy': True, **part}, problems)
            frame = show(f'WAIT {session}')
        screens[session] = frame
        check(number, session, frame, want, problems)
        if frame.ended:
            del screens[session]
    check_typing(number)
    candidate.finish()


def run_case(command, case, fields, layouts, timeout=20, disk=None):
    """Run one case, and run it again if it names the open fields of its screens.

    The second time every open field is typed again exactly as it stands. That changes nothing in a
    correct program and shows which fields are open. The first time leaves them alone, because typing
    would hide a program that does not read a field nobody typed into.
    """
    row = run_once(command, case, fields, layouts, timeout, disk)
    if row['result'] == 'passed' and names_open_fields(case):
        row = run_once(command, case, fields, layouts, timeout, disk, retype=True)
        if row['result'] == 'failed':
            row['note'] = 'with every open field typed again: ' + row['note']
    return row


def run_once(command, case, fields, layouts, timeout=20, disk=None, retype=False):
    """Run one case in a fresh process, with its data in a new folder on DISK.

    In the command, {work} becomes that folder, with seed/ and out/ inside. {name} becomes
    the name of the container the command starts, which must print STARTED first.
    """
    row = {'id': case['id'], 'origin': case['origin'], 'summary': case['summary']}
    name = f'big-iron-inn-{uuid.uuid4().hex}' if '{name}' in command else None
    with tempfile.TemporaryDirectory(dir=disk, ignore_cleanup_errors=True) as temp:
        work = Path(temp).resolve()
        if not str(work).isascii():
            raise ValueError('the temporary folder needs an ASCII path')
        # An application that was never loaded has seven empty files.
        store = {code: [] for code in FILES} if case.get('start') == 'empty' else make_seed(case.get('given', []))
        write_store(work / 'seed', store)
        (work / 'out').mkdir()
        candidate = Candidate([name if part == '{name}' else part.replace('{work}', str(work))
                               for part in command], timeout)
        try:
            if name:
                candidate.wait_for_container()
            drive(candidate, case, fields, layouts, work, store, retype)
            row.update(result='passed', note='')
        except Failed as error:
            row.update(result='failed', note=str(error))
        finally:
            candidate.close()
            if name:
                remove_container(name)
    errors = list(candidate.errors)
    return row if row['result'] == 'passed' or not errors else {**row, 'stderr': errors}


def run_cases(command, cases, *options):
    """Run every case. A program that keeps running out of time is not tried again: the CI job has a limit too."""
    rows, late = [], 0
    for case in cases:
        if late == MOST_LATE:
            rows.append({'id': case['id'], 'origin': case['origin'], 'summary': case['summary'], 'result': 'not run',
                         'note': f'the program ran out of time in {MOST_LATE} earlier cases'})
            continue
        rows.append(run_case(command, case, *options))
        late += rows[-1]['note'].endswith((NO_ANSWER, NO_END))
    return rows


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
    rows = run_cases(args.command, cases, fields, layouts, args.timeout, args.disk)
    counts = Counter(f'{row["origin"]} {row["result"]}' for row in rows)
    text = json.dumps({'limit': LIMIT, 'selected': len(rows), 'counts': dict(counts), 'cases': rows}, indent=2) + '\n'
    if args.out:
        args.out.write_text(text, encoding='utf-8')
    print(text)
    # Status 1 is left to a judge that crashed, which says nothing about the candidate.
    return 0 if rows and all(row['result'] == 'passed' for row in rows) else 3


if __name__ == '__main__':
    sys.exit(main())
