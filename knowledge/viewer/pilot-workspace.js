/* Public synthetic facts only. No journals, operator sessions or preview traffic. */
(() => {
  const workloads = {
    retail: {
      name: "Retail", title: "Checkout and pricing", question: "Can we upgrade either service and still return the complete quote on time?",
      focus: 1, nodes: [
        ["Caller", "Client", "POST /checkout", "The clock starts before connection setup and stops after the complete response arrives. A quick error is correct when pricing stalls.", 1],
        ["Checkout", "Service", "Java 17 → 21", "Checkout validates the order and asks for one quote. It must reject invalid input before forwarding and return a 503 if pricing fails.", 0],
        ["Pricing", "Service", "POST /quote", "Pricing calculates exact cents. Changing it first tests whether the old checkout can still use the new provider. Rollback restores pricing 1.0.0.", 2],
        ["Caller deadline", "Rule", "2.00 seconds", "The caller must receive all bytes in two seconds. In the timed rehearsal the slowest complete checkout took 1,807.48 ms, leaving about 193 ms.", 1],
        ["Pricing budget", "Rule", "1.80 seconds", "The shorter upstream budget leaves time for checkout to finish its own response. It also covers a reply that starts but never finishes.", 1],
        ["Pricing starter", "Library", "Shared contract", "Both services depend on the starter. Its validation rules must agree across versions, including how they handle oversized quantities.", 2]
      ],
      edges: [[0,1,"orders"],[1,2,"quotes"],[0,3,"measures"],[1,4,"enforces"],[3,4,"includes"],[5,2,"validates"],[5,1,"validates"]],
      records: [
        ["Original rollback", "Issue observed", "Checkout 1.0.0 stalled twice per reset. Some checkout 2.0.1 responses also exceeded the caller limit. Restoring the original checkout left this risk in place.", [["4","Original stalls"],["2","Clean resets"],["2.00 s","Caller limit"]], 1,
          [["Pricing first","The old checkout waited for the missing body."],["Checkout rollback","Restoring the original checkout exposed the stall again."]]],
        ["Final byte controls", "Expected responses", "A delayed final byte tests the difference between receiving headers and receiving a complete response. Both revised versions returned the expected results.", [["1.80 s","Pricing budget"],["10 of 10","Stalls returned 503"],["1,807.48 ms","Longest checkout"]], 4,
          [["1.60 s delay","200 · Complete quote"],["1.95 s delay","503 · Pricing unavailable"],["3.30 s delay","503 · Pricing unavailable"]]],
        ["Timed rehearsal", "Checks matched", "The corrected checkout rolled back from 2.0.2 to 1.0.1 before pricing returned from 2.0.1 to 1.0.0. Both resets covered all four old and new combinations.", [["2,042","Checks matched"],["1,295","Checkout calls"],["0","Calls over 2 s"]], 2,
          [["Reset one","914 checks including both rollback steps"],["Reset two","914 checks on clean fixtures"],["Supplement","214 validation and fault checks"]]]
      ],
      tasks: [
        ["Qualify the common rollback", "Independently verify the corrected checkout 1.0.1 with pricing and starter 1.0.0. Keep the original failure visible.", 1],
        ["Reconcile every caller", "Bind consumers, scheduled jobs and build dependencies to an owner before narrowing the scope.", 5],
        ["Prepare a fair comparison", "Give two eligible teams the same starting pair and independent acceptance tests. Freeze time and cost limits before assigning Lightyear.", 3]
      ],
      conclusion: "The corrected pair met the caller deadline in this rehearsal. The original checkout remains unsuitable for the tested stall. The proposed trial has no effort or savings result."
    },
    logistics: {
      name: "Logistics", title: "Reserve the last unit", question: "Can a writer hand over stock without losing or duplicating a reservation?",
      focus: 1, nodes: [
        ["Order", "Request", "Stable order key", "After a missing reply, resubmit the original order key. The same request returns the recorded decision. A changed quantity conflicts.", 0],
        ["Stock writer", "Service", "One active owner", "The database checks the writer and its ownership version. A delayed legacy request cannot write after the ownership transfer.", 1],
        ["Stock ledger", "Store", "PostgreSQL", "A successful reservation records the outcome, stock change and inventory event in one transaction. Each crash case finished with a single hold.", 2],
        ["Controller", "Process", "Handoff recovery", "A replacement connection reads the committed owner. It must finish an aborted switch or recognize an already committed switch.", 2],
        ["Owner version", "Rule", "2 → 3", "The original writer owns version 2. The transfer records version 3 for the new writer. Stale requests fail even with a previously valid order key.", 1],
        ["Outbox reader", "Projection", "Applied once", "The SQL consumer applied the event and treated its second delivery as a duplicate. This does not test a Kafka broker.", 2]
      ],
      edges: [[0,1,"reserves"],[1,2,"commits"],[3,4,"transfers"],[1,4,"checks"],[2,5,"publishes"]],
      records: [
        ["Last-unit race", "One reservation", "One hundred orders competed for one unit. Order 5 lost the first reply and recovered its original hold on retry. All 99 rejections stayed rejected.", [["100","Orders"],["1","Hold"],["99","Stable rejections"]], 0,
          [["Initial race","One hold committed before the reply was lost."],["Replay","All 100 orders retried without consuming a second unit."]]],
        ["Ownership transfer", "Old writer fenced", "The controller waited behind the existing write in both handoffs. The queued legacy request then waited for the switch and was rejected as stale.", [["2","Handoffs"],["56","Permission denials"],["0","Late legacy ledger writes"]], 4,
          [["Order 1 asks for one","Order 1 held the unit. Order 2 was rejected."],["Order 1 asks for two","Order 1 stayed rejected. Order 2 held the unit."]]],
        ["Controller crash", "Recovery verified", "The controller client was killed before or after commit. A fresh connection used the persisted owner to decide what to do. PostgreSQL stayed up.", [["4 of 4","Cases recovered"],["1 per case","Hold and event"],["0","Duplicate applications"]], 3,
          [["Before commit · 2 cases","Ownership stayed at version 2. Recovery completed the transfer once."],["After commit · 2 cases","Version 3 was already committed. Recovery kept the existing switch."],["SQL redelivery","Each event was applied once. The next delivery was a duplicate."]]]
      ],
      tasks: [
        ["Map every stock writer", "Confirm who can write through legacy, administrative, import and scheduled paths.", 1],
        ["Define database recovery coverage", "Specify a separate database outage and restart exercise. These cases stopped only the controller client.", 3],
        ["Plan broker replay coverage", "Define producer, consumer and acknowledgement failures for a future broker test. Current evidence ends at SQL redelivery.", 5]
      ],
      conclusion: "One reservation survived the race and each handoff case. Controller recovery used committed state. Database failure, Kafka recovery and live operations remain untested."
    }
  };

  const key = document.body.dataset.discovery;
  const pilot = workloads[key];
  if (!pilot) return;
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

  // Six typed entities on two rows. The same links drive the diagram and inspector.
  const graph = el("div", "pw-graph");
  const inspector = el("aside", "pw-inspector");
  inspector.setAttribute("aria-live", "polite");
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
  const links = pilot.edges.map(([from, to, verb]) => {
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
  const nodes = pilot.nodes.map(([title, type, caption], i) => {
    const node = button("", () => focusNode(i), "pw-node");
    const [x,y] = point(i);
    node.style.left = x / 8.2 + "%";
    node.style.top = y / 4.1 + "%";
    node.append(el("small", null, type), el("strong", null, title), el("span", null, caption));
    graph.append(node);
    return node;
  });
  function focusNode(id) {
    const [title, type, caption, description, record] = pilot.nodes[id];
    const neighbors = el("div", "pw-links");
    pilot.edges.forEach(([from, to, verb], i) => {
      const related = from === id || to === id;
      links[i].classList.toggle("pw-dim", !related);
      if (!related) return;
      const other = from === id ? to : from;
      neighbors.append(button(pilot.nodes[from][0] + " " + verb + " → " + pilot.nodes[to][0],
        () => { focusNode(other); nodes[other].focus({preventScroll:true}); }));
    });
    nodes.forEach((node, i) => node.setAttribute("aria-pressed", String(id === i)));
    inspector.replaceChildren(el("span", "pw-kicker", type + " / " + caption), el("h2", null, title),
      el("p", null, description), el("h3", null, "Connections"), neighbors,
      button("Inspect " + pilot.records[record][0].toLowerCase(), () => openRecord(record), "pw-button pw-main"));
  }
  const canvas = el("section", "pw-canvas");
  canvas.setAttribute("aria-label", pilot.name + " knowledge graph");
  const bar = el("div", "pw-tools");
  bar.append(el("strong", null, "Knowledge graph"), el("span", null,
    pilot.nodes.length + " entities · " + pilot.edges.length + " relationships"),
    button("Reset focus", () => focusNode(pilot.focus)));
  canvas.append(bar, graph, el("p", "pw-caption", "Select an entity to inspect its dependencies and recorded evidence. This graph maps the pilot only."));
  const split = el("div", "pw-split");
  split.append(canvas, inspector);
  discovery.append(heading(pilot.title, pilot.question), split);
  focusNode(pilot.focus);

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
    return button("Locate " + pilot.nodes[id][0] + " in Discovery", () => {
      show("discovery");
      focusNode(id);
      nodes[id].focus();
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
