"""Run only Spectrum fixtures and record the command, interpreter and tested hashes."""
from collections import Counter
from hashlib import sha256
import io
import json
import os
from pathlib import Path
import sys
import unittest

REPO = Path(__file__).resolve().parents[2]
sys.path[:0] = [str(REPO / "src"), str(REPO / "tests")]


def main():
    def guard(event, _args):
        if event.startswith(("socket.", "subprocess.", "os.exec", "os.spawn")) or event == "os.system":
            raise RuntimeError("Spectrum offline fixtures forbid " + event)
    sys.addaudithook(guard)
    root = Path(os.environ["SPECTRUM_FIXTURE_ROOT"]).resolve()
    destination = Path(os.environ.get("SPECTRUM_RESULTS_PATH", root / "outputs/SPECTRUM-CI-RESULTS.json"))
    if destination.exists():
        raise ValueError("retain-existing-test-record")
    files = sorted((REPO / "src/lightyear_spectrum").glob("*.py")) + sorted(Path(__file__).parent.glob("*.py"))
    manifest_path = Path(os.environ.get("SPECTRUM_MANIFEST_PATH", root / "outputs/ACQUISITION-MANIFEST"))
    manifest = json.loads(manifest_path.read_bytes())
    hashes = {str(p.relative_to(REPO)).replace("\\", "/"): sha256(p.read_bytes()).hexdigest() for p in files}
    hashes.update({item["path"]: sha256((root / item["path"]).read_bytes()).hexdigest() for item in manifest["items"]})
    stream = io.StringIO()
    suite = unittest.defaultTestLoader.discover(str(Path(__file__).parent), pattern="test_*.py",
                                              top_level_dir=str(Path(__file__).parent))
    result = unittest.TextTestRunner(stream=stream, verbosity=2).run(suite)
    record = {"command": os.environ["SPECTRUM_TEST_COMMAND"],
              "python_path": sys.executable, "python_version": sys.version,
              "python_executable_sha256": sha256(Path(sys.executable).read_bytes()).hexdigest(),
              "manifest_sha256": sha256(manifest_path.read_bytes()).hexdigest(),
              "files_under_test": hashes, "tests": result.testsRun, "failures": len(result.failures),
              "errors": len(result.errors), "skipped": len(result.skipped),
              "successful": result.wasSuccessful(), "log": stream.getvalue(),
              "scope": "Only Spectrum public offline fixtures; local pass does not replace green CI"}
    if result.wasSuccessful():
        from lightyear_spectrum.public import build_public
        from spectrum_r1.fixture_support import inputs
        rows = build_public(inputs())
        record["catalog_states"] = dict(Counter(r["state"] for r in rows))
        record["claim_ids"] = sorted(r["claim_id"] for r in rows)
    destination.parent.mkdir(parents=True, exist_ok=True)
    with destination.open("x", encoding="utf8") as target:
        target.write(json.dumps(record, indent=2) + "\n")
    print(stream.getvalue())
    print(json.dumps({key: record[key] for key in ("tests", "failures", "errors", "successful")}))
    return 0 if record["successful"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
