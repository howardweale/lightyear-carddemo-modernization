from __future__ import annotations

import csv
import gzip
import html
import json
import subprocess
import tempfile
import threading
import unittest
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen

from lightyear_knowledge_graph.explorer import (
    DiscoveryIndex,
    ExplorerServer,
    GraphExplorerIndex,
    is_loopback_host,
    validate_bind_host,
)
from lightyear_knowledge_graph.model import load_graph
from lightyear_knowledge_graph.neo4j_export import export_neo4j


ROOT = Path(__file__).resolve().parents[1]
GRAPH = ROOT / "knowledge" / "graph.snapshot.json.gz"
PRIVATE_NODE = "scenario:intcalc:private-holdout-boundary"
WORKLOAD = "workload:carddemo-intcalc"
DB2_WRITER = "legacy:cobol-program:COPAUS2C"
DB2_TABLE = "legacy:db2-table:CARDDEMO.AUTHFRDS"
IMS_DELETE = "legacy:cobol-paragraph:CBPAUP0C:5000-DELETE-AUTH-DTL"
IMS_SEGMENT = "legacy:ims-segment:DBPAUTP0:PAUTDTL1"


class GraphExplorerTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.payload = load_graph(GRAPH)
        cls.index = GraphExplorerIndex(cls.payload, max_nodes=80)

    def test_curated_perspectives_resolve_to_graph_nodes(self) -> None:
        perspectives = self.index.perspectives()
        self.assertEqual(9, len(perspectives))
        self.assertIn("authfrds-data-lineage", {item["id"] for item in perspectives})
        self.assertIn("ims-expired-authorization-purge", {item["id"] for item in perspectives})
        self.assertTrue(all(item["root"] in self.index.node_by_id for item in perspectives))

    def test_operator_context_separates_scope_lens_and_graph_coverage(self) -> None:
        context = self.index.metadata()["operator_context"]
        self.assertEqual("CardDemo Reference Estate", context["customers"][0]["name"])
        self.assertEqual(context["customers"], context["companies"])
        self.assertEqual(
            {
                "account-and-card-servicing",
                "authorization-and-fraud",
                "shared-platform-services",
            },
            {item["id"] for item in context["problems"]},
        )
        self.assertEqual(5, len(context["workloads"]))
        self.assertTrue(all(item["root"] in self.index.node_by_id for item in context["workloads"]))
        self.assertTrue(all(item["perspective_id"] for item in context["workloads"]))
        self.assertEqual(
            {"all-estate", "mainframe", "database", "sap-estate"},
            {item["id"] for item in context["scopes"]},
        )
        security = next(item for item in context["lenses"] if item["id"] == "security")
        self.assertTrue(security["planned"])
        by_platform = {item["name"]: item for item in context["platforms"]}
        self.assertEqual("projected", by_platform["DB2"]["status"])
        self.assertGreater(by_platform["DB2"]["node_count"], 0)
        self.assertEqual("qualification-not-projected", by_platform["Oracle"]["status"])
        self.assertEqual("qualification-not-projected", by_platform["SAP ASE"]["status"])
        examples = {item["id"] for item in context["trace"]["examples"]}
        self.assertEqual(
            {"cobol-db2-update", "cobol-ims-dependency", "cobol-ims-delete"}, examples
        )

    def test_cobol_ims_delete_is_a_source_backed_static_write_path(self) -> None:
        trace = self.index.trace(IMS_DELETE, IMS_SEGMENT, direction="directed")
        self.assertIsNotNone(trace)
        self.assertEqual(["ISSUES_DLI", "WRITES_SEGMENT"], [
            edge["relation"] for edge in trace["edges"]
        ])
        self.assertEqual("static-source", trace["evidence_class"])
        self.assertFalse(trace["runtime_observed"])
        self.assertFalse(trace["customer_evidence"])

    def test_directed_trace_does_not_reverse_relationship_semantics(self) -> None:
        directed = self.index.trace(DB2_WRITER, DB2_TABLE, direction="directed")
        self.assertIsNotNone(directed)
        self.assertEqual("directed", directed["direction"])
        self.assertEqual(["COBOL", "DB2"], directed["platforms"])
        self.assertFalse(directed["runtime_observed"])
        self.assertIsNone(self.index.trace(DB2_TABLE, DB2_WRITER, direction="directed"))
        self.assertIsNotNone(self.index.trace(DB2_TABLE, DB2_WRITER, direction="any"))
        with self.assertRaises(ValueError):
            self.index.trace(DB2_WRITER, DB2_TABLE, direction="invented")

    def test_every_explorer_route_respects_private_visibility(self) -> None:
        self.assertEqual([], self.index.search("private legacy", audience="implementer"))
        self.assertEqual(1, len(self.index.search("private legacy", audience="verifier")))
        with self.assertRaises(KeyError):
            self.index.node(PRIVATE_NODE, audience="implementer")
        with self.assertRaises(KeyError):
            self.index.neighborhood(PRIVATE_NODE, audience="implementer")
        with self.assertRaises(KeyError):
            self.index.trace(WORKLOAD, PRIVATE_NODE, audience="implementer")
        self.assertIsNotNone(self.index.trace(WORKLOAD, PRIVATE_NODE, audience="verifier"))

    def test_neighborhood_is_bounded_and_reports_truncation(self) -> None:
        selection = self.index.neighborhood(
            "legacy:copybook:CVACT01Y",
            depth=4,
            audience="implementer",
            limit=20,
        )
        self.assertLessEqual(len(selection.nodes), 20)
        self.assertTrue(selection.truncated)
        self.assertTrue(
            all(
                edge["source"] in {node["id"] for node in selection.nodes}
                and edge["target"] in {node["id"] for node in selection.nodes}
                for edge in selection.edges
            )
        )

    def test_non_loopback_bind_requires_an_explicit_risk_flag(self) -> None:
        for host in ("127.0.0.1", "127.7.4.2", "::1", "localhost"):
            self.assertTrue(is_loopback_host(host))
            validate_bind_host(host)
        for host in ("0.0.0.0", "192.168.1.20", "control-tower.internal"):
            self.assertFalse(is_loopback_host(host))
            with self.assertRaisesRegex(ValueError, "Refusing non-loopback bind"):
                validate_bind_host(host)
            validate_bind_host(host, allow_unauthenticated_network=True)

    def test_discovery_graph_queries_and_impact(self):
        for key, start, target, dependency, affected in (
            ("retail", "caller", "calculate", "starter", {"checkout", "pricing", "caller"}),
            ("logistics", "order", "reader", "version", {"order", "writer", "controller"}),
        ):
            graph = DiscoveryIndex(key)
            ids, view = graph.ids, graph.snapshot()
            self.assertEqual(graph.gaps(), [])
            self.assertEqual(graph.canonical_content_sha256, DiscoveryIndex(key).canonical_content_sha256)
            self.assertEqual(view["metadata"]["perspectives"][0]["root"], ids["root"])
            self.assertEqual(graph.operator_context()["companies"][0]["rule_count"], 4)
            self.assertEqual({ids[k] for k in affected}, set(view["impact"][ids[dependency]]))
            if key == "logistics":
                self.assertIn(ids["reader"], view["impact"][ids["ledger"]])
                self.assertIn(ids["reader"], view["impact"][ids["event"]])
            with self.assertRaises(KeyError):
                graph.node(WORKLOAD)
            self.assertNotIn(ids[start], view["directed"][ids[target]])
            self.assertIn(ids[start], view["any"][ids[target]])
            path = graph.trace(ids[start], ids[target], direction="directed")
            self.assertFalse(path["runtime_observed"])
            self.assertEqual(view["directed"][ids[start]][ids[target]], [e["id"] for e in path["edges"]])
            for node in view["nodes"].values():
                self.assertTrue(graph.search(node["name"], customer_id=key))
                self.assertTrue(node["evidence"])
                self.assertFalse(node["runtime"]["live"])
                self.assertEqual(node["properties"]["customer_id"], key)
                self.assertEqual(node["runtime"]["state"] == "static_only", not node["runtime"]["checkpoints"])
                for i in node["runtime"]["checkpoints"]:
                    self.assertIn(i, range(len(view["records"])))
            for edge in view["edges"].values():
                self.assertTrue(graph.edge(edge["id"])["supporting_evidence"])

    def test_discovery_uses_only_loaded_references_and_isolates_both_pilots(self):
        server = ExplorerServer(("127.0.0.1", 0), self.index, ROOT / "knowledge" / "viewer")
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            base = f"http://127.0.0.1:{server.server_port}"
            with urlopen(f"{base}/?discovery=carddemo", timeout=5) as response:
                page = response.read().decode()
                self.assertIn('data-discovery="carddemo"', page)
                self.assertIn('src="app.js?', page)
                self.assertNotIn('src="pilot-workspace.js', page)
            for pilot in ("retail", "logistics"):
                with urlopen(f"{base}/index.html?discovery={pilot}", timeout=5) as response:
                    page = response.read().decode()
                    self.assertEqual(response.headers["Cache-Control"], "no-store")
                    self.assertIn(f'data-discovery="{pilot}"', page)
                    self.assertIn('data-references="carddemo"', page)
                    self.assertIn('id="discovery-workload"', page)
                    self.assertIn('src="pilot-workspace.js?', page)
                    self.assertIn('src="discovery.js?', page)
                    self.assertEqual(page.count("<script "), 2)
                    raw = page.split('<template id="workload-graph">')[1].split("</template>")[0]
                    graph = json.loads(html.unescape(raw))
                    self.assertEqual(graph["metadata"]["graph_id"], "discovery:" + pilot)
                    self.assertEqual({node["properties"]["customer_id"] for node in graph["nodes"].values()}, {pilot})
                    self.assertNotIn(WORKLOAD, raw)
                    for marker in ("operator-credential", "verifier-token", "workflow-campaign",
                                   "campaign-controls", "isolated-workload-preview", "8766/"):
                        self.assertNotIn(marker, page)
            for path in ("/.%2Findex.html", "/INDEX.html", "/%69ndex.html", "/index.html;old", "/app.js"):
                for selection in ("retail", "logistics", "missing", "retail&run_id=current"):
                    with self.subTest(path=path, selection=selection), self.assertRaises(HTTPError) as denied:
                        urlopen(f"{base}{path}?discovery={selection}", timeout=5)
                    self.assertEqual(denied.exception.code, 404)
                    self.assertNotIn(b"<script", denied.exception.read())
            for value in ("", "missing", "cloudbank", "idempiere", "logistics&discovery=retail",
                          "retail&run_id=current", "retail&code=ignored"):
                with self.assertRaises(HTTPError) as refused:
                    urlopen(f"{base}/?discovery={value}", timeout=5)
                self.assertEqual(refused.exception.code, 404)
        finally:
            server.shutdown()
            server.server_close()
            thread.join(5)

    def test_http_server_serves_metadata_and_viewer(self) -> None:
        server = ExplorerServer(("127.0.0.1", 0), self.index, ROOT / "knowledge" / "viewer")
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            base = f"http://127.0.0.1:{server.server_port}"
            with urlopen(f"{base}/api/meta", timeout=3) as response:
                metadata = json.load(response)
            self.assertEqual(self.payload["content_sha256"], metadata["content_sha256"])
            self.assertEqual(26, metadata["data"]["columns"])
            with urlopen(f"{base}/api/data/summary", timeout=3) as response:
                data = json.load(response)
            self.assertEqual("passed", data["status"])
            self.assertFalse(data["production_ready"])
            with urlopen(f"{base}/", timeout=3) as response:
                body = response.read().decode("utf-8")
            self.assertIn("LIGHTYEAR Control Tower", body)
            self.assertIn("Knowledge Graph", body)
            self.assertIn("graph-binding-hash", body)
            self.assertIn("live-endpoint", body)
            self.assertIn("Discovery view · not live equivalence", body)
            self.assertNotIn("fonts.googleapis.com", body)
            self.assertIn('id="estate-trigger"', body)
            self.assertIn('for="problem-context"', body)
            self.assertIn('for="workload-context"', body)
            self.assertIn('id="density-guard"', body)
            self.assertIn("View proof history for this workload", body)
            self.assertIn('id="verifier-dialog"', body)
            self.assertIn("Search selected estate", body)
            self.assertIn("assets/lightyear-primary.svg", body)
            self.assertIn("Technology scope", body)
            self.assertIn("CROSS-PLATFORM EVIDENCE TRACE", body)
            with urlopen(f"{base}/app.js", timeout=3) as response:
                script = response.read().decode("utf-8")
            self.assertIn("Attach a graph fragment and customer integration edges first", script)
            self.assertIn("workload.target_status", script)
            self.assertIn('direction: $("trace-direction").value', script)
            self.assertIn("graph: refreshGraphProjection", script)
            self.assertIn("Live graph stream connected", script)
            self.assertIn("startLiveStatusPolling", script)
            self.assertIn("/api/operations/status", script)
            self.assertIn("activateSelectedWorkload", script)
            self.assertIn("READABLE_NODE_LIMIT", script)
            self.assertIn("collapseImplementationPackages", script)
            self.assertIn("labelPlacements", script)
            self.assertIn('group.setAttribute("tabindex"', script)
            self.assertIn("handleGraphNodeKeydown", script)
            self.assertIn("focusInitialGraphNode", script)
            self.assertIn('$("density-collapse").addEventListener', script)
            self.assertIn('$("density-rules").addEventListener', script)
            self.assertIn('$("density-bridges").addEventListener', script)
            self.assertIn('$("density-render-all").addEventListener', script)
            self.assertIn('$("density-guard").hidden = true', script)
            self.assertIn("role", script)
            self.assertIn("No matching entities in the selected estate", script)
            self.assertIn("Static file mode cannot connect to the live graph", script)
            with urlopen(f"{base}/styles.css", timeout=3) as response:
                styles = response.read().decode("utf-8")
            for graph_color in (
                "#f7f6fc", "#fefefe", "#15184d", "#7d57ea", "#a7702c",
                "#315bb5", "#207565", "#a74336", "#a93680",
            ):
                self.assertIn(graph_color, styles)
            self.assertIn("LIGHTYEAR Brand Kit v1.0", styles)
            self.assertIn(".graph-binding.invalidated", styles)
            self.assertIn('"IBM Plex Sans"', styles)
            self.assertIn("@font-face", styles)
            self.assertIn(".combobox-trigger", styles)
            self.assertIn(".density-guard", styles)
            self.assertIn(".density-guard[hidden], #graph[hidden] { display: none; }", styles)
            self.assertIn(".node:focus-visible", styles)
            self.assertIn("font: 500 12px/1.05 var(--mono)", styles)
            self.assertIn(".node text { stroke: none; font-size: 11px", styles)
            with urlopen(f"{base}/fonts/IBMPlexSans-Regular-Latin1.woff2", timeout=3) as response:
                self.assertGreater(len(response.read()), 1000)

            compressed_meta = Request(
                f"{base}/api/meta",
                headers={"Accept-Encoding": "gzip"},
            )
            with urlopen(compressed_meta, timeout=3) as response:
                self.assertEqual("gzip", response.headers["Content-Encoding"])
                self.assertEqual("no-store", response.headers["Cache-Control"])
                metadata = json.loads(gzip.decompress(response.read()))
            self.assertEqual(self.payload["content_sha256"], metadata["content_sha256"])

            versioned_script = Request(
                f"{base}/app.js?v=test",
                headers={"Accept-Encoding": "gzip"},
            )
            with urlopen(versioned_script, timeout=3) as response:
                self.assertEqual("gzip", response.headers["Content-Encoding"])
                self.assertIn("immutable", response.headers["Cache-Control"])
                self.assertGreater(len(gzip.decompress(response.read())), 1000)

            protected = f"{base}/api/search?q=private+legacy&audience=verifier"
            with self.assertRaises(HTTPError) as denied:
                urlopen(protected, timeout=3)
            self.assertEqual(401, denied.exception.code)
            request = Request(
                protected,
                headers={"Authorization": f"Bearer {server.verifier_token}"},
            )
            with urlopen(request, timeout=3) as response:
                verifier_results = json.load(response)
            self.assertEqual(1, len(verifier_results["results"]))
        finally:
            server.shutdown()
            server.server_close()
            thread.join(timeout=3)

    def test_graph_label_placement_is_collision_free(self) -> None:
        script = r"""
const { boxesIntersect, labelPlacements } = require(process.argv[1]);
const nodes = [
  { id: "root", name: "CardDemo interest calculation" },
  { id: "near", name: "Pinned upstream ASCII difference" },
  { id: "east", name: "Calculate monthly interest" },
  { id: "south", name: "Preserve source final account" },
];
const edges = [
  { source: "root", target: "near" },
  { source: "root", target: "east" },
  { source: "root", target: "south" },
];
const positions = new Map([
  ["root", { x: 280, y: 180 }],
  ["near", { x: 305, y: 180 }],
  ["east", { x: 470, y: 180 }],
  ["south", { x: 280, y: 310 }],
]);
const result = labelPlacements(nodes, edges, positions, 700, 480, "root");
const boxes = [];
for (const node of nodes) {
  const placement = result.get(node.id);
  if (!placement) continue;
  const point = positions.get(node.id);
  const box = { x: point.x + placement.x, y: point.y + placement.y, width: placement.width, height: placement.height };
  if (boxes.some((other) => boxesIntersect(box, other))) throw new Error(`overlap:${node.id}`);
  boxes.push(box);
}
if (boxes.length < 3) throw new Error(`too-many-hidden:${boxes.length}`);
console.log(JSON.stringify({ visible: boxes.length }));
"""
        result = subprocess.run(
            ["node", "-e", script, str(ROOT / "knowledge" / "viewer" / "app.js")],
            check=False,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertGreaterEqual(json.loads(result.stdout)["visible"], 3)

    def test_graph_label_placement_never_drops_a_node(self) -> None:
        script = r"""
const { labelPlacements } = require(process.argv[1]);
const nodes = Array.from({ length: 12 }, (_, index) => ({ id: `node-${index}`, name: `Node ${index}` }));
const positions = new Map(nodes.map((node) => [node.id, { x: 160, y: 120 }]));
const result = labelPlacements(nodes, [], positions, 320, 240, "node-0");
for (const node of nodes) {
  if (!result.get(node.id)) throw new Error(`missing-label:${node.id}`);
}
console.log(result.size);
"""
        result = subprocess.run(
            ["node", "-e", script, str(ROOT / "knowledge" / "viewer" / "app.js")],
            check=False,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual("12", result.stdout.strip())

    def test_graph_labels_preserve_distinguishing_identity(self) -> None:
        script = r"""
const { compactGraphLabel, graphLabels } = require(process.argv[1]);
const nodes = [
  { id: "legacy:cobol-paragraph:CBTRN01C:1000-EXIT", kind: "cobol_paragraph", name: "1000-EXIT", properties: { program: "CBTRN01C" } },
  { id: "legacy:cobol-paragraph:CBTRN02C:1000-EXIT", kind: "cobol_paragraph", name: "1000-EXIT", properties: { program: "CBTRN02C" } },
  { id: "modern:java-type:com.example.accounts.controller.AccountController", kind: "java_type", name: "com.example.accounts.controller.AccountController", properties: {} },
  { id: "modern:java-type:com.example.accounts.controller.TransferController", kind: "java_type", name: "com.example.accounts.controller.TransferController", properties: {} },
];
const labels = graphLabels(nodes);
const values = nodes.map((node) => labels.get(node.id));
if (new Set(values).size !== values.length) throw new Error(`duplicate-labels:${values}`);
if (!values[0].includes("CBTRN01C") || !values[1].includes("CBTRN02C")) throw new Error(`missing-qualifier:${values}`);
if (!values[2].endsWith("AccountController") || !values[3].endsWith("TransferController")) throw new Error(`lost-tail:${values}`);
if (values.some((value) => value.length > 42)) throw new Error(`label-too-long:${values}`);
if (compactGraphLabel("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ", 20).length !== 20) throw new Error("wrong-compact-length");
console.log(JSON.stringify(values));
"""
        result = subprocess.run(
            ["node", "-e", script, str(ROOT / "knowledge" / "viewer" / "app.js")],
            check=False,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, result.returncode, result.stderr)

    def test_graph_nodes_and_edges_expose_reliable_interactions(self) -> None:
        script = (ROOT / "knowledge" / "viewer" / "app.js").read_text(encoding="utf-8")
        styles = (ROOT / "knowledge" / "viewer" / "styles.css").read_text(encoding="utf-8")
        markup = (ROOT / "knowledge" / "viewer" / "index.html").read_text(encoding="utf-8")
        self.assertIn('event.currentTarget.setPointerCapture(event.pointerId)', script)
        self.assertIn('hit.setAttribute("role", "button")', script)
        self.assertIn('line.classList.add("hovered")', script)
        self.assertIn('control.hidden = count <= 1', script)
        self.assertIn('id="workload-context-control"', markup)
        self.assertIn('.edge.hovered', styles)
        self.assertIn('pointer-events: all', styles)
        self.assertIn('id="graph-loading"', markup)
        self.assertIn('id="inspector-loading"', markup)
        self.assertIn('id="right-context-label"', markup)
        self.assertIn("new AbortController()", script)
        self.assertIn("graphRequestGeneration", script)
        self.assertIn("layoutGeneration !== state.layoutGeneration", script)
        self.assertIn("packages collapsed", script)
        self.assertNotIn("Promise.all([loadFactoryRuns", script)
        inspect_node = script[script.index("async function inspectNode"):script.index("async function inspectEdge")]
        self.assertIn('switchRightPanel("inspector")', inspect_node)

    def test_workload_selection_does_not_silently_mute_its_graph(self) -> None:
        script = (ROOT / "knowledge" / "viewer" / "app.js").read_text(encoding="utf-8")
        self.assertIn('$("technology-scope").value = "all-estate"', script)
        self.assertIn('refreshCombobox("technology-scope")', script)
        self.assertNotIn('$("technology-scope").value = workload.recommended_scope', script)

    def test_neo4j_projection_preserves_graph_counts_and_identity(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory)
            receipt = export_neo4j(self.payload, output)
            with (output / "nodes.csv").open(newline="", encoding="utf-8") as handle:
                nodes = list(csv.DictReader(handle))
            with (output / "relationships.csv").open(newline="", encoding="utf-8") as handle:
                relationships = list(csv.DictReader(handle))
            self.assertEqual(len(self.payload["nodes"]), len(nodes))
            self.assertEqual(len(self.payload["edges"]), len(relationships))
            self.assertEqual(self.payload["content_sha256"], receipt["graph_content_sha256"])
            self.assertEqual("Entity;BusinessRule", next(
                row[":LABEL"] for row in nodes if row["nodeId:ID"] == "rule:intcalc:monthly-interest"
            ))
            self.assertTrue((output / "constraints.cypher").is_file())


if __name__ == "__main__":
    unittest.main()
