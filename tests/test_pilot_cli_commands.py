"""Every command the pilot tool offers must have a function behind it."""
import argparse
import contextlib
import io
import unittest
from unittest import mock

from lightyear_pilot import cli


def offered(parser):
    """The commands the tool accepts on its command line."""
    action = next(a for a in parser._actions if isinstance(a, argparse._SubParsersAction))
    return set(action.choices)


class CommandTableTests(unittest.TestCase):
    def test_every_offered_command_has_a_function(self):
        self.assertEqual(offered(cli.build_parser()), set(cli.COMMANDS) | {"doctor"})
        self.assertNotIn("doctor", cli.COMMANDS)

    def test_a_command_gets_the_loaded_contracts(self):
        profile, compatibility, run = {"id": "profile"}, {"id": "compatibility"}, mock.Mock()
        with mock.patch.object(cli, "_load_contracts", return_value=(profile, compatibility)), \
                mock.patch.dict(cli.COMMANDS, {"compatibility": run}):
            self.assertEqual(0, cli.main(["compatibility"]))
        inputs = run.call_args.args[1]
        self.assertIs(profile, inputs.profile)
        self.assertIs(compatibility, inputs.compatibility)

    def test_only_doctor_works_when_the_contracts_do_not_load(self):
        run, shown = mock.Mock(), io.StringIO()
        with mock.patch.object(cli, "_load_contracts", side_effect=OSError("no profile")), \
                mock.patch.object(cli, "_doctor", return_value=0), \
                mock.patch.dict(cli.COMMANDS, {"verify": run}), contextlib.redirect_stderr(shown):
            self.assertEqual(0, cli.main(["doctor"]))
            self.assertEqual(1, cli.main(["verify"]))
        run.assert_not_called()
        self.assertEqual("pilot-error:no profile\n", shown.getvalue())


if __name__ == "__main__":
    unittest.main()
