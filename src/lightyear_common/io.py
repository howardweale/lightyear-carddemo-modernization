from __future__ import annotations

import hashlib
import json
import os
import stat
from contextlib import contextmanager
from pathlib import Path
from typing import Any


def normalize_logical_source(raw: bytes) -> bytes:
    """Return a platform-neutral logical source representation.

    Source-control transports may materialize the same text with LF, CRLF, or
    legacy CR line endings. Semantic identity is based on LF while the raw hash
    remains available for forensic chain-of-custody evidence.
    """

    return raw.replace(b"\r\n", b"\n").replace(b"\r", b"\n")


def source_hashes(path: Path) -> tuple[str, str]:
    raw = path.read_bytes()
    logical = normalize_logical_source(raw)
    return hashlib.sha256(logical).hexdigest(), hashlib.sha256(raw).hexdigest()


def write_text(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(content)


def write_json(path: Path, payload: Any) -> None:
    write_text(path, json.dumps(payload, indent=2, sort_keys=True) + "\n")


# A single regular-file boundary for Tower and standalone offline readers.
# Windows delete sharing does not make a live mutable source safe to consume.
@contextmanager
def regular_reader(path):
    if os.name == "nt":
        import ctypes
        import msvcrt
        from ctypes import wintypes

        api = ctypes.WinDLL("kernel32", use_last_error=True)
        create = api.CreateFileW
        create.argtypes = [
            wintypes.LPCWSTR,
            wintypes.DWORD,
            wintypes.DWORD,
            wintypes.LPVOID,
            wintypes.DWORD,
            wintypes.DWORD,
            wintypes.HANDLE,
        ]
        create.restype = wintypes.HANDLE
        # READ | WRITE | DELETE sharing; OPEN_REPARSE_POINT refuses following links.
        handle = create(str(path), 0x80000000, 7, None, 3, 0x00200000, None)
        if handle == wintypes.HANDLE(-1).value:
            raise ctypes.WinError(ctypes.get_last_error())
        try:
            fd = msvcrt.open_osfhandle(handle, os.O_RDONLY | os.O_BINARY)
        except BaseException:
            close = api.CloseHandle
            close.argtypes = [wintypes.HANDLE]
            close(handle)
            raise
    else:
        fd = os.open(path, os.O_RDONLY | os.O_NONBLOCK | os.O_NOFOLLOW)
    try:
        info = os.fstat(fd)
        if (
            not stat.S_ISREG(info.st_mode)
            or getattr(info, "st_file_attributes", 0) & 0x400
        ):
            raise ValueError("Only regular, non-reparse evidence files are allowed")
        with os.fdopen(fd, "rb") as stream:
            fd = None
            yield stream
    finally:
        if fd is not None:
            os.close(fd)


def read_bounded(path, limit=8 * 1024 * 1024):
    with regular_reader(path) as stream:
        value = stream.read(limit + 1)
    if len(value) > limit:
        raise ValueError("Evidence exceeds size bound")
    return value


def strict_json(raw):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("Duplicate JSON field")
            result[key] = value
        return result

    return json.loads(
        raw,
        object_pairs_hook=unique,
        parse_constant=lambda _: (_ for _ in ()).throw(ValueError("Nonfinite JSON")),
    )
