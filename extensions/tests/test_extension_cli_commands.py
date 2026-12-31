"""Every command the extensions tool offers must have a function behind it."""
import argparse
import contextlib
import io
import json
import unittest
from unittest import mock

from lightyear_extensions import cli

VALIDATE_PLI = ["validate-pli", "--graph", "graph.json", "--fragment", "fragment.json"]


def offered(parser):
    """The commands the tool accepts on its command line."""
    action = next(a for a in parser._actions if isinstance(a, argparse._SubParsersAction))
    return set(action.choices)


class CommandTableTests(unittest.TestCase):
    def test_every_offered_command_has_one_function(self):
        self.assertEqual(offered(cli.build_parser()), set(cli.COMMANDS) | set(cli.GRAPH_COMMANDS))
        self.assertFalse(set(cli.COMMANDS) & set(cli.GRAPH_COMMANDS))

    def test_only_graph_commands_load_the_graph_first(self):
        graph = {"nodes": []}
        with mock.patch.object(cli, "load_graph", return_value=graph) as load:
            with mock.patch.dict(cli.COMMANDS, {"catalog": lambda args: 1}):
                self.assertEqual(1, cli.main(["catalog"]))
            load.assert_not_called()
            with mock.patch.dict(cli.GRAPH_COMMANDS, {"validate-pli": lambda args, given: 0 if given is graph else 9}):
                self.assertEqual(0, cli.main(VALIDATE_PLI))
            load.assert_called_once()

    def test_a_graph_that_does_not_load_is_reported_as_a_failure(self):
        run, shown = mock.Mock(), io.StringIO()
        with mock.patch.object(cli, "load_graph", side_effect=OSError("no such graph")), \
                mock.patch.dict(cli.GRAPH_COMMANDS, {"validate-pli": run}), contextlib.redirect_stdout(shown):
            self.assertEqual(1, cli.main(VALIDATE_PLI))
        run.assert_not_called()
        self.assertEqual({"status": "failed", "errors": ["no such graph"]}, json.loads(shown.getvalue()))


if __name__ == "__main__":
    unittest.main()
