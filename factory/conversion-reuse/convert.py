"""Translate a read-only slice of COBOL/CICS into a standalone Port.App."""
from __future__ import annotations

import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path


class Gap(Exception):
    pass


class Trace:
    def __init__(self):
        self.mappings = []
        self.gaps = {}

    def add(self, path, rule, construct):
        self.mappings.append(dict(source=path, rule=rule, construct=construct))

    def gap(self, message):
        self.gaps[str(message)[:350]] = None


def quote(s):
    # Octal escapes, including for binary initial data. Avoid Java's preprocessing
    # of Unicode escapes for control characters.
    return '"' + ''.join(c if ' ' <= c <= '~' and c not in '"\\' else
                         '\\%03o' % ord(c) if ord(c) <= 255 else '?'
                         for c in s) + '"'


def unquote(s):
    if s.startswith(('X"', "X'")):
        return bytes.fromhex(s[2:-1]).decode('latin1')
    if s.startswith(("'", '"')):
        return s[1:-1].replace(s[0]*2, s[0])
    return s


LITERAL = r"""(?:[xX])?(?:'(?:[^']|'')*'|"(?:[^"]|"")*")"""
LEX = re.compile(LITERAL + r'|\d+\.\d+|[A-Za-z0-9_$#@][A-Za-z0-9_$#@-]*|<>|>=|<=|\*\*|[^\s,;]')


def tokens(s):
    return [x if x.startswith(("'", '"')) else x.upper() for x in LEX.findall(s)]


def statements(text):
    """Reconstruct logical source lines before recognizing COPY and periods."""
    lines = text.expandtabs(8).splitlines()
    indicator = re.compile(r'^(?: {6}|[0-9]{6})[ */D-]')
    fixed = sum(bool(indicator.match(x)) for x in lines if x.strip())
    fixed = fixed > sum(bool(x.strip()) for x in lines) / 2
    if re.search(r'>>\s*SOURCE.*\bFREE\b', text, re.I):
        fixed = False
    out = []
    for line in lines:
        cont = False
        if fixed and indicator.match(line):
            if line[6] in '*/Dd':
                continue
            cont = line[6] == '-'
            line = line[7:72]
        if line.lstrip().startswith(('*', '>>')):
            continue
        line = re.sub(LITERAL + r'|\*>.*', lambda m: '' if m[0].startswith('*>') else m[0], line).strip()
        if not line:
            continue
        if cont and out:
            out[-1] += line[1:] if line[0] in "\"'" else line
        else:
            out.append(line)
    return '\n'.join(out)


@dataclass
class Field:
    name: str
    row: int
    col: int
    size: int
    edit: bool
    ic: bool
    initial: str


@dataclass
class Screen:
    name: str
    path: str
    fields: list = field(default_factory=list)
    labels: list = field(default_factory=list)
    action: str = ''
    code: str = ''
    key: str = ''


def maps(path, text, trace):
    # Split on macro headers, not commas inside ATTRB, POS or quoted labels.
    lines = []
    for line in text.splitlines():
        if line.strip().startswith('*'):
            continue
        if len(line) > 71 and (line[:71].rstrip().endswith(',') or
                              line[71] in '+*X' and line[70].isspace()):
            line = line[:71]
        elif re.search(r',\s+[\w*+]\s*$', line):
            line = re.sub(r',\s+[\w*+]\s*$', ',', line)
        lines.append(line.rstrip())
    source = '\n'.join(lines)
    heads = list(re.finditer(r'(?im)^[ \t]*(?:([\w#$@-]+)[ \t]+)?(DFHM(?:DF|DI|SD))\b', source))
    current = None
    result = []
    for i, h in enumerate(heads):
        name, op = (h[1] or '').upper(), h[2].upper()
        if op == 'DFHMSD':
            current = None
        if op == 'DFHMDI' and name:
            current = Screen(name, path)
            result.append(current)
        if op != 'DFHMDF' or not current:
            continue
        body = source[h.end():heads[i+1].start() if i+1 < len(heads) else None]
        args = {k.upper(): v for k, v in re.findall(
            r'(\w+)\s*=\s*(' + LITERAL + r'|\([^)]*\)|[^,\s]+)', body)}
        try:
            initial = unquote(args.get('INITIAL', args.get('XINIT', '')))
            if 'XINIT' in args and 'INITIAL' not in args:
                initial = bytes.fromhex(initial).decode('latin1')
            if not name:
                current.labels.append(initial)
                continue
            row, col = map(int, re.findall(r'\d+', args['POS']))
            size = int(args['LENGTH']) if 'LENGTH' in args else len(initial)
            attrs = set(re.findall(r'\w+', args.get('ATTRB', 'ASKIP').upper()))
            if not (1 <= row <= 24 and 1 <= col <= 80 and 0 < size <= 81-col
                    and re.fullmatch('[A-Z0-9_]{1,32}', name)):
                raise ValueError()
            current.fields.append(Field(name, row, col, size, 'UNPROT' in attrs or
                                        ('NUM' in attrs and not attrs & {'ASKIP','PROT'}),
                                        'IC' in attrs, initial[:size]))
        except (KeyError, ValueError):
            trace.gap(f'{path} cannot resolve position, length or initial value for {name}')
    for m in result:
        if m.fields:
            trace.add(path, 'DFHMDI and named DFHMDF operands POS, LENGTH, ATTRB, INITIAL and IC',
                      f'{m.name} descriptor with {len(m.fields)} Port.Field definitions and symbolic I/O slots')
    return [m for m in result if m.fields]


FIG = {'SPACE':' ', 'SPACES':' ', 'ZERO':'0', 'ZEROS':'0', 'ZEROES':'0',
       'LOW-VALUE':'\0', 'LOW-VALUES':'\0', 'HIGH-VALUE':'\xff', 'HIGH-VALUES':'\xff',
       'QUOTE':'"', 'QUOTES':'"'}


@dataclass
class Item:
    level: int
    name: str
    path: str
    kind: str = 'G'
    size: int = 0
    digits: int = 0
    scale: int = 0
    count: int = 1
    redefine: str = ''
    value: str = ''
    mask: str = ''
    index: str = ''
    children: list = field(default_factory=list)
    off: int = 0
    stride: int = 0
    times: int = 1

    def layout(self, off, stride=0, times=1):
        self.off = off
        p = off
        starts = {}
        for child in self.children:
            start = starts.get(child.redefine, p)
            starts[child.name] = start
            child.layout(start)
            p = max(p, start + child.size * child.count)
        if self.children:
            self.size = p - off
        if self.size * self.count > 2000000:
            raise Gap('Oversize COBOL storage area ' + self.name)

    def walk(self, stride=0, times=1):
        if self.count > 1:
            stride, times = self.size, self.count
        self.stride, self.times = stride, times
        yield self
        for child in self.children:
            yield from child.walk(stride, times)


def picture(it, pic, body):
    pic = re.sub(r'(.)\((\d+)\)', lambda m: m[1] * min(int(m[2]), 65536), pic)
    if re.fullmatch('[AX9]+', pic) and set(pic) & {'A', 'X'}:
        it.kind, it.size = 'X', len(pic)
        return
    digits = pic.count('9')
    scale = len(pic.split('V')[-1]) if 'V' in pic else 0
    it.digits, it.scale = digits, scale
    if re.fullmatch('S?9*(?:V9+)?', pic) and digits:
        it.kind, it.size = ('S' if 'S' in pic else 'D'), digits
        if re.search(r'\b(?:COMP(?:UTATIONAL)?-3|PACKED-DECIMAL)\b', body):
            it.kind, it.size = 'P', (digits + 2)//2
        elif re.search(r'\b(?:COMP(?:UTATIONAL)?(?:-[45])?|BINARY)\b', body):
            it.kind, it.size = 'B', 2 if digits <= 4 else 4 if digits <= 9 else 8
    elif re.fullmatch(r'[Z9,.$*+\-]+', pic):
        it.kind, it.size, it.mask = 'E', len(pic), pic
        it.scale = len(pic.partition('.')[2])
    else:
        raise Gap('unrecognized PIC ' + pic[:50])


def valclause(body):
    m = re.search(r'\bVALUES?\s+(?:(?:IS|ARE)\s+)?(.*)', body, re.S | re.I)
    if not m:
        return []
    return tokens(m[1])


def initial(it, use_value):
    v = it.value if use_value else ''
    value = FIG.get(v, unquote(v)) if v else ''
    n = it.size
    if v in FIG and (it.kind in 'GX' or FIG[v] != '0'):
        return value*n
    if it.kind in 'GX':
        return value[:n].ljust(n)
    if it.kind == 'E':
        return value[:n].ljust(n)
    parts = value.lstrip('+-').partition('.')
    digits = (parts[0] + parts[2][:it.scale].ljust(it.scale, '0')).zfill(it.digits)[-it.digits:]
    if not digits.isdigit():
        raise Gap('nonnumeric initializer for ' + it.name)
    neg = value.startswith('-')
    if it.kind == 'B':
        return (int(digits)*(-1 if neg else 1)).to_bytes(n,'big',signed=True).decode('latin1')
    if it.kind == 'P':
        return bytes.fromhex((digits + ('D' if neg else 'C')).zfill(n*2)).decode('latin1')
    return digits


def populate(buf, it, base=0, values=True):
    if it.redefine:
        return
    for i in range(it.count):
        here = base + i*it.size
        if it.children and not (values and it.value):
            for child in it.children:
                populate(buf, child, here, values)
        else:
            buf[here+it.off:here+it.off+it.size] = initial(it, values)


def split_data(text):
    # A decimal point in a picture or quoted value is not a sentence end.
    start = 0
    for m in re.finditer(LITERAL + r'|\.(?=\s|$)', text):
        if m[0] == '.':
            yield ' '.join(text[start:m.start()].strip().splitlines())
            start = m.end()
    if text[start:].strip():
        yield text[start:].strip()


def expand(text, path, books, stack=()):
    text = re.sub(r"""(?is)\bEXEC\s+SQL\s+INCLUDE\s+['"]?([\w-]+)['"]?\s+END-EXEC\s*\.?""",
                  r'COPY \1. ', text)
    for s in split_data(text):
        copy = re.match(r"""(?i)COPY\s+['"]?([\w-]+)""", s)
        if copy:
            name = copy[1].upper()
            if name in books and name not in stack:
                p, data = books[name]
                for old, new in re.findall(r'==(.+?)==\s+BY\s+==(.+?)==', s, re.I):
                    data = data.replace(old, new)
                yield from expand(data, p, books, stack+(name,))
        elif s:
            yield path, s


def procedure_copies(text, books, trace, stack=()):
    def include(match):
        key = match[1].upper()
        if key in stack or key not in books:
            trace.gap('Unresolved or recursive procedure COPY '+key)
            return match[0]
        path, data = books[key]
        trace.add(path, 'Procedure COPY '+key, 'Statements spliced into the including COBOL procedure')
        return procedure_copies(data, books, trace, stack+(key,))
    return re.sub(r"""(?im)^COPY\s+['"]?([\w-]+)['"]?\s*\.(?=\s|$)""",include,text)


class Unit:
    def __init__(self, path, text, books, trace, number):
        self.path, self.trace, self.prefix = path, trace, 'u'+str(number)+'_'
        program = re.search(r"""(?i)PROGRAM-ID\s*\.\s*['"]?([\w-]+)""", text)
        self.name = program[1].upper() if program else Path(path).stem.upper()
        div = re.search(r'(?is)\bPROCEDURE\s+DIVISION\b([^.]*)\.', text)
        if not div:
            raise Gap('missing PROCEDURE DIVISION')
        self.params = [s for s in tokens(div[1]) if s not in ('USING','BY','REFERENCE','VALUE')]
        self.body = procedure_copies(text[div.end():].strip(),books,trace)
        self.root = Item(0,'',path)
        self.conds = {}
        self.items = {}
        self.paras = {}
        self.active = []
        self.declare(expand(text[:div.start()], path, books))
        self.paragraphs()

    def declare(self, lines):
        stack = [self.root]
        indexes = []
        for path, s in lines:
            m = re.match(r'^(\d{1,2})\s+([\w#$@-]+)(.*)', s, re.S)
            if not m:
                continue
            level, name, b = int(m[1]), m[2].upper(), m[3].strip()
            if level == 77:
                level = 1
            vals = valclause(b)
            if level == 88:
                if vals:
                    self.conds[name] = (stack[-1].name, vals)
                continue
            if level in (66,78):
                self.trace.gap(f'{path} level {level} {name}')
                continue
            while len(stack)>1 and stack[-1].level >= level:
                stack.pop()
            it = Item(level, name, path)
            up = b.upper()
            pic = re.search(r'\bPIC(?:TURE)?\s+(?:IS\s+)?(\S+)', up)
            if pic:
                try:
                    picture(it, pic[1].rstrip(','), up)
                except Gap as e:
                    self.trace.gap(f'{path} {name} {e}')
            rd = re.search(r'\bREDEFINES\s+([\w-]+)', up)
            if rd:
                it.redefine = rd[1]
            occ = re.search(r'\bOCCURS\s+(\d+)', up)
            if occ:
                it.count = int(occ[1])
                ix = re.search(r'\bINDEXED\s+BY\s+([\w-]+)', up)
                if ix:
                    it.index = ix[1]
                    indexes.append(Item(1,it.index,path,'B',4,9))
                if 'DEPENDING' in up:
                    self.trace.gap(path + ' variable OCCURS ' + name)
            if vals:
                it.value = ''.join(vals[:2]) if vals[0] in ('-', '+') else vals[0]
            stack[-1].children.append(it)
            stack.append(it)
        self.root.children.extend(indexes)
        for name, kind, size in [('EIBCALEN','B',2), ('EIBAID','X',1), ('EIBRESP','B',4),
                                 ('EIBRESP2','B',4), ('SQLCODE','B',4), ('RETURN-CODE','B',4)]:
            if not any(t.name == name for t in self.root.walk()):
                self.root.children.append(Item(1,name,self.path,kind,size,8))

    def screen(self, m):
        # Synthetic symbolic group. Input, output, attribute and length
        # references share the same cells for either map direction.
        g = Item(1, m.name+'O', m.path, value='LOW-VALUES')
        for f in m.fields:
            for suffix,k,n in [('L','B',2),('A','X',1),('C','X',1),('H','X',1),('O','X',f.size)]:
                g.children.append(Item(5,f.name+suffix,m.path,k,n,4 if k=='B' else 0))
        self.root.children.append(g)
        self.active.append(m)

    def layout(self, offset):
        self.root.layout(offset)
        by_path = {}
        for it in self.root.walk():
            if it.name and it.name != 'FILLER' and it.size:
                self.items[it.name] = it
                by_path[it.path] = by_path.get(it.path,0)+1
        for m in self.active:
            self.items[m.name+'I'] = self.items[m.name+'O']
            for f in m.fields:
                self.items[f.name+'I'] = self.items[f.name+'O']
                self.items[f.name+'F'] = self.items[f.name+'A']
        for path, n in by_path.items():
            if path not in [m.path for m in self.active]:
                self.trace.add(path, 'Level nesting, PIC, USAGE, VALUE, REDEFINES and OCCURS',
                               f'{n} named memory views in {self.name}, including offsets and typed widths')
        return offset + self.root.size

    def paragraphs(self):
        # A standalone word followed by a period in area A starts a paragraph.
        # Exclude simple statements and scope terminators.
        header = re.compile(r'(?im)^([\w-]+)(?:[ \t]+SECTION)?[ \t]*\.(?=\s|$)')
        prev, start = '', 0
        data_names = {x.name for x in self.root.walk()}
        for h in header.finditer(self.body):
            name = h[1].upper()
            if name in ENDS or name in VERBS | {'TRUE','FALSE','OTHER','THEN','ELSE'}:
                continue
            if name in self.conds or name in data_names:
                continue
            before = self.body[start:h.start()].strip()
            if before and not before.endswith('.'):
                continue
            if prev or before:
                self.paras[prev] = tokens(before)
            prev, start = name, h.end()
        if prev or self.body[start:].strip():
            self.paras[prev] = tokens(self.body[start:])
        self.methods = {name:self.prefix+'p'+str(i)+'_'+re.sub('[^A-Z0-9]','_',name)[:60]
                        for i,name in enumerate(self.paras)}

    def ref(self, name):
        if name not in self.items:
            raise Gap('unresolved field '+name)
        return 'r('+quote(self.prefix+self.items[name].name)+')'

    def method(self, name):
        if name not in self.methods:
            raise Gap('unknown paragraph '+name)
        return self.methods[name]+'();'

    def browse_key(self, dest, key):
        """Find the alternate-key view in the returned record when both
        descriptions agree on name suffix and elementary layout."""
        record, target = self.items.get(dest), self.items.get(key)
        if not record or not target or '-' not in key:
            return None

        def leaves(it):
            if not it.children:
                yield it.kind, it.size, it.scale, it.count
            for child in it.children:
                if not child.redefine:
                    yield from leaves(child)

        suffix = key[key.index('-'):]
        expected = list(leaves(target))
        views = [v for v in self.items.values() if v.name.endswith(suffix) and
                 v.size == target.size and record.off <= v.off and
                 v.off+v.size <= record.off+record.size and list(leaves(v)) == expected]
        if len(views)==1:
            return views[0]
        return None


VERBS = set('''MOVE SET INITIALIZE IF EVALUATE PERFORM CALL EXEC GOBACK EXIT STOP
             INSPECT STRING UNSTRING ADD SUBTRACT COMPUTE MULTIPLY DIVIDE SEARCH
             CONTINUE GO DISPLAY ACCEPT READ WRITE OPEN CLOSE CANCEL NEXT
             RETURN START DELETE REWRITE SORT RELEASE MERGE ALTER INVOKE'''.split())
ENDS = {'END-'+x for x in VERBS}
BOUND = VERBS | ENDS | {'', '.', 'WHEN', 'ELSE', 'AT', 'ON', 'NOT', 'WITH', 'UNTIL'}
AIDS = {'DFHENTER':'\x7d','DFHCLEAR':'\x6d','DFHPA1':'\x6c','DFHPA2':'\x6e','DFHPA3':'\x6b'}
AIDS.update({'DFHPF'+str(i+1):chr(c) for i,c in enumerate(
    list(range(241,250))+[122,123,124]+list(range(193,202))+[74,75,76])})
RESP = {'NORMAL':0, 'ERROR':1,'NOTFND':13,'DUPREC':14,'ENDFILE':20,'INVREQ':16,
        'NOTOPEN':19,'NOTAUTH':70,'DISABLED':84,'MAPFAIL':36,'LENGERR':22,
        'QIDERR':44,'ITEMERR':26,'PGMIDERR':27,'NOSPACE':18}

# Standard symbolic BMS attributes. Only the protection bit is visible
# through Port. Explicit declarations in a supplied COPY take precedence.
ATTRIBUTES = {'DFHBMUNP':' ', 'DFHBMUNF':'A', 'DFHBMNUM':'&', 'DFHBMPRO':'-',
              'DFHBMPRF':'/', 'DFHBMASK':'0', 'DFHBMASF':'1', 'DFHBMFSE':'A',
              'DFHBMBRY':'H', 'DFHBMDAR':'<'}


def literal(x):
    if x in FIG:
        return 'fig('+quote(FIG[x])+')'
    if x in AIDS:
        return 't('+quote(AIDS[x])+')'
    if x in ATTRIBUTES:
        return 't('+quote(ATTRIBUTES[x])+')'
    if re.fullmatch(LITERAL,x):
        return 't('+quote(unquote(x))+')'
    if re.fullmatch(r'[+-]?\d+(?:\.\d+)?',x):
        return 'num('+quote(x)+')'
    raise Gap('expected literal, got '+x)


def options(ts):
    out = {}
    i = 0
    while i < len(ts):
        key = ts[i]
        i += 1
        args = []
        if i < len(ts) and ts[i]=='(':
            i += 1
            depth = 1
            while i < len(ts):
                x = ts[i]
                depth += (x=='(') - (x==')')
                i += 1
                if not depth:
                    break
                args.append(x)
        out[key] = args
    return out


class Parser:
    def __init__(self, unit, programs, ts, para=''):
        self.u, self.programs, self.ts, self.p = unit, programs, ts, 0
        self.where = unit.path+' '+(para or 'entry')
        self.serial = 0
        self.last = None

    def peek(self, i=0):
        return self.ts[self.p+i] if self.p+i < len(self.ts) else ''

    def pop(self):
        x = self.peek()
        if not x:
            raise Gap('unexpected end of statement')
        self.p += 1
        return x

    def eat(self, *words):
        if self.peek() in words:
            return self.pop()
        return ''

    def need(self, x):
        if not self.eat(x):
            raise Gap('expected '+x+' before '+self.peek())

    def unique(self):
        self.serial += 1
        return 'tmp'+str(self.serial)

    def ref(self, name=None):
        r = self.u.ref(name or self.pop())
        while self.eat('OF','IN'):
            self.pop()
        while self.eat('('):
            ix = self.expr()
            if self.eat(':'):
                size = '-1' if self.peek()==')' else 'i('+self.expr()+')'
                r += '.cut(i('+ix+'),'+size+')'
            else:
                r += '.at(i('+ix+'))'
            self.need(')')
        return r

    def atom(self):
        x = self.pop()
        if x in ('+', '-'):
            y = self.atom()
            return y if x=='+' else 'calc(num("0"),"-",'+y+')'
        if x == '(':
            y = self.expr()
            self.need(')')
            return y
        if x == 'LENGTH':
            self.eat('OF')
            return 'n('+self.ref()+'.size)'
        if x == 'DFHRESP':
            self.need('(')
            code = self.pop()
            self.need(')')
            if code not in RESP:
                raise Gap('unknown response '+code)
            return 'n('+str(RESP[code])+')'
        if x == 'FUNCTION':
            fn = self.pop()
            if fn not in ('TRIM','REVERSE','UPPER-CASE','LOWER-CASE','LENGTH','NUMVAL',
                          'NUMVAL-C','TEST-DATE-YYYYMMDD','INTEGER','ABS','MOD','MAX','MIN',
                          'CONCATENATE','INTEGER-OF-DATE','DATE-OF-INTEGER'):
                raise Gap('FUNCTION '+fn)
            self.need('(')
            args = [self.expr()]
            while not self.eat(')'):
                if self.peek() in ('LEADING','TRAILING'):
                    fn += '-'+self.pop()
                else:
                    args.append(self.expr())
            return 'fn('+quote(fn)+','+','.join(args)+')'
        if x in self.u.items:
            return 'v('+self.ref(x)+')'
        return literal(x)

    def expr(self, prec=0):
        x = self.atom()
        while (power := {'+':1,'-':1,'*':2,'/':2,'**':3}.get(self.peek(),0)) > prec:
            op = self.pop()
            y = self.expr(power)
            x = 'calc('+x+','+quote(op)+','+y+')'
        return x

    def named(self, name, setting=False):
        parent, vals = self.u.conds[name]
        r = self.ref(parent)
        if setting:
            return 'put('+literal(vals[0])+','+r+');'
        pieces = []
        ix = 0
        while ix < len(vals):
            a = literal(vals[ix])
            ix += 1
            if ix < len(vals) and vals[ix] in ('THRU','THROUGH'):
                b = literal(vals[ix+1])
                ix += 2
                pieces.append('(cmp(v('+r+'),'+a+')>=0 && cmp(v('+r+'),'+b+')<=0)')
            else:
                pieces.append('eq(v('+r+'),'+a+')')
        return '('+' || '.join(pieces)+')'

    def relation(self):
        op = self.eat('=', '<>', '>', '<', '>=', '<=', 'EQUAL', 'GREATER','LESS')
        if op in ('EQUAL','GREATER','LESS'):
            self.eat('THAN')
            op = {'EQUAL':'=', 'GREATER':'>', 'LESS':'<'}[op]
            if self.peek()=='OR' and self.peek(1)=='EQUAL':
                self.p += 2
                op += '='
            self.eat('TO')
        return op

    def test(self):
        if self.eat('NOT'):
            return '!('+self.test()+')'
        if self.eat('('):
            val = self.condition()
            self.need(')')
            return '('+val+')'
        if self.peek() in self.u.conds:
            return self.named(self.pop())
        if self.peek() in ('TRUE','FALSE'):
            return 'truth('+self.pop().lower()+')'
        op = self.relation()
        if op and self.last:
            a = self.last[0]
            neg = False
        else:
            a = self.expr()
            self.eat('IS')
            neg = self.eat('NOT')
            op = self.relation()
        cls = self.eat('NUMERIC','ALPHABETIC','ALPHABETIC-UPPER','ALPHABETIC-LOWER','POSITIVE','NEGATIVE')
        if cls:
            test = 'check('+a+','+quote(cls)+')'
        else:
            if op:
                b = self.expr()
            elif self.last:
                b, (a, op) = a, self.last
            else:
                raise Gap('incomplete comparison before '+self.peek())
            self.last = (a,op)
            test = 'cmp('+a+','+b+')'+{'=':'==','<>':'!='}.get(op,op)+'0'
        return '!('+test+')' if neg else '('+test+')'

    def condition(self, reset=True):
        if reset:
            self.last = None
        out = self.test()
        while self.peek() in ('AND','OR'):
            out += (' && ' if self.pop()=='AND' else ' || ') + self.test()
        return out

    def block(self, *ends):
        code = []
        while self.peek() not in ('','.')+ends:
            start = self.p
            try:
                code.append(self.statement())
            except (Gap, ValueError, KeyError, IndexError) as error:
                # Keep sibling branches usable. Recover at the original
                # scope depth, ignoring WHEN / ELSE in nested statements.
                code.append(self.problem(error))
                self.p = start
                stack = []
                while self.peek() not in ('','.'):
                    if not stack and self.peek() in ends:
                        break
                    x = self.pop()
                    if x in ('IF','EVALUATE','SEARCH','EXEC'):
                        stack.append('END-'+x)
                    elif x=='PERFORM' and self.peek() in ('UNTIL','VARYING','WITH'):
                        stack.append('END-PERFORM')
                    elif stack and x==stack[-1]:
                        stack.pop()
                break
            if self.p <= start:
                raise Gap('no progress')
        return '\n'.join(code)

    def compile(self):
        code = []
        try:
            while self.peek():
                if not self.eat('.'):
                    code.append(self.statement())
        except (Gap, ValueError, IndexError, KeyError, RecursionError) as e:
            code.append(self.problem(e))
        return '\n'.join(code)

    def problem(self,error):
        return self.unsupported(str(error)+' near '+' '.join(self.ts[max(0,self.p-3):self.p+4]))

    def unsupported(self, msg):
        msg = self.where+' '+msg
        self.u.trace.gap(msg)
        return 'gap('+quote(msg[:200])+');'

    def targets(self):
        dest = [self.ref()]
        while self.peek() and self.peek() in self.u.items and self.peek() not in BOUND:
            dest.append(self.ref())
        return ','.join(dest)

    def statement(self):
        op = self.pop()
        if op == 'MOVE':
            a = self.expr()
            self.need('TO')
            return 'put('+a+','+self.targets()+');'
        if op == 'INITIALIZE':
            return 'init('+self.targets()+');'
        if op == 'SET':
            if self.peek() in self.u.conds:
                code = []
                while self.peek() in self.u.conds:
                    code.append(self.named(self.pop(),True))
                self.need('TO')
                self.need('TRUE')
                return '\n'.join(code)
            dest = self.ref()
            sign = self.eat('UP','DOWN')
            self.need('BY' if sign else 'TO')
            val = self.expr()
            if sign:
                val = 'calc(v('+dest+'),'+quote('+' if sign=='UP' else '-')+','+val+')'
            return 'put('+val+','+dest+');'
        if op == 'IF':
            test = self.condition()
            self.eat('THEN')
            body = self.block('ELSE','END-IF')
            code = 'if ('+test+') {\n'+body+'\n}'
            if self.eat('ELSE'):
                code += ' else {\n'+self.block('END-IF')+'\n}'
            self.eat('END-IF')
            return code
        if op == 'EVALUATE':
            return self.evaluate()
        if op == 'EXEC':
            dialect = self.pop()
            end = self.ts.index('END-EXEC',self.p)
            ts = self.ts[self.p:end]
            self.p = end+1
            try:
                if dialect == 'CICS':
                    return self.cics(ts)
                if dialect == 'SQL':
                    return self.sql(ts)
                raise Gap(dialect)
            except (Gap,KeyError,IndexError,ValueError) as e:
                return self.unsupported('EXEC '+dialect+' '+str(e))
        if op == 'PERFORM':
            return self.perform()
        if op == 'CALL':
            name = unquote(self.pop()).upper()
            args = []
            if self.eat('USING'):
                while self.peek() not in BOUND and self.peek()!='RETURNING':
                    self.eat('BY')
                    self.eat('REFERENCE')
                    args.append(self.ref())
            self.eat('END-CALL')
            if name not in self.programs or len(self.programs[name].params)!=len(args):
                return self.unsupported('CALL '+name+' or argument list')
            self.u.trace.add(self.u.path,'Resolve literal CALL against PROGRAM-ID and USING '+name,
                             self.programs[name].prefix+'run with linkage copy-in and copy-out')
            return self.programs[name].prefix+'run('+','.join(args)+');'
        if op in ('GOBACK','STOP'):
            self.eat('RUN')
            return 'leave();'
        if op == 'EXIT':
            if self.eat('PROGRAM'):
                return 'leave();'
            if self.eat('PARAGRAPH'):
                return 'if (truth(true)) return;'
            return ''
        if op == 'CONTINUE':
            return ''
        if op == 'GO':
            self.eat('TO')
            name = self.pop()
            return 'jump('+str(list(self.u.paras).index(name))+');'
        if op == 'COMPUTE':
            dest = self.ref()
            rounded = self.eat('ROUNDED')
            self.need('=')
            val = self.expr()
            self.eat('END-COMPUTE')
            if rounded:
                val = 'rounded('+val+','+dest+')'
            return 'put('+val+','+dest+');'
        if op in ('SUBTRACT','ADD','MULTIPLY','DIVIDE'):
            sign, keyword = {'SUBTRACT':('-','FROM'),'ADD':('+','TO'),
                             'MULTIPLY':('*','BY'),'DIVIDE':('/','INTO')}[op]
            val = self.expr()
            self.need(keyword)
            dest = self.ref()
            target = self.ref() if self.eat('GIVING') else dest
            self.eat('END-'+op)
            return 'put(calc(v('+dest+'),'+quote(sign)+','+val+'),'+target+');'
        if op == 'INSPECT':
            return self.inspect()
        if op in ('STRING','UNSTRING'):
            return self.strings(op)
        if op == 'SEARCH':
            self.eat('ALL')
            it = self.u.items[self.pop()]
            idx = self.u.ref(it.index)
            miss = self.block('WHEN') if self.eat('AT') and self.eat('END') else ''
            self.need('WHEN')
            condition = self.condition()
            hit = self.block('END-SEARCH')
            self.eat('END-SEARCH')
            loop = self.unique()
            return (f'int {loop}=1;\nfor (;{loop}<={it.count};{loop}++) {{\n'
                    f'put(n({loop}),{idx});\nif ({condition}) {{\n{hit}\nbreak;\n}}\n}}\n'
                    f'if ({loop}>{it.count}) {{\n{miss}\n}}')
        raise Gap('unsupported statement '+op)

    def evaluate(self):
        subjects = []
        while True:
            if self.peek() in ('TRUE','FALSE'):
                subjects.append(self.pop())
            else:
                subjects.append(self.expr())
            if not self.eat('ALSO'):
                break
        code = []
        while self.eat('WHEN'):
            tests = []
            while True:
                if self.eat('OTHER'):
                    tests.append('truth(true)')
                else:
                    clauses = []
                    for i, subject in enumerate(subjects):
                        if i:
                            self.need('ALSO')
                        if self.eat('ANY'):
                            clauses.append('truth(true)')
                        elif subject in ('TRUE','FALSE'):
                            clauses.append(('!' if subject=='FALSE' else '')+'('+self.condition()+')')
                        else:
                            neg = self.eat('NOT')
                            a = self.expr()
                            if self.eat('THRU','THROUGH'):
                                test = '(cmp('+subject+','+a+')>=0 && cmp('+subject+','+self.expr()+')<=0)'
                            else:
                                test = 'eq('+subject+','+a+')'
                            clauses.append(('!' if neg else '')+test)
                    tests.append('('+' && '.join(clauses)+')')
                if not self.eat('WHEN'):
                    break
            body = self.block('WHEN','END-EVALUATE')
            code.append('if ('+' || '.join(tests)+') {\n'+body+'\n}')
        self.eat('END-EVALUATE')
        return ' else '.join(code)

    def perform(self):
        body = None
        if self.peek() in self.u.paras:
            start = self.pop()
            body = self.u.method(start)
            if self.eat('THRU','THROUGH'):
                end = self.pop()
                names = list(self.u.paras)
                body = '\n'.join(self.u.method(s) for s in names[names.index(start):names.index(end)+1])
        if self.peek(1)=='TIMES':
            n = self.atom()
            self.need('TIMES')
            counter = self.unique()
            if body is None:
                body = self.block('END-PERFORM')
                self.eat('END-PERFORM')
            return f'for (int {counter}=i({n});{counter}>0;--{counter}) {{\ntick();\n{body}\n}}'
        self.eat('WITH')
        after = False
        if self.eat('TEST'):
            after = bool(self.eat('AFTER'))
            self.eat('BEFORE')
        begin = step = ''
        if self.eat('VARYING'):
            var = self.ref()
            self.need('FROM')
            begin = 'put('+self.expr()+','+var+');\n'
            self.need('BY')
            step = 'put(calc(v('+var+'),"+",'+self.expr()+'),'+var+');'
        if not self.eat('UNTIL'):
            if body is not None:
                return body
            raise Gap('unknown PERFORM target '+self.peek())
        cond = self.condition()
        if body is None:
            body = self.block('END-PERFORM')
            self.eat('END-PERFORM')
        loop = 'while (!('+cond+'))'
        block = ' {\ntick();\n'+body+'\n'+step+'\n}'
        return begin + ('do'+block+loop+';' if after else loop+block)

    def inspect(self):
        code = []
        if self.peek()=='FUNCTION':
            src, ref = self.atom(), None
        else:
            ref = self.ref()
            src = 'v('+ref+')'
        if self.eat('REPLACING') and ref:
            while self.eat('ALL','LEADING','FIRST'):
                mode = self.ts[self.p-1]
                a = self.atom()
                self.need('BY')
                code.append('replace('+ref+','+a+','+self.atom()+','+quote(mode)+');')
        else:
            self.need('TALLYING')
            while self.peek() in self.u.items:
                dest = self.ref()
                self.need('FOR')
                mode = self.pop()
                match = 't("")' if mode=='CHARACTERS' else self.atom()
                before = 'null'
                if self.eat('BEFORE'):
                    self.eat('INITIAL')
                    before = self.atom()
                code.append('tally('+dest+','+src+','+quote(mode)+','+match+','+before+');')
        if not code:
            raise Gap('INSPECT operands')
        return '\n'.join(code)

    def strings(self, op):
        if op=='STRING':
            parts = []
            while self.peek()!='INTO':
                if self.eat('DELIMITED'):
                    self.eat('BY')
                    self.need('SIZE')
                else:
                    parts.append(self.atom())
            self.need('INTO')
            dest = self.ref()
            body = 'join('+dest+','
            if not parts:
                raise Gap('empty STRING')
            args = ','.join(parts)
        else:
            src = self.atom()
            self.need('DELIMITED')
            self.eat('BY')
            sep = self.atom()
            self.need('INTO')
            dest = self.ref()
            delim = count = 'null'
            if self.eat('DELIMITER'):
                self.eat('IN')
                delim = self.ref()
            if self.eat('COUNT'):
                self.eat('IN')
                count = self.ref()
            body = 'split('+dest+','
            args = ','.join([src,sep,delim,count])
        self.eat('WITH')
        ptr = self.ref() if self.eat('POINTER') else 'null'
        self.eat('END-'+op)
        return body+ptr+','+args+');'

    def cics(self, ts):
        op = ts[0]
        opts = options(ts[1:])

        def arg(k, method='ref', fallback=None):
            if k not in opts and fallback is not None:
                return fallback
            sub = Parser(self.u,self.programs,opts[k])
            result = getattr(sub,method)()
            if sub.peek():
                raise Gap('complex '+k)
            return result

        def value(k, default='null'):
            return arg(k,'expr',default)

        def length(k):
            return 'i('+value(k)+')' if k in opts else '-1'

        if op in ('HANDLE','IGNORE') and 'ABEND' in opts:
            return ''
        if op == 'RETURN':
            if 'COMMAREA' in opts:
                self.u.trace.add(self.u.path, 'CICS RETURN COMMAREA with declared LENGTH',
                                 'finish saves the raw area for EIBCALEN and DFHCOMMAREA on the next step')
            return 'finish('+value('COMMAREA')+','+length('LENGTH')+');'
        if op in ('RECEIVE','SEND') and 'MAP' in opts:
            if op == 'RECEIVE':
                call = 'receive('+value('MAP')+')'
            else:
                call = ('send('+value('MAP')+','+str('CURSOR' in opts).lower()+','+
                        str('DATAONLY' in opts).lower()+')')
        elif op in ('READ','STARTBR','READNEXT','ENDBR') and 'UPDATE' not in opts:
            file = value('FILE') if 'FILE' in opts else value('DATASET')
            if file=='null':
                raise Gap(op+' without file')
            if op=='READ':
                call = 'read('+file+','+value('RIDFLD')+','+length('KEYLENGTH')+','+arg('INTO')+')'
            elif op=='STARTBR':
                call = 'browse('+file+','+value('RIDFLD')+','+length('KEYLENGTH')+')'
                if 'GENERIC' not in opts:
                    self.u.trace.gap(self.where+' STARTBR emulates prefix results only')
            elif op=='READNEXT':
                key = view = 'null'
                if 'RIDFLD' in opts:
                    src = self.u.browse_key(''.join(opts['INTO']),''.join(opts['RIDFLD']))
                    if src:
                        key,view = arg('RIDFLD'),self.u.ref(src.name)
                        self.u.trace.add(src.path,'Unique record subfield matching RIDFLD suffix and elementary layout',
                                         'Copy raw '+src.name+' bytes into '+opts['RIDFLD'][0]+' after READNEXT')
                    else:
                        self.u.trace.gap(self.where+' no matching key layout. READNEXT leaves RIDFLD unchanged.')
                call = 'nextRow('+file+','+arg('INTO')+','+key+','+view+')'
            else:
                call = 'endBrowse('+file+')'
        elif op=='LINK' and 'PROGRAM' in opts:
            name = unquote(opts['PROGRAM'][0]).upper()
            if name not in self.programs or len(self.programs[name].params)!=1:
                raise Gap('LINK '+name)
            return self.programs[name].prefix+'run('+arg('COMMAREA')+');'
        else:
            return self.unsupported('EXEC CICS '+op+(' UPDATE' if 'UPDATE' in opts else ''))
        target = next((' '.join(opts[x]) for x in ('MAP','FILE','DATASET') if x in opts),'')
        self.u.trace.add(self.u.path,'CICS '+op+' '+target+' with symbolic operands',
                         call+' and response code propagation')
        return ('response('+call+','+self.u.ref('EIBRESP')+','+arg('RESP',fallback='null')+
                ','+arg('RESP2',fallback='null')+');')

    def sql(self, ts):
        # Single-table equality on a numeric host parameter. Preserve column
        # order and do not touch host fields on SQLCODE 100.
        if ts[0]!='SELECT':
            raise Gap(ts[0])
        a,b,c = map(ts.index,('INTO','FROM','WHERE'))
        cols = ts[1:a]
        outs = [s for s in ts[a+1:b] if s!=':']
        if (len(cols)!=len(outs) or not cols or c!=b+2 or ts[c+2:c+4]!=['=',':']
            or len(ts)!=c+5 or not all(re.fullmatch(r'[A-Z0-9_]+',x) for x in cols+[ts[b+1]])):
            raise Gap('complex SELECT')
        key = self.u.ref(ts[c+4])
        args = ','.join(self.u.ref(x) for x in outs)
        self.u.trace.add(self.u.path,'Single-key SELECT INTO from '+ts[b+1],
                         'Port.Store.select and SQLCODE with columns '+', '.join(cols))
        return ('select('+quote(ts[b+1])+',v('+key+'),'+self.u.ref('SQLCODE')+
                ',new String[]{'+','.join(map(quote,cols))+'},'+args+');')


def bind(m, unit, trace):
    """Connect the external LOOKUP keystroke to the program's own map.

    Derive action codes from map legends and condition names. Rank ID
    candidates by data flow to a RIDFLD or SQL predicate, allowing moves
    via working storage and elementary string functions.
    """
    editable = [f for f in m.fields if f.edit]
    ts = tokens(unit.body)
    edges = {}
    sinks = set()
    for i, x in enumerate(ts):
        if x == 'MOVE':
            for j in range(i+1,min(i+20,len(ts)-1)):
                if ts[j] in VERBS or ts[j]=='.':
                    break
                if ts[j]=='TO':
                    for s in ts[i+1:j]:
                        if s in unit.items:
                            edges.setdefault(s,set()).add(ts[j+1])
                    break
        if x=='RIDFLD' and ts[i+1:i+2]==['('] and i+2<len(ts):
            sinks.add(ts[i+2])
        if x=='=' and ts[i+1:i+2]==[':'] and i+2<len(ts):
            sinks.add(ts[i+2])

    def flow(f):
        seen, work = set(), [f.name+'I']
        while work:
            x = work.pop()
            if x not in seen:
                seen.add(x)
                work.extend(edges.get(x,()))
        return seen

    legend = ' '.join(m.labels)
    match = re.search(r'(?i)\b([A-Z0-9]+)\s*[-=:]\s*(?:INQUI\w*|VIEW|LOOK\s*UP|DISPLAY|SHOW|SEARCH)\b',legend)
    if match:
        m.code = match[1].upper()
    for f in editable:
        if any(re.search(r'(?:^|-)(ACT(?:ION|N)?|OPTION|OPT|FUNC(?:TION)?|CMD|COMMAND|CHOICE|SEL(?:ECT)?)I?$',x)
               for x in flow(f)):
            m.action = f.name
            break
    if not m.action and m.code and len(editable)>1:
        opts = [f for f in editable if f.size==len(m.code)]
        if len(opts)==1:
            m.action = opts[0].name
    if m.action and not m.code:
        for name, (parent, vals) in unit.conds.items():
            if re.search(r'(ACT|OPT|FUNC).*(INQUI|SHOW|VIEW|DISPLAY|SEARCH)',name):
                m.code = unquote(vals[0])
                break
    if m.action and not m.code:
        trace.gap(m.path+' no inquiry code established for '+m.action)
    def rank(f):
        refs = flow(f)
        key = any(re.search(r'(?:ID|NUM(?:BER)?|NO|KEY|CODE|NBR|ACCT|ACCOUNT)I?$',x) for x in refs)
        return (bool(refs & sinks), key, f.ic, f.name+'I' in ts)
    choices = sorted((f for f in editable if f.name!=m.action),key=rank,reverse=True)
    if choices:
        m.key = choices[0].name
        if len(choices)>1 and rank(choices[0])==rank(choices[1]):
            trace.gap(m.path+' ambiguous LOOKUP field, using first tied input '+m.key)
    else:
        trace.gap(m.path+' no editable lookup key')
    if m.key:
        trace.add(m.path,'Infer LOOKUP from editable fields, map legend, identifier roles and MOVE destinations',
                  'RECEIVE replaces '+m.key+(' and '+m.action+' with '+m.code if m.code and m.action else ''))


RUNTIME = r"""import java.util.*;
import java.math.*;
import java.time.*;
import java.nio.charset.StandardCharsets;

public class Candidate implements Port.App {
  private record R(int off,int size,String type,int digits,int scale,String mask,int stride,int count) {
    R at(int index) {
      if(index<1 || index>count) gap("subscript");
      return new R(off+(index-1)*stride,size,type,digits,scale,mask,0,1);
    }
    R cut(int index,int width) {
      if(width<0) width=size-index+1;
      if(index<1 || width<0 || index-1+width>size) gap("reference modification");
      return new R(off+index-1,width,"X",0,0,"",0,1);
    }
  }
  private record V(String s,BigDecimal number,boolean fill) {}
  private final Map<String,R> fields=new HashMap<>();
  private final Map<String,List<F>> maps=new HashMap<>();
  private final Map<String,Iterator<byte[]>> scans=new HashMap<>();
  private char[] memory, defaults, startup;
  private Port.Frame frame;
  private boolean sent;
  private Port.Store db;
  private String input, context="";
  private int fuel;
  private static void gap(String msg) { throw new UnsupportedOperationException(msg); }
  private static boolean truth(boolean b) { return b; }
  private void tick() { if(--fuel<0) gap("iteration limit"); }
  private static class Leave extends RuntimeException {}
  private static class Jump extends RuntimeException { int pc; Jump(int p){pc=p;} }
  private void leave() { throw new Leave(); }
  private void jump(int pc) { throw new Jump(pc); }
  private void finish(V area,int len) {
    context=area==null?"":prefix(area.s,len);
    leave();
  }
  private void def(String name,int off,int size,String type,int digits,int scale,String mask,int stride,int count) {
    fields.put(name,new R(off,size,type,digits,scale,mask,stride,count));
  }
  private R r(String name) {
    R x=fields.get(name);
    if(x==null) gap("field "+name);
    return x;
  }
  private static String prefix(String s,int n) { return n<0 || n>=s.length()?s:s.substring(0,n); }
  private static String pad(String s,int n) { return s.length()>=n?s.substring(0,n):s+" ".repeat(n-s.length()); }
  private static String zeros(String s,int n) {
    return s.length()>n?s.substring(s.length()-n):"0".repeat(n-s.length())+s;
  }
  private static V t(String s) { return new V(s,null,false); }
  private static V fig(String s) { return new V(s,s.equals("0")?BigDecimal.ZERO:null,true); }
  private static V number(BigDecimal x) { return new V(x.toPlainString(),x,false); }
  private static V num(String s) { return number(new BigDecimal(s)); }
  private static V n(long x) { return number(BigDecimal.valueOf(x)); }
  private static BigDecimal d(V x) {
    if(x.number!=null) return x.number;
    String s=x.s.trim();
    return s.isEmpty()?BigDecimal.ZERO:new BigDecimal(s);
  }
  private static int i(V x) { return d(x).intValue(); }
  private static int cmp(V a,V b) {
    if(a.number!=null && b.number!=null) return a.number.compareTo(b.number);
    int len=Math.max(a.s.length(),b.s.length());
    return (a.fill?a.s.repeat(len):pad(a.s,len)).compareTo(b.fill?b.s.repeat(len):pad(b.s,len));
  }
  private static boolean eq(V a,V b) { return cmp(a,b)==0; }
  private String raw(R x) { return new String(memory,x.off,x.size); }
  private void store(R x,String s) { pad(s,x.size).getChars(0,x.size,memory,x.off); }
  private V v(R x) {
    String s=raw(x);
    switch(x.type) {
      case "B": {
        long value=(byte)s.charAt(0);
        for(int k=1;k<s.length();k++) value=(value<<8)|(s.charAt(k)&255);
        BigDecimal a=BigDecimal.valueOf(value,x.scale);
        return new V(zeros(a.unscaledValue().abs().toString(),x.digits),a,false);
      }
      case "P": {
        BigInteger value=BigInteger.ZERO;
        for(int k=0;k<s.length()*2-1;k++) {
          int digit=(s.charAt(k/2)>>(k%2==0?4:0))&15;
          if(digit>9) gap("packed digit");
          value=value.multiply(BigInteger.TEN).add(BigInteger.valueOf(digit));
        }
        int sign=s.charAt(s.length()-1)&15;
        if(sign==13 || sign==11) value=value.negate();
        return new V(zeros(value.abs().toString(),x.digits),new BigDecimal(value,x.scale),false);
      }
      case "D": case "S":
        if(s.matches("[0-9]+")) return new V(s,new BigDecimal(new BigInteger(s),x.scale),false);
        return t(s);
      default: return t(s);
    }
  }
  private static String edit(R r,BigDecimal value) {
    String digits=value.abs().setScale(r.scale,RoundingMode.DOWN).unscaledValue().toString();
    char[] out=r.mask.toCharArray();
    int j=digits.length()-1;
    boolean floating=false;
    for(int k=out.length-1;k>=0;k--) {
      char c=out[k];
      boolean repeated=k>0 && out[k-1]==c;
      if(c=='9' || c=='Z' || c=='*' || (repeated && (c=='-' || c=='+' || c=='$'))) {
        if(j>=0) out[k]=digits.charAt(j--);
        else if(c=='9') out[k]='0';
        else if(c=='Z') out[k]=' ';
        else if(c!='*') {
          out[k]=floating?' ':c=='-'?(value.signum()<0?'-':' '):c=='+'?(value.signum()<0?'-':'+'):'$';
          floating=true;
        }
      } else if(c==',' && j<0) out[k]=' ';
      else if(c=='-' || c=='+') out[k]=floating?' ':value.signum()<0?'-':c=='+'?'+':' ';
      else if(c=='$' && floating) out[k]=' ';
    }
    return new String(out);
  }
  private void put(V val,R... dest) {
    for(R x:dest) {
      if(x.type.equals("X") || x.type.equals("G")) {
        store(x,val.fill?val.s.repeat(x.size):val.s);
        continue;
      }
      if(val.fill && val.number==null) { store(x,val.s.repeat(x.size)); continue; }
      BigDecimal value=d(val);
      BigInteger u=value.setScale(x.scale,RoundingMode.DOWN).unscaledValue();
      String digits=zeros(u.abs().toString(),x.digits);
      switch(x.type) {
        case "E": store(x,edit(x,value)); break;
        case "P": {
          String h=zeros(digits+(u.signum()<0?"D":"C"),x.size*2);
          for(int k=0;k<x.size;k++) memory[x.off+k]=(char)Integer.parseInt(h.substring(k*2,k*2+2),16);
          break;
        }
        case "B": {
          long b=u.longValue();
          for(int k=x.size-1;k>=0;k--){memory[x.off+k]=(char)(b&255); b>>=8;}
          break;
        }
        default: store(x,digits);
      }
    }
  }
  private void init(R... items) {
    for(R x:items) System.arraycopy(defaults,x.off,memory,x.off,x.size);
  }
  private static V rounded(V a,R x) { return number(d(a).setScale(x.scale,RoundingMode.HALF_UP)); }
  private static V calc(V a,String op,V b) {
    BigDecimal p=d(a), q=d(b);
    return number(switch(op) {
      case "+" -> p.add(q);
      case "-" -> p.subtract(q);
      case "*" -> p.multiply(q);
      case "/" -> p.divide(q,20,RoundingMode.DOWN);
      case "**" -> p.pow(q.intValueExact());
      default -> throw new UnsupportedOperationException(op);
    });
  }
  private static boolean check(V a,String kind) {
    return switch(kind) {
      case "NUMERIC" -> a.number!=null || a.s.matches("[0-9]+");
      case "POSITIVE" -> d(a).signum()>0;
      case "NEGATIVE" -> d(a).signum()<0;
      case "ALPHABETIC-UPPER" -> a.s.matches("[A-Z ]+");
      case "ALPHABETIC-LOWER" -> a.s.matches("[a-z ]+");
      default -> a.s.matches("[a-zA-Z ]+");
    };
  }
  private static LocalDate date(int x) {
    if(x<16010101 || x>99991231) throw new DateTimeException("date");
    return LocalDate.of(x/10000,x/100%100,x%100);
  }
  private static V fn(String name,V... args) {
    V a=args[0];
    String s=a.s;
    switch(name) {
      case "TRIM": return t(s.trim());
      case "TRIM-LEADING": return t(s.stripLeading());
      case "TRIM-TRAILING": return t(s.stripTrailing());
      case "LENGTH": return n(s.length());
      case "REVERSE": return t(new StringBuilder(s).reverse().toString());
      case "UPPER-CASE": return t(s.toUpperCase(Locale.ROOT));
      case "LOWER-CASE": return t(s.toLowerCase(Locale.ROOT));
      case "NUMVAL": return num(s.trim());
      case "NUMVAL-C": return num(s.replace(",","").replace("$","").trim());
      case "TEST-DATE-YYYYMMDD":
        try { date(i(a)); return n(0); } catch(RuntimeException ex) {return n(1);}
      case "INTEGER-OF-DATE": return n(date(i(a)).toEpochDay()-LocalDate.of(1600,12,31).toEpochDay());
      case "DATE-OF-INTEGER": {
        LocalDate dt=LocalDate.of(1600,12,31).plusDays(i(a));
        return n(dt.getYear()*10000+dt.getMonthValue()*100+dt.getDayOfMonth());
      }
      case "ABS": return number(d(a).abs());
      case "INTEGER": return number(d(a).setScale(0,RoundingMode.FLOOR));
      case "MOD": return n(Math.floorMod(i(a),i(args[1])));
      case "MAX": case "MIN":
        for(V x:args) if(name.equals("MAX")?cmp(x,a)>0:cmp(x,a)<0) a=x;
        return a;
      case "CONCATENATE": {
        StringBuilder b=new StringBuilder();
        for(V x:args) b.append(x.s);
        return t(b.toString());
      }
      default: throw new UnsupportedOperationException(name);
    }
  }
  private void replace(R x,V a,V b,String mode) {
    String s=raw(x);
    if(mode.equals("ALL")) store(x,s.replace(a.s,b.s));
    else {
      int at=mode.equals("FIRST")?s.indexOf(a.s):0;
      if(at<0 || a.s.isEmpty()) return;
      int p=at;
      while(s.startsWith(a.s,p)){
        p+=a.s.length();
        if(mode.equals("FIRST")) break;
      }
      store(x,s.substring(0,at)+b.s.repeat((p-at)/a.s.length())+s.substring(p));
    }
  }
  private void tally(R dest,V val,String mode,V token,V before) {
    String s=val.s;
    if(before!=null) s=prefix(s,s.indexOf(before.s));
    int count=0;
    if(mode.equals("CHARACTERS")) count=s.length();
    else if(!token.s.isEmpty()) {
      for(int p=0;p<s.length();) {
        if(s.startsWith(token.s,p)){count++;p+=token.s.length();}
        else if(mode.equals("LEADING")) break;
        else p++;
      }
    }
    put(n(i(v(dest))+count),dest);
  }
  private void join(R dest,R ptr,V... values) {
    int pos=ptr==null?0:i(v(ptr))-1;
    if(pos<0 || pos>=dest.size) return;
    for(V value:values) {
      int count=Math.min(dest.size-pos,value.s.length());
      value.s.getChars(0,count,memory,dest.off+pos);
      pos+=count;
    }
    if(ptr!=null) put(n(pos+1),ptr);
  }
  private void split(R dest,R ptr,V val,V sep,R delim,R count) {
    int pos=ptr==null?0:i(v(ptr))-1;
    if(pos<0 || pos>=val.s.length()) return;
    int end=val.s.indexOf(sep.s,pos);
    int stop=end<0?val.s.length():end;
    store(dest,val.s.substring(pos,stop));
    if(delim!=null) store(delim,end<0?"":sep.s);
    if(count!=null) put(n(stop-pos),count);
    if(ptr!=null) put(n(stop+1+(end<0?0:sep.s.length())),ptr);
  }
  private void response(int code,R eib,R resp,R resp2) {
    put(n(code),eib);
    if(resp!=null) put(n(code),resp);
    if(resp2!=null) put(n(0),resp2);
  }
  private int read(V file,V key,int len,R dest) {
    byte[] bytes=db.read(file.s.trim(),prefix(key.s,len));
    if(bytes==null) return 13;
    store(dest,new String(bytes,StandardCharsets.ISO_8859_1));
    return 0;
  }
  private int browse(V file,V key,int len) {
    String name=file.s.trim();
    Iterator<byte[]> rows=db.scan(name,prefix(key.s,len)).iterator();
    scans.put(name,rows);
    return rows.hasNext()?0:13;
  }
  private int nextRow(V file,R dest,R key,R view) {
    Iterator<byte[]> rows=scans.get(file.s.trim());
    if(rows==null || !rows.hasNext()) return 20;
    store(dest,new String(rows.next(),StandardCharsets.ISO_8859_1));
    if(key!=null) store(key,raw(view));
    return 0;
  }
  private int endBrowse(V file) { scans.remove(file.s.trim()); return 0; }
  private void select(String table,V key,R status,String[] columns,R... dest) {
    Port.Row row=db.select(table,d(key).longValueExact());
    put(n(row.code()),status);
    if(row.code()==0) for(int k=0;k<columns.length;k++) {
      String s=row.values().get(columns[k]);
      if(s==null) gap("missing column "+columns[k]);
      put(t(s),dest[k]);
    }
  }
  private record F(String name,int row,int col,int size,boolean edit,boolean ic,String initial,
                   String base,String role,String code) {}
  private void field(String map,String name,int row,int col,int size,boolean edit,boolean ic,
                     String initial,String base,String role,String code) {
    maps.computeIfAbsent(map,k->new ArrayList<>()).add(new F(name,row,col,size,edit,ic,initial,base,role,code));
  }
  private List<F> map(V name) {
    List<F> m=maps.get(name.s.trim());
    if(m==null) gap("unknown map "+name.s);
    return m;
  }
  private int receive(V name) {
    boolean changed=false;
    for(F f:map(name)) {
      Port.Field prior=frame==null?null:frame.fields().get(f.name);
      String s=prior==null?f.initial:prior.text();
      if(f.role.equals("key")) { s=input; changed=true; }
      if(f.role.equals("action")) {
        if(f.code.isEmpty()) gap("inquiry action");
        s=f.code;
      }
      s=pad(s,f.size);
      store(r(f.base+"O"),s);
      put(n(s.stripTrailing().length()),r(f.base+"L"));
    }
    if(!changed) gap("no input field");
    return 0;
  }
  private static boolean editable(char attr,boolean fallback) {
    if(attr==0) return fallback;
    if(" AHI<(&JQR".indexOf(attr)>=0) return true;
    if("-/YZ%0189@".indexOf(attr)>=0) return false;
    return (attr&32)==0;
  }
  private int send(V name,boolean cursor,boolean dataOnly) {
    var values=new LinkedHashMap<String,Port.Field>();
    String target="-", initial="-";
    for(F f:map(name)) {
      R out=r(f.base+"O");
      String s=raw(out);
      if(s.chars().allMatch(ch->ch==0)) s=f.initial;
      s=prefix(s.replace('\0',' '),f.size);
      boolean edit=f.edit;
      if(dataOnly && frame!=null && frame.fields().containsKey(f.name))
        edit=frame.fields().get(f.name).editable();
      edit=editable(raw(r(f.base+"A")).charAt(0),edit);
      if(f.ic) initial=f.name;
      if(cursor && i(v(r(f.base+"L")))==-1 && target.equals("-")) target=f.name;
      values.put(f.name,new Port.Field(f.row,f.col,f.size,edit,s));
    }
    frame=new Port.Frame(name.s.trim(),target.equals("-")?initial:target,values);
    sent=true;
    return 0;
  }
"""


def group(chunks, size):
    for i in range(0,len(chunks),size):
        yield chunks[i:i+size]


def emit(units, main, trace):
    length = 0
    for u in units:
        length = u.layout(length)
    if not length or length>2000000:
        raise Gap('unsupported memory size')
    for m in main.active:
        bind(m,main,trace)
    programs = {u.name:u for u in units}
    out = [RUNTIME]
    setup = []
    defs = []
    # Serialize default and VALUE images separately. Named views into FILLER
    # tables use the offsets of the corresponding REDEFINES declarations.
    for label,use_value in [('defaults',False),('startup',True)]:
        buf = [' ']*length
        for unit in units:
            populate(buf,unit.root,values=use_value)
        setup.append(f'{label}=new char[{length}];')
        for start in range(0,length,8000):
            s = ''.join(buf[start:start+8000])
            setup.append(f'{quote(s)}.getChars(0,{len(s)},{label},{start});')
    for u in units:
        for it in u.root.walk():
            if it.name in u.items and it is u.items[it.name]:
                defs.append('def('+','.join(map(str,[quote(u.prefix+it.name),it.off,it.size,
                            quote(it.kind),it.digits,it.scale,quote(it.mask),it.stride,it.times]))+');')
    for m in main.active:
        for f in m.fields:
            role = 'key' if f.name==m.key else 'action' if f.name==m.action else ''
            defs.append('field('+','.join([quote(m.name),quote(f.name),str(f.row),str(f.col),
                        str(f.size),str(f.edit).lower(),str(f.ic).lower(),quote(f.initial),
                        quote(main.prefix+f.name),quote(role),quote(m.code)])+');')
    for i,part in enumerate(group(defs,160)):
        out.append('private void define'+str(i)+'(){\n'+'\n'.join(part)+'\n}')
        setup.append('define'+str(i)+'();')
    out.append('public Candidate(){\n'+'\n'.join(setup)+'\n}')
    for u in units:
        cases = []
        for i,(name,ts) in enumerate(u.paras.items()):
            code = Parser(u,programs,ts,name).compile()
            if len(code)>45000:
                trace.gap(u.path+' oversized paragraph '+name)
                code='gap("oversized paragraph");'
            out.append('private void '+u.methods[name]+'(){\ntick();\n'+code+'\n}')
            cases.append(f'case {i}: '+u.method(name)+' break;')
            if ts:
                ops = sorted(set(ts)&VERBS)
                trace.add(u.path,(name or 'procedure entry')+' lower '+', '.join(ops or ['paragraph'])+
                          ' in source order with explicit exceptions for gaps',u.methods[name]+'() in Candidate')
        params = u.params if u is not main else []
        args = ','.join(f'R a{i}' for i in range(len(params)))
        copyin,copyout = [],[]
        for i,param in enumerate(params):
            if param not in u.items:
                trace.gap(u.path+' unknown linkage item '+param)
                copyin.append('gap("linkage");')
                continue
            r = u.ref(param)
            copyin.append(f'store({r},raw(a{i}));')
            copyout.append(f'store(a{i},raw({r}));')
        out.append(f'private void {u.prefix}run({args}) {{')
        out.extend(copyin)
        out.append('int pc=0;\ntry {\nwhile(pc<'+str(len(cases))+') {\ntry {\nswitch(pc++) {')
        out.extend(cases)
        out.append('}\n} catch(Jump j){pc=j.pc;}\n}\n} catch(Leave end) {}')
        out.extend(copyout)
        out.append('}')

    out.append('public Port.Frame step(String key,String id,Port.Store store) {')
    out.append('if(!key.equals("OPEN") && !key.equals("LOOKUP")) gap("key "+key);')
    out.append('db=store; input=id; sent=false; memory=startup.clone(); scans.clear(); fuel=2000000;')
    out.append('if(key.equals("OPEN")) {context="";frame=null;}')
    out.append('put(n(context.length()),'+main.ref('EIBCALEN')+');')
    out.append('put('+literal('DFHENTER')+','+main.ref('EIBAID')+');')
    if 'DFHCOMMAREA' in main.items:
        out.append('store('+main.ref('DFHCOMMAREA')+',context);')
    out.append(main.prefix+'run();\nif(!sent) gap("no SEND MAP");\nreturn frame;\n}\n}')
    return '\n'.join(out)


def static_map(m, trace):
    """Keep the verifiable definition even when a procedure cannot be linked."""
    trace.mappings.clear()
    trace.gap('Only the BMS definition is available on OPEN. COBOL logic and LOOKUP are unavailable.')
    trace.add(m.path,'DFHMDI and named DFHMDF position, width, IC, protection, INITIAL',
              'Port.Frame for the static definition of '+m.name+' with '+str(len(m.fields))+' fields')
    java = ['import java.util.*;', 'public class Candidate implements Port.App {',
            'public Candidate() {}',
            'public Port.Frame step(String key,String id,Port.Store db){',
            'if(!key.equals("OPEN")) throw new UnsupportedOperationException("static map only");',
            'var fields=new LinkedHashMap<String,Port.Field>();']
    cursor = '-'
    for f in m.fields:
        if f.ic:
            cursor = f.name
        args = [str(f.row),str(f.col),str(f.size),str(f.edit).lower(),quote(f.initial)]
        java.append('fields.put('+quote(f.name)+',new Port.Field('+','.join(args)+'));')
    java.append('return new Port.Frame('+quote(m.name)+','+quote(cursor)+',fields);\n}\n}')
    return '\n'.join(java)


def translate(root, trace):
    sources = {}
    screens = []
    for p in sorted((root/'source').rglob('*')):
        if not p.is_file() or p.is_symlink() or p.suffix.lower() in ('.md','.json'):
            continue
        path = p.relative_to(root).as_posix()
        text = p.read_bytes().decode('utf-8-sig',errors='replace')
        if re.search(r'\bDFHMDI\b',text,re.I):
            screens.extend(maps(path,text,trace))
        else:
            sources[path] = statements(text)
    if not screens:
        raise Gap('no supported named BMS map fields')
    books = {Path(p).stem.upper():(p,s) for p,s in sources.items()
             if not re.search(r'\bPROCEDURE\s+DIVISION\b',s,re.I)}
    units = []
    for path,text in sources.items():
        if re.search(r'\bPROCEDURE\s+DIVISION\b',text,re.I):
            try:
                units.append(Unit(path,text,books,trace,len(units)))
            except (Gap,ValueError,IndexError) as e:
                trace.gap(path+' '+str(e))
    if not units:
        trace.gap('no parsed COBOL entry point, only BMS defaults available')
        return static_map(screens[0],trace)
    def score(u):
        s = u.body.upper()
        return (bool(re.search(r'\bSEND\s+MAP\b',s)),bool(re.search(r'\bRECEIVE\s+MAP\b',s)),
                len(re.findall(r'\bEXEC\s+CICS\b',s)))
    main = max(units,key=score)
    if sum(score(u)[:2]==score(main)[:2] for u in units)>1:
        trace.gap('ambiguous entry, selected '+main.name+' by screen I/O')
    matching = [m for m in screens if re.search(r'(?<![\w-])'+re.escape(m.name)+r'[IO]?(?![\w-])',main.body,re.I)]
    if not matching:
        matching = screens[:1]
        trace.gap('no map reference resolved, using '+matching[0].name+' for static metadata')
    if len(matching)>1:
        trace.gap('multiple referenced maps, overlapping symbolic field names not disambiguated')
    for m in matching:
        main.screen(m)
    if not score(main)[0]:
        trace.gap('no direct SEND MAP entry')
        return static_map(matching[0],trace)
    # Follow static call targets rather than selecting helpers by file name.
    selected = [main]
    for unit in selected:
        names = re.findall(r"""(?:\bCALL\s+|\bLINK\s+PROGRAM\s*\(\s*)['"]([\w-]+)['"]""",unit.body,re.I)
        for u in units:
            if u not in selected and u.name in {n.upper() for n in names}:
                selected.append(u)
    try:
        java = emit(selected,main,trace)
        if len(java)>400000:
            raise Gap('full program exceeds output size')
    except (Gap, ValueError, OverflowError, IndexError, KeyError, RecursionError) as e:
        trace.gap(type(e).__name__+' '+str(e))
        return static_map(matching[0],trace)
    return java


def main():
    src, dest = map(Path,sys.argv[1:])
    trace = Trace()
    status = 'unsupported'
    try:
        data = translate(src,trace).encode('ascii')
        if len(data)>400000:
            raise Gap('generated Java exceeds delivery size')
        if not trace.mappings:
            raise Gap('no source mapping')
        (dest/'Candidate.java').write_bytes(data)
        status = 'partial' if trace.gaps else 'complete'
    except Exception as error:
        trace.gap(type(error).__name__+' '+str(error))
    def report():
        return json.dumps(dict(status=status,mappings=trace.mappings,unsupported=list(trace.gaps)),
                          ensure_ascii=True,separators=(',',':')).encode('ascii')
    raw = report()
    if len(raw)>400000:
        if status=='complete':
            status='partial'
        trace.gap('trace abbreviated to fit delivery size')
        while len(raw)>400000:
            if len(trace.mappings)>1:
                trace.mappings=trace.mappings[:max(1,len(trace.mappings)//2)]
            elif len(trace.gaps)>1:
                trace.gaps=dict.fromkeys(list(trace.gaps)[len(trace.gaps)//2:])
            else:
                break
            raw=report()
    (dest/'trace.json').write_bytes(raw)
    return 2 if status=='unsupported' else 0


if __name__=='__main__':
    sys.exit(main())
