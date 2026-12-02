import json
import unittest
from unittest.mock import patch

from posttran_graph import ROLES, TOPICS, graph_exchange


class GraphExchangeTests(unittest.TestCase):
    def test_closed_channel_is_empty_without_file_access(self):
        with patch("posttran_graph.Path.read_bytes", side_effect=AssertionError):
            for role in ROLES:
                self.assertEqual(graph_exchange("off", role, "step", 0), b"")
            for role in ("builder", "repair"):
                self.assertEqual(graph_exchange("on", role, "posting", 0), b"")

    def test_complete_topic_at_exact_byte_boundary(self):
        for role in ("planner", "analysis"):
            for topic in TOPICS:
                wire = graph_exchange("on", role, topic, 8192)
                self.assertEqual(wire, graph_exchange("on", role, topic, len(wire)))
                with self.assertRaisesRegex(ValueError, "over-budget"):
                    graph_exchange("on", role, topic, len(wire) - 1)
                edges = json.loads(json.loads(wire)["reply"])["source_edges"]
                self.assertTrue(edges)
                self.assertTrue(all(edge["topic"] == topic for edge in edges))

    def test_unknown_queries_and_substituted_projection_refuse(self):
        with self.assertRaisesRegex(ValueError, "graph-scope"):
            graph_exchange("on", "planner", "arbitrary text", 8192)
        with patch("posttran_graph.Path.read_bytes", return_value=b"[]"):
            with self.assertRaisesRegex(ValueError, "projection-pin"):
                graph_exchange("on", "analysis", "errors", 8192)
