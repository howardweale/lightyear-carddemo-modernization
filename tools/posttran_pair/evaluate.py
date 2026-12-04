"""Evaluator-side capture of the 16 pinned public cases, with bounded public feedback."""
import base64
from pathlib import Path
import json
import os
from time import monotonic
from zipfile import ZipFile
from tools.posttran_pair.protocol import require, sha

PINS = {"public-fixtures.zip":"6d8bea917371d901877008abff66f251cac38be5221e817d1ece0f05f125125d",
        "PUBLIC-32-EXACT.zip":"8796fc2b2c88e9c5d8fcff810eb2732f24718d47066928708e778c63ddf2be99",
        "public-32.json":"575b7efb4927e354d5aa3c74abf7ea2ea63dd82d9197ed8454c50486f8fe2558"}


def load_cases(area, fb):
    from io import BytesIO
    assets = {k:(area/k).read_bytes() for k in PINS}
    require(all(sha(assets[k]) == v for k,v in PINS.items()), "public-evaluator-pins")
    rows = json.loads(assets["public-32.json"])["rows"]
    cases = {}
    with ZipFile(BytesIO(assets["public-fixtures.zip"])) as inputs, ZipFile(BytesIO(assets["PUBLIC-32-EXACT.zip"])) as outputs:
        catalog = json.loads(inputs.read("catalog.json"))["cases"]
        require(set(rows) == set(catalog) == set(fb.IDS), "public-cases")
        for case in fb.IDS:
            before = {dd:inputs.read(meta["member"]) for dd,meta in catalog[case]["dds"].items()}
            obs = rows[case]["observation"]
            prefix = f"{case}/first/"
            after = {dd:outputs.read(prefix+"after/"+dd+".cp037.fb") if obs["dds"][dd]["present"] else None
                     for dd in fb.WIDTH}
            for dd,raw in after.items():
                if raw is not None:
                    require(sha(raw)==obs["dds"][dd]["cp037_exchange_sha256"],"public-dd-join")
            after.update({k:outputs.read(prefix+k+".bin") for k in ("stdout","stderr")})
            require(all(sha(after[k]) == obs[k+"_sha256"] for k in ("stdout","stderr")),"public-stream-join")
            cases[case] = (before,after,obs["returncode"])
    return cases


def line_parts(raw):
    chunks = raw.split(b"\n")
    return [(x,True) for x in chunks[:-1]] + ([(chunks[-1],False)] if chunks[-1] else [])


def sample_side(fb,ch,raw,lf):
    if raw is None:
        return None
    side = {"bytes":len(raw)}
    if fb.sensitive(raw):
        return {**side,"redacted":True}
    if ch in fb.WIDTH:
        return {**side,"base64":base64.b64encode(raw).decode("ascii")}
    return {**side,"text":raw[:256].decode("latin-1"),"lf":lf,"clipped":len(raw)>256}


def public_feedback(fb, candidate, observations):
    require(set(observations)==set(fb.IDS),"public-population")
    row = dict(schema=fb.SCHEMA,kind="PUBLIC_DIVERGENCE",candidate_sha256=candidate,public_suite_sha256=fb.SUITE,
               answer_manifest_sha256=fb.KEY,outcomes="",exits={},samples=[],omitted={c:0 for c in fb.CHANNELS},truncated=False)
    samples = []
    for case in fb.IDS:
        expected,actual,rc,exit_code = observations[case]
        require(set(expected)==set(actual)==set(fb.CHANNELS),"six-dd-and-streams")
        if expected == actual and rc == exit_code:
            row["outcomes"]+="M"
            continue
        row["outcomes"]+="D"
        row["exits"][case]=[rc,exit_code]
        for ch in fb.CHANNELS:
            a,b = expected[ch],actual[ch]
            if a == b:
                continue
            if ch in fb.WIDTH:
                width = fb.WIDTH[ch]
                left = [((a or b"")[i:i+width],False) for i in range(0,len(a or b""),width)]
                right = [((b or b"")[i:i+width],False) for i in range(0,len(b or b""),width)]
            else:
                left,right = line_parts(a),line_parts(b)
            for i in range(max(1,len(left),len(right))):
                x = left[i] if i<len(left) else (None,False)
                y = right[i] if i<len(right) else (None,False)
                if x == y and (left or right):
                    continue
                sample = dict(case=case,channel=ch,index=i+1,
                              expected=sample_side(fb,ch,*x),actual=sample_side(fb,ch,*y))
                if ch in fb.WIDTH:
                    sample["file_bytes"]=[None if v is None else len(v) for v in (a,b)]
                # Bound memory as well as final serialized feedback.
                if len(samples)<fb.ROWS:
                    samples.append(sample)
                else:
                    row["omitted"][ch]+=1
    if row["outcomes"] == "M"*16:
        return 16,None
    for sample in samples:
        row["samples"].append(sample)
        if len(row["exits"])+len(row["samples"])>fb.ROWS or len(fb.ctl.canonical(row))>fb.CAP-256:
            row["samples"].pop()
            row["omitted"][sample["channel"]]+=1
    row["truncated"] = any(row["omitted"].values()) or any(
        side and (side.get("clipped") or side.get("redacted")) for sample in row["samples"]
        for side in (sample["expected"],sample["actual"]))
    return row["outcomes"].count("M"), fb.validate(row,candidate,fb.SUITE,"PUBLIC_DIVERGENCE")
