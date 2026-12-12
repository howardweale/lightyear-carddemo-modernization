"""COBOL source model. Unsupported storage clauses fail explicitly.

No compiler, process, network, or model calls occur in this stage. Source
locations always refer to the original files, including expanded COPY text.
"""
from dataclasses import dataclass, replace
from hashlib import sha256
import json
from pathlib import Path, PurePosixPath
import re
import tarfile


class ModelError(ValueError):
    pass


def canonical(value):
    return (json.dumps(value, sort_keys=True, ensure_ascii=True,
                       separators=(",", ":"), allow_nan=False) + "\n").encode("ascii")


def write_json(path, value):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_bytes(canonical(value))


def dependency_closure(model, roots):
    programs = {p["program"]: p for p in model["programs"]}
    todo, seen = list(roots), set()
    while todo:
        name = todo.pop()
        if name in seen or name not in programs:
            continue
        seen.add(name)
        todo.extend(c["target"].upper() for q in programs[name]["paragraphs"] for c in q["calls"] if not c["dynamic"])
    return sorted(seen)


def source_files(path):
    """Read ordinary source members; reject archive links and path escapes."""
    path = Path(path)
    if path.is_dir():
        files = {}
        for item in sorted(path.rglob("*")):
            if item.is_symlink():
                raise ModelError("source-link")
            if item.is_file():
                files[item.relative_to(path).as_posix()] = item.read_bytes()
        return files
    files = {}
    with tarfile.open(path, "r:*") as archive:
        for item in archive:
            name = item.name
            p = PurePosixPath(name)
            if (p.is_absolute() or "\\" in name or ":" in name
                    or any(x in ("", ".", "..") for x in name.split("/"))):
                raise ModelError("noncanonical-source-member")
            if item.isdir():
                continue
            if not item.isfile() or name in files:
                raise ModelError("source-link-or-duplicate")
            if item.size > 16 * 1024 * 1024 or sum(map(len, files.values())) + item.size > 128 * 1024 * 1024:
                raise ModelError("source-size-limit")
            files[name] = archive.extractfile(item).read()
    return dict(sorted(files.items()))


@dataclass(frozen=True)
class Token:
    text: str
    file: str
    line: int
    column: int
    via: tuple = ()
    fixed: bool = False


LEX = re.compile(r'==.*?==|(?:[XxNnBbZz]|[Nn][Xx])?"(?:[^"\n]|"")*"|(?:[XxNnBbZz]|[Nn][Xx])?\'(?:[^\'\n]|\'\')*\'|'
                 r'\d+\.\d+|[A-Za-z0-9_:][A-Za-z0-9_:\-]*|\*\*|>=|<=|<>|[^\s]', re.S)


def lex(raw, name, source_format="auto"):
    text = raw.decode("utf-8-sig", errors="strict")
    lines = text.splitlines()
    if source_format == "auto":
        significant = [x for x in lines if x.strip()][:40]
        source_format = "fixed" if significant and all(
            len(x) >= 7 and not x[:6].strip(" 0123456789") and x[6] in " */-Dd"
            for x in significant) else "free"
    tokens = []
    # Joining a continued literal happens before tokenization, preserving the
    # original opening quote's location, rather than inventing a second value.
    pieces, locations = [], []
    quote = None
    for number, rawline in enumerate(lines, 1):
        directive = re.search(r'>>\s*SOURCE\s+FORMAT\s+(?:IS\s+)?["\']?(FREE|FIXED)', rawline, re.I)
        if directive:
            source_format = directive[1].lower()
            continue
        continuation = source_format == "fixed" and len(rawline) > 6 and rawline[6] == "-"
        if source_format == "fixed":
            if len(rawline) <= 6 or rawline[6] in "*/":
                continue
            line, base = rawline[7:72], 7
        else:
            line, base = rawline, 0
        start = 0
        if continuation and quote:
            start = len(line) - len(line.lstrip())
            if start >= len(line) or line[start] != quote:
                raise ModelError(f"invalid-literal-continuation:{name}:{number}")
            start += 1
        elif not continuation or not pieces:
            pieces.append("\n")
            locations.append((number, base, source_format == "fixed"))
        i = start
        while i < len(line):
            char = line[i]
            if quote is None and line[i:i + 2] == "*>":
                break
            pieces.append(char)
            locations.append((number, base + i, source_format == "fixed"))
            if char in "\"'":
                if quote == char and i + 1 < len(line) and line[i + 1] == char:
                    i += 1
                    pieces.append(char)
                    locations.append((number, base + i, source_format == "fixed"))
                elif quote == char:
                    quote = None
                elif quote is None:
                    quote = char
            i += 1
        if quote and not (source_format == "fixed" and number < len(lines)
                          and len(lines[number]) > 6 and lines[number][6] == "-"):
            raise ModelError(f"unterminated-literal:{name}:{number}")
    joined = "".join(pieces)
    for match in LEX.finditer(joined):
        value = match[0]
        line, column, fixed = locations[match.start()]
        literal = re.match(r"^(?:[XxNnBbZz]|[Nn][Xx])?['\"]", value)
        tokens.append(Token(value if literal or value.startswith("==") else value.upper(), name, line, column, fixed=fixed))
    return tokens


def span(tokens):
    """A primary span plus all original fragments for COPY-expanded text."""
    if not tokens:
        return {}
    groups = {}
    for token in tokens:
        groups.setdefault(token.file, []).append(token.line)
    fragments = [{"file": file, "start": min(lines), "end": max(lines)}
                 for file, lines in sorted(groups.items())]
    return {"file": tokens[0].file, "start": tokens[0].line,
            "end": max(t.line for t in tokens if t.file == tokens[0].file),
            "fragments": fragments}


def words(tokens):
    return " ".join(t.text for t in tokens)


def declaration(field):
    """Render original data clauses without altering their storage semantics."""
    text = re.sub(r"(?<![\w-])([+-]) (\d)", r"\1\2", field["declaration"])
    if "picture" in field:
        text = re.sub(r"\b(PIC|PICTURE) (?:IS )?.*?(?= (?:USAGE|DISPLAY|COMP(?:UTATIONAL)?(?:-[1-5])?|BINARY|PACKED-DECIMAL|SIGN|VALUE|VALUES|OCCURS|REDEFINES|JUST|JUSTIFIED|BLANK|EXTERNAL|GLOBAL|NATIONAL)\b|$)",
                      lambda m: m[1] + " " + field["picture"], text)
    return text + "."


def expand(files, name, stack=(), via=()):
    if name in stack:
        raise ModelError("copy-cycle:" + " -> ".join((*stack, name)))
    tokens = [replace(t, via=via) for t in lex(files[name], name)]
    result, copies = [], []
    i = 0
    while i < len(tokens):
        if [t.text for t in tokens[i:i + 3]] == ["EXEC", "SQL", "INCLUDE"]:
            requested = tokens[i + 3].text.strip("\"'").upper()
            end = next((j for j in range(i + 4, len(tokens)) if tokens[j].text == "END-EXEC"), None)
            if end is None:
                raise ModelError("unterminated-sql-include")
            stop = end + 1 + (end + 1 < len(tokens) and tokens[end + 1].text == ".")
            candidates = [p for p in files if Path(p).stem.upper() == requested and Path(p).suffix.lower() == ".cpy"]
            if len(candidates) != 1:
                raise ModelError("sql-include-not-unique:" + requested)
            copied, nested = expand(files, candidates[0], (*stack, name), (*via, (name, tokens[i].line)))
            copies.append({"name": candidates[0], "source": span(tokens[i:stop]), "replacing": [], "sql_include": True})
            copies.extend(nested)
            result.extend(copied)
            i = stop
            continue
        if tokens[i].text != "COPY":
            result.append(tokens[i])
            i += 1
            continue
        end = next((j for j in range(i + 1, len(tokens)) if tokens[j].text == "."), None)
        if end is None:
            raise ModelError("unterminated-copy")
        directive = tokens[i:end + 1]
        requested = directive[1].text.strip("\"'").upper()
        candidates = [p for p in files if Path(p).stem.upper() == requested
                      and Path(p).suffix.lower() in (".cpy", ".copy", ".cob", ".cbl")]
        if len(candidates) != 1:
            raise ModelError(f"copy-not-unique:{requested}:{name}:{tokens[i].line}")
        copied, nested = expand(files, candidates[0], (*stack, name),
                                (*via, (name, tokens[i].line)))
        replacements = []
        if len(directive) > 3:
            if directive[2].text != "REPLACING":
                raise ModelError("unsupported-copy-library")
            j = 3
            while j < len(directive) - 1:
                if j + 2 >= len(directive) or directive[j + 1].text != "BY":
                    raise ModelError("unsupported-copy-replacing")
                old, new = directive[j].text, directive[j + 2].text
                pseudo = old.startswith("==")
                old, new = old.strip("=").strip(), new.strip("=").strip()
                replacements.append((old, new, pseudo))
                j += 3
        # Expand nested COPY first: an outer substitution also applies to
        # the nested library text, without rewriting its directive operands.
        for old, new, pseudo in replacements:
            changed = []
            k = 0
            old_parts = [m[0].upper() for m in LEX.finditer(old)]
            while k < len(copied):
                token = copied[k]
                value = token.text
                if pseudo and len(old_parts) > 1:
                    if [t.text.upper() for t in copied[k:k + len(old_parts)]] == old_parts:
                        changed.extend(replace(token, text=m[0]) for m in LEX.finditer(new))
                        k += len(old_parts)
                        continue
                elif pseudo:
                    value = re.sub(re.escape(old), lambda _: new, value, flags=re.I)
                elif value.upper() == old.upper():
                    value = new
                changed.extend(replace(token, text=m[0]) for m in LEX.finditer(value))
                k += 1
            copied = changed
        copies.append({"name": candidates[0], "source": span(directive),
                       "replacing": [list(r) for r in replacements]})
        copies.extend(nested)
        result.extend(copied)
        i = end + 1
    return result, copies


CLAUSES = {"USAGE", "DISPLAY", "COMP", "COMP-1", "COMP-2", "COMP-3", "COMP-4", "COMP-5",
           "COMPUTATIONAL", "COMPUTATIONAL-3", "BINARY", "PACKED-DECIMAL", "SIGN", "VALUE",
           "VALUES", "OCCURS", "REDEFINES", "SYNC", "SYNCHRONIZED", "JUST", "JUSTIFIED",
           "BLANK", "EXTERNAL", "GLOBAL", "INDEXED", "BASED", "POINTER", "NATIONAL"}


def picture_size(picture, usage="DISPLAY", separate=False):
    expanded = re.sub(r"(.)\((\d+)\)", lambda m: m[1] * int(m[2]), picture)
    if len(expanded) > 1_000_000:
        raise ModelError("picture-too-large")
    if re.search(r"[^S9AXNV PZ*+\-.,/0BCRDE$]", expanded):
        raise ModelError("unsupported-picture:" + picture)
    digits = sum(c in "9Z*" for c in expanded)
    scale = sum(c in "9Z*P" for c in expanded.split("V", 1)[1]) if "V" in expanded else 0
    if usage in ("COMP-3", "COMPUTATIONAL-3", "PACKED-DECIMAL"):
        if not digits or re.search(r"[^S9VP]", expanded):
            raise ModelError("invalid-packed-picture")
        size = (digits + 2) // 2
    elif usage in ("COMP", "COMP-4", "COMP-5", "BINARY", "COMPUTATIONAL"):
        if not 1 <= digits <= 18:
            raise ModelError("unsupported-binary-digits")
        size = 2 if digits <= 4 else 4 if digits <= 9 else 8
    elif usage == "COMP-1":
        size = 4
    elif usage == "COMP-2":
        size = 8
    elif usage in ("DISPLAY", "NATIONAL"):
        size = sum(c not in "SVP" for c in expanded) + int(separate and "S" in expanded)
        if usage == "NATIONAL" or "N" in expanded:
            size *= 2
    else:
        raise ModelError("unsupported-usage:" + usage)
    return {"bytes": size, "digits": digits, "scale": scale, "signed": "S" in expanded}


def data_model(tokens):
    entries, section, fd = [], None, None
    i = 0
    while i < len(tokens):
        value = tokens[i].text
        if i + 1 < len(tokens) and tokens[i + 1].text == "SECTION":
            section, fd = value, None
        if value in ("FD", "SD"):
            fd = tokens[i + 1].text
        is_level = value.isdigit() and len(value) == 2 and int(value) in (*range(1, 50), 66, 77, 78, 88)
        is_start = i == 0 or tokens[i - 1].line != tokens[i].line or tokens[i - 1].text == "."
        if not (is_level and is_start and i + 1 < len(tokens)):
            i += 1
            continue
        end = i + 2
        while end < len(tokens) and tokens[end].text != ".":
            if (tokens[end].text.isdigit() and len(tokens[end].text) == 2
                    and tokens[end].line != tokens[end - 1].line
                    and end + 1 < len(tokens) and re.fullmatch(r"[A-Z][A-Z0-9-]*", tokens[end + 1].text)):
                break
            end += 1
        chunk = tokens[i:end]
        raw = [t.text for t in chunk]
        level, name = int(value), raw[1]
        if level in (66, 78):
            raise ModelError(f"unsupported-level-{level}:{name}")
        if any(x in raw for x in ("SYNC", "SYNCHRONIZED", "BASED", "POINTER")):
            raise ModelError("unsupported-storage-clause:" + name)
        entry = {"id": len(entries), "level": level, "name": name, "section": section,
                 "fd": fd, "source": span(chunk), "declaration": words(chunk),
                 "children": [], "conditions": [], "occurs": {"min": 1, "max": 1}}
        if level == 88:
            if not entries:
                raise ModelError("orphan-condition")
            entries[-1]["conditions"].append({"name": name, "values": " ".join(raw[2:]), "source": span(chunk)})
            i = end + (end < len(tokens) and tokens[end].text == ".")
            continue
        if "PIC" in raw or "PICTURE" in raw:
            p = raw.index("PIC" if "PIC" in raw else "PICTURE") + 1
            if raw[p] == "IS":
                p += 1
            q = p
            while q < len(raw) and raw[q] not in CLAUSES:
                q += 1
            entry["picture"] = "".join(raw[p:q])
        entry["usage"] = next((x for x in raw[2:] if x in CLAUSES and
                               (x.startswith("COMP") or x in ("BINARY", "PACKED-DECIMAL", "NATIONAL", "DISPLAY"))), None)
        entry["separate_sign"] = "SEPARATE" in raw
        for keyword, key in (("REDEFINES", "redefines"), ("VALUE", "value")):
            if keyword in raw:
                entry[key] = " ".join(raw[raw.index(keyword) + 1:]) if key == "value" else raw[raw.index(keyword) + 1]
        if "OCCURS" in raw:
            p = raw.index("OCCURS") + 1
            low = int(raw[p])
            high = int(raw[p + 2]) if raw[p + 1:p + 2] == ["TO"] else low
            entry["occurs"] = {"min": low, "max": high}
            if "DEPENDING" in raw:
                p = raw.index("DEPENDING") + 1
                entry["occurs"]["depending_on"] = raw[p + (raw[p] == "ON")]
        entries.append(entry)
        i = end + (end < len(tokens) and tokens[end].text == ".")
    roots, stack = [], []
    for entry in entries:
        while stack and (entries[stack[-1]]["level"] >= entry["level"] or entry["level"] in (1, 77)):
            stack.pop()
        parent = stack[-1] if stack else None
        entry["parent"] = parent
        (roots if parent is None else entries[parent]["children"]).append(entry["id"])
        stack.append(entry["id"])

    def layout(ids, inherited="DISPLAY", base_min=0, base_max=0):
        cursor_min, cursor_max, seen = 0, 0, {}
        for key in ids:
            entry = entries[key]
            usage = entry["usage"] or inherited
            if "redefines" in entry:
                if entry["redefines"] not in seen:
                    raise ModelError("unknown-redefines:" + entry["name"])
                relative_min, relative_max = seen[entry["redefines"]]
            else:
                relative_min, relative_max = cursor_min, cursor_max
            entry.update(offset_min=base_min + relative_min, offset_max=base_max + relative_max,
                         effective_usage=usage)
            if "picture" in entry:
                pic = picture_size(entry["picture"], usage, entry["separate_sign"])
                entry.update(pic)
                unit_min = unit_max = pic["bytes"]
            elif usage in ("COMP-1", "COMP-2") and not entry["children"]:
                unit_min = unit_max = 4 if usage == "COMP-1" else 8
            else:
                unit_min, unit_max = layout(entry["children"], usage, entry["offset_min"], entry["offset_max"])
            entry.update(unit_min=unit_min, unit_max=unit_max,
                         size_min=unit_min * entry["occurs"]["min"],
                         size_max=unit_max * entry["occurs"]["max"])
            cursor_min = max(cursor_min, relative_min + entry["size_min"])
            cursor_max = max(cursor_max, relative_max + entry["size_max"])
            seen[entry["name"]] = (relative_min, relative_max)
        return cursor_min, cursor_max

    # Separate level-01 records have independent origins. REDEFINES roots
    # still share their preceding record's storage, but never concatenate it.
    for key in roots:
        entry = entries[key]
        usage = entry["usage"] or "DISPLAY"
        if "picture" in entry:
            pic = picture_size(entry["picture"], usage, entry["separate_sign"])
            entry.update(pic)
            low = high = pic["bytes"]
        else:
            if usage in ("COMP-1", "COMP-2") and not entry["children"]:
                low = high = 4 if usage == "COMP-1" else 8
            else:
                low, high = layout(entry["children"], usage)
        entry.update(offset_min=0, offset_max=0, effective_usage=usage, unit_min=low, unit_max=high,
                     size_min=low * entry["occurs"]["min"], size_max=high * entry["occurs"]["max"])
    return entries, roots


def procedure_model(tokens):
    paragraphs, sections, current, section = [], [], None, None
    headers = set()
    reserved = {"EXIT", "GOBACK", "CONTINUE", "STOP", "ELSE", "END-IF", "END-EVALUATE", "END-PERFORM"}
    for i, token in enumerate(tokens):
        if (not re.fullmatch(r"[A-Z0-9][A-Z0-9-]*", token.text) or token.text in reserved
                or token.text.startswith("END-") or token.fixed and token.column > 10):
            continue
        if not token.fixed and i and tokens[i - 1].text != ".":
            continue
        if i and tokens[i - 1].line == token.line:
            continue
        is_section = i + 2 < len(tokens) and tokens[i + 1].text == "SECTION" and tokens[i + 2].text == "."
        is_para = i + 1 < len(tokens) and tokens[i + 1].text == "."
        if not (is_section or is_para):
            continue
        if is_section:
            section = token.text
            sections.append({"name": section, "source": span(tokens[i:i + 3])})
            headers.update(range(i, i + 3))
        else:
            if current is not None:
                current["_end"] = i
            current = {"name": token.text, "section": section, "_start": i + 2,
                       "_header": i, "_end": len(tokens)}
            paragraphs.append(current)
            headers.update((i, i + 1))
    if not paragraphs and tokens:
        paragraphs.append({"name": "<entry>", "section": None, "_header": 0, "_start": 0, "_end": len(tokens)})
    elif paragraphs and any(i not in headers for i in range(paragraphs[0]["_header"])):
        paragraphs.insert(0, {"name": "<entry>", "section": None, "_header": 0, "_start": 0,
                              "_end": paragraphs[0]["_header"]})
    for paragraph in paragraphs:
        start, end = paragraph.pop("_start"), paragraph.pop("_end")
        body = tokens[start:end]
        paragraph["source"] = span(tokens[paragraph.pop("_header"):end])
        paragraph["text"] = words(body)
        paragraph["tokens"] = [{"text": t.text, "file": t.file, "line": t.line} for t in body]
        paragraph["io"], paragraph["sql"], paragraph["calls"], paragraph["return_codes"] = [], [], [], []
        j = 0
        while j < len(body):
            value = body[j].text
            if value == "EXEC" and j + 1 < len(body) and body[j + 1].text == "SQL":
                stop = next((k for k in range(j + 2, len(body)) if body[k].text == "END-EXEC"), None)
                if stop is None:
                    raise ModelError("unterminated-exec-sql")
                statement = body[j:stop + 1]
                paragraph["sql"].append({"text": words(statement), "source": span(statement)})
                j = stop + 1
                continue
            if value in ("OPEN", "CLOSE", "READ", "WRITE", "REWRITE", "DELETE", "START", "SORT", "RELEASE", "RETURN"):
                paragraph["io"].append({"verb": value, "operand": body[j + 1].text if j + 1 < len(body) else "",
                                        "source": span(body[j:j + 2])})
            if value == "CALL" and j + 1 < len(body):
                target = body[j + 1].text
                paragraph["calls"].append({"target": target.strip("\"'"), "dynamic": not target.startswith(("'", '"')),
                                           "source": span(body[j:j + 2])})
            if value == "RETURN-CODE":
                begin = max(0, max((k + 1 for k in range(j) if body[k].text == "."), default=0))
                snippet = body[begin:j + 1]
                verbs = [k for k in range(begin, j) if body[k].text in
                         ("MOVE", "COMPUTE", "ADD", "SUBTRACT", "MULTIPLY", "DIVIDE", "IF", "DISPLAY", "WHEN")]
                if verbs:
                    assignment = body[verbs[-1]:j + 1]
                    assignment_text = words(assignment)
                    if (assignment[0].text == "COMPUTE" or
                            re.search(r"\b(?:TO|FROM|GIVING)\b.*RETURN-CODE$", assignment_text)):
                        paragraph["return_codes"].append({"text": assignment_text, "source": span(assignment)})
            j += 1
    # Conservative reaching definitions: retain all assignments, their spans,
    # and unresolved paths; do not assert that a literal is an actual callee.
    all_text = words(tokens)
    for paragraph in paragraphs:
        for call in paragraph["calls"]:
            if call["dynamic"]:
                variable = re.escape(call["target"])
                paths = re.findall(r'\bMOVE\s+([^.;]+?)\s+TO\s+' + variable + r'\b', all_text)
                call["feeding_assignments"] = sorted(set(paths))
                call["resolution"] = "conservative-unresolved"
    return paragraphs, sections


def build_model(files, kit_files=None):
    programs, dependencies = [], set()
    profile = json.loads((kit_files or {}).get("REFERENCE-BUILD-PROFILE.json", b"{}"))
    flags = profile.get("cobc_argv_template", {}).get("prefix", [])
    if any(s.startswith("-fbinary-size=") and s != "-fbinary-size=2-4-8" for s in flags):
        raise ModelError("unqualified-binary-size-profile")
    byte_order = "big" if "-fbinary-byteorder=big-endian" in flags else "little"
    display_sign = "EBCDIC" if "-fsign=EBCDIC" in flags else "unqualified-embedded-sign"
    source_inventory = [{"file": name, "sha256": sha256(raw).hexdigest(),
                         "lines": len(raw.splitlines())} for name, raw in sorted(files.items())]
    for name in sorted(files):
        if Path(name).suffix.lower() not in (".cbl", ".cob", ".cobol"):
            continue
        original = lex(files[name], name)
        if not any(t.text == "PROGRAM-ID" for t in original):
            continue
        tokens, copies = expand(files, name)
        dependencies.update(c["name"] for c in copies)
        raw = [t.text for t in tokens]
        p = raw.index("PROGRAM-ID") + 1
        if raw[p] == ".":
            p += 1
        program = raw[p].strip("\"'")
        data = next((i for i in range(len(raw) - 1) if raw[i:i + 2] == ["DATA", "DIVISION"]), None)
        procedure = next((i for i in range(len(raw) - 1) if raw[i:i + 2] == ["PROCEDURE", "DIVISION"]), None)
        if data is None or procedure is None:
            raise ModelError("missing-division:" + name)
        proc_start = next(i for i in range(procedure, len(raw)) if raw[i] == ".") + 1
        fields, roots = data_model(tokens[data:procedure])
        for field in fields:
            field.update(binary_byte_order=byte_order, display_sign=display_sign)
        paragraphs, sections = procedure_model(tokens[proc_start:])
        selects = []
        for i in range(data):
            if raw[i] != "SELECT":
                continue
            end = next(j for j in range(i, data) if raw[j] == ".")
            stmt = raw[i:end]
            a = stmt.index("ASSIGN") + 1
            a += stmt[a] in ("TO", "IS")
            selects.append({"file": stmt[1], "dd": stmt[a].strip("\"'"), "text": " ".join(stmt),
                            "source": span(tokens[i:end + 1])})
        programs.append({"program": program, "file": name, "sha256": sha256(files[name]).hexdigest(),
                         "lines": len(files[name].splitlines()), "copies": copies, "fields": fields,
                         "records": roots, "files": selects, "paragraphs": paragraphs, "sections": sections,
                         "procedure_header": words(tokens[procedure:proc_start]),
                         "sql": "EXEC SQL" in words(original),
                         "data_declarations": [f["declaration"] + "." for f in fields]})
    manifests, bindings = [], []
    for name, raw in sorted({**files, **(kit_files or {})}.items()):
        if Path(name).name.upper() == "STEPS.TXT":
            for line, value in enumerate(raw.decode("utf-8").splitlines(), 1):
                if value.strip() and not value.startswith("#"):
                    step = {"text": value, "source": {"file": name, "start": line, "end": line}}
                    parts = value.split()
                    if len(parts) == 7:
                        step.update(order=parts[0], step=parts[1], program=parts[2], sql=parts[3] == "Y",
                                    reads=parts[4].split(","), writes=parts[5].split(","), return_codes=parts[6].split(","))
                    manifests.append(step)
        if Path(name).suffix.lower() in (".sh", ".env"):
            for line, value in enumerate(raw.decode("utf-8").splitlines(), 1):
                for match in re.finditer(r'\b(DD_[A-Za-z0-9_]+)=("[^"\n]*"|\'[^\'\n]*\'|[^\s;]+)', value):
                    bindings.append({"dd": match[1], "expression": match[2],
                                     "source": {"file": name, "start": line, "end": line}})
    copybooks = []
    for name in sorted(files):
        if Path(name).suffix.lower() == ".cpy":
            expanded, _ = expand(files, name)
            fields, _ = data_model(expanded)
            shape = [{key: f[key] for key in ("level", "picture", "usage", "separate_sign", "occurs") if key in f}
                     for f in fields]
            # Names do not distinguish two byte layouts. DEPENDING names are
            # normalized, while the count bounds and overlay flags remain.
            for item, field in zip(shape, fields):
                item["redefines"] = "redefines" in field
                item["occurs"] = {k: v for k, v in item["occurs"].items() if k != "depending_on"}
            own_tokens = lex(files[name], name)
            copybooks.append({"file": name, "shape_sha256": sha256(canonical(shape)).hexdigest(),
                              "source": span(own_tokens) if own_tokens else {"file": name, "start": 1, "end": 1}})
    return {"schema": "spectrum-gen/model/1", "source_files": source_inventory, "programs": programs,
            "job_steps": manifests, "dd_assignments": bindings, "copybooks": copybooks, "unused_copybooks": sorted(
                name for name in files if Path(name).suffix.lower() == ".cpy" and name not in dependencies),
            "representation": {"binary_byte_order": byte_order, "display_sign": display_sign}, "diagnostics": []}
