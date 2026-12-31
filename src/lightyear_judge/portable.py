"""Assemble a reproducible, code-only offline verifier from reviewed sources."""
from hashlib import sha256
from io import BytesIO
from pathlib import Path
from zipfile import ZIP_STORED, ZipFile, ZipInfo


SOURCES = (
    "lightyear_common/settlement.py",
    "lightyear_common/settlement_proof.py",
    "lightyear_judge/settlement.py",
    "lightyear_judge/settlement_io.py",
)


def archive(files):
    """Zip named bytes with their checksums; the same files always give the same bytes."""
    files = dict(files)
    files["SHA256SUMS"] = "".join(
        f"{sha256(files[name]).hexdigest()}  {name}\n" for name in sorted(files)
    ).encode("ascii")
    output = BytesIO()
    with ZipFile(output, "w", compression=ZIP_STORED) as target:
        for name in sorted(files):
            entry = ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            entry.create_system = 3
            entry.external_attr = 0o100644 << 16
            target.writestr(entry, files[name])
    return output.getvalue()


def build():
    """Fixed allowlist, entry order, Unix attributes, timestamp and LF source."""
    root = Path(__file__).resolve().parents[1]
    files = {
        "__main__.py": (b"from lightyear_judge.settlement import main\n"
                        b"main(require_pin=True)\n"),
        "lightyear_common/__init__.py": b"",
        "lightyear_judge/__init__.py": b"",
    }
    for name in SOURCES:
        path = root / name
        if path.is_symlink() or not path.is_file() or path.resolve() != path:
            raise ValueError("Expected a regular verifier source")
        files[name] = path.read_bytes().replace(b"\r\n", b"\n")
    return archive(files)


def main():
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    payload = build()
    with args.destination.open("xb") as output:
        output.write(payload)
    print(sha256(payload).hexdigest())


if __name__ == "__main__":
    main()
