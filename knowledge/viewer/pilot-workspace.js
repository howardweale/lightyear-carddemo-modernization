/* The server binds just the selected synthetic graph into this read-only document. */
(() => {
  const key = document.body.dataset.discovery;
  const pilot = JSON.parse(document.getElementById("workload-graph").content.textContent);
  if (pilot.metadata.graph_id !== "discovery:" + key) throw new Error("Discovery graph mismatch.");
  const el = (tag, cls, text) => {
    const element = document.createElement(tag);
    if (cls) element.className = cls;
    if (text !== undefined) element.textContent = text;
    return element;
  };
  function button(label, onClick, cls = "pw-button") {
    const node = el("button", cls, label);
    node.type = "button";
    node.addEventListener("click", onClick);
    return node;
  }
  const panels = new Map();
  const by = id => document.getElementById(id);
  const [queue, run, summary, discovery] = ["queue", "run", "convergence", "discovery"].map(name => {
    const target = el("main", "pw-space");
    target.id = name === "queue" ? "decision-workspace" : name + "-workspace";
    target.hidden = true;
    const trigger = by("show-" + name);
    target.setAttribute("aria-labelledby", trigger.id);
    trigger.setAttribute("aria-controls", target.id);
    trigger.addEventListener("click", () => show(name));
    document.body.append(target);
    panels.set(name, {trigger, target});
    return target;
  });
  function show(name) {
    for (const [id, {trigger, target}] of panels) {
      trigger.setAttribute("aria-pressed", String(id === name));
      target.hidden = name !== id;
    }
    document.title = pilot.name + " · " + panels.get(name).trigger.innerText + " · Control Tower";
  }
  function heading(title, detail) {
    const box = el("header", "pw-title");
    box.append(el("span", "pw-kicker", pilot.name + " / Synthetic pilot"),
      el("h1", null, title), el("p", null, detail));
    return box;
  }
  const list = rows => {
    const items = el("dl", "pw-table");
    for (const [what, result] of rows) {
      const row = el("div");
      row.append(el("dt", null, what), el("dd", null, result));
      items.append(row);
    }
    return items;
  };
  const metrics = rows => {
    const grid = el("div", "pw-metrics");
    for (const [value, title] of rows) {
      const metric = el("div");
      metric.append(el("strong", null, value), el("span", null, title));
      grid.append(metric);
    }
    return grid;
  };
  document.body.classList.add("pilot-mode");
  by("decision-count").textContent = String(pilot.tasks.length);
  document.querySelector(".masthead").append(el("span", "pw-badge", "Recorded demo · No live actions"));
  by("discovery-description").textContent = pilot.title + " · Synthetic graph";

  const {nodes, edges, relations, ids, metadata} = pilot;
  const overview = pilot.overview.map(slug => ids[slug]);
  const links = Object.values(edges);
  const entities = Object.values(nodes).sort((a, b) => a.name.localeCompare(b.name));
  const human = text => text.replaceAll("_", " ").replace(/^./, c => c.toUpperCase());
  const inspector = el("aside", "pw-inspector");
  inspector.setAttribute("aria-live", "polite");
  const canvas = el("section", "pw-canvas");
  canvas.setAttribute("aria-label", pilot.name + " knowledge graph");
  const stage = el("div");
  const modes = el("div", "pw-modes");
  const bar = el("div", "pw-tools");
  const search = el("input");
  search.type = "search";
  search.placeholder = "Find an entity, rule or file";
  search.setAttribute("aria-label", "Search knowledge graph");
  search.autocomplete = "off";
  const {node_count, edge_count} = metadata.statistics;
  bar.append(el("strong", null, "Knowledge graph"),
    el("span", null, node_count + " entities · " + edge_count + " relationships"),
    button("Reset focus", () => select(overview[1], "Overview")));
  canvas.append(bar, modes, stage);
  const split = el("div", "pw-split");
  split.append(canvas, inspector);
  discovery.append(heading(pilot.title, pilot.question), split);

  const kindName = kind => ({software_dependency:"Library", data_store:"Store",
    business_rule:"Rule", verification_scenario:"Check", modernization_workload:"Workload"})[kind] || human(kind);
  const titleFor = node => kindName(node.kind) + " · " + node.properties.caption;
  function evidence(items) {
    const box = el("div", "pw-links");
    for (const ref of items) {
      const row = el("div", "pw-ref");
      row.append(el("strong", null, ref.symbol), el("code", null,
        ref.path + ":" + ref.line_start + (ref.line_start === ref.line_end ? "" : "–" + ref.line_end)));
      box.append(row);
    }
    box.append(el("small", null, "Curated source locations · synthetic fixture. Source files stay private."));
    return box;
  }
  const reference = (id, caption, onClick) => {
    const node = nodes[id];
    const link = button("", onClick || (() => select(id, "Focus")), "pw-button pw-entity");
    link.append(el("strong", null, node.name), el("small", null, caption || titleFor(node)));
    return link;
  };
  function inspectEdge(edge) {
    const relation = relations[edge.relation];
    inspector.replaceChildren(el("span", "pw-kicker", "Relationship"), el("h2", null, edge.relation),
      el("p", null, relation.purpose), reference(edge.source, "Source"), reference(edge.target, "Target"),
      el("h3", null, "Properties"), list([["Category", relation.category], ["Direction", "Source → Target"]]),
      el("h3", null, "Evidence"), evidence(edge.evidence), el("h3", null, "Runtime truth"),
      el("p", null, "Static relationship. Inspect the endpoints for recorded checks."));
    inspector.scrollTop = 0;
  }
  const relationLink = (edge, reverse = false) => {
    const label = relations[edge.relation].label;
    const link = button(reverse ? "← " + label : label + " →", () => inspectEdge(edge), "pw-button pw-verb");
    link.title = edge.relation + " · Inspect relationship";
    return link;
  };
  function neighbors(node) {
    const box = el("div", "pw-links");
    for (const ref of [...node.outgoing, ...node.incoming]) {
      const incoming = ref.target === node.id;
      const row = el("div", "pw-pair");
      row.append(relationLink(edges[ref.id], incoming), reference(incoming ? ref.source : ref.target));
      box.append(row);
    }
    return box;
  }
  function inspect(node) {
    const {statement, checkpoints, results, ...fields} = node.properties;
    for (const key of ["caption", "customer_id", "reference_fixture"]) delete fields[key];
    const props = Object.entries({...fields, ...results}).map(([k,v]) => [human(k), String(v)]);
    const runtime = el("div", "pw-links");
    node.runtime.checkpoints.forEach((i, j) => {
      const [name, status,, stats] = pilot.records[i];
      runtime.append(el("strong", null, name + " · " + status),
        el("p", null, stats.map(([value, key]) => value + " " + key.toLowerCase()).join(" · ")),
        button("Inspect " + name.toLowerCase(), () => openRecord(i), j ? "pw-button" : "pw-button pw-main"));
    });
    inspector.replaceChildren(el("span", "pw-kicker", titleFor(node)), el("h2", null, node.name),
      el("p", null, statement), el("code", "pw-id", node.id), traceButtons(node.id),
      el("h3", null, "Properties"), list(props), el("h3", null, "Runtime truth"),
      el("small", null, checkpoints.length ? "Related synthetic checks · recorded results" : "Static source only"),
      runtime, el("h3", null, "Evidence"), evidence(node.evidence),
      el("h3", null, "Relationships"), neighbors(node));
    inspector.scrollTop = 0;
  }

  // The overview is a stable six-node lens. Search, focus, trace and impact use the complete index.
  const graph = el("div", "pw-graph");
  const svg = (tag, attrs) => {
    const node = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const [name, value] of Object.entries(attrs)) node.setAttribute(name, value);
    return node;
  };
  const layer = svg("svg", {viewBox: "0 0 820 410", "aria-hidden": "true"});
  const defs = svg("defs", {});
  const marker = svg("marker", {id:"pw-arrow", viewBox:"0 0 10 10", refX:9, refY:5,
    markerWidth:6, markerHeight:6, orient:"auto-start-reverse"});
  marker.append(svg("path", {d:"M 0 0 L 10 5 L 0 10 Z", fill:"#7461ac"}));
  defs.append(marker);
  layer.append(defs);
  graph.append(layer);
  const point = id => [112 + id % 3 * 298, id < 3 ? 84 : 326];
  // Keep the long controller-to-ledger diagonal in Focus to avoid covering the owner check.
  const drawn = links.filter(e => overview.includes(e.source) && overview.includes(e.target) &&
    !(e.source === ids.controller && e.target === ids.ledger));
  const lines = drawn.map(edge => {
    const from = overview.indexOf(edge.source), to = overview.indexOf(edge.target);
    const verb = relations[edge.relation].label;
    const [x, y] = point(from), [u, v] = point(to);
    const dx = u - x, dy = v - y;
    const t = 1 / Math.max(Math.abs(dx) / 98, Math.abs(dy) / 51);
    const group = svg("g", {});
    const label = svg("text", {x:(x+u)/2, y:(y+v)/2+5, "text-anchor":"middle"});
    label.textContent = verb;
    group.append(svg("line", {x1:x+t*dx, y1:y+t*dy, x2:u-t*dx, y2:v-t*dy,
      stroke:"#7461ac", "stroke-width":2, "marker-end":"url(#pw-arrow)"}),
      svg("rect", {x:(x+u)/2-42,y:(y+v)/2-12,width:84,height:24,rx:9,fill:"#f1edfc"}), label);
    layer.append(group);
    return group;
  });
  const tiles = overview.map((id, i) => {
    const {name:title, kind, properties:{caption}} = nodes[id];
    const type = kindName(kind);
    const node = button("", () => select(id, "Overview"), "pw-node");
    const [x,y] = point(i);
    node.style.left = x / 8.2 + "%";
    node.style.top = y / 4.1 + "%";
    node.append(el("small", null, type), el("strong", null, title), el("span", null, caption));
    graph.append(node);
    return node;
  });

  let current, mode;
  function drawOverview() {
    lines.forEach((line, i) => line.classList.toggle("pw-dim",
      ![drawn[i].source, drawn[i].target].includes(current)));
    tiles.forEach((tile, i) => tile.setAttribute("aria-pressed", String(overview[i] === current)));
    stage.replaceChildren(graph, el("p", "pw-caption",
      "Six key entities. Select a node and choose Focus to explore all its connections."));
  }
  function directory() {
    const query = search.value.toLowerCase().trim();
    const hits = entities.filter(n => [n.name, n.id, ...Object.values(n.properties),
      ...n.evidence.flatMap(e => [e.path, e.symbol])].join(" ").toLowerCase().includes(query));
    const grid = el("div", "pw-directory");
    grid.append(...hits.map(n => reference(n.id)));
    stage.replaceChildren(el("p", "pw-caption", hits.length ? hits.length + " matching entities" :
      "No matches. Try a service, rule or source file."), grid);
  }

  function selector(label, options, value) {
    const field = el("select");
    field.setAttribute("aria-label", label);
    for (const [id, name] of options) field.add(new Option(name, id));
    field.value = value;
    return field;
  }
  const choices = entities.map(n => [n.id, n.name]);
  const from = selector("Trace from", choices, overview[0]);
  const to = selector("Trace to", choices, ids.calculate || ids.reader);
  const direction = selector("Trace direction", [["directed", "Directed"], ["any", "Either direction"]], "directed");
  const traceTools = el("div", "pw-trace");
  const route = el("div", "pw-route");
  function traceButtons(id) {
    const actions = el("div", "pw-trace");
    for (const [label, field] of [["Trace from here", from], ["Trace to here", to]]) {
      actions.append(button(label, () => {
        field.value = id;
        select(id, "Trace");
      }));
    }
    return actions;
  }
  for (const field of [from, to, direction]) {
    field.addEventListener("change", renderPath);
    const label = el("label", null, field.getAttribute("aria-label"));
    label.append(field);
    traceTools.append(label);
  }
  function renderPath() {
    let id = from.value;
    const path = pilot[direction.value][id][to.value];
    route.replaceChildren();
    if (!path) {
      route.append(el("p", null, id === to.value ? "Select two different entities." :
        "No directed path. Try either direction to include incoming relationships."));
      return;
    }
    const step = nodeId => reference(nodeId, null, () => select(nodeId, "Trace"));
    route.append(step(id));
    for (const edgeId of path) {
      const edge = edges[edgeId];
      const reverse = edge.target === id;
      id = reverse ? edge.source : edge.target;
      route.append(relationLink(edge, reverse), step(id));
    }
    route.append(el("small", null, path.length + " hops · Static dependency path. Select a step to inspect it."));
  }
  function trace() {
    stage.replaceChildren(traceTools, route);
    renderPath();
  }
  function impact() {
    const affected = pilot.impact[current];
    const scope = [current, ...affected];
    const checks = new Set(scope.flatMap(id => nodes[id].runtime.checkpoints));
    const grid = el("div", "pw-directory");
    grid.append(...affected.map(id => reference(id)));
    const review = el("div", "pw-directory");
    for (const i of checks) review.append(reference(ids["check" + i]));
    if (!checks.size) review.append(el("p", null, "No recorded check for this selection."));
    stage.replaceChildren(el("h2", null, "Changing " + nodes[current].name),
      el("p", null, affected.length ? "Potential dependents within five hops, including data consumers" :
        "No upstream dependents in this mapping."), grid,
      el("h3", null, "Related checks to review"), review,
      el("small", null, "Based on mapped dependencies and their recorded checks. Confirm unlisted callers separately."));
  }
  function focus() {
    const node = nodes[current];
    stage.replaceChildren(el("h2", null, node.name), el("p", null, "Choose a relationship or a connected entity."),
      neighbors(node));
  }
  const views = {Overview: drawOverview, Entities: directory, Focus: focus, Trace: trace, Impact: impact};
  const buttons = Object.keys(views).map(name => button(name, () =>
    select(name === "Overview" && !overview.includes(current) ? overview[1] : current, name)));
  modes.append(...buttons, search);
  search.addEventListener("input", () => select(current, "Entities"));
  function select(id, view) {
    current = id;
    mode = view;
    if (view !== "Entities") search.value = "";
    buttons.forEach(b => b.setAttribute("aria-pressed", String(b.textContent === mode)));
    stage.className = mode === "Overview" ? "" : "pw-stage";
    views[mode]();
    inspect(nodes[id]);
  }
  select(overview[1], "Overview");

  const recordButtons = el("div", "pw-tabs");
  const report = el("article", "pw-report");
  report.setAttribute("aria-live", "polite");
  const tabs = pilot.records.map(([name], i) => button(name, () => openRecord(i)));
  recordButtons.append(...tabs);
  run.append(heading("Recorded evidence", "Select a checkpoint from the synthetic tests. These observations cannot start a run or approve a release."), recordButtons, report);
  function openRecord(index, reveal = true) {
    const [title, status, description, numbers, id, rows] = pilot.records[index];
    tabs.forEach((tab, i) => tab.setAttribute("aria-pressed", String(index === i)));
    report.replaceChildren(el("span", "pw-kicker", status), el("h2", null, title),
      el("p", null, description), metrics(numbers), list(rows), graphLink(id));
    if (reveal) show("run");
  }
  function graphLink(id) {
    return button("Locate " + nodes[ids[id]].name + " in Discovery", () => {
      show("discovery");
      select(ids[id], "Overview");
      tiles[overview.indexOf(ids[id])].focus();
    });
  }
  openRecord(pilot.records.length - 1, false);
  const chapters = el("div", "pw-chapters");
  pilot.records.forEach(([name], i) => {
    chapters.append(button(name + " →", () => openRecord(i)));
  });
  discovery.append(chapters);

  const cards = el("div", "pw-cards");
  summary.append(heading("Evidence by checkpoint", "Each checkpoint answers a different question. The figures do not form a cumulative score."), cards);
  pilot.records.forEach(([title, status,, stats], i) => {
    const card = el("section", "pw-card");
    card.append(el("span", "pw-kicker", status), el("h2", null, title),
      list(stats.map(([value, label]) => [label, value])), button("Inspect " + title.toLowerCase(), () => openRecord(i)));
    cards.append(card);
  });
  summary.append(el("p", "pw-limit", pilot.conclusion), button("Open work queue", () => show("queue"), "pw-button pw-main"));

  const tasks = el("div", "pw-cards");
  queue.append(heading("Open work", "Use these review questions to plan the next step. Notes are temporary and stay in this tab. Copy them before switching workloads or closing the page."), tasks);
  const notes = pilot.tasks.map(([title, detail, id], i) => {
    const card = el("section", "pw-card");
    const label = el("label", null, "Review note");
    const note = el("textarea");
    note.id = key + "-note-" + i;
    label.htmlFor = note.id;
    note.maxLength = 1200;
    note.autocomplete = "off";
    note.spellcheck = false;
    note.placeholder = "Record a question or next step. No sensitive data.";
    card.append(el("span", "pw-kicker", "Review 0" + (i + 1)), el("h2", null, title),
      el("p", null, detail), graphLink(id), label, note);
    tasks.append(card);
    return note;
  });
  window.addEventListener("beforeunload", event => {
    if (notes.some(note => note.value.trim())) {
      event.preventDefault();
      event.returnValue = true;
    }
  });
  show("discovery");
})();
