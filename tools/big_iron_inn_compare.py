"""Send two Big Iron Inn translations the same random key sequences and report where they differ.

A difference means that at least one translation is wrong, or that the source does not
settle the point. No difference is weaker: both can make the same mistake.
"""
import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import datetime
import itertools
import json
from pathlib import Path
import random
import re
import shutil
import sys
import tempfile
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from tools import big_iron_inn_forms as forms
from tools import big_iron_inn_jobs as jobs
from tools import big_iron_inn_judge as judge

LIMIT = ('Two translations were compared with each other, not with the original. Agreement does not show '
         'that either is right. Attributes and colours are not compared.')
SIDES = ('left', 'right')
FUNCTION_KEYS = [f'F{number}' for number in range(1, 25)]
OTHER_KEYS = ['CLEAR', 'PA1', 'PA2', 'PA3'] + [key for key in FUNCTION_KEYS if key not in ('F3', 'F10', 'F12')]
EXAMPLES = 2
# The date and the message line: fields of every screen that never accept typing.
PROTECTED = [(1, 71), (23, 2)]
LOW_DISK = 8_000_000


def variant(rng):
    """Return changes that turn the author's data into other data the original's load would accept."""
    given, store = [], judge.make_seed([])

    def change(code, before, after):
        if before != after:
            given.append({'file': code, 'before': before, 'after': after})

    control = store['CTL'][0]
    today = control[:8]
    if rng.random() < 0.1:
        change('CTL', control, control[:21] + 'R' + control[22:])
    share = rng.choice((0.2, 0.6, 1))
    for row in store['RSV']:
        if row[33] == 'B' and rng.random() < share:
            # Any departure in the two weeks after the seed's business date is still a day in April.
            change('RSV', row, row[:16] + today + str(int(today) + rng.randint(1, 14)) + row[32:])
    clean, closed = rng.choice((0, 0.5, 0.9)), rng.choice((0, 0.2))
    for row in store['ROM']:
        if row[9:16] == '0000000':
            status = 'O' if rng.random() < closed else 'S'
            change('ROM', row, row[:7] + status + ('C' if rng.random() < clean else 'D') + row[9:])
    if rng.random() < 0.2:
        # Enough free rooms of one type to fill the line that lists them, or almost.
        for number in range(110, 110 + rng.randint(17, 24)):
            change('ROM', None, f'{number}STD1SC0000000')
    return given


def damage(rng, text, length):
    """Return TEXT as an operator might mistype it, never longer than its field."""
    short = text.lstrip('0') or '0'
    return rng.choice((
        short, ' ' + short, short + ' ', '_' * length, '', ' ', text[:-1] + 'X', text[:-1], short[:1] + ' ' + short[1:],
        short.rjust(length, '_'), short.ljust(length, '_'), '-' + short, '+' + short, short + '.', '0' * length,
        '9' * length, text[:-1] + 'a', '?' * length, text[:1] + '_' + text[2:]))[:length]


def menu_choice(rng, _screen, _store):
    return rng.choices(('4', rng.choice('012356789'), rng.choice(' _xX?-'), ''), (80, 10, 7, 3))[0]


def reservation(rng, _screen, store):
    due = [row[:7] for row in store['RSV'] if row[33] == 'B' and row[16:24] == store['CTL'][0][:8]]
    every = [row[:7] for row in store['RSV']]
    number = rng.choices((rng.choice(due or every), rng.choice(every), f'{rng.randint(0, 40):07}'), (70, 20, 10))[0]
    return damage(rng, number, 7) if rng.random() < 0.2 else number


def room(rng, screen, store):
    listed = re.findall(r'\b\d{3}\b', screen.rows[14])
    every = [row[:3] for row in store['ROM']]
    number = rng.choices((rng.choice(listed or every), rng.choice(every), f'{rng.randint(0, 999):03}'), (50, 40, 10))[0]
    return damage(rng, number, 3) if rng.random() < 0.2 else number


# For each stage 1 screen, its input fields with the chance and the source of a typed value, and its usual keys.
SCREENS = {
    'BI00A': ({'MENU-SEL': (0.95, menu_choice)}, {'ENTER': 85, 'F3': 6, 'other': 9}),
    'BI04A': ({'CI-RESNO': (0.6, reservation), 'CI-ROOM': (0.5, room)},
              {'ENTER': 48, 'F10': 27, 'F12': 9, 'F3': 8, 'other': 8}),
}


def move(rng, screen, store, fields, stage=1):
    """Choose what to type on SCREEN and which key to press: a list of (row, column, text), then the key."""
    if stage > 1:
        filled, keys = forms.fill(rng, screen, store, fields)
    else:
        inputs, keys = SCREENS.get(screen.text(1, 2, 5), ({}, {'ENTER': 1, 'other': 1}))
        filled = {name: value(rng, screen, store) for name, (chance, value) in inputs.items() if rng.random() < chance}
    typed = [(*judge.place(fields, name)[:2], text) for name, text in filled.items()]
    if rng.random() < 0.03:
        typed.append((*rng.choice(PROTECTED), 'X'))
    rng.shuffle(typed)
    key = rng.choices(list(keys), list(keys.values()))[0]
    return typed, rng.choice(OTHER_KEYS) if key == 'other' else key


def check_store(store, loaded):
    """Refuse data that no correct program can have, since the next steps of a walk are chosen from it."""
    if any('\ufffd' in row for rows in store.values() for row in rows):
        raise judge.Failed('the dump is not ASCII')
    if any(len(row) != judge.LENGTHS[code] for code, rows in store.items() for row in rows):
        raise judge.Failed('the dump has a record of the wrong length')
    if (loaded or any(store.values())) and not all(store.values()):
        raise judge.Failed('the dump has lost every record of a file')
    try:
        years = [datetime.date.fromisoformat(row[:8]).year for row in store['CTL']]
    except ValueError:
        years = [0]
    # Other dates are counted from this one, and no walk comes near either end of the calendar.
    if not all(9 < year < 9990 for year in years):
        raise judge.Failed('the dump has no possible business date')
    return store


class Pair:
    """Both programs, with the requests they were sent."""

    def __init__(self, command, sides, timeout, folder):
        self.folder, self.requests, self.programs, self.names = folder, [], [], []
        self.command, self.sides, self.timeout = command, sides, timeout

    def __enter__(self):
        try:
            for side, value in zip(SIDES, self.sides):
                work, name = self.folder / side, None
                if '{name}' in self.command:
                    name = f'big-iron-inn-{uuid.uuid4().hex}'
                    self.names.append(name)
                self.programs.append(judge.Candidate(
                    [name if part == '{name}' else part.replace('{side}', value).replace('{work}', str(work))
                     for part in self.command], self.timeout))
                if name:
                    self.programs[-1].wait_for_container()
        except BaseException:
            self.__exit__()
            raise
        return self

    def __exit__(self, *_):
        for program in self.programs:
            program.close()
        for name in self.names:
            judge.remove_container(name)

    def ask(self, request, act):
        """Send one request to both programs. A broken answer becomes text, so it can be compared too."""
        self.requests.append(request)
        answers = []
        for side, program in zip(SIDES, self.programs):
            try:
                answers.append(act(program, self.folder / side))
            except judge.Failed as error:
                if shutil.disk_usage(self.folder).free < LOW_DISK:
                    # All programs share this disk, so nobody can say which one filled it.
                    raise RuntimeError('the disk for the data is almost full') from error
                answers.append(f'BROKEN {error}')
        return answers

    def screen(self, request):
        return self.ask(request, lambda program, _: program.frame(request))

    def type(self, request):
        def act(program, _):
            program.send(request)
            answer = program.line()
            if answer not in ('OK', 'LOCKED'):
                raise judge.Failed(f'answer {answer[:80]!r}')
            return answer
        return self.ask(request, act)

    def open(self):
        return self.ask('OPEN', lambda program, work: program.expect('OK', f'OPEN {work / "seed"}'))

    def new_folder(self, work, kind):
        folder = work / 'out' / f'{kind}-{len(self.requests)}'
        try:
            folder.mkdir()
        except OSError as error:
            raise judge.Failed(f'no room for {folder.name}: {error.strerror}') from None
        return folder

    def dump(self, loaded):
        def act(program, work):
            folder = self.new_folder(work, 'dump')
            program.expect('OK', f'DUMP {folder}')
            return check_store(judge.read_store(folder), loaded)
        return self.ask('DUMP', act)

    def job(self, name, parameters, changes):
        """Run a job on both sides. The answer is its return code with the records of every file it wrote."""
        def act(program, work):
            folder = self.new_folder(work, 'job')
            judge.write_job(folder, parameters, judge.changed_seed(changes) if name == 'BJ01' else None)
            code = program.job(name, folder)
            return {'return code': [str(code)], **judge.read_job(folder, name)}
        given = f' with seed changes {json.dumps(changes)}' if changes else ''
        return self.ask(f'JOB {name} {parameters or "without a parameter"}{given}', act)

    def finish(self):
        return self.ask('close input', lambda program, _: program.finish())


def broken(answers):
    return [answer[7:] if isinstance(answer, str) and answer.startswith('BROKEN ') else '' for answer in answers]


def screen_differences(left, right):
    """Return the parts that differ, then what each side shows there."""
    parts, shown = [], []
    for number, rows in enumerate(zip(left.rows, right.rows), 1):
        if rows[0] != rows[1]:
            parts.append(f'row {number}')
            shown.append({'where': f'row {number}', 'left': rows[0].rstrip(), 'right': rows[1].rstrip()})
    # Any cursor position is accepted while a task runs on and on the last screen of a session.
    values = [('state', left.state, right.state)]
    if left.state == right.state == 'READY':
        values.append(('cursor', left.cursor, right.cursor))
    for where, *sides in values:
        if sides[0] != sides[1]:
            parts.append(where)
            shown.append({'where': where, 'left': sides[0], 'right': sides[1]})
    return parts, shown


def job_differences(left, right):
    """Return the files that differ, then the first record in each where they do."""
    parts, shown = [], []
    for file, rows in left.items():
        pairs = enumerate(itertools.zip_longest(rows, right[file], fillvalue='no record'), 1)
        if first := next(((number, *pair) for number, pair in pairs if pair[0] != pair[1]), None):
            parts.append(file)
            shown.append({'where': f'{file} record {first[0]}', 'left': first[1].rstrip(), 'right': first[2].rstrip()})
    return parts, shown


def message(screen):
    found = re.match(r' (BI\d{3}[A-Z])\b', screen.rows[22]) or re.match(r' (BI\d{3}[A-Z])\b', screen.rows[0])
    return found[1] if found else screen.text(23, 2, 79).strip() or 'no message'


class Walk:
    """One random sequence of requests over up to three terminals that share the data."""

    def __init__(self, number, seed, keys, fields, stage=1):
        self.number, self.keys, self.fields, self.stage = number, keys, fields, stage
        self.rng = random.Random(f'{seed}/{number}')
        self.given = variant(self.rng)
        if stage > 1:
            self.given += forms.more_data(self.rng, judge.make_seed(self.given))
        self.store = judge.make_seed(self.given)
        if stage == 3 and self.rng.random() < 0.2:
            # An application that was never loaded.
            self.given, self.store = 'empty files', {code: [] for code in judge.FILES}
        self.found, self.seen, self.last = [], Counter(), ()
        self.free, self.spare, self.open = list('ABC'), list('DEFGHIJKLMNOPQRSTUVWXYZ'), {}
        self.left_busy = False

    def record(self, pair, signature, shown):
        self.found.append({'signature': signature, 'walk': self.number, 'requests': list(pair.requests),
                           'given': self.given, 'shown': shown})

    def agreed(self, pair, answers, context):
        """Return whether both answered in form; a broken answer ends the walk."""
        left, right = broken(answers)
        if not left and not right:
            return True
        if left and right and left != right:
            told = f'the programs broke the protocol in different ways: {left}, against {right}'
        else:
            who = 'both programs' if left == right else 'left' if left else 'right'
            told = f'{who} broke the protocol: {left or right}'
        self.record(pair, f'{context}: {told}',
                    [{'where': 'answer', 'left': left, 'right': right}])
        return False

    def same_data(self, pair, context):
        """Compare the data of both programs; different data ends the walk."""
        answers = pair.dump(any(self.store.values()))
        if not self.agreed(pair, answers, context + ', DUMP'):
            return False
        changes = judge.actual_changes(*answers)
        if changes:
            files = sorted({change[:3] for change in changes})
            shown = [{'where': 'data', 'only': 'left' if row[4] == '-' else 'right', 'record': row[:4] + row[6:]}
                     for row in sorted(changes)[:10]]
            self.record(pair, f'{context}: data in {", ".join(files)}', shown)
            return False
        if answers[0] != self.store:
            self.seen['data changes'] += 1
        self.store = answers[0]
        return True

    def choose(self, session, before):
        """Choose what to type and the key. After stage 1 a terminal often repeats what another one just did.

        That brings both to the same record, where the second one comes too late.
        """
        screen, last = before.text(1, 2, 5), self.last
        if self.stage > 1 and last and last[0] != session and last[1] == screen and self.rng.random() < 0.4:
            typed, key = last[2:]
        else:
            typed, key = move(self.rng, before, self.store, self.fields, self.stage)
        self.last = session, screen, typed, key
        return typed, key

    def run_job(self, pair):
        """Run a batch job. A difference in its files does not end the walk if the data agree."""
        name, parameters, changes = jobs.choose(self.rng, self.store)
        answers = pair.job(name, parameters, changes)
        if not self.agreed(pair, answers, f'JOB {name}'):
            return False
        parts, shown = job_differences(*answers)
        if parts:
            self.record(pair, f'JOB {name}: {", ".join(parts)}', shown)
        going = self.same_data(pair, f'JOB {name}')
        if going and not parts:
            self.seen['jobs'] += 1
            for told in {row[:6] for row in answers[0]['JOBLOG']}:
                self.seen[f'JOB {name}: {told}'] += 1
        return going

    def step(self, pair):
        """Open a terminal, or type and press a key on one. Return whether the walk can go on."""
        busy = self.left_busy or any(screen.state == 'BUSY' for screen in self.open.values())
        if self.stage == 3 and (not all(self.store.values()) or self.rng.random() < 0.08 and not busy):
            return self.run_job(pair)
        if not self.open or self.free and self.rng.random() < 0.08:
            session = self.free.pop(self.rng.randrange(len(self.free)))
            context, answers = 'START', pair.screen(f'START {session}')
        else:
            session = self.rng.choice(sorted(self.open))
            before = self.open.pop(session)
            # A task that is still running takes no input, only the request to run on.
            waiting = before.state == 'BUSY'
            typed, key = ([], 'WAIT') if waiting else self.choose(session, before)
            context = f'{before.text(1, 2, 5)} {key}'
            for row, col, text in typed:
                answers = pair.type(f'TYPE {session} {row} {col} {text}')
                typing = f'{before.text(1, 2, 5)} TYPE at {row},{col}'
                if not self.agreed(pair, answers, typing):
                    return False
                if answers[0] != answers[1]:
                    self.record(pair, f'{typing}: locked on one side only',
                                [{'where': 'answer', 'left': answers[0], 'right': answers[1]}])
                    return self.leave(pair, typing)
                self.seen[f'typed: {answers[0]}'] += 1
            answers = pair.screen(f'WAIT {session}' if waiting else f'KEY {session} {key}')
        if not self.agreed(pair, answers, context):
            return False
        parts, shown = screen_differences(*answers)
        ids = [message(answer) for answer in answers]
        if parts:
            told = ids[0] if ids[0] == ids[1] else f'{ids[0]} against {ids[1]}'
            self.record(pair, f'{context}, {told}: {", ".join(parts)}', shown)
            # Its task may never end now, and no job may run before it does.
            self.left_busy |= 'BUSY' in (answers[0].state, answers[1].state)
            return self.leave(pair, context)
        self.seen['screens'] += 1
        self.seen[f'{context}: {ids[0]}'] += 1
        if answers[0].ended:
            self.free.append(session)
        else:
            self.open[session] = answers[0]
        return self.same_data(pair, context)

    def leave(self, pair, context):
        """After a difference this terminal is not used again. The others can go on if the data agree."""
        if self.spare:
            self.free.append(self.spare.pop(0))
        return self.same_data(pair, context) and bool(self.free or self.open)

    def run(self, command, sides, timeout, disk):
        with tempfile.TemporaryDirectory(dir=disk, ignore_cleanup_errors=True) as temp:
            folder = Path(temp).resolve()
            if not str(folder).isascii():
                raise ValueError('the temporary folder needs an ASCII path')
            for side in SIDES:
                (folder / side).mkdir()
                judge.write_store(folder / side / 'seed', self.store)
                (folder / side / 'out').mkdir()
            with Pair(command, sides, timeout, folder) as pair:
                going = self.agreed(pair, pair.open(), 'OPEN') and self.same_data(pair, 'OPEN')
                while going and self.keys:
                    self.keys -= 1
                    going = self.step(pair)
                if going:
                    self.agreed(pair, pair.finish(), 'close input')
        return self


def run_walks(numbers, seed, keys, command, sides, timeout=30, disk=None, workers=4, stage=1):
    fields = judge.load_fields()
    with ThreadPoolExecutor(workers) as pool:
        return list(pool.map(
            lambda number: Walk(number, seed, keys, fields, stage).run(command, sides, timeout, disk), numbers))


def report(walks, seed):
    """Group the differences and keep the shortest examples of each."""
    seen, groups = Counter(), {}
    for walk in walks:
        seen += walk.seen
        for row in walk.found:
            groups.setdefault(row['signature'], []).append(row)
    findings = []
    for signature, rows in sorted(groups.items(), key=lambda item: (-len(item[1]), item[0])):
        rows.sort(key=lambda row: (len(row['requests']), row['walk']))
        findings.append({'signature': signature, 'times': len(rows), 'walks': len({row['walk'] for row in rows}),
                         'examples': [{key: row[key] for key in ('walk', 'shown', 'given', 'requests')}
                                      for row in rows[:EXAMPLES]]})
    return {'limit': LIMIT, 'seed': seed, 'walks': len(walks), 'walks without a difference':
            sum(not walk.found for walk in walks), 'findings': findings, 'agreed': dict(sorted(seen.items()))}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--left', required=True, help='what {side} becomes for the first program')
    parser.add_argument('--right', required=True, help='what {side} becomes for the second program')
    parser.add_argument('--stage', type=int, choices=(1, 2, 3), default=1, help='the screens to use; 3 adds batch jobs')
    parser.add_argument('--seed', type=int, default=1)
    parser.add_argument('--walks', type=int, default=200)
    parser.add_argument('--keys', type=int, default=60, help='terminals opened, keys pressed and jobs run in each walk')
    parser.add_argument('--walk', type=int, help='repeat only this walk')
    parser.add_argument('--workers', type=int, default=4)
    parser.add_argument('--timeout', type=int, default=30, help='seconds allowed per answer')
    parser.add_argument('--disk', help='folder for the data; default: the system\'s')
    parser.add_argument('--out', type=Path)
    parser.add_argument('command', nargs='+', help='command for either program, after --')
    args = parser.parse_args()
    if min(args.walks, args.keys, args.workers, args.timeout) < 1:
        parser.error('walks, keys, workers and timeout must be at least 1')
    if not any('{side}' in part for part in args.command):
        parser.error('the command must use {side}, or both programs would be the same')
    numbers = range(1, args.walks + 1) if args.walk is None else [args.walk]
    walks = run_walks(numbers, args.seed, args.keys, args.command, (args.left, args.right), args.timeout, args.disk,
                      args.workers, args.stage)
    result = report(walks, args.seed)
    text = json.dumps(result, indent=2) + '\n'
    if args.out:
        args.out.write_text(text, encoding='utf-8')
    print(text)
    # As in the judge: 0 is no difference, 3 is a difference, and 1 is left to a crash.
    return 3 if result['findings'] else 0


if __name__ == '__main__':
    sys.exit(main())
