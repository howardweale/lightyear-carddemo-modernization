"""Every command the data and runtime tools offer must have a function behind it."""
import argparse
import contextlib
import io
import json
import unittest
from unittest import mock

from lightyear_data import cli as data_cli
from lightyear_runtime import cli as runtime_cli


def offered(parser):
    """The commands a tool accepts on its command line."""
    action = next(a for a in parser._actions if isinstance(a, argparse._SubParsersAction))
    return set(action.choices)


class CommandTableTests(unittest.TestCase):
    def test_every_offered_command_has_a_function(self):
        self.assertEqual(offered(data_cli.parser()), set(data_cli.COMMANDS))
        self.assertEqual(offered(runtime_cli.build_parser()), set(runtime_cli.COMMANDS))

    def test_data_tool_prints_the_result_and_reports_failure(self):
        for status, code in (("passed", 0), ("failed", 1)):
            shown = io.StringIO()
            with mock.patch.dict(data_cli.COMMANDS, {"validate": lambda args, status=status: {"status": status}}), \
                    contextlib.redirect_stdout(shown):
                self.assertEqual(code, data_cli.main(["validate"]))
            self.assertEqual({"status": status}, json.loads(shown.getvalue()))

    def test_runtime_tool_returns_the_exit_code_of_the_command(self):
        with mock.patch.dict(runtime_cli.COMMANDS, {"validate": lambda args: 1}):
            self.assertEqual(1, runtime_cli.main(["validate"]))


if __name__ == "__main__":
    unittest.main()
