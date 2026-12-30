"""One exact way to turn data into bytes for a hash or a signature.

Each option changes the bytes, and changed bytes break every hash or signature
made over the old ones. New records use the defaults. Pass an option only to
reproduce the bytes of records that already use it.
"""

from __future__ import annotations

import hashlib
import json
from collections.abc import Collection
from typing import Any


def canonical_bytes(
    value: Any, *, ascii_only: bool = True, allow_nan: bool = False, newline: bool = False
) -> bytes:
    """Return compact JSON with sorted keys. By default refuse NaN and infinity."""
    text = json.dumps(
        value, sort_keys=True, separators=(",", ":"), ensure_ascii=ascii_only, allow_nan=allow_nan
    )
    return text.encode("utf-8") + (b"\n" if newline else b"")


def canonical_digest(value: Any, *, without: Collection[str] | None = None, **options: bool) -> str:
    """Return the SHA-256 of the canonical bytes, leaving out the named top-level keys."""
    if without is not None:
        value = {key: item for key, item in value.items() if key not in without}
    return hashlib.sha256(canonical_bytes(value, **options)).hexdigest()
