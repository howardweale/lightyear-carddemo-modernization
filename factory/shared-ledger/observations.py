"""Reconstruct public sequences. Admit only exact, repeated observations."""
from copy import deepcopy
import json
import re

from lightyear_spectrum.core import Evidence, Refused, admit, settle_dependencies
from lightyear_spectrum.retrieval import Index
from packets import digest, encode, require

# These are source coordinates for the reviewed conditions, never a literal search.
BINDINGS = (
    ("61638:14", "13975:19", "47836:12", "45078:11", "13975:17"),
    ("61638:14", "61638:14", "47836:12", "45078:17", "58043:11"),
    ("61638:14", "29740:11", "06591:11", "61492:11", "47836:12"),
    ("79204:18", "29740:11", "61638:14", "24651:17", "24651:19"),
)
PERMIT = {
    "RR": "mrev free held state irev face bond speed stamp iseq ibase",
    "PP": "mrev held pool paid state irev stamp iseq ibase",
    "VV": "mrev held free state irev stamp iseq ibase",
    "BS": "mrev phase bseq bbase free pool",
    "BC": "mrev phase bseq bbase today paid",
}


def fields(layout):
    pairs = re.findall(r"^\s*0[34]\s+(cc-[a-z]+)\s+pic [x9]\((\d+)\)\.",
                       layout.decode("ascii"), re.M)
    # Only the first 37 elementary fields belong to the wire and preparation.
    wire = [(name, int(n)) for name, n in pairs[:37]]
    groups = [wire[:10], wire[10:23], wire[23:33], wire[33:]]
    require(len(dict(wire)) == 37 and [sum(dict(g).values()) for g in groups] == [34, 65, 40, 28],
            "wire layout")
    return groups


def join(group, values):
    require(len(group) == len(values) and all(isinstance(v, str) and len(v) == n
            and re.fullmatch("[A-Z0-9]+", v) for (_, n), v in zip(group, values)), "image width")
    return "".join(values)


def authorized(raw, reply, groups):
    """Compare changed field names with writer permissions, including refusals."""
    if len(raw) != 139 or not re.fullmatch("[A-Z]{4}[XRPVB][A-Z0-9]{105}", reply):
        return False
    if reply[4] == "X":
        return raw[34:] == reply[5:]
    allowed = PERMIT.get(reply[4] + raw[0])
    if not allowed:
        return False
    pos = 0
    changes = set()
    for name, n in groups[1] + groups[2]:
        if raw[34+pos:34+pos+n] != reply[5+pos:5+pos+n]:
            changes.add(name[3:])
        pos += n
    return pos == 105 and "mrev" in changes and changes <= set(allowed.split())


def materialize(data, sources, layout):
    groups = fields(layout)
    commands, merchants, items, aux = groups
    keys = [name for name, _ in merchants + items]
    require(len(data) == 4, "journey count")
    result = []
    for i, sequence in enumerate(data):
        mid = f"J{i+1:02}"
        merchant, slots = sequence["merchant"][:], deepcopy(sequence["items"])
        require(merchant[:2] == [mid, "ABCB"[i]] and len(sequence["steps"]) == 5, "public seed")
        require(all(v[:2] == [mid, k] and join(items, v) for k, v in slots.items()), "item keys")
        prefix = []
        for j, step in enumerate(sequence["steps"]):
            cmd = join(commands, step["command"])
            key = cmd[4:8]
            require(cmd[1:4] == mid and key in slots, "public key")
            raw = cmd + join(merchants, merchant) + join(items, slots[key])
            name, line = step["anchor"]
            stem, expected = BINDINGS[i][j].split(":")
            require(name == f"N{stem}.cob" and line == int(expected), "binding")
            code = sources[name].decode("ascii").splitlines()[line-1].strip().removesuffix(".")
            require(code == 'move "' + step["status"] + '" to cc-status', "source anchor")
            image = dict(zip(keys, merchant + slots[key], strict=True))
            require(step["set"].keys() <= image.keys(), "unknown write")
            image.update(step["set"])
            merchant = [image[k] for k, _ in merchants]
            slots[key] = [image[k] for k, _ in items]
            reply = step["status"] + step["writer"] + join(merchants, merchant) + join(items, slots[key])
            require(authorized(raw, reply, groups), "writer permission")
            label = f"V{len(result)+1:02}"
            result.append(dict(id=label, chain=mid, prefix=prefix[:], input=raw, reply=reply,
                               aux=join(aux, step["aux"]), anchor=[name, line],
                               entry="N82517" if cmd[0] in "SC" else "N46183"))
            prefix.append(label)
    require(len(set(x["input"] for x in result)) == 20 and
            len(set(x["reply"][:4] for x in result)) == 12 and
            set(x["reply"][4] for x in result) == set("XRPVB"), "public coverage")
    return result


def contract(rows, sources, passes):
    require(len(passes) == 2, "repeat count")
    admitted = []
    for n, row in enumerate(rows):
        label, mid = row["id"], row["chain"]
        name, line = row["anchor"]
        observations = [dict(aux=a[n], reply=r[n]) for a, r in passes]
        require(all(o == dict(aux=row["aux"], reply=row["reply"]) for o in observations),
                "unconfirmed public step " + label)
        prop = dict(claim_id=label, chain_id=mid, depends_on=row["prefix"],
                    program="PAYOUT", entry=row["entry"], case=label, condition=row["input"],
                    claim=row["reply"], scope="single decision with supplied preimage",
                    source=dict(file=name, line=line, sha256=digest(sources[name])),
                    observation=dict(channel="decision"), representation="ASCII",
                    applicability="exact inputs only")
        receipt = [dict(link_order=order, digest=digest(encode([row["input"], obs])))
                   for order, obs in zip(("ascending", "descending"), observations, strict=True)]
        admitted.append(admit(prop, Evidence(anchor=True, reviewed=True, witness=True,
                                             observations=observations, receipts=receipt)))
    settled = settle_dependencies(admitted)
    ids = [r["id"] for r in rows]
    require(len(ids) == 20 and all(r["state"] == "confirmed" for r in settled), "admission")
    catalog = Index(settled, {"PAYOUT": {"confirmed_ids": ids}})
    require({r["claim_id"]: (r["condition"], r["claim"], r["entry"]) for r in catalog.rows} ==
            {x["id"]: (x["input"], x["reply"], x["entry"]) for x in rows}, "indexed contents")
    # r1 interactive queries are scoped to STEP15. Use only the confirmed fixed export.
    try:
        catalog.retrieve(role="builder", query={"program": "PAYOUT", "entry": rows[0]["entry"]},
                         feedback=None, history=[], framing={})
    except Refused as exc:
        require(str(exc) == "query-scope", "unexpected live retrieval refusal")
    else:
        raise AssertionError("unexpected live retrieval")
    stale = deepcopy(settled)
    stale[0]["claim"] += "X"
    try:
        Index(stale, {})
    except Refused as exc:
        require(str(exc) == "stale-claim-content-hash", "stale control")
    else:
        raise AssertionError("stale evidence admitted")
    reduced = settle_dependencies(settled[1:])
    require({r["claim_id"] for r in reduced if r["state"] != "confirmed"} ==
            set(ids[1:5]), "prefix invalidation")
    return {"scope": "Repeated public decisions only. Prefix lists all prior steps in this chain.",
            "index_sha256": catalog.snapshot, "observations": rows,
            "admission": {r["claim_id"]: r["content_hash"] for r in settled}}


def observe(preparation, binaries, sources, layout, visible):
    data = json.loads(visible)
    rows = materialize(data, sources, layout)
    wrong = deepcopy(data)
    wrong[2]["steps"][3]["anchor"] = ["N61492.cob", 13]
    try:
        materialize(wrong, sources, layout)
    except ValueError as exc:
        require(str(exc) == "binding", "wrong anchor stage")
    else:
        raise AssertionError("wrong branch accepted")
    raw = [row["input"] for row in rows]
    passes = []
    for exe in binaries:
        aux = preparation.prepare(raw)
        replies = preparation.run(exe, raw, aux)
        require(len(aux) == len(replies) == len(raw), "public completeness")
        passes.append((aux, replies))
    result = contract(rows, sources, passes)
    altered = deepcopy(passes)
    altered[1][1][0] = "FAIL" + altered[1][1][0][4:]
    try:
        contract(rows, sources, altered)
    except ValueError as exc:
        require(str(exc) == "unconfirmed public step V01", "disagreement stage")
    else:
        raise AssertionError("conflicting evidence admitted")
    return result
