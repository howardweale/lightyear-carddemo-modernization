"""Static selection for a single-record, free-format COBOL inventory.

Accept PIC X/9 layouts, literal static calls, IF/EVALUATE, MOVE, COMPUTE,
ADD and SUBTRACT, SQL table functions with scalar SELECT expressions, and
line-oriented FLOW schedules with unquoted key,alias tables. Trace every
branch without executing expressions or inferring runtime field values.
"""

import re
from collections import defaultdict, deque
from hashlib import sha256
from typing import NamedTuple

from lightyear_knowledge_graph.model import KnowledgeGraph, evidence

__all__ = ["select"]

_COPY = "cc.cpy"
_ID = r"[A-Za-z0-9_]+(?:-[A-Za-z0-9_]+)*"
_KINDS = {"cob": "program", "sql": "function", "ctl": "schedule", "csv": "table"}
_RELATIONS = {
    "DECLARES": "The copybook defines a group or elementary field.",
    "COPIES": "The program includes a copybook.",
    "CALLS": "The program calls a literal program ID.",
    "READS": "The unit consumes a layout field.",
    "WRITES": "The unit assigns or returns a layout field.",
    "SCHEDULES": "A flow names an entry or preparation stage.",
    "ROUTES": "A schedule consults a table using a layout field.",
    "BINDS": "A local alias names a calculation.",
    "MAPS_TO": "A table key resolves through a schedule's binding.",
    "DEFAULTS_TO": "The schedule specifies a fallback calculation.",
}


def _check(ok, source, line, reason):
    if not ok:
        raise ValueError(f"{source}:{line} {reason}")


def _stem(name):
    return name.partition(".")[0]


class _Inventory:
    def __init__(self, files, layout):
        if not isinstance(files, dict) or not all(isinstance(k, str) for k in files):
            raise ValueError("Expected a filename dictionary")
        kinds = {_COPY: "copybook"}
        stems = set()
        for name in sorted(files):
            stem, _, suffix = name.partition(".")
            if (not re.fullmatch(_ID, stem) or stem != stem.upper()
                    or suffix not in _KINDS or stem in stems):
                raise ValueError("Invalid or ambiguous unit ID")
            stems.add(stem)
            kinds[name] = _KINDS[suffix]

        self.lines = {}
        self.fields = {}
        self.tables = {}
        self.flows = {}
        sources = []
        for name in kinds:
            raw = layout if name == _COPY else files[name]
            if not isinstance(raw, bytes) or not re.fullmatch(rb"[\t\n -~]+", raw):
                raise ValueError(f"Expected ASCII LF source for {name}")
            self.lines[name] = raw.decode("ascii").splitlines()
            sources.append(dict(id=name, path=name, sha256=sha256(raw).hexdigest()))

        self.graph = KnowledgeGraph("inventory", sources, _RELATIONS.copy())
        for name, kind in kinds.items():
            self.graph.add_node(name, kind, name, evidence_items=[
                evidence(name, name, 1, len(self.lines[name]))
            ])
        self._layout()
        for name, kind in kinds.items():
            if kind == "table":
                self._table(name)
            elif kind == "program":
                _Cobol(self, name).parse()
            elif kind == "function":
                _Sql(self, name).parse()
        for name, kind in kinds.items():
            if kind == "schedule":
                self._schedule(name)

    def link(self, source, relation, target, line, **properties):
        if relation in ("READS", "WRITES"):
            _check(target in self.fields, source, line, "Unknown elementary field")
        elif relation != "DECLARES":
            _check(target in self.lines, source, line, "Unresolved unit")
        self.graph.add_edge(source, relation, target, properties=properties,
                            evidence_items=[evidence(source, source, line)])

    def _rows(self, name):
        for number, text in enumerate(self.lines[name], 1):
            if text.strip():
                yield number, text.strip()

    def _layout(self):
        pattern = re.compile(
            rf"(\d\d)\s+({_ID})(?:\s+pic\s+([x9])(?:\(([1-9]\d*)\))?)?\."
        )
        seen = set()
        groups = []
        previous_level = 0
        previous_group = False
        for line, text in self._rows(_COPY):
            m = pattern.fullmatch(text.lower())
            _check(m, _COPY, line, "Invalid layout declaration")
            level, field, pic, width = m.groups()
            level = int(level)
            _check(field not in seen and not field[0].isdigit() and 1 <= level <= 49,
                   _COPY, line, "Invalid or duplicate layout name or level")
            if not seen:
                _check(level == 1 and not pic, _COPY, line, "Expected record group")
                self.block = field
            else:
                # A group must have a child. An elementary item cannot have one.
                _check(level > 1 and (level > previous_level) == previous_group,
                       _COPY, line, "Invalid field nesting")
            while groups and groups[-1][0] >= level:
                groups.pop()
            properties = {"level": level}
            if groups:
                properties["parent"] = groups[-1][1]
            previous_level = level
            previous_group = not pic
            seen.add(field)
            if pic:
                width = int(width or 1)
                self.fields[field] = (pic, width)
                properties.update(pic=pic, width=width)
            else:
                groups.append((level, field))
            self.graph.add_node(field, "field" if pic else "group", field,
                                properties=properties,
                                evidence_items=[evidence(_COPY, _COPY, line)])
            self.link(_COPY, "DECLARES", field, line)
        if not self.fields or previous_group:
            raise ValueError("Incomplete layout")

    def _table(self, name):
        rows = {}
        for line, text in self._rows(name):
            m = re.fullmatch(rf"([A-Z0-9]+),({_ID})", text)
            _check(m, name, line, "Expected key and alias")
            key, alias = m.groups()
            _check(key not in rows, name, line, "Duplicate key")
            rows[key] = (alias, line)
        _check(rows, name, 1, "Empty routing table")
        self.tables[name] = rows

    def _schedule(self, name):
        arity = {"FLOW": 1, "FIRST": 1, "ROUTE": 3, "BIND": 2,
                 "LAST": 1, "ONLINE": 1, "BATCH": 2}
        directives = {}
        bindings = {}
        for line, text in self._rows(name):
            tag, *args = text.split()
            tag = tag.upper()
            _check(arity.get(tag) == len(args) and all(re.fullmatch(_ID, x) for x in args),
                   name, line, "Invalid directive")
            if tag == "BIND":
                alias, unit = args
                _check(alias not in bindings, name, line, "Duplicate alias")
                bindings[alias] = unit + ".sql"
                self.link(name, "BINDS", bindings[alias], line, alias=alias)
            else:
                _check(tag not in directives, name, line, "Duplicate directive")
                directives[tag] = (line, args)
        _check(directives.keys() == arity.keys() - {"BIND"}, name, 1, "Incomplete flow")
        line, (flow,) = directives["FLOW"]
        flow = flow.upper()
        _check(flow not in self.flows, name, line, "Ambiguous flow")
        self.flows[flow] = (name, line)
        self.graph.add_node(name, "schedule", name, properties={"flow": flow},
                            evidence_items=[evidence(name, name, line)])
        for role in ("FIRST", "LAST", "ONLINE", "BATCH"):
            line, args = directives[role]
            suffix = ".sql" if role in ("FIRST", "LAST") else ".cob"
            props = {"role": role}
            if role == "BATCH":
                codes = args[0]
                _check(re.fullmatch("[A-Z0-9]+", codes) and len(set(codes)) == len(codes),
                       name, line, "Invalid batch codes")
                props["codes"] = codes
            self.link(name, "SCHEDULES", args[-1] + suffix, line, **props)

        line, (field, table, default) = directives["ROUTE"]
        field = field.lower()
        table += ".csv"
        self.link(name, "READS", field, line)
        self.link(name, "ROUTES", table, line, selector=field)
        _check(default in bindings, name, line, "Unbound default")
        self.link(name, "DEFAULTS_TO", bindings[default], line, alias=default)
        pic, width = self.fields[field]
        for key, (alias, row) in self.tables[table].items():
            _check(len(key) == width and (pic == "x" or key.isdigit()),
                   table, row, "Key incompatible with selector")
            _check(alias in bindings, table, row, "Unbound route")
            self.link(table, "MAPS_TO", bindings[alias], row,
                      key=key, alias=alias, schedule=name)


class _Token(NamedTuple):
    value: str
    line: int


# Keep literals intact and retain every non-space character, including errors.
_TOKEN = re.compile(rf"""(?<!\w)(?:'[^']*'|"[^"]*")(?!\w)|{_ID}|<=|>=|::|\$\$|\S""")
_COMPARE = {"=", "<", ">", "<=", ">="}
_MATH = {"+", "-", "*", "/"}


class _Parser:
    def __init__(self, inventory, name):
        self.db = inventory
        self.name = name
        tokens = []
        for line, text in inventory._rows(name):
            for word in _TOKEN.findall(text):
                value = word if word[0] in "\"'" else word.lower()
                tokens.append(_Token(value, line))
        self.tokens = iter(tokens)
        self.end = _Token("", len(inventory.lines[name]))
        self.current = next(self.tokens, self.end)

    @property
    def word(self):
        return self.current.value

    def require(self, ok, reason="Unexpected syntax"):
        _check(ok, self.name, self.current.line, reason)

    def take(self):
        token = self.current
        self.require(token.value)
        self.current = next(self.tokens, self.end)
        return token

    def accept(self, word):
        if self.word == word:
            self.take()
            return True
        return False

    def expect(self, *words):
        for word in words:
            self.require(self.accept(word), f"Expected {word}")

    def access(self, relation, token):
        self.db.link(self.name, relation, token.value, token.line)


class _Cobol(_Parser):
    def parse(self):
        program = _stem(self.name).lower()
        self.expect("identification", "division", ".", "program-id", ".", program, ".",
                    "data", "division", ".", "linkage", "section", ".")
        line = self.current.line
        self.expect("copy")
        copy = self._literal()
        self.require(copy == _COPY, "Unknown copybook")
        self.db.link(self.name, "COPIES", copy, line)
        self.expect(".", "procedure", "division", "using", self.db.block, ".")
        self._body()
        self.expect("goback", ".", "end", "program", program, ".")
        self.require(not self.word)

    def _literal(self):
        self.require(len(self.word) >= 2 and self.word[0] in "\"'")
        return self.take().value[1:-1]

    def _body(self):
        start = self.current
        while self.word not in ("else", "end-if", "when", "end-evaluate", "goback"):
            verb, line = self.take()
            if verb == "call":
                self.expect("static")
                target = self._literal()
                self.expect("using", self.db.block)
                self.db.link(self.name, "CALLS", target + ".cob", line)
            elif verb in ("move", "add", "subtract"):
                self._operand()
                self.expect("from" if verb == "subtract" else "to")
                dest = self.take()
                self.access("WRITES", dest)
                if verb != "move":
                    self.access("READS", dest)
            elif verb == "compute":
                self.access("WRITES", self.take())
                self.expect("=")
                self._arithmetic()
            elif verb == "if":
                self._condition()
                self._body()
                if self.accept("else"):
                    self._body()
                self.expect("end-if")
            elif verb == "evaluate":
                self._evaluate()
            else:
                raise ValueError(f"{self.name}:{line} Unsupported statement")
        self.require(self.current is not start, "Empty statement block")

    def _evaluate(self):
        tests = self.accept("true")
        if not tests:
            self.access("READS", self.take())
        self.require(self.word == "when")
        while self.accept("when"):
            if self.accept("other"):
                self._body()
                break
            if tests:
                self._condition()
            else:
                self._operand()
            self._body()
        self.expect("end-evaluate")

    def _condition(self):
        while True:
            if self.accept("("):
                self._condition()
                self.expect(")")
            else:
                self._arithmetic()
                if self.accept("is"):
                    self.accept("not")
                    self.expect("numeric")
                else:
                    self.accept("not")
                    self.require(self.word in _COMPARE)
                    self.take()
                    self._arithmetic()
            if not (self.accept("and") or self.accept("or")):
                return

    def _arithmetic(self):
        self._operand()
        while self.word in _MATH:
            self.take()
            self._operand()

    def _operand(self):
        if self.accept("function"):
            self.expect("mod", "(")
            self._arithmetic()
            self.expect(",")
            self._arithmetic()
            self.expect(")")
        elif self.word.startswith(('"', "'")):
            self._literal()
        elif self.word.isdigit() or self.word == "spaces":
            self.take()
        else:
            self.access("READS", self.take())


class _Sql(_Parser):
    def parse(self):
        self.expect("create", "function", _stem(self.name).lower())
        self.inputs = self._signature("READS")
        self.expect("returns", "table")
        outputs = self._signature("WRITES")
        self.require(self.inputs.isdisjoint(outputs), "Ambiguous parameter")
        self.expect("language", "sql", "immutable", "strict", "as", "$$", "select")
        self.require(self._list() == len(outputs), "Projection does not match result")
        self.expect("$$", ";")
        self.require(not self.word)

    def _column(self):
        self.require(len(self.word) > 2 and self.word.startswith('"'))
        text, line = self.take()
        return _Token(text[1:-1], line)

    def _signature(self, direction):
        self.expect("(")
        fields = set()
        while True:
            field = self._column()
            self.require(field.value not in fields, "Duplicate parameter")
            fields.add(field.value)
            self.access(direction, field)
            pic, _ = self.db.fields[field.value]
            self.expect("text" if pic == "x" else "bigint")
            if not self.accept(","):
                self.expect(")")
                return fields

    def _list(self):
        self._expression()
        count = 1
        while self.accept(","):
            self._expression()
            count += 1
        return count

    def _expression(self):
        # No precedence or value computation is needed for dependency extraction.
        self._term()
        while True:
            if self.word in _COMPARE or self.word in _MATH or self.word in ("and", "or"):
                self.take()
                self._term()
            elif self.word in ("not", "in"):
                self.accept("not")
                self.expect("in", "(")
                self._list()
                self.expect(")")
            else:
                return

    def _term(self):
        if self.word.startswith('"'):
            field = self._column()
            _check(field.value in self.inputs, self.name, field.line, "Unknown SQL input")
            self.access("READS", field)
        elif self.word.isdigit() or (self.word.startswith("'") and len(self.word) > 1):
            self.take()
        elif self.accept("("):
            self._expression()
            self.expect(")")
        elif self.accept("case"):
            self.require(self.word == "when")
            while self.accept("when"):
                self._expression()
                self.expect("then")
                self._expression()
            self.expect("else")
            self._expression()
            self.expect("end")
        elif self.word in ("least", "greatest", "coalesce", "nullif"):
            function = self.take().value
            self.expect("(")
            arity = self._list()
            self.require(arity == 2 if function == "nullif" else arity >= 2)
            self.expect(")")
        else:
            raise ValueError(f"{self.name}:{self.current.line} Unsupported SQL expression")
        if self.accept("::"):
            self.expect("bigint")


def _line(edge):
    return edge["evidence"][0]["line_start"]


def _ref(edge):
    return f"{_stem(edge['source'])}:{_line(edge)}"


def _trace(graph, flow, root, flow_line, entries):
    links = defaultdict(list)
    for edge in sorted(graph["edges"], key=_line):
        links[edge["source"], edge["relation"]].append(edge)

    schedule = {e["properties"]["role"]: e for e in links[root, "SCHEDULES"]}
    expected = tuple(_stem(schedule[role]["target"]) for role in ("ONLINE", "BATCH"))
    if entries != expected:
        raise ValueError("Entry IDs disagree with flow")

    paths = {root: [f"Root flow {flow} @{flow_line}"]}
    for role in ("ONLINE", "BATCH"):
        edge = schedule[role]
        paths[edge["target"]] = [f"{role} {_ref(edge)}"]
    route, = links[root, "ROUTES"]
    table = route["target"]
    paths[table] = [f"ROUTE {route['properties']['selector']} {_ref(route)}"]

    # Only a table row or default activates a binding. Keep all reasons
    # when several keys or the fallback reach the same routine.
    stages = defaultdict(list)
    for role in ("FIRST", "LAST"):
        edge = schedule[role]
        stages[edge["target"]].append(f"{role} {_ref(edge)}")
    bindings = {e["properties"]["alias"]: e for e in links[root, "BINDS"]}
    for edge in links[table, "MAPS_TO"] + links[root, "DEFAULTS_TO"]:
        props = edge["properties"]
        if props.get("schedule", root) != root:
            continue
        alias = props["alias"]
        rule = props.get("key", "default")
        stages[edge["target"]].append(
            f"{_ref(edge)} {rule} -> {alias} BIND {_ref(bindings[alias])}"
        )

    # Trace calls forward and data dependencies backward. Index writers
    # only from the current schedule's possible preparation steps.
    writers = defaultdict(list)
    for unit in stages:
        for write in links[unit, "WRITES"]:
            writers[write["target"]].append(write)
    pending = deque(paths)
    while pending:
        unit = pending.popleft()
        for call in links[unit, "CALLS"]:
            target = call["target"]
            if target not in paths:
                paths[target] = [f"CALLS {_ref(call)}"]
                pending.append(target)
        for read in links[unit, "READS"]:
            field = read["target"]
            for write in writers[field]:
                producer = write["source"]
                if producer not in paths:
                    paths[producer] = stages[producer] + [
                        f"WRITES {field} @{_line(write)} for {_ref(read)}"
                    ]
                    pending.append(producer)

    # An explicit schedule step runs even if its result is never consumed.
    for unit, reasons in stages.items():
        paths.setdefault(unit, reasons)
    return {_stem(name): paths[name] for name in sorted(paths, key=_stem)}


def select(files, layout, request, entries):
    """Validate the inventory and return its graph, sorted flow IDs and line trails."""
    if not isinstance(request, str) or not re.fullmatch(_ID, request):
        raise ValueError("Expected one flow name")
    if (not isinstance(entries, (tuple, list)) or len(entries) != 2
            or not all(isinstance(e, str) for e in entries) or entries[0] == entries[1]):
        raise ValueError("Expected distinct online and batch IDs")
    try:
        inventory = _Inventory(files, layout)
    except RecursionError as exc:
        raise ValueError("Unsupported source nesting depth") from exc
    flow = request.upper()
    if flow not in inventory.flows:
        raise ValueError("Missing flow")
    root, line = inventory.flows[flow]
    graph = inventory.graph.to_dict()
    paths = _trace(graph, flow, root, line, tuple(entries))
    return graph, list(paths), paths
