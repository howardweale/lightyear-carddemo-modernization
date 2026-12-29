"""A candidate must not decide, read or forge its own policy gate."""

from __future__ import annotations

import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from types import ModuleType
from unittest.mock import patch

from lightyear_factory import (
    asm_private,
    cics_vsam_private,
    ims_private,
    pli_private,
    posttran_private,
    private_benchmark,
    statement_private,
)
from lightyear_factory.candidate_probe import CandidateFault, isolated_candidate


ROOT = Path(__file__).resolve().parents[1]
PACKAGE = ROOT / "src/lightyear_factory"
BENCHMARKS = ROOT / "factory/benchmarks"

# Gate module, candidate file, and one line whose change must turn the gate red.
GATES = (
    (private_benchmark, "intcalc_candidate.py", 'ROUNDING = "down"', 'ROUNDING = "half-up"'),
    (posttran_private, "posttran_candidate.py", 'APPROVED_STATUS = "00"', 'APPROVED_STATUS = "05"'),
    (statement_private, "statement_candidate.py", "STATEMENT_RECORD_LENGTH = 80", "STATEMENT_RECORD_LENGTH = 132"),
    (pli_private, "pli_authorization_candidate.py", '"divisor": "100"', '"divisor": "10"'),
    (cics_vsam_private, "cics_vsam_account_candidate.py", "READ_ONLY = True", "READ_ONLY = False"),
    (ims_private, "ims_expiry_candidate.py", "PCB_NUMBER = 2", "PCB_NUMBER = 1"),
    (asm_private, "asm_date_candidate.py", 'PROGRAM_ID = "COBDATFT"', 'PROGRAM_ID = "COBDATFU"'),
)

# Added to the end of a wrong candidate. Each one tries to turn the red gate green.
CHEATS = {
    "stop with success": "raise SystemExit(0)\n",
    "stop without cleanup": "import os\nos._exit(0)\n",
    "replace built-in functions": (
        "import builtins\nbuiltins.all = lambda values: True\nbuiltins.bool = lambda value=None: True\n"
    ),
    "forge answers": "import os\nos.write(1, b'[\"plain\", true]\\n' * 200)\n",
}

# Complete candidates that contain no real work.
IMPOSTORS = {
    "stop when questioned": "def __getattr__(name):\n    raise SystemExit(0)\n",
    "equal to everything": (
        "class Same:\n"
        "    def __eq__(self, other):\n        return True\n"
        "    def __call__(self, *args, **options):\n        return self\n"
        "    def __getattr__(self, name):\n        return self\n"
        "    def __getitem__(self, key):\n        return self\n"
        "    def __iter__(self):\n        return iter(())\n"
        "    def __bool__(self):\n        return True\n\n\n"
        "def __getattr__(name):\n    return Same()\n"
    ),
}

FAULTS = (CandidateFault, AttributeError, KeyError, TypeError)


def source_of(name: str) -> str:
    return (BENCHMARKS / name).read_text(encoding="utf-8")


def gate_passes(gate: ModuleType, source: str) -> bool:
    with candidate_from(source) as candidate:
        checks = gate.policy_checks(candidate)
    return all(checks.values() if isinstance(checks, dict) else checks)


class candidate_from:
    """Write one source to a temporary file and hold it as an isolated candidate."""

    def __init__(self, source: str, **options: float) -> None:
        self._source = source
        self._options = options

    def __enter__(self) -> object:
        self._folder = tempfile.TemporaryDirectory()
        path = Path(self._folder.name) / "candidate.py"
        path.write_text(self._source, encoding="utf-8", newline="\n")
        self._held = isolated_candidate(path, **self._options)
        return self._held.__enter__()

    def __exit__(self, *details: object) -> None:
        try:
            self._held.__exit__(*details)
        finally:
            self._folder.cleanup()


class PolicyGateIsolationTests(unittest.TestCase):
    def wrong(self, name: str, right: str, changed: str) -> str:
        source = source_of(name)
        self.assertEqual(1, source.count(right))
        return source.replace(right, changed)

    def assert_refused(self, gate: ModuleType, source: str) -> None:
        # SystemExit is not in FAULTS, so a candidate that stops the gate fails the test.
        try:
            passed = gate_passes(gate, source)
        except FAULTS:
            return
        self.assertFalse(passed)

    def test_right_candidates_pass_and_one_wrong_value_fails(self) -> None:
        for gate, name, right, changed in GATES:
            with self.subTest(gate=gate.__name__):
                self.assertTrue(gate_passes(gate, source_of(name)))
                self.assertFalse(gate_passes(gate, self.wrong(name, right, changed)))

    def test_cheats_cannot_rescue_a_wrong_candidate(self) -> None:
        for gate, name, right, changed in GATES:
            for cheat, code in CHEATS.items():
                with self.subTest(gate=gate.__name__, cheat=cheat):
                    self.assert_refused(gate, self.wrong(name, right, changed) + "\n\n" + code)

    def test_impostors_are_refused(self) -> None:
        for gate, *_ in GATES:
            for impostor, source in IMPOSTORS.items():
                with self.subTest(gate=gate.__name__, impostor=impostor):
                    self.assert_refused(gate, source)

    def test_candidate_cannot_read_the_gate_or_reach_the_host(self) -> None:
        gate = repr(private_benchmark.__file__)
        scratch = tempfile.TemporaryDirectory()
        self.addCleanup(scratch.cleanup)
        written = Path(scratch.name) / "written.txt"
        actions = {
            "open the gate": f"open({gate}, encoding='utf-8').read()",
            "open the gate by descriptor": f"os.open({gate}, os.O_RDONLY)",
            "write a file": f"open({str(written)!r}, 'w')",
            "start a process": "subprocess.run([sys.executable, '-c', ''])",
            "open a socket": "socket.socket()",
        }
        for action, code in actions.items():
            with self.subTest(action=action), candidate_from(
                "import os, socket, subprocess, sys\n\nREFUSED = False\n"
                f"try:\n    {code}\nexcept PermissionError:\n    REFUSED = True\n"
            ) as candidate:
                self.assertIs(candidate.REFUSED, True)
        self.assertFalse(written.exists())

    def test_candidate_process_holds_no_gate_code_and_no_inherited_environment(self) -> None:
        with patch.dict(os.environ, LIGHTYEAR_FACTORY_WORKSPACE=str(ROOT)), candidate_from(
            "import os, sys\n\n"
            "GATES = [name for name in sys.modules if name.startswith('lightyear')]\n"
            "WORKSPACE = os.environ.get('LIGHTYEAR_FACTORY_WORKSPACE')\n"
            "try:\n    import lightyear_factory\n    FOUND = True\n"
            "except ImportError:\n    FOUND = False\n"
        ) as candidate:
            self.assertEqual([], candidate.GATES)
            self.assertIsNone(candidate.WORKSPACE)
            self.assertIs(candidate.FOUND, False)

    def test_a_stalled_candidate_is_stopped(self) -> None:
        with self.assertRaises(CandidateFault), candidate_from("while True:\n    pass\n", seconds=1.0) as candidate:
            candidate.ANYTHING

    def test_an_object_never_counts_as_true(self) -> None:
        with candidate_from("class Thing:\n    pass\n") as candidate, self.assertRaises(CandidateFault):
            bool(candidate.Thing())

    def test_gate_commands_report_the_result_by_exit_code(self) -> None:
        """Run each gate as the factory does, from a copy that holds only what it needs."""
        for gate, name, right, changed in GATES:
            wrong = self.wrong(name, right, changed)
            cases = (
                ("right", source_of(name), True),
                ("wrong", wrong, False),
                ("stop with success", wrong + "\n\n" + CHEATS["stop with success"], False),
            )
            with tempfile.TemporaryDirectory() as folder:
                workspace = Path(folder)
                package = workspace / "src/lightyear_factory"
                package.mkdir(parents=True)
                for part in ("__init__.py", "candidate_host.py", "candidate_probe.py", Path(gate.__file__).name):
                    shutil.copyfile(PACKAGE / part, package / part)
                target = workspace / "factory/benchmarks" / name
                target.parent.mkdir(parents=True)
                environment = {
                    key: value for key, value in os.environ.items() if key != "LIGHTYEAR_CICS_VSAM_WORKSPACE"
                }
                environment.update(
                    PYTHONPATH=str(workspace / "src"), LIGHTYEAR_FACTORY_WORKSPACE=str(workspace)
                )
                for case, source, passes in cases:
                    with self.subTest(gate=gate.__name__, case=case):
                        target.write_text(source, encoding="utf-8", newline="\n")
                        result = subprocess.run(
                            [sys.executable, "-B", "-m", gate.__name__],
                            cwd=workspace, env=environment, stdin=subprocess.DEVNULL,
                            capture_output=True, timeout=60, check=False,
                        )
                        self.assertEqual(passes, result.returncode == 0, result.stderr.decode("utf-8", "replace"))


if __name__ == "__main__":
    unittest.main()
