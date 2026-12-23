"""Stand-in program for testing the comparison: a crude menu and form, with one optional fault.

It is not a translation. Usage: echo.py FAULT [2], where 2 adds the screens of stage 2.
"""
from pathlib import Path
import sys
import time

sys.path.insert(0, str(Path(__file__).resolve().parents[3]))
from tools import big_iron_inn_judge as judge

INPUTS = {'BI00A': ['MENU-SEL'], 'BI04A': ['CI-RESNO', 'CI-ROOM']}
MENU = {'4': 'BI04A'}


def main():
    fault, fields, terminals, store, starts = sys.argv[1], judge.load_fields(), {}, {}, 0
    if sys.argv[2:] == ['2']:
        INPUTS.update({screen: [name for name in judge.on_screen(fields, screen) if fields[name.split('.')[0]]['input']]
                       for screen in judge.SCREENS})
        MENU.update({screen[3]: screen for screen in judge.SCREENS if screen[4] == 'A'})
    sys.stdout.reconfigure(newline='\n')

    def show(session, message, last='READY'):
        screen, texts = terminals[session]
        grid = [[' '] * 80 for _ in range(24)]

        def put(row, col, text):
            grid[row - 1][col - 1:col - 1 + len(text)] = text

        put(1, 2, message if last == 'ENDED' else screen)
        if last == 'READY':
            put(23, 2, message)
            for name, text in texts.items():
                put(*judge.place(fields, name)[:2], text)
        if fault == 'screen' and message.startswith('BI402E'):
            put(10, 5, '?')
        if fault == 'start' and screen == 'BI00A':
            put(3, 5, '?')
        moved = fault == 'cursor' and session == 'A' and screen == 'BI04A' or fault == 'last-cursor' and last == 'ENDED'
        column = 2 if moved else 1
        if fault == 'ended' and last == 'ENDED':
            last = 'READY'
        if message.startswith('BI803I') or fault in ('busy', 'busy-cursor') and message.startswith('BI410I'):
            last, column = 'BUSY', 1 + (fault == 'busy-cursor')
        print('SCREEN', *(f'|{"".join(row)}|' for row in grid), f'CURSOR 1 {column}', last, sep='\n', flush=True)

    for line in sys.stdin:
        word, _, rest = line.rstrip('\n').partition(' ')
        if word == 'OPEN':
            store = judge.read_store(Path(rest))
            print('OK', flush=True)
        elif word == 'DUMP':
            for code, lines in store.items():
                data = ''.join(row + '\n' for row in lines).encode('ascii')
                if fault == 'bytes':
                    data = data.replace(b'Standard', b'St\xffndard')
                (Path(rest) / f'{code.lower()}.txt').write_bytes(data)
            print('OK', flush=True)
        elif word == 'START':
            terminals[rest], starts = ['BI00A', {}], starts + 1
            if fault == 'start' and starts == 26:
                store['ROM'][0] = store['ROM'][0][:8] + 'D' + store['ROM'][0][9:]
            show(rest, '')
        elif word == 'TYPE':
            session, row, col, text = rest.split(' ', 3)
            screen, texts = terminals[session]
            spots = {judge.place(fields, name)[:2]: name for name in INPUTS[screen]}
            name = spots.get((int(row), int(col)))
            if name and not (fault == 'locked' and name == 'CI-ROOM'):
                texts[name] = text
                print('OK', flush=True)
            else:
                print('LOCKED', flush=True)
        elif word == 'WAIT':
            show(rest, 'BI409I Done waiting.')
        elif word == 'KEY':
            session, key = rest.split(' ')
            screen, texts = terminals[session]
            if key == 'F10' and fault in ('crash', 'silent'):
                time.sleep(60 if fault == 'silent' else 0)
                return
            if screen == 'BI00A' and key == 'F3':
                show(session, 'BI003I The session has ended.', 'ENDED')
            elif screen == 'BI00A' and key == 'ENTER' and texts.get('MENU-SEL') in MENU:
                terminals[session] = [MENU[texts['MENU-SEL']], {}]
                show(session, '')
            elif screen != 'BI00A' and key == 'F3':
                terminals[session] = ['BI00A', {}]
                show(session, '')
            elif screen in ('BI07A', 'BI07B') and key == 'F4':
                terminals[session] = ['BI07B' if screen == 'BI07A' else 'BI07A', {}]
                show(session, '')
            elif screen == 'BI08A' and key == 'ENTER':
                show(session, 'BI803I Sweep running.')
            elif screen != 'BI00A' and key == 'F10':
                room = store['ROM'][0]
                kept = fault == 'data' and room[8] == 'D'
                store['ROM'][0] = room if kept else room[:8] + ('D' if room[8] == 'C' else 'C') + room[9:]
                show(session, 'BI410I Done.')
            else:
                show(session, 'BI402E Not today.' if key == 'ENTER' else 'BI002E Not a key here.')
    sys.exit(3 if fault == 'bad-exit' else 0)


if __name__ == '__main__':
    main()
