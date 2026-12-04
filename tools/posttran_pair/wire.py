"""All public wire construction enters through this boundary before a send can be reserved."""
from pathlib import Path
import json
from tools.posttran_pair.protocol import HEX, require, sha
from tools.posttran_pair.isolation import admit_lineage, admit_static

EXCLUSIONS = "0a176ab2d79c157aa373c2d5321860ac1869dd9ddc2000fbf8fbd599bb1d27e5"


def exclusions():
    raw = Path(__file__).with_name("exclusions.json").read_bytes()
    require(sha(raw) == EXCLUSIONS, "exclusions-pin")
    return frozenset(json.loads(raw)["forbidden_content"])


def serialize(public_kit, serializer, arm, slot, values, operation, parents, events, trusted):
    denied = exclusions()
    admit_static("model-context", (public_kit/"CURRENT-CONTEXT.json").read_bytes(), denied)
    admit_static("graph-retrieval", (public_kit/"projection.json").read_bytes(), denied)
    # Pin actual modules before import in the supervisor, never import from a candidate path.
    require(arm in ("graph-on","graph-off") and HEX.fullmatch(operation), "pair-identity")
    require(Path(serializer.__file__).resolve() == (public_kit/"serializer.py").resolve(), "serializer-root")
    require(set(parents) == set(values), "artifact-provenance")
    expected_kinds = {"source":"provider-source","plan":"provider-plan","analysis":"provider-analysis",
                      "history":"score-history","feedback":"public-evaluation"}
    for key, value in values.items():
        # Strings are stored as exact UTF-8; structured artifacts use frozen controller canonical JSON.
        raw = value.encode("utf-8") if isinstance(value,str) else serializer.c.canonical(value)
        require(sha(raw) == admit_lineage(parents[key], arm, operation, events, trusted, denied), "artifact-content")
        require(key in expected_kinds and events[parents[key]]["kind"] == expected_kinds[key], "artifact-kind")
    return serializer.serialize({"graph-on":"on","graph-off":"off"}[arm],slot,values)
