import tempfile
import unittest
from pathlib import Path

from lightyear_knowledge_graph import extractors
from lightyear_knowledge_graph.legacy_build import build_legacy_graph
from lightyear_knowledge_graph.model import KnowledgeGraph


CARDDEMO = Path(__file__).resolve().parents[1] / "spec/modernization/carddemo-screens/upstream"


def extractor_settings():
    return (extractors.LEGACY_SOURCE_ID, extractors.LEGACY_SUBDIR, extractors.DEFAULT_SCHEMA,
            extractors.DDL_EXTENSIONS.copy(), extractors.LEGACY_EXTENSIONS.copy())


class LegacyBuildTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        source = self.root / "src"
        source.mkdir()
        (source / "BOOK.cbl").write_text("       IDENTIFICATION DIVISION.\n       PROGRAM-ID. BOOK.\n", encoding="ascii")
        (source / "tables.schema").write_text(
            "CREATE TABLE APP.RATES (\n"
            "    RATE NUMERIC(8,2)\n"
            ");\n"
            "CREATE TABLE COUNTS (\n"
            "    TOTAL INT\n"
            ");\n"
            "CREATE INDEX IX_TOTAL ON COUNTS (TOTAL);\n",
            encoding="ascii",
        )
        self.steps = source / "STEPS.txt"
        self.steps.write_text("ORDER STEP PROGRAM SQL READS WRITES\n1 POST BOOK Y COUNTS OUTFILE\n", encoding="ascii")

    def build(self, schema=""):
        return build_legacy_graph(
            self.root, graph_id="test:ledger", source_id="test:source", source_label="ledger",
            subdir="src", default_schema=schema, ddl_extensions=(".schema",), step_manifest="STEPS.txt",
        )

    def carddemo_snapshot(self, filename):
        graph = KnowledgeGraph("test:carddemo", [], {})
        extractors.extract_legacy(graph, CARDDEMO)
        path = self.root / filename
        graph.write(path)
        return (len(graph.nodes), len(graph.edges)), path.read_bytes()

    def test_carddemo_before_and_after_custom_build(self):
        before = self.carddemo_snapshot("before.json")
        self.assertEqual(before[0], (3926, 4147))
        settings = extractor_settings()
        self.build(schema="OTHER")
        self.assertEqual(extractor_settings(), settings)
        self.assertEqual(self.carddemo_snapshot("after.json"), before)

    def test_tables_index_and_step_have_source_lines(self):
        graph = self.build()
        nodes = {node["id"]: node for node in graph["nodes"]}
        edges = {(e["source"], e["relation"], e["target"]): e for e in graph["edges"]}
        def cites(item, path, first, last):
            self.assertEqual([(e["source_id"], e["path"], e["line_start"], e["line_end"])
                              for e in item["evidence"]], [("test:source", path, first, last)])

        rates, counts = "legacy:db2-table:APP.RATES", "legacy:db2-table:COUNTS"
        rate, total = "legacy:db2-column:APP.RATES.RATE", "legacy:db2-column:COUNTS.TOTAL"
        index, step = "legacy:db2-index:IX_TOTAL", "legacy:batch-step:POST"
        ddl = "src/tables.schema"
        for node, first, last in [(rates, 1, 3), (counts, 4, 6), (rate, 2, 2), (total, 5, 5), (index, 7, 7)]:
            cites(nodes[node], ddl, first, last)
        self.assertEqual(nodes[rate]["properties"]["source_type"], "NUMERIC")
        self.assertEqual(nodes[rate]["properties"]["arguments"], "8,2")
        self.assertEqual(nodes[total]["properties"]["source_type"], "INT")
        cites(edges[rates, "HAS_COLUMN", rate], ddl, 2, 2)
        cites(edges[counts, "HAS_COLUMN", total], ddl, 5, 5)
        cites(edges[index, "INDEXES", counts], ddl, 7, 7)
        cites(nodes[step], "src/STEPS.txt", 2, 2)
        for relation, target in [("RUNS_PROGRAM", "legacy:cobol-program:BOOK"),
                                 ("STEP_READS_TABLE", counts), ("STEP_WRITES", "legacy:dd-name:OUTFILE")]:
            cites(edges[step, relation, target], "src/STEPS.txt", 2, 2)

    def test_unknown_step_program_refuses_and_restores_settings(self):
        self.steps.write_text("1 BAD MISSING Y COUNTS OUTFILE\n", encoding="ascii")
        settings = extractor_settings()
        with self.assertRaisesRegex(SystemExit, "^step BAD runs MISSING, which was not extracted$"):
            self.build(schema="OTHER")
        self.assertEqual(extractor_settings(), settings)
