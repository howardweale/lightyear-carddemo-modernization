"""Prepare the exact publication outbox row; never publish or select between completions."""
import json
from tools.posttran_pair.protocol import HEX, canonical, fresh, require, sha


def queue_reviewed(directory, operation, completion_pin, asset, destination_pin):
    require(HEX.fullmatch(operation) and HEX.fullmatch(completion_pin) and HEX.fullmatch(destination_pin),
            "publication-pins")
    expected = canonical({"schema":"heldout-public-commitment/1","commitment_sha256":completion_pin})
    require(asset == expected,"asset-bytes")
    row = canonical({"schema":"posttran-publication-due/1","operation":operation,
                     "completion_sha256":completion_pin,"asset_sha256":sha(asset),"asset_bytes":len(asset),
                     "destination_sha256":destination_pin})
    # The pair-scoped outbox is provisioned separately. A prior valid row cannot be replaced.
    fresh(directory,"PUBLICATION-DUE.json",row)
    return sha(row)


def acknowledge(directory, asset, release_id, asset_id, published_at):
    original = json.loads((directory/"PUBLICATION-DUE.json").read_bytes())
    require(len(asset) == original["asset_bytes"] and sha(asset) == original["asset_sha256"], "published-asset")
    require(type(release_id) is int and type(asset_id) is int and min(release_id,asset_id)>0,"release-identity")
    from datetime import datetime
    require(datetime.fromisoformat(published_at.replace("Z","+00:00")).utcoffset() is not None,"publication-time")
    readback = canonical({"release_id":release_id,"asset_id":asset_id,"effective_at":published_at,"sha256":sha(asset)})
    fresh(directory,"PUBLICATION.json",readback)
    return sha(readback)
