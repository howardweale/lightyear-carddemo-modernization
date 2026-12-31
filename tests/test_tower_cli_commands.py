"""Every command the Control Tower tool offers must have a function behind it."""
import argparse
import contextlib
import io
import unittest
from unittest import mock

from lightyear_control_tower import cli


def offered(parser):
    """The commands the tool accepts on its command line."""
    action = next(a for a in parser._actions if isinstance(a, argparse._SubParsersAction))
    return set(action.choices)


class CommandTableTests(unittest.TestCase):
    def refused(self, command, arguments):
        """Run a command that must be refused, and return what the tool said."""
        run, shown = mock.Mock(), io.StringIO()
        with mock.patch.dict(cli.COMMANDS, {command: run}), contextlib.redirect_stderr(shown), \
                self.assertRaises(SystemExit) as stop:
            cli.main([command, *arguments])
        self.assertEqual(2, stop.exception.code)
        run.assert_not_called()
        return shown.getvalue()

    def test_every_offered_command_has_a_function(self):
        self.assertEqual(offered(cli.build_parser()), set(cli.COMMANDS))

    def test_the_tool_returns_the_exit_code_of_the_command(self):
        with mock.patch.dict(cli.COMMANDS, {"validate": lambda args: 1}):
            self.assertEqual(1, cli.main(["validate"]))

    def test_a_missing_delivery_unit_is_refused_before_the_command_runs(self):
        with mock.patch("lightyear_control_tower.features.feature", return_value=None):
            said = self.refused("serve", ["--root", "data", "--authority", "authority.json"])
        self.assertIn("The server delivery unit is not installed", said)

    def test_a_credential_inside_the_data_root_is_refused_before_the_command_runs(self):
        said = self.refused("add-identity", [
            "--root", "data", "--authority", "authority.json", "--operator-id", "one",
            "--operator-name", "One", "--credential-output", "data/credential.json",
        ])
        self.assertIn("Credential output must be outside", said)


if __name__ == "__main__":
    unittest.main()
