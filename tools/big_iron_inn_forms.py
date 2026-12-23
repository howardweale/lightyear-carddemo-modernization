"""What a random operator types on each stage 2 screen of Big Iron Inn. Used by big_iron_inn_compare.

A form is filled as a whole, so that many bookings, postings and changes get past the checks.
"""
import datetime
import re

from tools import big_iron_inn_judge as judge


def damage(rng, text, length):
    """Return TEXT as an operator might mistype it, never longer than its field."""
    return rng.choice((
        text.lower(), text.upper(), ' ' + text, text + ' ', '_' + text, text.replace(' ', '_'), text[:-1], text[1:],
        text + 'X', '?' + text[1:], '', ' ', '_' * length, '0' * length, '9' * length, '-' + text, text + '.',
        text.lstrip('0'), text[:1] + ' ' + text[1:], text.replace('-', '/'), text[::-1]))[:length]


def more_data(rng, store):
    """Return changes to the starting data that reach what the author's data does not."""
    given = []
    if rng.random() < 0.4:
        # Every room type of the author is in use, so none of them can be deleted.
        given.append({'file': 'RTY', 'before': None, 'after': f'DLX{"Deluxe room":30}12+00150.00'})
    if rng.random() < 0.4:
        # A folio of more than one page, each line with its 8 percent tax.
        stay = rng.choice([row for row in store['RSV'] if row[33] == 'I'])
        first, count = int(stay[75:78]), rng.randint(5, 16)
        for number in range(first, first + count):
            quarters = rng.randint(1, 400)
            line = f'{stay[:7]}{number:03}{store['CTL'][0][:8]}FOOD{"Restaurant":30}'
            for cents in (quarters * 25, quarters * 2):
                line += f'+{cents // 100:07}.{cents % 100:02}'
            given.append({'file': 'FOL', 'before': None, 'after': line})
        given.append({'file': 'RSV', 'before': stay, 'after': f'{stay[:75]}{first + count:03}{stay[78:]}'})
    return given


def business_date(store):
    return datetime.date.fromisoformat(store['CTL'][0][:8])


def pick(rows, start, end):
    return [row[start:end] for row in rows]


def one_of(rng, rows, start, end, other, rare=0.08):
    """Return the key of an existing record, or now and then another one."""
    known = pick(rows, start, end)
    return other if rng.random() < rare or not known else rng.choice(known)


def guest(rng, store):
    return one_of(rng, store['GST'], 0, 6, f'{rng.randint(0, 40):06}')


def booking(rng, store, wanted=''):
    """Return a reservation number, mostly of a reservation whose status is one of WANTED."""
    rows = [row for row in store['RSV'] if not wanted or row[33] in wanted and rng.random() < 0.95]
    return one_of(rng, rows, 0, 7, f'{rng.randint(0, 60):07}')


def room_type(rng, store):
    return one_of(rng, store['RTY'], 0, 3, rng.choice(('DLX', 'KNG', 'XXX', 'ST', 'S1D')))


def stay(rng, store):
    """Return an arrival and a departure date, near each other and near the business date."""
    today = business_date(store)
    arrival = today + datetime.timedelta(rng.choice((0, 0, 1, 2, 3, 5, 8, 15, 30, 44, 60, -1, 365, 366)))
    nights = rng.choice((1, 1, 2, 2, 3, 3, 4, 7, 13, 14, 15, 0, -1))
    return arrival.isoformat(), (arrival + datetime.timedelta(nights)).isoformat()


def odd_date(rng, store):
    today = business_date(store)
    return rng.choice((f'{today.year}-02-29', '2028-02-29', '2027-04-31', '2027-13-01', today.strftime('%Y%m%d'),
                       today.isoformat(), '0000-00-00', 'tomorrow'))


def amount(rng, most=300):
    cents = rng.randint(1, most * 100)
    return rng.choice((f'{cents // 100}.{cents % 100:02}', f'{cents // 100}', f'{cents // 100}.{cents % 10}',
                       f'.{cents % 100:02}', f'{cents // 100}.', f'{cents // 100:05}.{cents % 100:02}'))


def shown(screen, fields, name):
    row, col, length, _ = judge.place(fields, name)
    return screen.text(row, col, length).strip()


def marked(rng, screen, fields, column, key, letters='SSSSSSsXN? '):
    """Mark a line of a list, mostly one that shows something."""
    lines = range(1, fields[column]['last'] - fields[column]['row'] + 2)
    full = [line for line in lines if shown(screen, fields, f'{key}.{line}')]
    chosen = rng.sample(full or list(lines), 2 if len(full) > 1 and rng.random() < 0.08 else 1)
    return {f'{column}.{line}': rng.choice(letters) for line in chosen}


def menu(rng, _screen, _store, _fields):
    return {'MENU-SEL': rng.choice('112222233344555556667777788') if rng.random() < 0.95 else rng.choice('09 _x?')}


def availability(rng, screen, store, fields):
    typed = {}
    if rng.random() < 0.6:
        typed['AV-ARRIVAL'], typed['AV-DEPART'] = stay(rng, store)
    if rng.random() < 0.05:
        typed[rng.choice(('AV-ARRIVAL', 'AV-DEPART'))] = odd_date(rng, store)
    if rng.random() < 0.4:
        typed['AV-GUESTS'] = rng.choice('11223344560_x')
    if rng.random() < 0.35:
        typed.update(marked(rng, screen, fields, 'AV-SEL', 'AV-TYPE'))
    return typed


def reservation(rng, _screen, store, _fields):
    plan, typed = rng.random(), {}
    if plan < 0.4:
        typed = {'RS-ACTION': 'N', 'RS-RESNO': '', 'RS-GUESTNO': guest(rng, store)}
    elif plan < 0.7:
        typed = {'RS-ACTION': rng.choice('CCCXXXI'), 'RS-RESNO': booking(rng, store, 'B')}
        if rng.random() < 0.6:
            return typed
    if typed.get('RS-ACTION') == 'N' or rng.random() < 0.3:
        typed['RS-TYPE'], (typed['RS-ARRIVAL'], typed['RS-DEPART']) = room_type(rng, store), stay(rng, store)
        typed['RS-GUESTS'] = rng.choice('11122234')
    for name, value in {'RS-TYPE': room_type(rng, store), 'RS-GUESTS': rng.choice('1234567890x'),
                        'RS-ARRIVAL': odd_date(rng, store), 'RS-DEPART': stay(rng, store)[1],
                        'RS-DEPOSIT': rng.choice((amount(rng), amount(rng, 60), '0', '1,000.00', '99999999')),
                        'RS-ACTION': rng.choice('ncxiZ ')}.items():
        if rng.random() < 0.06 or name == 'RS-DEPOSIT' and rng.random() < 0.25:
            typed[name] = value
    return typed


def reservations(rng, screen, store, fields):
    typed = {}
    if rng.random() < 0.35:
        typed = {'RL-GUESTNO': guest(rng, store), 'RL-ARRIVAL': ''}
    elif rng.random() < 0.35:
        day = rng.choice(store['RSV'])[16:24]
        typed = {'RL-GUESTNO': '', 'RL-ARRIVAL': f'{day[:4]}-{day[4:6]}-{day[6:]}'}
    elif rng.random() < 0.3:
        typed = {'RL-GUESTNO': '', 'RL-ARRIVAL': ''}
    if rng.random() < 0.3:
        typed['RL-STATUS'] = rng.choice(('B', 'B', 'I', 'O', 'C', 'N', '', '', 'b', 'Z', '_'))
    if rng.random() < 0.3:
        typed.update(marked(rng, screen, fields, 'RL-SEL', 'RL-RESNO'))
    return typed


def check_in(rng, screen, store, _fields):
    typed, today = {}, store['CTL'][0][:8]
    if rng.random() < 0.6:
        due = [row for row in store['RSV'] if row[33] == 'B' and row[16:24] == today]
        typed['CI-RESNO'] = one_of(rng, due, 0, 7, booking(rng, store), 0.2)
    if rng.random() < 0.4:
        free = screen.rows[14].replace('+', ' ').split()
        typed['CI-ROOM'] = rng.choice(free) if free and rng.random() < 0.7 else rng.choice(store['ROM'])[:3]
    return typed


def amount_due(screen):
    """Return the payment the message asks for. It includes nights the balance does not show yet."""
    found = re.search(r'\bdue (?:of )?(-?[\d,]*\.\d\d)', screen.rows[22])
    return found[1].replace(',', '') if found else ''


def folio(rng, screen, store, fields):
    plan, typed = rng.random(), {}
    if rng.random() < 0.45:
        typed['FO-RESNO'] = booking(rng, store, 'I')
    if plan < 0.45:
        typed['FO-PCODE'] = one_of(rng, store['CHG'], 0, 4, rng.choice(('TOLL', 'FOO', '')))
        typed['FO-PAMOUNT'] = amount(rng) if rng.random() < 0.9 else rng.choice(('0', '9999.99', '10000', '1.234'))
        if rng.random() < 0.4:
            typed['FO-PTEXT'] = rng.choice(('Room service', 'pool bar', '  indented', 'A_B', '_', 'x' * 30))
    elif plan < 0.8:
        typed['FO-PAYMETH'] = rng.choice(('CA', 'CC', 'CC', 'CA', 'cc', 'XX', 'C', ''))
        due = amount_due(screen) or shown(screen, fields, 'FO-BALANCE').replace(',', '')
        typed['FO-PAYAMT'] = rng.choice((due, due, due, amount(rng), ''))
    return typed


NAMES = ('Lindgren', "O'Hara", 'de la Cruz', 'van_Dijk', 'Smith-Jones', '9Lives', 'Ng', ' Ashworth', 'Zyta', 'x')
GUEST_FIELDS = {
    'GM-LAST': NAMES, 'GM-FIRST': (*NAMES, ''), 'GM-ADDR1': ('1 Main Street', '12_Hill Rd', '7', ''),
    'GM-ADDR2': ('', 'Flat 2', '_'), 'GM-CITY': ('Harbor City', 'york', ''), 'GM-POSTAL': ('12345', 'AB1 2CD', ''),
    'GM-COUNTRY': ('US', 'us', 'NL', 'U1', 'U', ''), 'GM-PHONE': ('+1 (555) 0100', '555-0101', '12a', ''),
    'GM-EMAIL': ('a@b.example', 'A.B@C.EXAMPLE', 'a@b', 'a b@c.example', '@c.example', 'a@@b.example', ''),
    'GM-LOYALTY': ('N', 'S', 'G', 's', 'X', '')}


def guests(rng, _screen, store, _fields):
    plan, typed = rng.random(), {}
    if plan < 0.3:
        typed = {name: rng.choice(texts[:3]) for name, texts in GUEST_FIELDS.items()}
        typed['GM-ACTION'] = 'A'
    elif plan < 0.75:
        typed = {'GM-ACTION': rng.choice('CCCDDIx'), 'GM-GUESTNO': guest(rng, store)}
    for name, texts in GUEST_FIELDS.items():
        if rng.random() < 0.1:
            typed[name] = rng.choice(texts)
    return typed


def rooms(rng, _screen, store, _fields):
    typed = {}
    if rng.random() < 0.75:
        typed = {'RM-ACTION': rng.choice('AAACCCCDDIx'),
                 'RM-ROOMNO': one_of(rng, store['ROM'], 0, 3, f'{rng.randint(1, 9)}0{rng.randint(5, 9)}', 0.35)}
    for name, value in {'RM-TYPE': room_type(rng, store), 'RM-STATUS': rng.choice('SSSOOso_'),
                        'RM-HKEEP': rng.choice('CCCDDcd_')}.items():
        if rng.random() < (0.9 if typed.get('RM-ACTION') == 'A' else 0.3):
            typed[name] = value
    return typed


def types(rng, _screen, store, _fields):
    typed = {}
    if rng.random() < 0.75:
        typed = {'RT-ACTION': rng.choice('AAACCCCDDIx'),
                 'RT-CODE': one_of(rng, store['RTY'], 0, 3, rng.choice(('DLX', 'KNG', 'AAA', 'ZZZ', 'A1B')), 0.35)}
    for name, value in {'RT-DESC': rng.choice(('Deluxe room', 'king', 'A_B', '')), 'RT-BEDS': rng.choice('12340x'),
                        'RT-MAXOCC': rng.choice('1234567'),
                        'RT-RATE': rng.choice((amount(rng), '1.00', '0.99', '9999.99', '10000'))}.items():
        if rng.random() < (0.9 if typed.get('RT-ACTION') == 'A' else 0.3):
            typed[name] = value
    return typed


def sweep(rng, _screen, _store, _fields):
    return {'HS-SCOPE': rng.choice('AAAa12345906_B?')} if rng.random() < 0.8 else {}


# For each screen, how its form is filled, and its usual keys.
SCREENS = {
    'BI00A': (menu, {'ENTER': 92, 'F3': 3, 'other': 5}),
    'BI01A': (availability, {'ENTER': 58, 'F6': 22, 'F12': 5, 'F3': 9, 'other': 6}),
    'BI02A': (reservation, {'ENTER': 53, 'F10': 28, 'F12': 7, 'F3': 7, 'other': 5}),
    'BI03A': (reservations, {'ENTER': 46, 'F7': 14, 'F8': 22, 'F12': 6, 'F3': 7, 'other': 5}),
    'BI04A': (check_in, {'ENTER': 48, 'F10': 30, 'F12': 6, 'F3': 10, 'other': 6}),
    'BI05A': (folio, {'ENTER': 22, 'F6': 18, 'F7': 6, 'F8': 8, 'F10': 29, 'F12': 5, 'F3': 7, 'other': 5}),
    'BI06A': (guests, {'ENTER': 52, 'F10': 29, 'F12': 6, 'F3': 8, 'other': 5}),
    'BI07A': (rooms, {'ENTER': 48, 'F10': 27, 'F4': 8, 'F12': 5, 'F3': 7, 'other': 5}),
    'BI07B': (types, {'ENTER': 48, 'F10': 27, 'F4': 8, 'F12': 5, 'F3': 7, 'other': 5}),
    'BI08A': (sweep, {'ENTER': 65, 'F3': 25, 'other': 10}),
}


def confirm(rng, screen, _store, _fields):
    """Leave alone what was checked, but pay before a check-out."""
    due = amount_due(screen)
    return {'FO-PAYMETH': rng.choice(('CA', 'CC')), 'FO-PAYAMT': due} if due else {}


def fill(rng, screen, store, fields):
    """Return what to type, by field name, and the usual keys of the screen."""
    form, keys = SCREENS.get(screen.text(1, 2, 5), (lambda *_: {}, {'ENTER': 1, 'other': 1}))
    if re.search('press F10|balance due of', screen.rows[22], re.IGNORECASE) and rng.random() < 0.7:
        form, keys = confirm, {'F10': 88, 'F12': 7, 'ENTER': 5}
    typed = form(rng, screen, store, fields)
    for name, text in typed.items():
        length = judge.place(fields, name)[2]
        typed[name] = damage(rng, text, length) if rng.random() < 0.04 else text[:length]
    return typed, keys
