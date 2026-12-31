"""Every command the graph tool offers must have a function behind it."""
import argparse
import unittest
from unittest import mock

from lightyear_knowledge_graph import cli


def offered(parser):
    """The commands the tool accepts on its command line."""
    action = next(a for a in parser._actions if isinstance(a, argparse._SubParsersAction))
    return set(action.choices)


class CommandTableTests(unittest.TestCase):
    def test_every_offered_command_has_one_function(self):
        self.assertEqual(offered(cli.build_parser()), set(cli.COMMANDS) | set(cli.GRAPH_COMMANDS))
        self.assertFalse(set(cli.COMMANDS) & set(cli.GRAPH_COMMANDS))

    def test_only_graph_commands_load_the_graph_first(self):
        graph = {"statistics": {}}
        with mock.patch.object(cli, "load_graph", return_value=graph) as load:
            with mock.patch.dict(cli.COMMANDS, {"doctor": lambda args: 1}):
                self.assertEqual(1, cli.main(["doctor"]))
            load.assert_not_called()
            with mock.patch.dict(cli.GRAPH_COMMANDS, {"stats": lambda args, payload: 0 if payload is graph else 9}):
                self.assertEqual(0, cli.main(["stats"]))
            load.assert_called_once()


if __name__ == "__main__":
    unittest.main()
