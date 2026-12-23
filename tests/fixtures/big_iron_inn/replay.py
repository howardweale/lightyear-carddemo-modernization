"""Stand-in candidate: replays one case's expected results, with one optional fault.

It exists to test the judge. It is not a translation and proves nothing about one.
Usage: replay.py CASE FAULT [LOG]
"""
from pathlib import Path
import sys
import time

sys.path.insert(0, str(Path(__file__).resolve().parents[3]))
from tools import big_iron_inn_judge as judge


def show(want, fields, layouts, store, fault):
    grid = [[' '] * 80 for _ in range(24)]

    def put(row, col, text):
        grid[row - 1][col - 1:col - 1 + len(text)] = text

    cursor, ended = (1, 1), 'ended' in want and fault != 'kept-menu'
    if ended:
        whole = want['ended']
        half = whole.index(' ', 30) if fault == 'farewell-split' else len(whole)
        put(23 if fault == 'farewell-moved' else 1, 2, whole[:half])
        put(2, 2, whole[half + 1:])
    else:
        screen = want.get('screen', 'BI00A')
        layout, day = layouts[screen], '20270415' if fault == 'old-date' else store['CTL'][0][:8]
        for row, col, text in layout['fixed']:
            put(row, col, text)
        row, col, _ = next(layout['named'][name] for name in judge.DATES if name in layout['named'])
        put(row, col, '2027-01-01' if fault == 'wrong-date' else f'{day[:4]}-{day[4:6]}-{day[6:]}')
        put(23, 3 if fault == 'shifted-message' else 2, want.get('message', want.get('ended', '')))
        values = dict(want.get('fields', {}))
        if fault == 'stale-guest' and values.get('CI-GNAME'):
            values['CI-GNAME'] = 'Kowalczyk, Agata'
        if fault == 'lost-details' and values.get('CI-STATUS') == 'Checked in':
            values['CI-GNAME'] = ''
        if fault == 'lost-room' and want['message'].startswith('BI004E'):
            values['CI-ROOM'] = ''
        for name, value in values.items():
            row, col, length, edited = judge.place(fields, name)
            if fault != 'unaligned':
                value = judge.exact(value, length, edited)
            put(row, col, '?' if fault == 'field' else value)
        if 'cursor' in want:
            row, col, _, _ = judge.place(fields, want['cursor'])
            cursor = row, col + (fault == 'cursor')
        if fault == 'message':
            put(23, 60, 'X')
        if fault == 'screen':
            put(1, 2, 'BI99A')
        if fault == 'lost-heading':
            put(1, 9, ' ' * 12)
        if fault == 'stray-text':
            put(20, 40, 'DEBUG')
    rows = [''.join(row) for row in grid]
    if fault == 'short-row':
        rows[5] = rows[5][:-1]
    last = 'ENDED' if ended or fault == 'ended-early' else 'BUSY' if want.get('busy') else 'READY'
    if fault in ('never-busy', 'always-busy') and last != 'ENDED':
        last = 'READY' if fault == 'never-busy' else 'BUSY'
    lines = ['SCREEN', *(f'|{row}|' for row in rows), f'CURSOR {cursor[0]} {cursor[1]}', last]
    for line in lines * (2 if fault == 'extra-screen' else 1):
        print(line, flush=True)
        time.sleep(0.4 if fault == 'slow-lines' else 0)


def run_job(folder, name, want, store, fault):
    """Write the files the case expects of a job and print its return code. Return the store it leaves."""
    if name == 'BJ01' and want['return-code'] == 0:
        store = {code: judge.read_limited(folder / f'SEED{code}').decode('ascii').split('\n')[:-1] for code in store}
    if fault == 'half-load' and want['return-code'] == 8:
        store = {**store, 'CHG': ['CARDPayment by card               P00.00']}
    log = [line.ljust(100) for line in want['job-log'][fault == 'lost-line':]]
    judge.write_records(folder / 'JOBLOG', [line.rstrip() for line in log] if fault == 'short-record' else log)
    if name in judge.REPORTS:
        rows = [(' ' if number else '1') + line for page in want['report'] for number, line in enumerate(page)]
        if fault == 'one-page':
            rows = rows[:1] + [' ' + row[1:] for row in rows[1:]]
        if fault == 'wrong-total' and rows:
            rows[-1] += '?'
        judge.write_records(folder / judge.REPORTS[name], [row.ljust(81) for row in rows])
    if name == 'BJ05' and (want['return-code'] == 0 or fault == 'unload-anyway'):
        for code, rows in store.items():
            judge.write_records(folder / f'UNLD{code}', sorted(rows)[fault == 'lost-record' and code == 'FOL':])
    if fault == 'work-file':
        (folder / 'SORTWK01').touch()
    print('DONE' if fault == 'no-code' else f'RC {want["return-code"] + 4 * (fault == "wrong-code")}', flush=True)
    return store


def main():
    case = next(case for stage in (1, 2, 3) for case in judge.load_stage(stage) if case['id'] == sys.argv[1])
    fault, log = sys.argv[2], Path(sys.argv[3]) if len(sys.argv) > 3 else None
    fields, layouts = judge.load_fields(), judge.load_layouts()
    steps, store, seen, sends, opened = iter(case['steps']), {}, [], [], {}

    def apply(changes):
        for change in changes:
            if change['before'] is not None:
                store[change['file']].remove(change['before'])
            if change['after'] is not None:
                store[change['file']].append(change['after'])

    sys.stdout.reconfigure(newline='\n')
    step = next(steps)
    for line in sys.stdin:
        word, _, rest = line.rstrip('\n').partition(' ')
        seen.append(f'{word} {Path(rest).name}' if word in ('OPEN', 'DUMP') else f'{word} {rest}')
        if word == 'OPEN':
            store = judge.read_store(Path(rest))
            seen += [f'SEED {code} {row}' for code, rows in store.items() for row in rows]
            if fault == 'seed-loss':
                store['CHG'].pop()
                (Path(rest) / 'chg.txt').write_text(''.join(row + '\n' for row in store['CHG']), 'ascii')
            print('OK', flush=True)
        elif word == 'DUMP':
            for code, lines in store.items():
                text = ''.join(row + '\n' for row in sorted(lines))
                text += 'X' * 200_000 if fault == 'huge-dump' else ''
                (Path(rest) / f'{code.lower()}.txt').write_bytes(text.encode('ascii'))
            print('OK', end='' if fault == 'no-line-feed' else '\n', flush=True)
            if fault == 'no-line-feed':
                return
        elif word == 'JOB':
            name, folder = rest[:4], Path(rest[5:])
            card = (folder / 'BIPARM').read_text('ascii') if (folder / 'BIPARM').exists() else 'no BIPARM'
            seen[-1] = f'JOB {name} {len(card)} {card.rstrip()}'
            store = run_job(folder, name, step['expect'], store, fault)
            if fault != 'lost-change':
                apply(step['expect'].get('changes', []))
            step = next(steps, step)
        elif word == 'TYPE':
            session, spot = rest[0], tuple(map(int, rest.split(' ')[1:3]))
            closed = spot in [judge.place(fields, name)[:2] for name in step.get('locked', [])]
            if session in opened:
                closed = spot not in opened[session]
                if closed:
                    seen[-1] = f'PROBE {rest}'
            if fault == 'early-write' and not closed:
                apply(step['expect'].pop('changes', []))
            if fault == 'passing-write' and len(step.get('input', {})) == 2 and not closed:
                # The second field typed undoes what the first one did.
                store['ROM'][2] = store['ROM'][2][:-1] + ('0' if store['ROM'][2].endswith('9') else '9')
            print('LOCKED' if (closed and fault != 'unlocked') or fault == 'locked' else 'OK', flush=True)
        elif word == 'START':
            if judge.names_open_fields(case):
                opened[rest] = [(16, 29)]
            show({'screen': 'BI00A', 'message': '', 'cursor': 'MENU-SEL'}, fields, layouts, store, '')
        elif word in ('KEY', 'WAIT'):
            if fault == 'crash':
                return
            if fault == 'hang':
                time.sleep(60)
            if not sends:
                want = step['expect']
                sends = [{**part, 'screen': want['screen'], 'busy': True} for part in want.get('progress', [])]
                if fault == 'early-commit' and sends:
                    sends[0]['changes'] = sends[2].pop('changes')
                if fault == 'lost-send':
                    del sends[1:2]
                sends.append(want)
                step = next(steps, step)
            want = sends.pop(0)
            if fault == 'stuck' and want.get('busy'):
                sends = [want]
            if fault != 'lost-change':
                apply(want.get('changes', []))
            if fault == 'silent-write' and rest.endswith(' F10'):
                store['ROM'][2] = store['ROM'][2][:-1] + '9'
            show(want, fields, layouts, store, fault)
            if 'open' in want:
                opened[rest[0]] = [judge.place(fields, name)[:2] for name in want['open']]
                opened[rest[0]] += {'unlocked-deposit': [(12, 21)], 'unlocked-message': [(23, 2)]}.get(fault, [])
                if fault == 'locked-room' and want['open'] == ['CI-RESNO', 'CI-ROOM']:
                    opened[rest[0]].pop()
        if log:
            log.write_text('\n'.join(seen), 'ascii')
    if fault == 'last-words':
        print('BYE', flush=True)
    if fault == 'lingers':
        time.sleep(60)
    if fault == 'bad-exit':
        sys.exit(3)


if __name__ == '__main__':
    main()
