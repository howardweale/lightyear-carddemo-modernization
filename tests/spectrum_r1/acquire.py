"""CI-only acquisition of immutable public Spectrum fixture dependencies."""
from hashlib import sha256
import io
import json
import os
from pathlib import Path
import sys
from time import sleep
from urllib.error import HTTPError
from urllib.request import urlopen
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "src"))
from lightyear_spectrum.core import encode, safe_path


def members():
    channels = ("observation.json", "stdout.bin", "stderr.bin",
                "after/ACCTFILE.ascii.fb", "after/DALYREJS.ascii.fb",
                "after/DALYTRAN.ascii.fb", "after/TCATBALF.ascii.fb",
                "after/TRANFILE.ascii.fb", "after/XREFFILE.ascii.fb")
    return [f"W{case:02}/{repeat}/{channel}"
            for case in range(1, 17) for repeat in ("first", "second")
            for channel in channels if not (case == 16 and channel == "after/DALYTRAN.ascii.fb")]


def fetch(url, expected):
    if not url.startswith(("https://raw.githubusercontent.com/howardweale/lightyear-carddemo-modernization/",
                           "https://github.com/howardweale/lightyear-carddemo-modernization/releases/download/")):
        raise ValueError("unlisted-network-origin")
    for attempt in range(3):
        try:
            with urlopen(url, timeout=60) as response:
                raw = response.read(2_000_001)
        except HTTPError as error:
            if attempt == 2 or not (error.code == 429 or 500 <= error.code <= 599):
                raise
            sleep((5, 20)[attempt])
            continue
        if len(raw) > 2_000_000 or sha256(raw).hexdigest() != expected:
            raise ValueError("public-dependency-digest")
        return raw


def prepare(spec, get):
    pending = []
    for resource in spec["resources"]:
        item = resource["item"]
        safe_path(item["path"])
        raw = get(resource["url"], item["sha256"])
        if sha256(raw).hexdigest() != item["sha256"]:
            raise ValueError("public-dependency-digest")
        pending.append((item, raw))
    capture = spec["public_captures"]
    archive = get(capture["url"], capture["sha256"])
    if sha256(archive).hexdigest() != capture["sha256"]:
        raise ValueError("public-archive-digest")
    with ZipFile(io.BytesIO(archive)) as public:
        if len(public.namelist()) != len(set(public.namelist())):
            raise ValueError("duplicate-public-archive-member")
        # No extractall or unrestricted traversal. Only these 286 known public members.
        for member in members():
            info = public.getinfo(member)
            if info.file_size > 2_000_000:
                raise ValueError("oversize-public-member")
            raw = public.read(member)
            item = {"path": "work/inputs/receipts/POSTTRAN/" + member,
                    "kind": "visible-run-capture", "sha256": sha256(raw).hexdigest(),
                    "source": dict(capture["source_template"], artifact_member="observations/" + member)}
            pending.append((item, raw))
    pending.sort(key=lambda part: part[0]["path"])
    manifest = encode({"schema": "spectrum-acquisition/1", "items": [p[0] for p in pending]}) + b"\n"
    if sha256(manifest).hexdigest() != spec["runtime_manifest_sha256"]:
        raise ValueError("runtime-manifest-pin")
    return manifest, pending


def main():
    if os.environ.get("GITHUB_ACTIONS") != "true":
        raise ValueError("acquisition-is-ci-only")
    spec = json.loads(Path(__file__).with_name("acquisition.json").read_bytes())
    archive_bytes = None
    def get(url, expected):
        nonlocal archive_bytes
        raw = fetch(url, expected)
        if url == spec["public_captures"]["url"]:
            archive_bytes = raw
        return raw
    manifest, pending = prepare(spec, get)
    root = Path(os.environ["SPECTRUM_FIXTURE_ROOT"]).resolve()
    output = root / "outputs"
    output.mkdir(parents=True, exist_ok=True)
    # The complete pinned manifest exists before any source/capture is materialized.
    with (output / "ACQUISITION-MANIFEST").open("xb") as target:
        target.write(manifest)
    archive_target = Path(os.environ["SPECTRUM_PUBLIC_ARCHIVE"]).absolute()
    if not archive_target.is_relative_to(root):
        raise ValueError("archive-outside-fixture-root")
    archive_target.parent.mkdir(parents=True, exist_ok=True)
    with archive_target.open("xb") as target:
        target.write(archive_bytes)
    if sha256(archive_target.read_bytes()).hexdigest() != spec["public_captures"]["sha256"]:
        raise ValueError("public-archive-readback")
    for item, raw in pending:
        target = root / safe_path(item["path"])
        target.parent.mkdir(parents=True, exist_ok=True)
        with target.open("xb") as stream:
            stream.write(raw)
        if sha256(target.read_bytes()).hexdigest() != item["sha256"]:
            raise ValueError("post-acquisition-digest")
    print(json.dumps({"public_inputs": len(pending), "manifest_sha256": sha256(manifest).hexdigest()}))


if __name__ == "__main__":
    main()
