"use strict";
// All state is tab-local. No saved handles, URL parameters, operator credentials or writes.
const schema = "tower.read/1.5";
const epoch = document.body.dataset.epoch;
const catalog = document.querySelector("#catalog");
const detail = document.querySelector("#detail");
const notice = document.querySelector("#notice");
const resources = ["campaigns", "runs", "attempts", "evidence"];
const fields = ["estate", "problem", "workload", "reader"];
let generation = 1, sequence = 0, current, renewal, expiry;
let selected, signature, catalogSignature, historyState;
let visibleUntil = 0, wallUntil = 0;
let readContext, showingInspect = false;

function expired() {
  return visibleUntil && (performance.now() >= visibleUntil || Date.now() >= wallUntil);
}

function armExpiry(deadline) {
  clearTimeout(expiry);
  visibleUntil = deadline;
  const remaining = Math.max(0, deadline - performance.now());
  wallUntil = Date.now() + remaining;
  expiry = setTimeout(() => clear("View expired. Refresh the catalog."), remaining);
}

function element(tag, text, className) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) node.className = className;
  return node;
}

function button(label, handler, className) {
  const node = element("button", label, className);
  node.type = "button";
  node.addEventListener("click", () => {
    if (!node.isConnected) return;
    if (expired()) return clear("View expired. Refresh the catalog.");
    handler();
  });
  return node;
}

function clear(message) {
  generation++;
  current?.abort();
  current = selected = historyState = signature = catalogSignature = null;
  clearTimeout(renewal);
  clearTimeout(expiry);
  visibleUntil = wallUntil = 0;
  readContext = null;
  showingInspect = false;
  catalog.replaceChildren();
  detail.replaceChildren();
  notice.textContent = message;
}

function discover() {
  clear("Checking access…");
  if (!document.hidden) refresh();
}

function select(item, revision) {
  clear("Reading the selected workload…");
  selected = {item, revision};
  refresh();
}

function move(state) {
  generation++;
  current?.abort();
  historyState = state;
  showingInspect = false;
  signature = null;
  detail.replaceChildren();
  notice.textContent = "Checking this view…";
  refresh();
}

function drawCatalog(data) {
  const next = JSON.stringify([data.items, selected?.item, data.registry_revision]);
  if (catalogSignature === next) return;
  catalogSignature = next;
  catalog.replaceChildren();
  for (const item of data.items) {
    const option = button(item.name, () => select(item, data.registry_revision));
    option.append(element("small", item.title));
    if (selected && fields.every(k => selected.item[k] === item[k])) option.setAttribute("aria-current", "true");
    catalog.append(option);
  }
}

function descend(depth, row) {
  const next = historyState.path.slice(0, depth);
  next.push(row);
  move({...historyState, path: next, cursors: historyState.cursors.slice(0, depth + 1)});
}

function pageAt(depth, cursor) {
  const cursors = historyState.cursors.slice(0, depth);
  cursors[depth] = cursor;
  move({...historyState, path: historyState.path.slice(0, depth), cursors});
}

function historyPanel(data, depth) {
  const stage = element("section", "", "stage");
  stage.append(element("h3", ["Campaigns", "Recorded runs", "Attempts", "Evidence"][depth]));
  if (!data.total) {
    stage.append(element("p", "No recorded examples in this view."));
    return stage;
  }
  if (depth === 3) {
    const row = data.items[0];
    if (row.reader === "paired") {
      for (const key of ["original", "candidate", "paired"]) {
        const label = key[0].toUpperCase() + key.slice(1);
        stage.append(element("strong", label + " · " + row[key] + " / " + row.required));
        const missing = row[key + "_missing"];
        if (missing?.length) stage.append(element("small", label + " missing · " + missing.join(", ")));
      }
    } else {
      stage.append(element("div", row.observed + " / " + row.required + " observations", "metric"));
    }
    const bar = element("progress", "");
    bar.max = row.required;
    bar.value = row.observed;
    bar.setAttribute("aria-label", "Observed checkpoints");
    stage.append(bar, element("p", row.source + " · " + row.reader + " · " + row.status));
    if (row.reader !== "paired" && row.missing.length) {
      stage.append(element("p", "Missing fields · " + row.missing.join(", "), "issue"));
    }
    if (row.differences.length) stage.append(element("p", "Observed differences · " + row.differences.join(", ")));
    stage.append(element("small", "Inspection only. No approval or release is available."));
    return stage;
  }
  if (data.total > data.returned) stage.append(element("small", data.returned + " shown of " + data.total));
  for (const row of data.items) {
    const key = ["campaign", "run", "attempt"][depth];
    if (depth === 2 && !data.allowed_actions.includes("inspect")) {
      stage.append(element("p", row.attempt + " · " + row.status));
      continue;
    }
    const active = historyState.path[depth]?.[key] === row[key];
    const option = button(row[key], () => descend(depth, row), active ? "active" : "");
    option.append(element("small", row.status || row.objective + " / " + row.target));
    stage.append(option);
  }
  if (historyState.cursors[depth]) stage.append(button("First page", () => pageAt(depth, null)));
  if (data.next_cursor) stage.append(button("Next page", () => pageAt(depth, data.next_cursor)));
  return stage;
}

function inventoryPanel(data) {
  const section = element("section", "", "inventory");
  section.setAttribute("aria-label", "Live synthetic inventory");
  section.append(element("h3", "Current inventory"), element("small", data.source + " · This workload only"));
  const counts = element("dl", "");
  for (const [name, count] of [["Services", data.services.length], ["Campaigns", data.campaigns],
    ["Runs", data.runs], ["Attempts", data.attempts]]) {
    const cell = element("div", "");
    cell.append(element("dt", name), element("dd", String(count)));
    counts.append(cell);
  }
  section.append(counts, element("small", "Example services · " + data.services.join(", ")));
  return section;
}

function pilotPanel(pilot) {
  const panel = element("section", "", "pilot");
  panel.setAttribute("aria-label", "Synthetic pilot walkthrough");
  const controls = element("div", "", "pilot-steps");
  controls.setAttribute("role", "group");
  controls.setAttribute("aria-label", "Walkthrough steps");
  const body = element("div", "", "pilot-body");
  body.setAttribute("aria-live", "polite");
  body.setAttribute("aria-atomic", "true");
  let index = 0;
  const tabs = pilot.steps.map((step, i) => {
    const tab = button("", () => show(i));
    tab.append(element("span", String(i + 1).padStart(2, "0")), step.label);
    return tab;
  });
  controls.append(...tabs);
  const foot = element("div", "", "pilot-foot");
  const previous = button("Previous", () => show(index - 1));
  const next = button("Next step", () => show((index + 1) % tabs.length), "primary");
  const counter = element("small", "");
  foot.append(previous, counter, next);
  panel.append(controls, body, foot);

  function show(position) {
    index = position;
    const step = pilot.steps[index];
    tabs.forEach((tab, i) => tab.setAttribute("aria-pressed", String(i === index)));
    const flow = element("ol", "", "pilot-flow");
    for (const [label, outcome] of step.flow) {
      const point = element("li", "");
      point.append(element("small", label), element("strong", outcome));
      flow.append(point);
    }
    const stats = element("dl", "", "pilot-stats");
    for (const [number, label] of step.stats) {
      const cell = element("div", "");
      cell.append(element("dt", label), element("dd", number));
      stats.append(cell);
    }
    const takeaway = element("p", step.note, "pilot-note");
    body.replaceChildren(element("h3", step.title), element("p", step.text), flow, stats, takeaway);
    counter.textContent = "Step " + (index + 1) + " of " + tabs.length;
    next.textContent = index === tabs.length - 1 ? "Start over" : "Next step";
    if (!index && document.activeElement === previous) tabs[0].focus();
    previous.disabled = index === 0;
  }
  show(0);
  return panel;
}

// Pin the two fixture texts to their workload, reader and service inventory.
// The digest guards accidental swaps and edits. The server still enforces access.
const walkthroughs = new Map([
  ["retail/pricing/mixed-versions/paired", "66d5ac76c9aa2154e8a1b69abeec176f33d93460f4b0541f7dc32384c22f79fa"],
  ["logistics-demo/stock/reserve-last-unit/rule", "a2eedc3f19b12e1fee0c006045108c60bd3943c4a3305196667707764ce43fea"]
]);

async function checkPilot(body, args) {
  const story = body.pilot;
  const key = fields.map(k => args[k]).join("/");
  const expected = walkthroughs.get(key);
  if (!expected || story?.key !== key || !body.inventory ||
      JSON.stringify(story.services) !== JSON.stringify(body.inventory.services)) throw Error();
  const bytes = new TextEncoder().encode(JSON.stringify(story));
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", bytes));
  if (Array.from(digest, n => n.toString(16).padStart(2, "0")).join("") !== expected) throw Error();
}

function drawSummary(summary, pages) {
  const next = JSON.stringify([summary.pilot, summary.inventory, summary.checklist, summary.blocker, summary.question,
    pages.map(p => [p.items, p.allowed_actions, p.newer_available, p.total, p.next_cursor])]);
  if (next === signature) return;
  signature = next;
  const item = selected.item;
  const list = element("ol", "");
  for (const step of summary.checklist) list.append(element("li", step));
  detail.replaceChildren(element("p", item.name + " / " + item.problem, "eyebrow"),
    element("h2", item.title), element("p", summary.question), element("p", summary.blocker, "issue"),
    inventoryPanel(summary.inventory), element("h3", "What to check"), list);
  if (summary.pilot) {
    const inventory = detail.querySelector(".inventory");
    inventory.querySelector("h3").textContent = "Separate training inventory";
    inventory.prepend(element("small", "The sample campaigns below are independent of the pilot."));
    detail.querySelector(".issue").before(
      element("p", "Recorded synthetic pilot", "eyebrow"), pilotPanel(summary.pilot));
  }
  if (pages.length) {
    const stamp = new Date(pages[0].as_of).toLocaleTimeString();
    detail.append(element("p", "History as of " + stamp + (pages[0].newer_available ? " · Newer records available" : "")));
  }
  detail.append(button(pages.length ? "Start a fresh history" : "Inspect history",
    () => move({path: [], cursors: []}), "primary"));
  pages.forEach((page, i) => detail.append(historyPanel(page, i)));
}

function filters(path, depth) {
  const args = {};
  if (depth > 0) {
    const {objective, target, campaign} = path[0];
    Object.assign(args, {objective, target, campaign});
  }
  if (depth > 1) args.run = path[1].run;
  if (depth > 2) args.attempt = path[2].attempt;
  return args;
}

function sameFields(got, expected) {
  return got && typeof got === "object" && !Array.isArray(got) &&
    Object.keys(got).length === Object.keys(expected).length &&
    Object.entries(expected).every(([key, value]) => got[key] === value);
}

function count(n) {
  return Number.isSafeInteger(n) && n >= 0;
}

function distinct(items) {
  return Array.isArray(items) && items.every(s => typeof s === "string" && s.trim()) &&
    new Set(items).size === items.length;
}

function validInventory(inv) {
  return inv && inv.source === "Synthetic registry" && distinct(inv.services) && inv.services.length > 0 &&
    [inv.campaigns, inv.runs, inv.attempts].every(count) && inv.runs <= inv.attempts &&
    (inv.campaigns || !inv.runs) && (inv.runs || !inv.attempts);
}

function validEvidence(row, args) {
  if (!row || row.evidence !== args.attempt || row.reader !== args.reader ||
      !count(row.required) || !row.required || !count(row.observed) ||
      !distinct(row.missing) || row.required - row.observed !== row.missing.length ||
      !distinct(row.differences) || row.differences.length > row.observed ||
      row.differences.some(name => row.missing.includes(name))) return false;
  const status = row.missing.length ? "Gap" : row.differences.length ? "Different" : "Illustrative match";
  if (row.status !== status) return false;
  if (row.reader !== "paired") return true;
  const absent = new Set();
  for (const side of ["original", "candidate"]) {
    const missing = row[side + "_missing"];
    if (!distinct(missing) || !count(row[side]) || row.required - row[side] !== missing.length) return false;
    for (const field of missing) absent.add(field);
  }
  return row.paired === row.observed && absent.size === row.missing.length &&
    row.missing.every(field => absent.has(field));
}

function validPage(name, body, args) {
  if (!Array.isArray(body.items) || !Number.isSafeInteger(body.total) || body.total < 0 ||
      body.returned !== body.items.length || body.returned > body.total || body.limit !== 100 ||
      body.returned > body.limit || (body.status === "empty") !== (body.total === 0) ||
      (body.total > 0 && !body.returned) || typeof body.truncated !== "boolean" ||
      (body.truncated ? typeof body.next_cursor !== "string" || !body.next_cursor : body.next_cursor !== null) ||
      (!args.cursor && body.truncated !== (body.total > body.returned))) return false;
  if (name === "evidence") {
    const row = body.items[0];
    const attempt = historyState?.path[2];
    return body.total === 1 && validEvidence(row, args) && count(row.sequence) &&
      row.sequence === attempt?.sequence && row.evidence === attempt?.attempt;
  }
  if (name === "runs") return body.items.every(item => item.campaign === args.campaign);
  return true;
}

async function refresh() {
  clearTimeout(renewal);
  if (expired()) return clear("View expired. Refresh the catalog.");
  const request = new AbortController();
  current = request;
  const live = () => current === request && !request.signal.aborted && !document.hidden;
  const started = performance.now();
  const wall = Date.now();
  let deadline = started + 15000, inspect = true;
  const guard = setTimeout(() => {
    if (current === request) clear("Access check timed out. Refresh the catalog.");
  }, 5000);
  async function get(name, args) {
    // Duplicated tabs can start at the same sequence number. Never persist this ID.
    const requestId = crypto.randomUUID().replaceAll("-", "");
    const request_sequence = String(++sequence);
    const query = {schema, selection_generation: String(generation), request_sequence, ...args};
    const response = await fetch("/api/tower/v1/" + name + "?" + new URLSearchParams(query), {
      signal: request.signal, cache: "no-store", credentials: "omit", redirect: "error",
      headers: {"X-Preview-Epoch": epoch, "X-Preview-Request": requestId}
    });
    if (!live()) throw Error();
    if (!response.ok) throw response.status;
    const body = await response.json();
    if (!live() || expired() || performance.now() - started >= 5000 || Date.now() - wall >= 5000 ||
        body.request_id !== requestId || body.schema !== schema || body.index_state !== "healthy" ||
        body.resource !== name || !sameFields(body.filters, Object.fromEntries(Object.entries(args).filter(
          ([k]) => !fields.includes(k) && !["navigation_id", "snapshot_id", "registry_revision"].includes(k)))) ||
        !["ok", "empty"].includes(body.status) || !Array.isArray(body.allowed_actions) ||
        !Number.isFinite(body.age_ms) ||
        body.age_ms < 0 || body.age_ms >= 30000 ||
        body.selection_generation !== query.selection_generation || body.request_sequence !== request_sequence ||
        !Number.isFinite(body.session_ms) || !body.registry_revision) throw Error();
    if (name === "summary" && !validInventory(body.inventory)) throw Error();
    if (!body.read_context || (readContext && readContext !== body.read_context)) throw 403;
    readContext = body.read_context;
    inspect = inspect && body.allowed_actions.includes("inspect");
    if (!inspect) {
      body.allowed_actions = [];
      delete body.pilot;
    }
    if (!inspect && (historyState?.path.length > 2 || showingInspect)) throw 403;
    if (name !== "catalog" && (args.registry_revision !== body.registry_revision ||
        fields.some(k => args[k] !== body.scope[k]))) throw Error();
    if ("pilot" in body) {
      if (name !== "summary") throw Error();
      await checkPilot(body, args);
      if (!live() || expired() || performance.now() - started >= 5000 || Date.now() - wall >= 5000) throw Error();
    }
    deadline = Math.min(deadline, started + body.session_ms, started + 30000 - body.age_ms);
    if (resources.includes(name)) {
      if (!validPage(name, body, args) || !body.navigation_id || !body.snapshot_id ||
          !Number.isFinite(body.remaining_ms) ||
          (!args.start && (args.navigation_id !== body.navigation_id || args.snapshot_id !== body.snapshot_id))) throw Error();
      deadline = Math.min(deadline, started + body.remaining_ms);
    }
    if (performance.now() >= deadline) throw Error();
    if (visibleUntil && deadline < visibleUntil) armExpiry(deadline);
    return body;
  }
  try {
    const data = await get("catalog", {});
    if (!live()) return;
    let summary;
    const pages = [];
    if (selected) {
      if (selected.revision !== data.registry_revision ||
          !data.items.some(item => fields.every(k => item[k] === selected.item[k]))) throw 409;
      const scope = {registry_revision: selected.revision};
      for (const k of fields) scope[k] = selected.item[k];
      if (performance.now() >= deadline) throw Error();
      if (!catalogSignature) {
        drawCatalog(data);
        armExpiry(deadline);
      }
      summary = await get("summary", scope);
      if (!live()) return;
      if (historyState) {
        const state = historyState;
        for (let i = 0; i <= state.path.length; i++) {
          const args = {...scope, ...filters(state.path, i), ...(state.pair || {start: "1"})};
          if (state.cursors[i]) args.cursor = state.cursors[i];
          const page = await get(resources[i], args);
          if (!live()) return;
          // Never follow a stale child through an empty or changed pinned parent.
          if (i < state.path.length && page.items.filter(row => sameFields(row, state.path[i])).length !== 1) {
            throw Error();
          }
          if (!state.pair) state.pair = {navigation_id: page.navigation_id, snapshot_id: page.snapshot_id};
          pages.push(page);
        }
      }
    }
    if (!live()) return;
    if (expired() || performance.now() >= deadline) throw Error();
    drawCatalog(data);
    if (!inspect && summary) delete summary.pilot;
    showingInspect = inspect && (pages.length >= 3 || Boolean(summary?.pilot));
    if (summary) drawSummary(summary, pages);
    notice.textContent = selected ? "Read-only · Synthetic records" :
      (data.items.length ? "Choose a workload to see its scope and evidence." : "No visible workloads.");
    armExpiry(deadline);
    renewal = setTimeout(refresh, Math.max(0, 4000 - (performance.now() - started)));
  } catch (error) {
    if (!live()) return;
    clear(error === 401 || error === 403 ? "Access ended. Reopen the preview." :
      "This view is unavailable. Refresh the catalog.");
    if (error === 409) discover();
  } finally {
    clearTimeout(guard);
  }
}

document.querySelector("#refresh").addEventListener("click", discover);
window.addEventListener("pagehide", () => clear("View hidden."));
window.addEventListener("pageshow", discover);
window.addEventListener("offline", () => clear("Disconnected."));
document.addEventListener("freeze", () => clear("View suspended."));
document.addEventListener("resume", discover);
window.addEventListener("focus", () => {
  if (expired()) clear("View expired. Refresh the catalog.");
});
document.addEventListener("visibilitychange", () => document.hidden ? clear("View hidden.") : discover());
