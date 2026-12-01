import contextlib
import io
import json
from pathlib import Path
import sys
import types
import unittest
from unittest.mock import Mock, patch

# The clock and refusal paths use no WSL system calls.
if sys.platform == "win32":
    sys.modules["pwd"] = types.ModuleType("pwd")

import wsl_marker as probe


def sample_wire():
    def run_clock():
        probe.require_fresh(100, lambda: 97, lambda _: None)

    capture = io.StringIO()
    with patch.object(probe, "main", run_clock), contextlib.redirect_stdout(capture):
        if probe.run() != 2:
            raise AssertionError("wire fixture must refuse")
    return capture.getvalue().encode("ascii")


class FreshnessTests(unittest.TestCase):
    def test_accepted_boundaries(self):
        for readings, expected_wait in [
            ([98, 100], 2), ([99, 100], 1), ([100], None), ([115], None)
        ]:
            with self.subTest(readings=readings):
                clock = Mock(side_effect=readings)
                sleep = Mock()
                probe.require_fresh(100, clock, sleep)
                self.assertEqual(clock.call_count, len(readings))
                if expected_wait is None:
                    sleep.assert_not_called()
                else:
                    sleep.assert_called_once_with(expected_wait)

    def test_refusals(self):
        for readings, reason in [
            ([97], "clock-ahead"), ([99, 99], "clock-still-behind"),
            ([98, 116], "stale-message"), ([116], "stale-message")
        ]:
            with self.subTest(readings=readings):
                clock, sleep = Mock(side_effect=readings), Mock()
                with self.assertRaises(probe.ProbeRefusal) as caught:
                    probe.require_fresh(100, clock, sleep)
                self.assertEqual(probe.public_code(caught.exception), reason)
                self.assertEqual(sleep.call_count, len(readings) - 1)
                self.assertEqual(clock.call_count, len(readings))

    def test_noninteger_timestamp(self):
        for value in [None, True, 100.0, "100"]:
            with self.subTest(value=value):
                clock, sleep = Mock(), Mock()
                with self.assertRaisesRegex(probe.ProbeRefusal, "^timestamp-type$"):
                    probe.require_fresh(value, clock, sleep)
                clock.assert_not_called()
                sleep.assert_not_called()


class RefusalTests(unittest.TestCase):
    def test_wire_exact(self):
        self.assertEqual(sample_wire(), b'{"refusal":"clock-ahead"}\n')

    def test_exception_text_excluded(self):
        for exc, reason in [
            (ValueError("clock-ahead"), "observation-unavailable"),
            (probe.ProbeRefusal("host-path"), "observation-unavailable"),
            (probe.ProbeRefusal("consumer-obtained-write"), "consumer-obtained-write"),
            (PermissionError("private-path"), "probe-permission"),
            (FileNotFoundError("private-path"), "probe-missing"),
            (OSError("private-path"), "probe-os-error"),
            (json.JSONDecodeError("private", "private", 0), "marker-json"),
        ]:
            with self.subTest(reason=reason):
                with patch.object(probe, "main", side_effect=exc):
                    out, err = io.StringIO(), io.StringIO()
                    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
                        self.assertEqual(probe.run(), 2)
                    self.assertEqual(out.getvalue(), '{"refusal":"' + reason + '"}\n')
                    self.assertEqual(err.getvalue(), "")


if __name__ == "__main__":
    if len(sys.argv) == 3 and sys.argv[1] == "--wire-fixture":
        with Path(sys.argv[2]).open("xb") as stream:
            stream.write(sample_wire())
    else:
        unittest.main()
