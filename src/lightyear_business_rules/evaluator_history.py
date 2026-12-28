"""Answer for an older rule receipt with the code that issued it, read from Git history.

A receipt stores a fingerprint of its evaluator but no commit. ``RECORDED`` maps
each fingerprint used by a stored receipt to a commit on ``main``, so the evaluator
can be edited without keeping another copy of the old code beside it.
"""
from dataclasses import dataclass
from hashlib import sha256
from io import BytesIO
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from types import MappingProxyType
from zipfile import ZipFile

from lightyear_control_tower.decisions import digest

from .language import RuleError, require

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = Path("src/lightyear_business_rules")
MAIN = "refs/remotes/origin/main"
GIT_SECONDS = 120
RUN_SECONDS = 600

FIRST_FILES = ("__init__.py", "engine.py", "language.py")
FILES = (*FIRST_FILES, "strength.py")
FIRST = "eabd0343505d3a150d3ebe8de729084e2b1f787799816c0f5df44f44e84b00fb"
SECOND = "b06ad93c8f5abbacbd0f2068b6bd9d5810936210de29f0dbd03bf31f7ad652ea"
THIRD = "5898d37cfce225f822ba0ff30ea13c906975db9ecec013c73bc95855853f28eb"


@dataclass(frozen=True)
class Evaluator:
    """Where to find the code behind a fingerprint.

    ``superseded`` means today's evaluator is meant to answer differently. When it
    is false, today's evaluator must still give the same answers.
    """

    commit: str
    files: tuple[str, ...]
    superseded: bool


RECORDED = MappingProxyType({
    FIRST: Evaluator("46b94ba15c3e9e4cea7186e63b69aa924f4528aa", FIRST_FILES, superseded=True),
    SECOND: Evaluator("dcec1b1d5427cdacd62dc01e4f0b1b258f17226b", FILES, superseded=True),
    THIRD: Evaluator("c56b17488663e97a0f229083d65db221718cc9e9", FILES, superseded=False),
})

# Runs in a separate process, with only the recorded commit's own source to import.
RUNNER = """
import json, sys
from pathlib import Path
source = Path(sys.argv[1]).resolve()
sys.path.insert(0, str(source))
from lightyear_business_rules import engine
asked = json.load(sys.stdin)
signed, key = asked["signed"], asked["public_key"].encode("ascii")
if "original_receipt" in signed:
    answers = engine.assessment_body(signed["original_receipt"], signed["mutation_assessment"], key)
else:
    answers = {**engine.check(asked["rules"], asked["records"], visibility=signed["visibility"]),
               "evaluator_sha256": engine.implementation_hash()}
for name, module in list(sys.modules.items()):
    if name.startswith(("lightyear_", "carddemo_")) and not Path(module.__file__).resolve().is_relative_to(source):
        raise SystemExit("code from outside the recorded commit was loaded")
json.dump(answers, sys.stdout)
"""


def code_fingerprint(folder, files=FILES, copies=MappingProxyType({})):
    """Hash the evaluator files in a folder; ``copies`` names a kept copy to read instead."""
    # Git may write CRLF on Windows; line endings do not alter Python semantics.
    return digest({name: sha256((folder / copies.get(name, name)).read_bytes().replace(b"\r\n", b"\n")).hexdigest()
                   for name in files})


def recorded_evaluator(fingerprint):
    """Return the recorded evaluator for a fingerprint, or refuse an unknown one."""
    require(fingerprint in RECORDED, "evaluator-not-recorded")
    return RECORDED[fingerprint]


def has_history():
    """Say whether this source is a Git checkout, as opposed to a plain download."""
    return (ROOT / ".git").exists()


def recorded_answers(signed, rules, records, public_key):
    """Return what the recorded commit's own code answers for a receipt's content.

    Missing history is a failure. So is a commit that is not on ``main`` or whose
    code does not have the fingerprint in the receipt.
    """
    fingerprint = signed.get("evaluator_sha256")
    evaluator = recorded_evaluator(fingerprint)
    on_main = _git("merge-base", "--is-ancestor", evaluator.commit, MAIN)
    require(on_main.returncode in {0, 1}, "evaluator-history-missing")
    require(on_main.returncode == 0, "evaluator-commit-not-on-main")
    archive = _git("archive", "-0", "--format=zip", evaluator.commit, "src")
    require(archive.returncode == 0, "evaluator-history-missing")
    with tempfile.TemporaryDirectory() as folder:
        with ZipFile(BytesIO(archive.stdout)) as source:
            source.extractall(folder)
        require(code_fingerprint(Path(folder) / PACKAGE, evaluator.files) == fingerprint, "evaluator-code-mismatch")
        return _run(Path(folder), dict(signed=signed, rules=rules, records=records,
                                       public_key=public_key.decode("ascii")))


def _git(*arguments):
    """Run one Git command on this checkout, ignoring any Git settings in the environment."""
    environment = {name: value for name, value in os.environ.items() if not name.startswith("GIT_")}
    try:
        return subprocess.run(["git", "--no-replace-objects", "-C", str(ROOT), *arguments], env=environment,
                              stdin=subprocess.DEVNULL, capture_output=True, timeout=GIT_SECONDS, check=False)
    except (OSError, subprocess.TimeoutExpired) as error:
        raise RuleError("evaluator-history-missing") from error


def _run(folder, asked):
    """Ask the extracted code for its answers. Its error text may hold record values, so it is not shown."""
    environment = {name: value for name, value in os.environ.items() if not name.startswith("PYTHON")}
    try:
        finished = subprocess.run([sys.executable, "-P", "-B", "-c", RUNNER, str(folder / "src")], env=environment,
                                  cwd=folder, input=json.dumps(asked).encode("ascii"), capture_output=True,
                                  timeout=RUN_SECONDS, check=False)
    except subprocess.TimeoutExpired:
        raise RuleError("evaluator-run-timed-out") from None
    require(finished.returncode == 0, "evaluator-run-failed")
    return json.loads(finished.stdout)
