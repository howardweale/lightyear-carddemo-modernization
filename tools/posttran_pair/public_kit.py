"""Verify only explicitly named public assets; never discover candidate inputs by scanning a tree."""
import os
from pathlib import Path
import stat
import json
from tools.posttran_pair.protocol import FREEZE, require, sha
from tools.posttran_pair.isolation import admit_static
from tools.posttran_pair.wire import exclusions


def leaf(root, name, expected):
    path = root / name
    require(path.resolve(strict=True) == root.resolve(strict=True) / name,"public-path")
    with os.fdopen(os.open(path, os.O_RDONLY | os.O_NONBLOCK | os.O_NOFOLLOW),"rb") as f:
        st = os.fstat(f.fileno())
        require(stat.S_ISREG(st.st_mode) and st.st_nlink == 1 and st.st_size <= 4*1024*1024, "public-leaf")
        raw = f.read(st.st_size+1)
    require(len(raw) == st.st_size and sha(raw) == expected, "public-pin")
    return raw


def verify(root):
    freeze = json.loads(leaf(root,"FREEZE.json",FREEZE))
    expected = dict(freeze["serializer_files"])
    expected.update({k:freeze[v] for k,v in (
        ("PUBLIC-TASK.txt","task_sha256"),("JAVA-IO.md","java_io_sha256"),("PUBLIC-DD.json","dd_sha256"),
        ("CONTEXT-MEMBERS.json","context_members_sha256"),("CURRENT-CONTEXT.json","context_sha256"),
        ("SOURCE-JOINS.json","source_joins_sha256"))})
    denied = exclusions()
    for name, pin in expected.items():
        require(pin not in denied,"private-implementation")
        leaf(root,name,pin)
    for channel,name in (("model-context","CURRENT-CONTEXT.json"),("graph-retrieval","projection.json")):
        admit_static(channel,leaf(root,name,expected[name]),denied)
    return expected
