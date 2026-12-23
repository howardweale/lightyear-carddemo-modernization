"""Which batch jobs a random walk runs, with what parameters and seed files. Used by big_iron_inn_compare."""
import datetime

from tools import big_iron_inn_judge as judge

NAMES = {'BJ02': 45, 'BJ03': 20, 'BJ04': 15, 'BJ05': 12, 'BJ01': 8}


def plain(day):
    # Not strftime, which leaves out the zeros of a small year on Linux.
    return day.isoformat().replace('-', '')


def near(rng, store, first=-2, last=20):
    control = store['CTL'] or judge.make_seed([])['CTL']
    day = datetime.date.fromisoformat(control[0][:8]) + datetime.timedelta(rng.randint(first, last))
    return plain(day)


def parameters(rng, name, store):
    """Return the text of a parameter that is mostly good, or None for a job without one."""
    items = []
    if name == 'BJ01' and rng.random() < 0.4:
        items.append('BUSDATE=' + near(rng, store, -5, 40))
    if name == 'BJ02':
        if rng.random() < 0.6:
            items.append(f'COMMIT={rng.choice((1, 2, 3, 4, 7, 100, "002"))}')
        if rng.random() < 0.5:
            items.append(f'STOPAFTER={rng.choice((1, 1, 2, 3, 5, 999))}')
    if name == 'BJ03':
        first = near(rng, store)
        if rng.random() < 0.7:
            items.append('FROM=' + first)
        if rng.random() < 0.7:
            last = datetime.date.fromisoformat(first) + datetime.timedelta(rng.randint(-1, 8))
            items.append('TO=' + plain(last))
    if name == 'BJ04' and rng.random() < 0.5:
        gone = [row[:7] for row in store['RSV'] if row[33] == 'O'] or ['0000001']
        number = rng.choice(gone) if rng.random() < 0.8 else f'{rng.randint(0, 60)}'
        items.append('REPRINT=' + rng.choice((number, number.lstrip('0') or '0')))
    rng.shuffle(items)
    text = ','.join(items)
    if rng.random() < 0.15:
        text = rng.choice((
            f"'{text}'", f"'{text}", text + ',', ',' + text, text.replace('=', ' ='), text.replace('=', '= '),
            text.replace(',', ', '), text.lower(), text[:-1], text + 'X', text + '=1', text.replace('=', ''),
            f'{text},{text}', ' ', 'X', "''", text.replace('=', '=0'), text.replace('=', '=-'), ' ' + text))
    return text[:80] or None


def damaged_seeds(rng):
    """Return changes that make the seed files good, slightly different, or bad in one to three places."""
    seeds, given = judge.changed_seed([]), []
    for _ in range(rng.choice((0, 0, 0, 1, 1, 2, 3))):
        code = rng.choice(judge.FILES)
        rows = seeds[code]
        row, plan = rng.choice(rows), rng.random()
        spot = rng.randrange(len(row))
        after = row[:spot] + rng.choice('0123456789 -+.AXZ}') + row[spot + 1:]
        if plan < 0.15:
            given.append({'file': code, 'before': None, 'after': rng.choice((row, rows[-1], after))})
        elif row in rows and not any(change['before'] == row for change in given):
            given.append({'file': code, 'before': row, 'after': None if plan < 0.25 else after})
    return given


def choose(rng, store):
    """Return a job, its parameter and the changes to its seed files. Before the first load only BJ01 can run."""
    loaded = all(store.values())
    name = rng.choices(list(NAMES), list(NAMES.values()))[0] if loaded else 'BJ01'
    return name, parameters(rng, name, store), damaged_seeds(rng) if name == 'BJ01' else []
