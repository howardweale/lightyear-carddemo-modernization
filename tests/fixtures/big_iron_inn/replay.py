"""Stand-in candidate: replays one scenario's expected results, with one optional fault.

It exists to test the judge. It is not a translation and proves nothing about one.
"""
import json
from pathlib import Path
import sys
import time

ROOT = Path(__file__).resolve().parents[3]
FILES = ('CTL', 'RTY', 'ROM', 'GST', 'RSV', 'FOL', 'CHG')


def show(want, fields, fault):
    grid = [[' '] * 80 for _ in range(24)]

    def put(row, col, text):
        grid[row - 1][col - 1:col - 1 + len(text)] = text

    put(1, 2, 'BI99A' if fault == 'screen' else want['screen'])
    put(23, 2, want.get('message', '') + ('X' if fault == 'message' else ''))
    for name, value in want.get('fields', {}).items():
        base, _, line = name.partition('.')
        put(fields[base]['row'] + int(line or 1) - 1, fields[base]['col'],
            '?' if fault == 'field' else value)
    cursor = (1, 1)
    if 'cursor' in want and fault != 'cursor':
        base, _, line = want['cursor'].partition('.')
        cursor = fields[base]['row'] + int(line or 1) - 1, fields[base]['col']
    rows = [''.join(row) for row in grid]
    if fault == 'short-row':
        rows[5] = rows[5][:-1]
    for _ in range(2 if fault == 'extra-screen' else 1):
        print('SCREEN', *(f'|{row}|' for row in rows), f'CURSOR {cursor[0]} {cursor[1]}', sep='\n')
    print('READY', flush=True)


def main():
    wanted, fault = sys.argv[1], sys.argv[2]
    fields = json.loads((ROOT / 'factory/big-iron-inn/fields.json').read_text(encoding='utf-8'))
    folder = ROOT / 'spec/modernization/big-iron-inn/upstream/common/scenarios'
    steps = next(s['steps'] for path in folder.glob('*.json')
                 for s in json.loads(path.read_text(encoding='utf-8'))['scenarios'] if s['id'] == wanted)
    store, position = {}, 0
    for line in sys.stdin:
        word, _, rest = line.rstrip('\n').partition(' ')
        if word == 'OPEN':
            store = {c: (Path(rest) / f'{c.lower()}.txt').read_text('ascii').splitlines() for c in FILES}
            print('OK', flush=True)
        elif word == 'DUMP':
            for code, lines in store.items():
                text = ''.join(row + '\n' for row in sorted(lines))
                (Path(rest) / f'{code.lower()}.txt').write_bytes(text.encode('ascii'))
            print('OK', flush=True)
        elif word == 'TYPE':
            print('LOCKED' if fault == 'locked' else 'OK', flush=True)
        elif word == 'START':
            show({'screen': 'BI00A'}, fields, '')
        elif word == 'KEY':
            if fault == 'crash':
                return
            if fault == 'hang':
                time.sleep(60)
            want = steps[position]['expect']
            position += 1
            for change in want.get('changes', []):
                if fault != 'lost-change':
                    store[change['file']].remove(change['before'])
                    store[change['file']].append(change['after'])
                if fault == 'extra-change':
                    store['CHG'].pop()
            show(want, fields, fault)


if __name__ == '__main__':
    main()
