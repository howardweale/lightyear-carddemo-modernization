"""Conservative branch attribution for literal return-code assignments."""
from collections import Counter
import re


VERBS = {"MOVE", "COMPUTE", "ADD", "SUBTRACT", "MULTIPLY", "DIVIDE", "PERFORM", "CALL", "GO", "GOBACK",
         "READ", "WRITE", "REWRITE", "OPEN", "CLOSE", "SET", "DISPLAY", "CONTINUE", "EXIT", "STOP", "EXEC",
         "IF", "EVALUATE", "WHEN", "ELSE", "END-IF", "END-EVALUATE", "."}


def guarded_moves(program):
    moves = []
    for paragraph in program["paragraphs"]:
        tokens, stack, i = paragraph["tokens"], [], 0
        while i < len(tokens):
            value = tokens[i]["text"]
            if value in ("IF", "EVALUATE", "WHEN"):
                end = i + 1
                while end < len(tokens) and tokens[end]["text"] not in VERBS:
                    end += 1
                text = " ".join(t["text"] for t in tokens[i:end])
                if value == "WHEN":
                    stack = [item for item in stack if item[0] != "WHEN"]
                stack.append((value, text))
                i = end
                continue
            if value == "ELSE":
                if stack and stack[-1][0] == "IF":
                    stack[-1] = ("IF", "ELSE OF " + stack[-1][1])
            elif value == "END-IF":
                if stack and stack[-1][0] == "IF":
                    stack.pop()
            elif value == "END-EVALUATE":
                while stack:
                    if stack.pop()[0] == "EVALUATE":
                        break
            elif value == ".":
                stack.clear()
            elif value == "MOVE":
                end = i + 1
                while end < len(tokens) and tokens[end]["text"] not in VERBS:
                    end += 1
                text = " ".join(t["text"] for t in tokens[i:end])
                match = re.fullmatch(r"MOVE (ZERO|ZEROS|ZEROES|[+-]?\s*\d+|[A-Z][\w-]*) TO ([A-Z][\w-]*(?: [A-Z][\w-]*)*)", text)
                if match:
                    moves.append({"entry": paragraph["name"], "line": tokens[i]["line"], "file": tokens[i]["file"],
                                  "value": match[1].replace(" ", ""), "targets": match[2].split(),
                                  "guards": [item[1] for item in stack], "text": text})
                i = end
                continue
            i += 1
    # Multiple MOVE instructions on one source line cannot be distinguished
    # using the line-only trace. Keep them in dataflow, never branch proof.
    counts = Counter((m["file"], m["line"]) for m in moves)
    for move in moves:
        move["unambiguous_line"] = counts[(move["file"], move["line"])] == 1
    return moves


def return_assignments(program):
    moves = guarded_moves(program)
    carriers = {"RETURN-CODE"}
    while True:
        expanded = carriers | {m["value"] for m in moves if carriers.intersection(m["targets"]) and re.fullmatch(r"[A-Z][\w-]*", m["value"]) and m["value"] not in ("ZERO", "ZEROS", "ZEROES")}
        if expanded == carriers:
            break
        carriers = expanded
    result = []
    for move in moves:
        if carriers.intersection(move["targets"]) and move["unambiguous_line"]:
            if move["value"] in ("ZERO", "ZEROS", "ZEROES"):
                result.append({**move, "code": 0})
            elif re.fullmatch(r"[+-]?\d+", move["value"]):
                result.append({**move, "code": int(move["value"])})
    return result


def source_line_map(original, processed):
    def normalized(line):
        fixed = len(line) >= 7 and not line[:6].strip(" 0123456789")
        if fixed and line[6] in "*/":
            return ""
        return " ".join((line[7:72] if fixed else line).strip().split()).upper()

    source = [normalized(line) for line in original.decode().splitlines()]
    result, cursor, sql_anchor = {}, 0, None
    for number, line in enumerate(processed.decode().splitlines(), 1):
        if line.startswith("GIXSQL") and len(line) > 6 and line[6] != "*":
            if sql_anchor is not None:
                result[number] = sql_anchor
            continue
        text = " ".join((line[7:] if line.startswith("GIXSQL*") else line[7:72] if len(line) >= 7 and not line[:6].strip(" 0123456789") else line).strip().split()).upper()
        if not text:
            continue
        match = next((i for i in range(cursor, len(source)) if source[i] == text), None)
        if match is not None:
            result[number], cursor = match + 1, match + 1
            sql_anchor = match + 1 if line.startswith("GIXSQL*") else None
    return result


def executed_lines(program, files, workspace, probe_id):
    from pathlib import Path
    root = Path(workspace)
    trace = (root / "runs" / probe_id / "trace/trace.txt").read_text()
    values = {int(line) for name, line in re.findall(r"Program-Id:\s+(\S+).*?Line:\s+(\d+)", trace) if name == program["program"]}
    if program["sql"]:
        preprocessed = root / "builds/trace/esql-reference" / (program["program"] + ".cbsql")
        mapping = source_line_map(files[program["file"]], preprocessed.read_bytes())
        return {mapping[line] for line in values if line in mapping}
    return values


def executed_statements(program, files, workspace, probe_id):
    from pathlib import Path
    root = Path(workspace)
    trace = (root / "runs" / probe_id / "trace/trace.txt").read_text()
    rows = [(verb, int(line)) for name, verb, line in re.findall(
        r"Program-Id:\s+(\S+)\s+([A-Z][A-Z-]*)\s+Line:\s+(\d+)", trace) if name == program["program"]]
    if program["sql"]:
        path = root / "builds/trace/esql-reference" / (program["program"] + ".cbsql")
        mapping = source_line_map(files[program["file"]], path.read_bytes())
        rows = [(verb, mapping[line]) for verb, line in rows if line in mapping]
    return rows


def parameter_assignment(program, field, statements):
    """Most recent observed direct assignment to this returned field."""
    assignments = []
    observed = set(statements)
    for paragraph in program["paragraphs"]:
        tokens = paragraph["tokens"]
        for i, token in enumerate(tokens):
            verb = token["text"]
            if verb not in ("MOVE", "COMPUTE", "ADD", "SUBTRACT", "MULTIPLY", "DIVIDE") or (verb, token["line"]) not in observed:
                continue
            end = i + 1
            while end < len(tokens) and tokens[end]["text"] not in VERBS:
                end += 1
            body = [t["text"] for t in tokens[i + 1:end]]
            if verb == "COMPUTE":
                writes = body[:1]
            else:
                marker = next((j for j, word in enumerate(body) if word in ("TO", "GIVING", "FROM")), None)
                writes = body[marker + 1:] if marker is not None else []
            if field in writes:
                position = max(j for j, row in enumerate(statements) if row == (verb, token["line"]))
                assignments.append((position, paragraph["name"], verb, token["line"]))
    if not assignments:
        return None
    _, entry, verb, line = max(assignments)
    move = next((m for m in guarded_moves(program) if m["entry"] == entry and m["line"] == line), None)
    return {"entry": entry, "verb": verb, "line": line, "guards": move["guards"] if move else [],
            "value": move["value"] if move else None}


def parameter_writer(program, field, statements):
    assignment = parameter_assignment(program, field, statements)
    return assignment["entry"] if assignment else None
