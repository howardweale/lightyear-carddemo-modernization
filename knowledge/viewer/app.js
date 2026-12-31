"use strict";

const NS = "http://www.w3.org/2000/svg";
const state = {
  meta: null,
  chatStatus: null,
  chatHistory: [],
  factoryRuns: [],
  portfolio: null,
  recovery: null,
  evaluations: [],
  memorySummary: null,
  dataSummary: null,
  runtimeRuns: [],
  auditSummary: null,
  auditEvents: [],
  auditReleaseId: null,
  operations: null,
  eventStream: null,
  liveRefreshTimer: null,
  livePollTimer: null,
  selection: null,
  workloadNodeIds: new Set(),
  selectedId: null,
  selectedEdgeId: null,
  edgeDetail: null,
  inspectedNode: null,
  traceStart: null,
  traceEnd: null,
  traceResult: null,
  positions: new Map(),
  zoom: { x: 0, y: 0, scale: 1 },
  drag: null,
  verifierToken: "",
  comboboxes: new Map(),
  fullSelection: null,
  densityBypass: false,
  graphFocusId: null,
  graphLabels: new Map(),
  graphRequestGeneration: 0,
  inspectorRequestGeneration: 0,
  searchRequestGeneration: 0,
  traceSearchRequestGeneration: { start: 0, end: 0 },
  neighborhoodController: null,
  inspectorController: null,
  layoutGeneration: 0,
};

const READABLE_NODE_LIMIT = 70;

const colors = {
  program: "var(--program)",
  structure: "var(--structure)",
  data: "var(--data)",
  rule: "var(--rule)",
  modern: "var(--modern)",
  verify: "var(--verify)",
  other: "var(--other)",
};

const groups = {
  cobol_program: "program", cobol_paragraph: "program", jcl_job: "program",
  jcl_step: "program", jcl_procedure: "program", executable: "program",
  copybook: "structure", cobol_field: "structure", cobol_file_handle: "structure",
  jcl_dd_name: "structure", jcl_dd_allocation: "structure",
  dataset: "data", db2_table: "data", db2_column: "structure", db2_index: "data",
  db2_constraint: "structure", db2_dcl: "structure", db2_sql_statement: "program",
  business_rule: "rule", modernization_workload: "rule",
  java_type: "modern", java_method: "modern", java_package: "modern", software_dependency: "modern",
  source_file: "structure",
  test_case: "verify", verification_scenario: "verify",
};

const $ = (id) => document.getElementById(id);

async function api(path, params = {}, options = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== "" && value !== undefined && value !== null) query.set(key, value);
  });
  const headers = state.verifierToken
    ? { Authorization: `Bearer ${state.verifierToken}` }
    : {};
  const controller = new AbortController();
  const forwardAbort = () => controller.abort();
  if (options.signal?.aborted) controller.abort();
  else options.signal?.addEventListener("abort", forwardAbort, { once: true });
  let timedOut = false;
  const timeout = setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, options.timeout || 20000);
  try {
    const response = await fetch(`${path}?${query}`, { headers, signal: controller.signal });
    const payload = await response.json();
    if (!response.ok) throw new Error(payload.error || `Request failed: ${response.status}`);
    return payload;
  } catch (error) {
    if (timedOut && isAbortError(error)) {
      const timeoutError = new Error("The request timed out. Check the connection and try again.");
      timeoutError.name = "TimeoutError";
      throw timeoutError;
    }
    throw error;
  } finally {
    clearTimeout(timeout);
    options.signal?.removeEventListener("abort", forwardAbort);
  }
}

function isAbortError(error) { return error?.name === "AbortError"; }

function setGraphLoading(loading, message = "Loading estate…") {
  $("graph-loading").hidden = !loading;
  $("graph-loading-message").textContent = message;
  $("graph").setAttribute("aria-busy", String(loading));
  $("estate-trigger").classList.toggle("loading", loading);
}

function cancelInspectorRequest(message = "Loading estate context…") {
  state.inspectorController?.abort();
  state.inspectorController = null;
  state.inspectorRequestGeneration += 1;
  switchRightPanel("inspector");
  $("inspector-placeholder").hidden = true;
  $("inspector").hidden = true;
  $("edge-inspector").hidden = true;
  $("inspector-loading").hidden = false;
  $("inspector-loading-message").textContent = message;
}

function finishInspectorLoading() {
  $("inspector-loading").hidden = true;
}

function showInspectorFailure(message) {
  finishInspectorLoading();
  $("inspector").hidden = true;
  $("edge-inspector").hidden = true;
  $("inspector-placeholder").hidden = false;
  $("inspector-placeholder-title").textContent = "Unable to load details";
  $("inspector-placeholder-message").textContent = message;
}

async function apiPost(path, body) {
  const headers = { "Content-Type": "application/json" };
  if (state.verifierToken) headers.Authorization = `Bearer ${state.verifierToken}`;
  const response = await fetch(path, {
    method: "POST",
    headers,
    body: JSON.stringify(body),
  });
  const payload = await response.json();
  if (!response.ok) throw new Error(payload.error || `Request failed: ${response.status}`);
  return payload;
}

function formatNumber(value) {
  return new Intl.NumberFormat().format(value || 0);
}

function groupFor(kind) { return groups[kind] || "other"; }

function setConnectionStatus(message) {
  $("status").setAttribute("aria-label", message);
  $("status").title = message;
  $("status-text").textContent = "";
}

const comboboxDefinitions = [
  ["customer-context", "Company"],
  ["problem-context", "Business problem"],
  ["workload-context", "Workload"],
  ["technology-scope", "Scope"],
  ["operator-lens", "Lens"],
];

function initializeComboboxes() {
  comboboxDefinitions.forEach(([id, label]) => enhanceSelect(id, label));
  document.addEventListener("click", (event) => {
    state.comboboxes.forEach((item) => {
      if (!item.widget.contains(event.target)) closeCombobox(item);
    });
    if (
      !$("estate-popover").hidden
      && !$("estate-popover").contains(event.target)
      && !$("estate-trigger").contains(event.target)
    ) toggleEstatePopover(false);
  });
}

function enhanceSelect(id, labelText) {
  const select = $(id);
  select.classList.add("native-select-proxy");
  select.tabIndex = -1;
  const widget = document.createElement("div");
  widget.className = "combobox";
  const trigger = document.createElement("button");
  trigger.type = "button";
  trigger.className = "combobox-trigger";
  trigger.setAttribute("role", "combobox");
  trigger.setAttribute("aria-haspopup", "listbox");
  trigger.setAttribute("aria-expanded", "false");
  const list = document.createElement("div");
  list.id = `${id}-listbox`;
  list.className = "combobox-list";
  list.setAttribute("role", "listbox");
  list.hidden = true;
  trigger.setAttribute("aria-controls", list.id);
  widget.append(trigger, list);
  select.after(widget);
  const item = { id, labelText, select, widget, trigger, list };
  state.comboboxes.set(id, item);
  trigger.addEventListener("click", () => toggleCombobox(item));
  trigger.addEventListener("keydown", (event) => {
    if (["ArrowDown", "ArrowUp", "Enter", " "].includes(event.key)) {
      event.preventDefault();
      openCombobox(item);
      list.querySelector('[role="option"]:not([aria-disabled="true"])')?.focus();
    } else if (event.key === "Escape") {
      closeCombobox(item);
    }
  });
  refreshCombobox(id);
}

function refreshCombobox(id) {
  const item = state.comboboxes.get(id);
  if (!item) return;
  const selected = item.select.selectedOptions[0];
  item.trigger.replaceChildren();
  const label = document.createElement("span");
  label.className = "combobox-label";
  label.textContent = item.labelText;
  const value = document.createElement("span");
  value.className = "combobox-value";
  value.textContent = selected?.textContent || "Choose…";
  const arrow = document.createElement("span");
  arrow.className = "combobox-arrow";
  arrow.textContent = "⌄";
  arrow.setAttribute("aria-hidden", "true");
  item.trigger.append(label, value, arrow);
  item.list.replaceChildren();
  [...item.select.options].forEach((option) => {
    const button = document.createElement("button");
    button.type = "button";
    button.setAttribute("role", "option");
    button.setAttribute("aria-selected", String(option.value === item.select.value));
    button.setAttribute("aria-disabled", String(option.disabled));
    button.disabled = option.disabled;
    button.textContent = option.textContent;
    button.addEventListener("click", () => {
      item.select.value = option.value;
      refreshCombobox(id);
      closeCombobox(item);
      item.select.dispatchEvent(new Event("change", { bubbles: true }));
    });
    button.addEventListener("keydown", (event) => {
      if (event.key === "Escape") {
        closeCombobox(item);
        item.trigger.focus();
      } else if (["ArrowDown", "ArrowUp", "Home", "End"].includes(event.key)) {
        event.preventDefault();
        const enabled = [...item.list.querySelectorAll('[role="option"]:not([aria-disabled="true"])')];
        const current = enabled.indexOf(event.currentTarget);
        const next = event.key === "Home" ? 0
          : event.key === "End" ? enabled.length - 1
            : event.key === "ArrowDown" ? Math.min(enabled.length - 1, current + 1)
              : Math.max(0, current - 1);
        enabled[next]?.focus();
      }
    });
    item.list.appendChild(button);
  });
}

function openCombobox(item) {
  state.comboboxes.forEach((candidate) => {
    if (candidate !== item) closeCombobox(candidate);
  });
  item.list.hidden = false;
  item.trigger.setAttribute("aria-expanded", "true");
}

function closeCombobox(item) {
  item.list.hidden = true;
  item.trigger.setAttribute("aria-expanded", "false");
}

function toggleCombobox(item) {
  if (item.list.hidden) openCombobox(item);
  else closeCombobox(item);
}

function toggleEstatePopover(open) {
  $("estate-popover").hidden = !open;
  $("estate-trigger").setAttribute("aria-expanded", String(open));
}

function renderEstateTrigger() {
  const company = selectedOperatorCompany();
  const problem = selectedOperatorProblem();
  $("estate-trigger-value").textContent = company?.name || "Choose estate";
  $("estate-trigger").title = problem && company
    ? `${company.name} · ${problem.name}`
    : "Choose estate";
}

async function initialize() {
  try {
    if (window.location.protocol === "file:") {
      throw new Error("Static file mode cannot connect to the live graph. Open http://127.0.0.1:8765 after starting the Control Tower.");
    }
    [state.meta, state.chatStatus] = await Promise.all([
      api("/api/meta"),
      api("/api/chat/status"),
    ]);
    renderGraphMetrics();
    renderEstateBoundary();
    setConnectionStatus("Loading initial estate");
    $("live-endpoint").textContent = `Live endpoint · ${window.location.host}`;
    const companyId = window.LightyearDiscovery?.company;
    if (document.body.dataset.discovery && !companyId) throw new Error("Discovery workload unavailable.");
    populateOperatorContext({ companyId });
    initializeComboboxes();
    populatePerspectives();
    populateLegend();
    configureChat();
    bindControls();
    state.operations = state.meta.operations || await api("/api/operations/status");
    renderLiveStatus();
    await activateSelectedWorkload(false);
    $("status-dot").classList.add("online");
    setConnectionStatus("Control Tower loaded");
    connectLivePlane();
  } catch (error) {
    setError(error);
  }
}

function renderGraphMetrics() {
  const stats = state.meta.statistics;
  $("metric-nodes").textContent = formatNumber(stats.node_count);
  $("metric-edges").textContent = formatNumber(stats.edge_count);
  $("metric-rules").textContent = formatNumber(stats.nodes_by_kind.business_rule);
  $("metric-hash").textContent = state.meta.content_sha256.slice(0, 12);
  $("metric-hash").title = state.meta.content_sha256;
}

function renderEstateBoundary() {
  $("estate-boundary").hidden = true;
  if (state.meta.projection_type !== "lightyear-composite-estate") return;
  const boundary = $("estate-boundary");
  boundary.hidden = false;
  const fragments = state.meta.fragments || [];
  $("estate-fragments").textContent = `${fragments.length} validated`;
  $("estate-base-hash").textContent = state.meta.canonical_content_sha256.slice(0, 10);
  $("estate-composite-hash").textContent = state.meta.content_sha256.slice(0, 10);
  $("metric-hash").title = `Snapshot: ${state.meta.content_sha256}\nCanonical base: ${state.meta.canonical_content_sha256}\nComposite: ${state.meta.content_sha256}`;
  $("estate-boundary-statement").textContent = state.meta.claim_boundary?.statement || "Read-only composition of separately governed evidence.";
}

function populatePerspectives(preferredPerspectiveId = "") {
  const select = $("perspective");
  const previous = select.value;
  select.replaceChildren();
  const companyId = selectedOperatorCompany()?.id;
  const perspectives = state.meta.perspectives.filter((item) => !companyId || item.customer_id === companyId);
  perspectives.forEach((item) => {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = item.name;
    select.appendChild(option);
  });
  const requested = preferredPerspectiveId || previous;
  if ([...select.options].some((item) => item.value === requested)) select.value = requested;
}

function populateLegend() {
  $("legend").replaceChildren();
  const labels = { program: "Legacy flow", structure: "Data structure", data: "Dataset", rule: "Rule / workload", modern: "Modern code", verify: "Verification", other: "Other" };
  Object.entries(labels).forEach(([group, label]) => {
    const item = document.createElement("div");
    item.className = "legend-item";
    const dot = document.createElement("span");
    dot.className = "legend-dot";
    dot.style.background = colors[group];
    const text = document.createElement("span");
    text.textContent = label;
    item.append(dot, text);
    $("legend").appendChild(item);
  });
}

function populateOperatorContext(preferred = {}) {
  const context = state.meta.operator_context;
  const companies = $("customer-context");
  const problems = $("problem-context");
  const workloads = $("workload-context");
  const scopes = $("technology-scope");
  const lenses = $("operator-lens");
  companies.replaceChildren();
  problems.replaceChildren();
  workloads.replaceChildren();
  scopes.replaceChildren();
  lenses.replaceChildren();
  (context.companies || context.customers).forEach((item) => {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = item.name;
    companies.appendChild(option);
  });
  if (preferred.companyId) {
    companies.value = preferred.companyId;
    if (companies.value !== preferred.companyId) {
      throw new Error("This workload is missing from the loaded graph. Reopen Discovery.");
    }
  }
  populateProblemOptions(preferred.problemId, preferred.workloadId);
  context.scopes.forEach((item) => {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = item.planned ? `${item.name} · planned` : item.name;
    option.disabled = !item.available;
    scopes.appendChild(option);
  });
  context.lenses.forEach((item) => {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = item.planned ? `${item.name} · planned` : item.name;
    option.disabled = item.planned;
    lenses.appendChild(option);
  });
  if ([...scopes.options].some((item) => item.value === preferred.scopeId)) scopes.value = preferred.scopeId;
  if ([...lenses.options].some((item) => item.value === preferred.lensId)) lenses.value = preferred.lensId;
  comboboxDefinitions.forEach(([id]) => refreshCombobox(id));
  renderOperatorContext();
  renderTraceCoverage();
}

function populateProblemOptions(preferredProblemId, preferredWorkloadId) {
  const problems = $("problem-context");
  problems.replaceChildren();
  state.meta.operator_context.problems
    .filter((item) => item.company_id === $("customer-context").value)
    .forEach((item) => {
      const option = document.createElement("option");
      option.value = item.id;
      option.textContent = item.name;
      problems.appendChild(option);
    });
  if ([...problems.options].some((item) => item.value === preferredProblemId)) problems.value = preferredProblemId;
  refreshCombobox("problem-context");
  populateWorkloadOptions(preferredWorkloadId);
}

function populateWorkloadOptions(preferredWorkloadId) {
  const workloads = $("workload-context");
  workloads.replaceChildren();
  const problem = selectedOperatorProblem();
  const allowed = new Set(problem?.workload_ids || []);
  state.meta.operator_context.workloads
    .filter((item) => item.problem_id === problem?.id && allowed.has(item.id))
    .forEach((item) => {
      const option = document.createElement("option");
      option.value = item.id;
      option.textContent = item.name.replace(/^CardDemo\s+/i, "");
      workloads.appendChild(option);
    });
  if ([...workloads.options].some((item) => item.value === preferredWorkloadId)) workloads.value = preferredWorkloadId;
  refreshCombobox("workload-context");
  updateWorkloadVisibility();
}

function updateWorkloadVisibility() {
  const control = $("workload-context-control");
  if (!control) return;
  const count = $("workload-context").options.length;
  control.hidden = count <= 1;
  control.setAttribute("aria-hidden", count <= 1 ? "true" : "false");
}

function selectedOperatorCompany() {
  const companies = state.meta.operator_context.companies || state.meta.operator_context.customers;
  return companies.find((item) => item.id === $("customer-context").value);
}

function selectedOperatorProblem() {
  return state.meta.operator_context.problems.find((item) => item.id === $("problem-context").value);
}

function selectedOperatorWorkload() {
  return state.meta.operator_context.workloads.find((item) => item.id === $("workload-context").value);
}

function selectedOperatorScope() {
  return state.meta.operator_context.scopes.find((item) => item.id === $("technology-scope").value);
}

function selectedOperatorLens() {
  return state.meta.operator_context.lenses.find((item) => item.id === $("operator-lens").value);
}

function renderOperatorContext() {
  const customer = selectedOperatorCompany();
  const problem = selectedOperatorProblem();
  const workload = selectedOperatorWorkload();
  const scope = selectedOperatorScope();
  const lens = selectedOperatorLens();
  if (!(customer && problem && workload && scope && lens)) return;
  $("operator-context-path").textContent = `${customer.name} / ${problem.name} / ${workload.name.replace(/^CardDemo\s+/i, "")}`;
  $("operator-context-description").textContent = `${workload.description} ${scope.description} ${lens.description} Estate projection: ${formatNumber(customer.node_count)} nodes · ${formatNumber(customer.edge_count)} relationships.`;
  $("customer-evidence-badge").textContent = workload.target_status
    ? `${customer.evidence_class} · ${workload.target_status}`
    : `${customer.evidence_class} evidence`;
  const published = $("published-qualification");
  published.replaceChildren();
  published.hidden = !workload.publication_run_id;
  if (workload.publication_run_id) {
    for (const [label, field] of [["MS65 rehearsal passed", "production_readiness_artifact"], ["MS66 equivalence passed", "whole_application_artifact"], ["MS67 nonproduction passed", "platform_qualification_artifact"]]) {
      const link = document.createElement("a");
      link.textContent = label;
      link.href = `https://github.com/howardweale/lightyear-carddemo-modernization/blob/main/${workload[field]}`;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
      published.append(link, document.createTextNode(" · "));
    }
    published.append(document.createTextNode("Customer production approval remains MS68."));
  }
  $("metric-nodes").textContent = formatNumber(customer.node_count);
  $("metric-edges").textContent = formatNumber(customer.edge_count);
  $("metric-rules").textContent = formatNumber(customer.rule_count);
  renderEstateTrigger();
  window.LightyearDiscovery?.syncReference(customer, problem);
  window.LightyearContext?.setEstate(customer);
}

async function activateSelectedWorkload(resetScope = false) {
  const workload = selectedOperatorWorkload();
  if (!workload) {
    renderOperatorContext();
    return;
  }
  if (
    resetScope
    && [...$("technology-scope").options].some((item) => item.value === "all-estate")
  ) {
    $("technology-scope").value = "all-estate";
    refreshCombobox("technology-scope");
  }
  if (resetScope) toggleEstatePopover(false);
  // Never display the previous graph under the new workload while a request is pending.
  $("graph").style.visibility = "hidden";
  $("density-guard").hidden = true;
  $("selection-count").textContent = "Loading graph…";
  populatePerspectives(workload.perspective_id);
  renderOperatorContext();
  const perspective = state.meta.perspectives.find((item) => item.id === workload.perspective_id);
  if (perspective) {
    $("perspective").value = perspective.id;
    if (!await loadPerspective()) return;
  } else {
    $("graph-title").textContent = workload.name;
    if (!await loadNeighborhood(workload.root, 3)) return;
  }
  state.workloadNodeIds = new Set((state.fullSelection || state.selection).nodes.map((item) => item.id));
}

async function refreshWorkloadBoundary() {
  const workload = selectedOperatorWorkload();
  if (!workload) return;
  if (state.fullSelection?.root === workload.root) {
    state.workloadNodeIds = new Set(state.fullSelection.nodes.map((item) => item.id));
    return;
  }
  const perspective = state.meta.perspectives.find((item) => item.id === workload.perspective_id);
  const boundary = await api("/api/neighborhood", {
    node: workload.root,
    depth: perspective?.depth || 3,
    audience: $("audience").value,
    limit: 1000,
  });
  state.workloadNodeIds = new Set(boundary.nodes.map((item) => item.id));
}

function renderTraceCoverage() {
  const container = $("trace-coverage");
  container.replaceChildren();
  state.meta.operator_context.platforms
    .filter((item) => ["COBOL", "PL/I", "DB2", "VSAM", "IMS", "Oracle", "SAP ASE"].includes(item.name))
    .forEach((item) => {
      const badge = document.createElement("span");
      badge.className = `platform-badge ${item.status === "projected" ? "projected" : "missing"}`;
      badge.textContent = item.status === "projected" ? `${item.name} · ${formatNumber(item.node_count)}` : `${item.name} · not in graph`;
      badge.title = item.description || `${item.node_count} projected graph entities`;
      container.appendChild(badge);
    });
  const examples = $("trace-examples");
  examples.replaceChildren();
  state.meta.operator_context.trace.examples.forEach((item) => {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = item.name;
    button.dataset.evidenceClass = item.evidence_class;
    button.title = item.claim;
    button.addEventListener("click", async () => {
      chooseTraceEndpoint("start", {
        id: item.source, name: item.source_name, kind: item.source_kind,
        operator_platform: item.source_platform,
      });
      chooseTraceEndpoint("end", {
        id: item.target, name: item.target_name, kind: item.target_kind,
        operator_platform: item.target_platform,
      });
      $("trace-direction").value = "directed";
      await runTrace();
    });
    examples.appendChild(button);
  });
}

function bindControls() {
  $("estate-trigger").addEventListener("click", () => toggleEstatePopover($("estate-popover").hidden));
  $("close-estate").addEventListener("click", () => toggleEstatePopover(false));
  $("customer-context").addEventListener("change", async () => {
    populateProblemOptions();
    refreshCombobox("customer-context");
    await activateSelectedWorkload(true);
  });
  $("problem-context").addEventListener("change", async () => {
    populateWorkloadOptions();
    refreshCombobox("problem-context");
    await activateSelectedWorkload(true);
  });
  $("workload-context").addEventListener("change", async () => {
    await activateSelectedWorkload(true);
  });
  $("technology-scope").addEventListener("change", async () => {
    renderOperatorContext();
    applyOperatorFocus();
  });
  $("operator-lens").addEventListener("change", async () => {
    renderOperatorContext();
    applyOperatorFocus();
    if ($("operator-lens").value === "runtime") {
      switchRightPanel("runtime");
      await loadRuntimeRuns(true);
    } else if ($("operator-lens").value === "qualification") {
      switchRightPanel("evaluation");
      await loadEvaluations(true);
    }
  });
  $("perspective").addEventListener("change", loadPerspective);
  $("depth").addEventListener("change", () => {
    const root = state.selection?.root || selectedPerspective()?.root;
    if (root) loadNeighborhood(root, Number($("depth").value));
  });
  $("audience").addEventListener("change", async () => {
    if ($("audience").value === "verifier" && !state.verifierToken) {
      $("audience").value = "implementer";
      openVerifierDialog();
      return;
    }
    await applyAudienceChange();
  });
  $("fit").addEventListener("click", fitGraph);
  $("focus-node").addEventListener("click", () => loadNeighborhood(state.selectedId));
  $("open-proof-run").addEventListener("click", async () => {
    await window.controlTowerDecisions.openProof(selectedOperatorWorkload()?.root);
  });
  $("trace-start-node").addEventListener("click", () => chooseTraceEndpoint("start", state.inspectedNode));
  $("density-collapse").addEventListener("click", () => applyDensityReduction("packages"));
  $("density-rules").addEventListener("click", () => applyDensityReduction("rules"));
  $("density-bridges").addEventListener("click", () => applyDensityReduction("bridges"));
  $("density-render-all").addEventListener("click", () => {
    state.densityBypass = true;
    renderGraph();
    requestAnimationFrame(focusInitialGraphNode);
  });
  $("density-reset").addEventListener("click", restoreFullSelection);
  $("verifier-form").addEventListener("submit", unlockVerifierView);
  $("cancel-verifier").addEventListener("click", closeVerifierDialog);
  $("ask-edge").addEventListener("click", () => {
    switchRightPanel("chat");
    $("chat-question").value = "Why does this relationship exist?";
    $("chat-question").focus();
  });
  $("edge-source").addEventListener("click", () => inspectNode(state.edgeDetail.source));
  $("edge-target").addEventListener("click", () => inspectNode(state.edgeDetail.target));
  $("trace-edge").addEventListener("click", () => {
    document.querySelectorAll(".edge").forEach((item) => {
      item.classList.toggle("selected", item.dataset.id === state.selectedEdgeId);
    });
    fitGraph();
  });
  $("close-source").addEventListener("click", () => { $("source-drawer").hidden = true; });
  $("inspector-tab").addEventListener("click", () => switchRightPanel("inspector"));
  $("trace-tab").addEventListener("click", () => switchRightPanel("trace"));
  $("chat-tab").addEventListener("click", () => switchRightPanel("chat"));
  $("factory-tab").addEventListener("click", async () => {
    switchRightPanel("factory");
    await loadFactoryRuns(true);
  });
  $("portfolio-tab").addEventListener("click", async () => {
    switchRightPanel("portfolio");
    await loadPortfolio(true);
  });
  $("recovery-tab").addEventListener("click", async () => {
    switchRightPanel("recovery");
    await loadRecovery(true);
  });
  $("evaluation-tab").addEventListener("click", async () => {
    switchRightPanel("evaluation");
    await loadEvaluations(true);
  });
  $("memory-tab").addEventListener("click", async () => {
    switchRightPanel("memory");
    await loadMemory(true);
  });
  $("data-tab").addEventListener("click", async () => {
    switchRightPanel("data");
    await loadData(true);
  });
  $("runtime-tab").addEventListener("click", async () => {
    switchRightPanel("runtime");
    await loadRuntimeRuns(true);
  });
  $("audit-tab").addEventListener("click", async () => {
    switchRightPanel("audit");
    await loadAudit(true);
  });
  $("refresh-factory").addEventListener("click", () => loadFactoryRuns(true));
  $("refresh-portfolio").addEventListener("click", () => loadPortfolio(true));
  $("refresh-recovery").addEventListener("click", () => loadRecovery(true));
  $("refresh-evaluations").addEventListener("click", () => loadEvaluations(true));
  $("refresh-memory").addEventListener("click", () => loadMemory(true));
  $("refresh-data").addEventListener("click", () => loadData(true));
  $("refresh-runtime").addEventListener("click", () => loadRuntimeRuns(true));
  $("refresh-audit").addEventListener("click", () => loadAudit(true));
  $("view-audit-dossier").addEventListener("click", loadAuditDossier);
  $("live-alerts").addEventListener("click", async () => {
    switchRightPanel("recovery");
    await loadRecovery(true);
  });
  $("clear-chat").addEventListener("click", resetChat);
  $("clear-trace").addEventListener("click", clearTrace);
  $("run-trace").addEventListener("click", runTrace);
  bindTraceSearch("start");
  bindTraceSearch("end");
  $("chat-form").addEventListener("submit", submitChat);
  $("chat-suggestions").addEventListener("click", (event) => {
    const button = event.target.closest("button");
    if (!button) return;
    $("chat-question").value = button.textContent;
    $("chat-question").focus();
  });
  $("chat-question").addEventListener("keydown", (event) => {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      $("chat-form").requestSubmit();
    }
  });
  let searchTimer;
  $("search").addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(runSearch, 180);
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !$("source-drawer").hidden) {
      $("source-drawer").hidden = true;
      return;
    }
    if (event.key === "Escape" && !$("estate-popover").hidden) {
      toggleEstatePopover(false);
      $("estate-trigger").focus();
      return;
    }
    if (event.key === "/" && document.activeElement !== $("search")) {
      event.preventDefault();
      $("search").focus();
    }
  });
  bindPanZoom();
}

function openVerifierDialog() {
  $("verifier-error").textContent = "";
  $("verifier-token").value = "";
  $("verifier-dialog").showModal();
  $("verifier-token").focus();
}

function closeVerifierDialog() {
  $("verifier-dialog").close();
  $("audience").value = "implementer";
}

async function unlockVerifierView(event) {
  event.preventDefault();
  const token = $("verifier-token").value.trim();
  if (!token) return;
  state.verifierToken = token;
  try {
    await api("/api/search", { q: "INTCALC", audience: "verifier", limit: 1 });
    $("audience").value = "verifier";
    $("verifier-dialog").close();
    await applyAudienceChange();
  } catch (error) {
    state.verifierToken = "";
    $("verifier-error").textContent = "That token was not accepted by this Control Tower session.";
    $("verifier-token").select();
  }
}

async function applyAudienceChange() {
  $("search").value = "";
  $("search-results").replaceChildren();
  resetChat();
  await loadPerspective();
  await refreshWorkloadBoundary();
}

function renderLiveStatus() {
  const status = state.operations;
  if (!status) return;
  $("live-updated").textContent = `Updated ${new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" })}`;
  const connection = $("live-connection");
  connection.textContent = status.connection === "live" ? "Live" : status.connection === "unavailable" ? "Offline" : "Reconnecting";
  connection.className = `live-connection ${status.connection || "connecting"}`;
  $("live-sequence").textContent = `sequence ${status.latest_sequence || 0}`;
  const sources = $("live-sources");
  sources.replaceChildren();
  (status.sources || []).filter((source) => source.source !== "graph").forEach((source) => {
    const chip = document.createElement("button");
    chip.type = "button";
    chip.className = `live-source ${source.freshness}`;
    chip.dataset.source = source.source;
    chip.title = `${source.trust_class}; observed ${source.last_observed_at || "never"}`;
    const age = source.age_seconds === null ? "no signal" : source.age_seconds < 2 ? "now" : `${source.age_seconds}s`;
    const name = document.createElement("b");
    name.textContent = source.source.charAt(0).toUpperCase() + source.source.slice(1);
    const detail = document.createElement("small");
    detail.textContent = `${source.freshness} · ${age}`;
    chip.append(name, detail);
    chip.addEventListener("click", () => openEvidencePlane(source.source));
    sources.appendChild(chip);
  });
  const binding = status.graph_binding;
  const identity = binding?.identity;
  const bindingCard = $("graph-binding");
  const bindingState = identity?.binding_status === "invalidated"
    ? "invalidated"
    : binding?.freshness || "connecting";
  bindingCard.className = `graph-binding ${bindingState}`;
  $("graph-binding-hash").textContent = identity?.content_sha256
    ? identity.content_sha256.slice(0, 12)
    : "binding…";
  $("graph-binding-hash").title = identity?.content_sha256 || "Graph identity unavailable";
  $("graph-binding-detail").textContent = identity
    ? `${formatNumber(identity.node_count)} entities · ${formatNumber(identity.edge_count)} relationships · ${identity.binding_status}`
    : "Verifying graph identity";
  const alerts = status.alerts || [];
  const alertButton = $("live-alerts");
  alertButton.textContent = alerts.length
    ? `${alerts.length} alert${alerts.length === 1 ? "" : "s"} · ${alerts[0].message}`
    : "No active alerts";
  alertButton.className = `live-alerts ${alerts.some((item) => item.severity === "critical") ? "critical" : alerts.length ? "warning" : "healthy"}`;
  alertButton.title = alerts.map((item) => item.message).join("\n") || "No active operational alerts";
}

function openEvidencePlane(source) {
  const views = {
    factory: "factory",
    portfolio: "portfolio",
    recovery: "recovery",
    quality: "evaluation",
    memory: "memory",
    data: "data",
    runtime: "runtime",
    audit: "audit",
  };
  const view = views[source];
  if (!view) return;
  const tab = $(`${view}-tab`) || (view === "evaluation" ? $("evaluation-tab") : null);
  if (tab) tab.click();
}

async function refreshGraphProjection() {
  const previousPerspective = $("perspective").value;
  const previousCustomer = $("customer-context").value;
  const previousProblem = $("problem-context").value;
  const previousWorkload = $("workload-context").value;
  const previousScope = $("technology-scope").value;
  const previousLens = $("operator-lens").value;
  state.meta = await api("/api/meta");
  renderGraphMetrics();
  renderEstateBoundary();
  populatePerspectives();
  populateOperatorContext({
    companyId: previousCustomer,
    problemId: previousProblem,
    workloadId: previousWorkload,
    scopeId: previousScope,
    lensId: previousLens,
  });
  populateLegend();
  if ([...$("perspective").options].some((item) => item.value === previousPerspective)) $("perspective").value = previousPerspective;
  renderOperatorContext();
  renderTraceCoverage();
  await loadPerspective();
  await refreshWorkloadBoundary();
}

function connectLivePlane() {
  startLiveStatusPolling();
  if (!window.EventSource) {
    state.operations.connection = "unavailable";
    renderLiveStatus();
    return;
  }
  if (state.eventStream) state.eventStream.close();
  const after = state.operations?.latest_sequence || 0;
  const stream = new EventSource(`/api/operations/stream?after=${after}`);
  state.eventStream = stream;
  stream.addEventListener("ready", () => {
    state.operations.connection = "live";
    $("status-dot").className = "status-dot online";
    setConnectionStatus("Live graph stream connected");
    renderLiveStatus();
  });
  stream.addEventListener("operational-event", (message) => {
    const event = JSON.parse(message.data);
    state.operations.latest_sequence = event.sequence;
    scheduleLiveRefresh(event.source, event.payload?.refresh_hint);
  });
  stream.onerror = () => {
    state.operations.connection = "reconnecting";
    $("status-dot").className = "status-dot";
    setConnectionStatus("Live stream reconnecting");
    renderLiveStatus();
  };
}

function startLiveStatusPolling() {
  clearInterval(state.livePollTimer);
  state.livePollTimer = setInterval(async () => {
    try {
      const connection = state.operations?.connection || "reconnecting";
      state.operations = await api("/api/operations/status");
      state.operations.connection = connection;
      renderLiveStatus();
    } catch (error) {
      state.operations.connection = "reconnecting";
      renderLiveStatus();
    }
  }, navigator.connection?.saveData ? 30000 : 15000);
}

function scheduleLiveRefresh(source, hint) {
  clearTimeout(state.liveRefreshTimer);
  state.liveRefreshTimer = setTimeout(async () => {
    try {
      state.operations = await api("/api/operations/status");
      renderLiveStatus();
      const target = hint || source;
      const refreshers = {
        graph: refreshGraphProjection,
        factory: () => loadFactoryRuns(false),
        portfolio: () => loadPortfolio(false),
        recovery: () => loadRecovery(false),
        quality: () => loadEvaluations(false),
        memory: () => loadMemory(false),
        runtime: () => loadRuntimeRuns(false),
        audit: () => loadAudit(false),
      };
      if (refreshers[target]) await refreshers[target]();
    } catch (error) {
      console.warn("Live projection refresh failed", error);
    }
  }, 180);
}

function selectedPerspective() {
  return state.meta.perspectives.find((item) => item.id === $("perspective").value);
}

async function loadPerspective() {
  const perspective = selectedPerspective();
  if (!perspective) return false;
  $("depth").value = String(perspective.depth);
  $("perspective-description").textContent = perspective.description;
  $("graph-title").textContent = perspective.name;
  return loadNeighborhood(perspective.root, perspective.depth);
}

async function loadNeighborhood(nodeId, overrideDepth) {
  state.neighborhoodController?.abort();
  const controller = new AbortController();
  state.neighborhoodController = controller;
  const requestGeneration = ++state.graphRequestGeneration;
  const requestedName = selectedOperatorWorkload()?.name || "selected estate";
  setGraphLoading(true, `Loading ${requestedName}…`);
  cancelInspectorRequest(`Loading ${requestedName} root…`);
  try {
    const depth = overrideDepth || Number($("depth").value);
    const selection = await api("/api/neighborhood", {
      node: nodeId,
      depth,
      audience: $("audience").value,
      limit: 1000,
    }, { signal: controller.signal, timeout: 30000 });
    if (requestGeneration !== state.graphRequestGeneration) return false;
    state.fullSelection = selection;
    const collapsed = selection.nodes.length > READABLE_NODE_LIMIT
      ? collapseImplementationPackages(selection)
      : selection;
    const autoReduced = selection.nodes.length > READABLE_NODE_LIMIT
      && collapsed.nodes.length <= READABLE_NODE_LIMIT;
    state.selection = autoReduced ? collapsed : selection;
    state.densityBypass = autoReduced;
    state.selectedId = nodeId;
    state.selectedEdgeId = null;
    state.edgeDetail = null;
    $("density-reset").hidden = !autoReduced;
    $("density-reset").textContent = autoReduced ? "Reduction options" : "Restore selection";
    $("selection-count").textContent = autoReduced
      ? `${state.selection.nodes.length} visible · ${selection.nodes.length} total · packages collapsed`
      : `${state.selection.nodes.length} nodes · ${state.selection.edges.length} links${state.selection.truncated ? " · bounded" : ""}`;
    renderGraph();
    $("graph").style.visibility = "";
    await inspectNode(nodeId);
    return requestGeneration === state.graphRequestGeneration;
  } catch (error) {
    if (!isAbortError(error) && requestGeneration === state.graphRequestGeneration) {
      if ($("graph").style.visibility === "hidden") $("selection-count").textContent = "Graph unavailable";
      showInspectorFailure(error.message);
      setError(error);
    }
    return false;
  } finally {
    if (requestGeneration === state.graphRequestGeneration) {
      state.neighborhoodController = null;
      setGraphLoading(false);
    }
  }
}

function applyOperatorFocus() {
  if (!state.selection) return;
  const scope = selectedOperatorScope();
  const lens = selectedOperatorLens();
  const focusedPlatforms = new Set(scope.platforms || []);
  const platformById = new Map(state.selection.nodes.map((node) => [node.id, node.operator_platform]));
  const dataRelations = new Set([
    "ACCESSES", "ALLOCATES", "ASSIGNED_TO", "BACKED_BY", "BINDS", "HAS_COLUMN",
    "HAS_CONSTRAINT", "HAS_DATASET_GROUP", "ISSUES_SQL", "READS", "READS_TABLE",
    "READS_WRITES", "REFERENCES_COLUMN", "RESOLVES_TO", "SENSITIVE_TO", "USES_DBD",
    "USES_PSB", "WRITES", "WRITES_TABLE",
  ]);
  const dependencyRelations = new Set([
    "ACCESSES", "CALLS", "DEPENDS_ON", "EXECUTES", "ISSUES", "ISSUES_SQL",
    "LEGACY_ENTRYPOINT", "MODERN_ENTRYPOINT", "READS", "READS_TABLE", "READS_WRITES",
    "STARTS_PROGRAM", "USES_COPYBOOK", "USES_DBD", "USES_PSB", "WRITES", "WRITES_TABLE",
  ]);
  document.querySelectorAll(".node").forEach((element) => {
    const platform = platformById.get(element.dataset.id);
    const outsideScope = focusedPlatforms.size && !focusedPlatforms.has(platform);
    const node = state.selection.nodes.find((item) => item.id === element.dataset.id);
    const outsideLens = lens.id === "modernization" && !["modern", "rule", "verify"].includes(groupFor(node.kind));
    element.classList.toggle("scope-muted", Boolean(outsideScope));
    element.classList.toggle("lens-muted", Boolean(outsideLens));
  });
  document.querySelectorAll(".edge").forEach((element) => {
    const touchesScope = !focusedPlatforms.size
      || focusedPlatforms.has(platformById.get(element.dataset.source))
      || focusedPlatforms.has(platformById.get(element.dataset.target));
    const relation = element.dataset.relation;
    const lensMatch = lens.id === "data-flow"
      ? dataRelations.has(relation)
      : lens.id === "dependencies"
        ? dependencyRelations.has(relation)
        : true;
    element.classList.toggle("scope-muted", !touchesScope);
    element.classList.toggle("lens-muted", !lensMatch);
  });
}

function bindTraceSearch(role) {
  const input = $(`trace-${role}-search`);
  let timer;
  input.addEventListener("input", () => {
    clearTimeout(timer);
    timer = setTimeout(() => runTraceSearch(role), 180);
  });
}

async function runTraceSearch(role) {
  const requestGeneration = ++state.traceSearchRequestGeneration[role];
  const input = $(`trace-${role}-search`);
  const container = $(`trace-${role}-results`);
  const query = input.value.trim();
  container.replaceChildren();
  if (query.length < 2) return;
  const requestedExternal = state.meta.operator_context.platforms.find((item) => (
    item.status !== "projected"
    && (
      (item.name === "Oracle" && /\boracle\b/i.test(query))
      || (item.name === "SAP ASE" && /\b(?:sap\s+ase|sybase|ase)\b/i.test(query))
    )
  ));
  if (requestedExternal) {
    container.textContent = `${requestedExternal.name} qualification evidence exists, but the platform is not projected into this graph. Attach a graph fragment and customer integration edges first.`;
    return;
  }
  try {
    const payload = await api("/api/search", {
      q: query,
      audience: $("audience").value,
      customer: selectedOperatorCompany()?.id,
      limit: 12,
    });
    if (requestGeneration !== state.traceSearchRequestGeneration[role]) return;
    if (!payload.results.length) {
      container.textContent = "No matching graph entity.";
      return;
    }
    payload.results.forEach((node) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "search-result";
      const name = document.createElement("strong");
      name.textContent = node.name;
      const kind = document.createElement("span");
      kind.textContent = `${node.operator_platform} · ${node.kind.replaceAll("_", " ")}`;
      button.append(name, kind);
      button.addEventListener("click", () => chooseTraceEndpoint(role, node));
      container.appendChild(button);
    });
  } catch (error) {
    if (requestGeneration === state.traceSearchRequestGeneration[role] && !isAbortError(error)) setError(error);
  }
}

function chooseTraceEndpoint(role, node) {
  if (!node) return;
  const endpoint = {
    id: node.id,
    name: node.name,
    kind: node.kind,
    operator_platform: node.operator_platform,
  };
  if (role === "start") state.traceStart = endpoint;
  else state.traceEnd = endpoint;
  $(`trace-${role}-search`).value = endpoint.name;
  $(`trace-${role}-results`).replaceChildren();
  renderTraceEndpoints();
  switchRightPanel("trace");
}

function renderTraceEndpoints() {
  [["start", state.traceStart], ["end", state.traceEnd]].forEach(([role, endpoint]) => {
    const container = $(`trace-${role}-selection`);
    container.replaceChildren();
    if (!endpoint) {
      container.textContent = role === "start" ? "No start selected" : "No destination selected";
      return;
    }
    const name = document.createElement("strong");
    name.textContent = endpoint.name;
    const detail = document.createElement("span");
    detail.textContent = `${endpoint.operator_platform} · ${endpoint.kind.replaceAll("_", " ")}`;
    container.append(name, detail);
  });
  $("run-trace").disabled = !(state.traceStart && state.traceEnd);
}

async function runTrace() {
  if (!state.traceStart || !state.traceEnd) return;
  const button = $("run-trace");
  button.disabled = true;
  button.textContent = "Tracing…";
  try {
    const payload = await api("/api/trace", {
      from: state.traceStart.id,
      to: state.traceEnd.id,
      direction: $("trace-direction").value,
      audience: $("audience").value,
    });
    state.traceResult = payload;
    renderTraceResult();
    if (payload.status === "found") {
      state.selection = {
        root: state.traceStart.id,
        depth: payload.trace.hop_count,
        audience: $("audience").value,
        nodes: payload.trace.nodes,
        edges: payload.trace.edges,
        truncated: false,
        trace: true,
      };
      $("graph-title").textContent = `Evidence trace: ${state.traceStart.name} → ${state.traceEnd.name}`;
      $("selection-count").textContent = `${payload.trace.nodes.length} nodes · ${payload.trace.hop_count} directed hops · static evidence`;
      renderGraph();
    }
  } catch (error) {
    setError(error);
  } finally {
    button.textContent = "Trace path";
    button.disabled = !(state.traceStart && state.traceEnd);
  }
}

function renderTraceResult() {
  const result = $("trace-result");
  const steps = $("trace-steps");
  result.replaceChildren();
  steps.replaceChildren();
  if (!state.traceResult || state.traceResult.status !== "found") {
    result.className = "trace-result gap";
    const strong = document.createElement("strong");
    strong.textContent = "No evidenced path found";
    const text = document.createElement("p");
    text.textContent = "This does not prove the systems are unrelated. It means the current graph cannot support the requested path claim.";
    result.append(strong, text);
    return;
  }
  const trace = state.traceResult.trace;
  result.className = "trace-result found";
  const title = document.createElement("strong");
  title.textContent = `${trace.hop_count} hops across ${trace.platforms.join(" → ")}`;
  const trust = document.createElement("p");
  const evidence = trace.evidence_class === "static-reference-fixture"
    ? "STATIC REFERENCE FIXTURE"
    : "STATIC SOURCE EVIDENCE";
  trust.className = "trace-trust";
  trust.textContent = `${evidence} · NON-CUSTOMER · RUNTIME NOT OBSERVED`;
  const boundary = document.createElement("p");
  boundary.textContent = trace.limitation;
  result.append(title, trust, boundary);
  trace.nodes.forEach((node, index) => {
    const item = document.createElement("li");
    const platform = document.createElement("span");
    platform.textContent = node.operator_platform;
    const name = document.createElement("strong");
    name.textContent = node.name;
    item.append(platform, name);
    if (index < trace.edges.length) {
      const relation = document.createElement("code");
      relation.textContent = `${trace.edges[index].relation} →`;
      item.appendChild(relation);
    }
    item.addEventListener("click", () => inspectNode(node.id));
    steps.appendChild(item);
  });
}

function clearTrace() {
  state.traceStart = null;
  state.traceEnd = null;
  state.traceResult = null;
  $("trace-start-search").value = "";
  $("trace-end-search").value = "";
  $("trace-start-results").replaceChildren();
  $("trace-end-results").replaceChildren();
  $("trace-steps").replaceChildren();
  $("trace-result").className = "trace-result";
  $("trace-result").textContent = "Select two graph entities. A result is shown only when the current projection contains an evidenced path.";
  renderTraceEndpoints();
}

async function runSearch() {
  const requestGeneration = ++state.searchRequestGeneration;
  const query = $("search").value.trim();
  const container = $("search-results");
  container.replaceChildren();
  if (query.length < 2) return;
  try {
    const payload = await api("/api/search", {
      q: query,
      audience: $("audience").value,
      customer: selectedOperatorCompany()?.id,
      limit: 30,
    });
    if (requestGeneration !== state.searchRequestGeneration) return;
    const estateId = selectedOperatorCompany()?.id;
    const results = payload.results.filter((item) => item.customer_id === estateId);
    if (!results.length) {
      container.textContent = "No matching entities in the selected estate";
      return;
    }
    results.forEach((node) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "search-result";
      const name = document.createElement("strong");
      name.textContent = node.name;
      const kind = document.createElement("span");
      kind.textContent = node.kind.replaceAll("_", " ");
      button.append(name, kind);
      button.addEventListener("click", async () => {
        container.replaceChildren();
        $("search").value = node.name;
        $("graph-title").textContent = `Focused: ${node.name}`;
        await loadNeighborhood(node.id);
      });
      container.appendChild(button);
    });
  } catch (error) {
    if (requestGeneration === state.searchRequestGeneration && !isAbortError(error)) setError(error);
  }
}

function applyDensityReduction(mode) {
  if (!state.fullSelection) return;
  if (mode === "packages") state.selection = collapseImplementationPackages(state.fullSelection);
  else if (mode === "rules") state.selection = rulesAndProofSelection(state.fullSelection);
  else state.selection = legacyModernBridgeSelection(state.fullSelection);
  state.densityBypass = true;
  $("density-reset").hidden = false;
  $("density-reset").textContent = "Restore selection";
  $("selection-count").textContent = `${state.selection.nodes.length} nodes · ${state.selection.edges.length} links · reduced view`;
  renderGraph();
  requestAnimationFrame(focusInitialGraphNode);
}

function restoreFullSelection() {
  if (!state.fullSelection) return;
  state.selection = state.fullSelection;
  state.densityBypass = false;
  $("density-reset").hidden = true;
  $("selection-count").textContent = `${state.selection.nodes.length} nodes · ${state.selection.edges.length} links`;
  renderGraph();
}

function collapseImplementationPackages(selection) {
  const packages = new Map();
  selection.nodes.forEach((node) => {
    if (!["java_type", "java_method"].includes(node.kind)) return;
    const qualified = node.id.replace(/^(?:modern|oracle-reference|cloudbank-reference):java-(?:type|method):/, "").split("#")[0];
    const packageName = node.properties?.package || qualified.split(".").slice(0, -1).join(".") || "java";
    const estatePackage = `${node.properties?.customer_id || "carddemo-reference"}:${packageName}`;
    if (!packages.has(estatePackage)) packages.set(estatePackage, { packageName, members: [] });
    packages.get(estatePackage).members.push(node);
  });
  const replacement = new Map();
  const collapsed = [];
  packages.forEach(({ packageName, members }, estatePackage) => {
    if (members.length < 2) return;
    const id = `collapsed:java-package:${estatePackage}`;
    members.forEach((member) => replacement.set(member.id, id));
    collapsed.push({
      id,
      kind: "java_package",
      name: `${packageName.split(".").pop()} ×${members.length}`,
      operator_platform: "Java",
      collapsed_members: members,
      properties: { statement: `${members.length} Java types and methods collapsed from ${packageName}.` },
    });
  });
  const nodes = selection.nodes.filter((node) => !replacement.has(node.id)).concat(collapsed);
  const edgeKeys = new Set();
  const edges = [];
  selection.edges.forEach((edge) => {
    const source = replacement.get(edge.source) || edge.source;
    const target = replacement.get(edge.target) || edge.target;
    if (source === target) return;
    const key = `${source}\u0000${edge.relation}\u0000${target}`;
    if (edgeKeys.has(key)) return;
    edgeKeys.add(key);
    edges.push({ ...edge, id: `collapsed:${edges.length}:${edge.relation}`, source, target });
  });
  return { ...selection, root: replacement.get(selection.root) || selection.root, nodes, edges };
}

function rulesAndProofSelection(selection) {
  const keep = new Set(selection.nodes
    .filter((node) => ["rule", "verify"].includes(groupFor(node.kind)) || node.id === selection.root)
    .map((node) => node.id));
  selection.edges.forEach((edge) => {
    if (keep.has(edge.source) || keep.has(edge.target)) {
      keep.add(edge.source);
      keep.add(edge.target);
    }
  });
  return inducedSelection(selection, keep);
}

function legacyModernBridgeSelection(selection) {
  const byId = new Map(selection.nodes.map((node) => [node.id, node]));
  const legacy = new Set(["program", "structure", "data"]);
  const modern = new Set(["modern", "rule", "verify"]);
  const keep = new Set([selection.root]);
  selection.edges.forEach((edge) => {
    const sourceGroup = groupFor(byId.get(edge.source)?.kind);
    const targetGroup = groupFor(byId.get(edge.target)?.kind);
    if ((legacy.has(sourceGroup) && modern.has(targetGroup)) || (modern.has(sourceGroup) && legacy.has(targetGroup))) {
      keep.add(edge.source);
      keep.add(edge.target);
    }
  });
  return inducedSelection(selection, keep);
}

function inducedSelection(selection, keep) {
  return {
    ...selection,
    nodes: selection.nodes.filter((node) => keep.has(node.id)),
    edges: selection.edges.filter((edge) => keep.has(edge.source) && keep.has(edge.target)),
  };
}

function boxesIntersect(a, b, padding = 3) {
  return !(
    a.x + a.width + padding <= b.x
    || b.x + b.width + padding <= a.x
    || a.y + a.height + padding <= b.y
    || b.y + b.height + padding <= a.y
  );
}

function boxOverlapArea(a, b, padding = 3) {
  const horizontal = Math.max(0, Math.min(a.x + a.width + padding, b.x + b.width + padding) - Math.max(a.x - padding, b.x - padding));
  const vertical = Math.max(0, Math.min(a.y + a.height + padding, b.y + b.height + padding) - Math.max(a.y - padding, b.y - padding));
  return horizontal * vertical;
}

function compactGraphLabel(value, limit = 42) {
  const text = String(value || "Unnamed node");
  if (text.length <= limit) return text;
  const tailLength = Math.max(10, Math.floor((limit - 1) * 0.46));
  const headLength = limit - tailLength - 1;
  return `${text.slice(0, headLength)}…${text.slice(-tailLength)}`;
}

function nodeLabelQualifier(node) {
  const properties = node.properties || {};
  if (properties.program) return String(properties.program);
  if (properties.type) return String(properties.type).split(".").at(-1);
  if (properties.module) return String(properties.module);
  if (properties.path) {
    const parts = String(properties.path).split("/");
    if (parts.length > 1) return parts.at(-2);
  }
  const parts = String(node.id || "").split(":");
  return parts.length > 2 ? parts.at(-2) : String(node.kind || "node").replaceAll("_", " ");
}

function graphLabels(nodes, limit = 42) {
  const nameCounts = new Map();
  nodes.forEach((node) => nameCounts.set(node.name, (nameCounts.get(node.name) || 0) + 1));
  const labels = new Map();
  const used = new Set();
  nodes.forEach((node) => {
    const qualified = nameCounts.get(node.name) > 1
      ? `${nodeLabelQualifier(node)} · ${node.name}`
      : node.name;
    let label = compactGraphLabel(qualified, limit);
    if (used.has(label)) {
      const suffix = ` · ${nodeLabelQualifier(node)}`;
      label = compactGraphLabel(`${qualified}${suffix}`, limit);
    }
    let ordinal = 2;
    const base = label;
    while (used.has(label)) {
      const suffix = ` · ${ordinal}`;
      label = `${base.slice(0, Math.max(1, limit - suffix.length))}${suffix}`;
      ordinal += 1;
    }
    used.add(label);
    labels.set(node.id, label);
  });
  return labels;
}

function labelPlacements(nodes, edges, positions, width, height, rootId, labels = graphLabels(nodes)) {
  const degrees = new Map(nodes.map((node) => [node.id, 0]));
  edges.forEach((edge) => {
    degrees.set(edge.source, (degrees.get(edge.source) || 0) + 1);
    degrees.set(edge.target, (degrees.get(edge.target) || 0) + 1);
  });
  const ordered = [...nodes].sort((a, b) => {
    if (a.id === rootId) return -1;
    if (b.id === rootId) return 1;
    return (degrees.get(b.id) || 0) - (degrees.get(a.id) || 0);
  });
  const occupied = [];
  const placements = new Map();
  ordered.forEach((node) => {
    const point = positions.get(node.id);
    if (!point) return;
    const labelWidth = Math.max(38, (labels.get(node.id) || compactGraphLabel(node.name)).length * 6.2 + 16);
    const labelHeight = 19;
    const candidates = [0, 18, 36, 54].flatMap((offset) => [
      { name: `north-${offset}`, x: -labelWidth / 2, y: -29 - offset },
      { name: `north-east-${offset}`, x: 9 + offset, y: -25 - offset },
      { name: `east-${offset}`, x: 9 + offset, y: -8 },
      { name: `south-east-${offset}`, x: 9 + offset, y: 10 + offset },
      { name: `south-${offset}`, x: -labelWidth / 2, y: 10 + offset },
      { name: `south-west-${offset}`, x: -labelWidth - 9 - offset, y: 10 + offset },
      { name: `west-${offset}`, x: -labelWidth - 9 - offset, y: -8 },
      { name: `north-west-${offset}`, x: -labelWidth - 9 - offset, y: -25 - offset },
    ]);
    const placement = candidates.find((candidate) => {
      const box = {
        x: point.x + candidate.x,
        y: point.y + candidate.y,
        width: labelWidth,
        height: labelHeight,
      };
      const inside = box.x >= 3 && box.y >= 3 && box.x + box.width <= width - 3 && box.y + box.height <= height - 3;
      return inside && !occupied.some((other) => boxesIntersect(box, other));
    });
    const visiblePlacement = placement || candidates
      .map((candidate) => {
        const absoluteX = Math.min(Math.max(3, point.x + candidate.x), Math.max(3, width - labelWidth - 3));
        const absoluteY = Math.min(Math.max(3, point.y + candidate.y), Math.max(3, height - labelHeight - 3));
        const box = { x: absoluteX, y: absoluteY, width: labelWidth, height: labelHeight };
        const overlap = occupied.reduce((total, other) => total + boxOverlapArea(box, other), 0);
        return {
          name: `fallback-${candidate.name}`,
          x: absoluteX - point.x,
          y: absoluteY - point.y,
          overlap,
        };
      })
      .sort((a, b) => a.overlap - b.overlap)[0];
    occupied.push({
      x: point.x + visiblePlacement.x,
      y: point.y + visiblePlacement.y,
      width: labelWidth,
      height: labelHeight,
    });
    placements.set(node.id, { ...visiblePlacement, width: labelWidth, height: labelHeight });
  });
  return placements;
}

function focusInitialGraphNode() {
  const preferred = state.graphFocusId || state.selection?.root;
  const target = document.querySelector(`.node[data-id="${CSS.escape(preferred || "")}"]`)
    || document.querySelector(".node");
  if (target) focusGraphNode(target.dataset.id);
}

function focusGraphNode(nodeId) {
  const nodes = [...document.querySelectorAll(".node")];
  const target = nodes.find((item) => item.dataset.id === nodeId);
  if (!target) return;
  nodes.forEach((item) => item.setAttribute("tabindex", item === target ? "0" : "-1"));
  state.graphFocusId = nodeId;
  target.focus({ preventScroll: true });
}

function focusDirectionalNeighbor(nodeId, key) {
  const origin = state.positions.get(nodeId);
  if (!origin) return;
  const candidates = state.selection.nodes
    .filter((node) => node.id !== nodeId && state.positions.has(node.id))
    .map((node) => {
      const point = state.positions.get(node.id);
      const dx = point.x - origin.x;
      const dy = point.y - origin.y;
      const allowed = key === "ArrowLeft" ? dx < 0
        : key === "ArrowRight" ? dx > 0
          : key === "ArrowUp" ? dy < 0
            : dy > 0;
      if (!allowed) return null;
      const primary = key === "ArrowLeft" || key === "ArrowRight" ? Math.abs(dx) : Math.abs(dy);
      const cross = key === "ArrowLeft" || key === "ArrowRight" ? Math.abs(dy) : Math.abs(dx);
      return { id: node.id, score: Math.hypot(dx, dy) + cross * 1.5 - primary * 0.15 };
    })
    .filter(Boolean)
    .sort((a, b) => a.score - b.score);
  if (candidates.length) focusGraphNode(candidates[0].id);
}

function handleGraphNodeKeydown(event, node) {
  if (event.key === "Enter" || event.key === " ") {
    event.preventDefault();
    if (node.collapsed_members) inspectCollapsedPackage(node);
    else inspectNode(node.id);
    return;
  }
  if (["ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown"].includes(event.key)) {
    event.preventDefault();
    focusDirectionalNeighbor(node.id, event.key);
    return;
  }
  if (event.key === "Home") {
    event.preventDefault();
    focusGraphNode(state.selection.root);
  }
}

function renderGraph() {
  const layoutGeneration = ++state.layoutGeneration;
  $("edges").replaceChildren();
  $("nodes").replaceChildren();
  state.positions.clear();
  const graph = $("graph");
  if (state.selection.nodes.length > READABLE_NODE_LIMIT && !state.densityBypass) {
    graph.hidden = true;
    $("density-guard").hidden = false;
    $("density-count").textContent = formatNumber(state.selection.nodes.length);
    const collapsed = collapseImplementationPackages(state.selection);
    const reduction = state.selection.nodes.length - collapsed.nodes.length;
    $("density-collapse").textContent = `Collapse implementation packages (−${reduction})`;
    return;
  }
  graph.hidden = false;
  $("density-guard").hidden = true;
  const width = graph.clientWidth || 800;
  const height = graph.clientHeight || 650;
  const nodes = state.selection.nodes;
  state.graphLabels = graphLabels(nodes);
  const rootIndex = nodes.findIndex((node) => node.id === state.selection.root);
  nodes.forEach((node, index) => {
    const angle = (Math.PI * 2 * index) / Math.max(1, nodes.length);
    const radius = rootIndex === index ? 0 : Math.min(width, height) * (0.18 + 0.22 * ((index % 5) / 5));
    state.positions.set(node.id, {
      x: width / 2 + Math.cos(angle) * radius,
      y: height / 2 + Math.sin(angle) * radius,
      vx: 0, vy: 0,
      fixed: rootIndex === index,
    });
  });

  state.selection.edges.forEach((edge) => {
    const line = document.createElementNS(NS, "line");
    line.classList.add("edge");
    line.dataset.id = edge.id;
    line.dataset.source = edge.source;
    line.dataset.target = edge.target;
    line.dataset.relation = edge.relation;
    const title = document.createElementNS(NS, "title");
    title.textContent = edge.relation;
    line.appendChild(title);
    $("edges").appendChild(line);
    const hit = document.createElementNS(NS, "line");
    hit.classList.add("edge-hit");
    hit.dataset.id = edge.id;
    hit.dataset.source = edge.source;
    hit.dataset.target = edge.target;
    hit.setAttribute("role", "button");
    hit.setAttribute("tabindex", "0");
    hit.setAttribute("aria-label", `Inspect ${edge.relation.replaceAll("_", " ")} relationship`);
    const inspect = (event) => {
      event.stopPropagation();
      inspectEdge(edge.id);
    };
    hit.addEventListener("click", inspect);
    hit.addEventListener("keydown", (event) => {
      if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        inspect(event);
      }
    });
    hit.addEventListener("pointerenter", () => line.classList.add("hovered"));
    hit.addEventListener("pointerleave", () => line.classList.remove("hovered"));
    hit.addEventListener("focus", () => line.classList.add("focused"));
    hit.addEventListener("blur", () => line.classList.remove("focused"));
    $("edges").appendChild(hit);
  });

  nodes.forEach((node) => {
    const group = document.createElementNS(NS, "g");
    group.classList.add("node");
    if (node.id === state.selection.root) group.classList.add("root");
    group.dataset.id = node.id;
    group.dataset.platform = node.operator_platform;
    group.setAttribute("role", "button");
    group.setAttribute("focusable", "true");
    group.setAttribute("tabindex", node.id === (state.graphFocusId || state.selection.root) ? "0" : "-1");
    group.setAttribute("aria-label", `${node.name}, ${node.kind.replaceAll("_", " ")}, graph node`);
    const circle = document.createElementNS(NS, "circle");
    circle.setAttribute("r", node.id === state.selection.root ? "10" : "7");
    circle.style.fill = colors[groupFor(node.kind)];
    const title = document.createElementNS(NS, "title");
    title.textContent = `${node.name}\n${node.kind}`;
    circle.appendChild(title);
    const labelText = state.graphLabels.get(node.id) || compactGraphLabel(node.name);
    const pill = document.createElementNS(NS, "rect");
    pill.classList.add("node-label-pill");
    pill.setAttribute("x", "9");
    pill.setAttribute("y", "-8");
    pill.setAttribute("width", String(Math.max(38, labelText.length * 6.2 + 16)));
    pill.setAttribute("height", "19");
    pill.setAttribute("rx", "9.5");
    const label = document.createElementNS(NS, "text");
    label.setAttribute("x", "11");
    label.setAttribute("y", "3.5");
    label.textContent = labelText;
    group.append(circle, pill, label);
    group.addEventListener("click", (event) => {
      event.stopPropagation();
      if (node.collapsed_members) inspectCollapsedPackage(node);
      else inspectNode(node.id);
    });
    group.addEventListener("focus", () => { state.graphFocusId = node.id; });
    group.addEventListener("keydown", (event) => handleGraphNodeKeydown(event, node));
    group.addEventListener("pointerdown", startNodeDrag);
    $("nodes").appendChild(group);
  });
  relaxLayout(0, layoutGeneration);
  applyOperatorFocus();
  requestAnimationFrame(fitGraph);
}

function relaxLayout(iteration, layoutGeneration) {
  if (!state.selection || layoutGeneration !== state.layoutGeneration) return;
  const nodes = state.selection.nodes;
  const finalIteration = nodes.length > 50 ? 75 : 110;
  if (iteration > finalIteration) {
    updatePositions(true);
    fitGraph();
    return;
  }
  const width = $("graph").clientWidth;
  const height = $("graph").clientHeight;
  for (let i = 0; i < nodes.length; i += 1) {
    const a = state.positions.get(nodes[i].id);
    if (a.fixed) continue;
    let fx = (width / 2 - a.x) * 0.0009;
    let fy = (height / 2 - a.y) * 0.0009;
    for (let j = 0; j < nodes.length; j += 1) {
      if (i === j) continue;
      const b = state.positions.get(nodes[j].id);
      const dx = a.x - b.x;
      const dy = a.y - b.y;
      const distance2 = Math.max(80, dx * dx + dy * dy);
      fx += (dx / Math.sqrt(distance2)) * (900 / distance2);
      fy += (dy / Math.sqrt(distance2)) * (900 / distance2);
    }
    a.vx = (a.vx + fx) * 0.85;
    a.vy = (a.vy + fy) * 0.85;
  }
  state.selection.edges.forEach((edge) => {
    const a = state.positions.get(edge.source);
    const b = state.positions.get(edge.target);
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const distance = Math.max(1, Math.hypot(dx, dy));
    const pull = (distance - 90) * 0.015;
    if (!a.fixed) { a.vx += (dx / distance) * pull; a.vy += (dy / distance) * pull; }
    if (!b.fixed) { b.vx -= (dx / distance) * pull; b.vy -= (dy / distance) * pull; }
  });
  state.positions.forEach((position) => {
    if (!position.fixed) { position.x += position.vx; position.y += position.vy; }
  });
  updatePositions(iteration % 8 === 0 || iteration === finalIteration);
  requestAnimationFrame(() => relaxLayout(iteration + 1, layoutGeneration));
}

function updatePositions(placeLabels = true) {
  document.querySelectorAll(".node").forEach((element) => {
    const point = state.positions.get(element.dataset.id);
    element.setAttribute("transform", `translate(${point.x},${point.y})`);
  });
  document.querySelectorAll(".edge, .edge-hit").forEach((element) => {
    const source = state.positions.get(element.dataset.source);
    const target = state.positions.get(element.dataset.target);
    element.setAttribute("x1", source.x);
    element.setAttribute("y1", source.y);
    element.setAttribute("x2", target.x);
    element.setAttribute("y2", target.y);
  });
  if (!placeLabels) return;
  const placements = labelPlacements(
    state.selection.nodes,
    state.selection.edges,
    state.positions,
    $("graph").clientWidth,
    $("graph").clientHeight,
    state.selection.root,
    state.graphLabels,
  );
  document.querySelectorAll(".node").forEach((element) => {
    const placement = placements.get(element.dataset.id);
    const pill = element.querySelector(".node-label-pill");
    const label = element.querySelector("text");
    const visible = Boolean(placement);
    pill.style.display = visible ? "" : "none";
    label.style.display = visible ? "" : "none";
    if (!visible) return;
    pill.setAttribute("x", placement.x);
    pill.setAttribute("y", placement.y);
    pill.setAttribute("width", placement.width);
    label.setAttribute("x", placement.x + 2);
    label.setAttribute("y", placement.y + 13);
    element.dataset.labelPosition = placement.name;
  });
}

function inspectCollapsedPackage(node) {
  state.inspectedNode = node;
  state.selectedId = null;
  state.selectedEdgeId = null;
  state.edgeDetail = null;
  $("inspector-placeholder").hidden = true;
  $("inspector").hidden = false;
  $("edge-inspector").hidden = true;
  $("detail-kind").textContent = "collapsed Java package";
  $("detail-kind").style.background = colors.modern;
  $("detail-name").textContent = node.name;
  $("detail-id").textContent = node.id.replace("collapsed:java-package:", "");
  $("detail-statement").hidden = false;
  $("detail-statement").textContent = node.properties.statement;
  renderProperties({ members: node.collapsed_members.map((item) => item.name) });
  $("detail-evidence").textContent = "Expand the full selection to inspect the source evidence for each member.";
  renderRuntimeProjection(null, $("detail-runtime"));
  $("detail-relations").textContent = `${node.collapsed_members.length} implementation members are represented by this package node.`;
  $("focus-node").disabled = true;
  $("trace-start-node").disabled = true;
  $("chat-focus").textContent = `${node.name} · collapsed Java package`;
  switchRightPanel("inspector");
}

async function inspectNode(nodeId) {
  state.inspectorController?.abort();
  const controller = new AbortController();
  state.inspectorController = controller;
  const requestGeneration = ++state.inspectorRequestGeneration;
  switchRightPanel("inspector");
  $("inspector-placeholder").hidden = true;
  $("inspector").hidden = true;
  $("edge-inspector").hidden = true;
  $("inspector-loading").hidden = false;
  $("inspector-loading-message").textContent = "Loading node details…";
  document.querySelectorAll(".node").forEach((item) => item.classList.toggle("active", item.dataset.id === nodeId));
  try {
    const node = await api(
      "/api/node",
      { id: nodeId, audience: $("audience").value },
      { signal: controller.signal },
    );
    if (requestGeneration !== state.inspectorRequestGeneration) return false;
    state.inspectedNode = node;
    state.selectedId = nodeId;
    state.selectedEdgeId = null;
    state.edgeDetail = null;
    $("focus-node").disabled = false;
    $("trace-start-node").disabled = false;
    document.querySelectorAll(".edge").forEach((item) => {
      item.classList.toggle("active", item.dataset.source === nodeId || item.dataset.target === nodeId);
      item.classList.remove("selected");
    });
    $("inspector-placeholder").hidden = true;
    $("inspector").hidden = false;
    $("edge-inspector").hidden = true;
    $("detail-kind").textContent = node.kind.replaceAll("_", " ");
    $("detail-kind").style.background = colors[groupFor(node.kind)];
    $("detail-name").textContent = node.name;
    $("detail-id").textContent = node.id;
    const statement = node.properties?.statement || "";
    $("detail-statement").textContent = statement;
    $("detail-statement").hidden = !statement;
    renderProperties(node.properties || {});
    renderEvidence(node.evidence || [], "node", node.id, $("detail-evidence"));
    renderRuntimeProjection(node.runtime, $("detail-runtime"));
    renderRelations(node);
    $("chat-focus").textContent = `${node.name} · ${node.kind.replaceAll("_", " ")}`;
    return true;
  } catch (error) {
    if (!isAbortError(error) && requestGeneration === state.inspectorRequestGeneration) {
      showInspectorFailure(error.message);
      setError(error);
    }
    return false;
  } finally {
    if (requestGeneration === state.inspectorRequestGeneration) {
      state.inspectorController = null;
      finishInspectorLoading();
    }
  }
}

async function inspectEdge(edgeId) {
  state.inspectorController?.abort();
  const controller = new AbortController();
  state.inspectorController = controller;
  const requestGeneration = ++state.inspectorRequestGeneration;
  switchRightPanel("inspector");
  $("inspector-placeholder").hidden = true;
  $("inspector").hidden = true;
  $("edge-inspector").hidden = true;
  $("inspector-loading").hidden = false;
  $("inspector-loading-message").textContent = "Loading relationship details…";
  try {
    const edge = await api(
      "/api/edge",
      { id: edgeId, audience: $("audience").value },
      { signal: controller.signal },
    );
    if (requestGeneration !== state.inspectorRequestGeneration) return false;
    state.selectedId = null;
    state.selectedEdgeId = edgeId;
    state.edgeDetail = edge;
    document.querySelectorAll(".node").forEach((item) => item.classList.remove("active"));
    document.querySelectorAll(".edge").forEach((item) => {
      item.classList.toggle("selected", item.dataset.id === edgeId);
      item.classList.remove("active");
    });
    $("inspector-placeholder").hidden = true;
    $("inspector").hidden = true;
    $("edge-inspector").hidden = false;
    $("edge-category").textContent = edge.definition.category.replaceAll("-", " ");
    $("edge-name").textContent = edge.definition.label;
    $("edge-id").textContent = edge.id;
    $("edge-purpose").textContent = edge.definition.purpose;
    $("edge-source").textContent = edge.source_node.name;
    $("edge-source").title = edge.source;
    $("edge-target").textContent = edge.target_node.name;
    $("edge-target").title = edge.target;
    $("edge-relation").textContent = `—${edge.relation}→`;
    renderDefinition(edge.definition);
    renderEdgeProperties(edge.properties || {});
    renderSupportingEvidence(edge.supporting_evidence || [], $("edge-evidence"));
    renderRuntimeProjection(edge.runtime, $("edge-runtime"));
    $("chat-focus").textContent = `${edge.source_node.name} —${edge.relation}→ ${edge.target_node.name}`;
    return true;
  } catch (error) {
    if (!isAbortError(error) && requestGeneration === state.inspectorRequestGeneration) {
      showInspectorFailure(error.message);
      setError(error);
    }
    return false;
  } finally {
    if (requestGeneration === state.inspectorRequestGeneration) {
      state.inspectorController = null;
      finishInspectorLoading();
    }
  }
}

function renderProperties(properties) {
  const list = $("detail-properties");
  list.replaceChildren();
  const entries = Object.entries(properties).filter(([key]) => key !== "statement");
  $("properties-section").hidden = !entries.length;
  entries.forEach(([key, value]) => {
    const term = document.createElement("dt");
    term.textContent = key;
    const description = document.createElement("dd");
    description.textContent = typeof value === "object" ? JSON.stringify(value) : String(value);
    list.append(term, description);
  });
}

function renderEvidence(evidence, ownerType, ownerId, container) {
  container.replaceChildren();
  if (!evidence.length) {
    container.textContent = "No direct evidence; inspect the endpoints and connected derivation edges.";
    return;
  }
  evidence.forEach((item, evidenceIndex) => {
    const card = document.createElement("button");
    card.type = "button";
    card.className = "evidence-card clickable";
    const label = document.createElement("strong");
    label.textContent = `${item.confidence || "unclassified"} · ${item.method || "source"}`;
    const path = document.createElement("code");
    const lines = item.line_start ? `:${item.line_start}${item.line_end && item.line_end !== item.line_start ? `–${item.line_end}` : ""}` : "";
    path.textContent = `${item.path || item.source_id || "unknown"}${lines}`;
    card.append(label, path);
    card.addEventListener("click", () => openEvidence(ownerType, ownerId, evidenceIndex));
    container.appendChild(card);
  });
}

function renderSupportingEvidence(records, container) {
  container.replaceChildren();
  if (!records.length) {
    container.textContent = "No source evidence is attached to the relationship or its endpoints.";
    return;
  }
  records.forEach((record) => {
    const item = record.evidence;
    const card = document.createElement("button");
    card.type = "button";
    card.className = "evidence-card clickable";
    const label = document.createElement("strong");
    label.textContent = `${record.role} · ${item.confidence || "unclassified"}`;
    const path = document.createElement("code");
    const lines = item.line_start
      ? `:${item.line_start}${item.line_end && item.line_end !== item.line_start ? `–${item.line_end}` : ""}`
      : "";
    path.textContent = `${item.path || item.source_id || "unknown"}${lines}`;
    card.append(label, path);
    card.addEventListener("click", () => openEvidence(
      record.owner_type,
      record.owner_id,
      record.evidence_index,
    ));
    container.appendChild(card);
  });
}

function renderRelations(node) {
  const container = $("detail-relations");
  container.replaceChildren();
  const relations = [
    ...node.incoming.map((edge) => ({ id: edge.id, relation: `← ${edge.relation}`, target: edge.source })),
    ...node.outgoing.map((edge) => ({ id: edge.id, relation: `${edge.relation} →`, target: edge.target })),
  ];
  if (!relations.length) {
    container.textContent = "No visible relationships.";
    return;
  }
  relations.slice(0, 80).forEach((item) => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "relation-button";
    const relation = document.createElement("span");
    relation.textContent = item.relation;
    const target = document.createElement("span");
    target.textContent = item.target;
    button.append(relation, target);
    button.title = "Inspect this relationship and its supporting source";
    button.addEventListener("click", () => inspectEdge(item.id));
    container.appendChild(button);
  });
}

function renderDefinition(definition) {
  const list = $("edge-semantics");
  list.replaceChildren();
  [
    ["Purpose", definition.purpose],
    ["Direction", definition.direction],
    ["Category", definition.category],
    ["Evidence", definition.evidence_policy],
  ].forEach(([key, value]) => {
    const term = document.createElement("dt");
    term.textContent = key;
    const description = document.createElement("dd");
    description.textContent = value;
    list.append(term, description);
  });
}

function renderEdgeProperties(properties) {
  const list = $("edge-properties");
  list.replaceChildren();
  const entries = Object.entries(properties);
  $("edge-properties-section").hidden = !entries.length;
  entries.forEach(([key, value]) => {
    const term = document.createElement("dt");
    term.textContent = key;
    const description = document.createElement("dd");
    description.textContent = typeof value === "object" ? JSON.stringify(value) : String(value);
    list.append(term, description);
  });
}

async function openEvidence(ownerType, ownerId, evidenceIndex) {
  try {
    const excerpt = await api("/api/evidence", {
      owner_type: ownerType,
      owner_id: ownerId,
      evidence_index: evidenceIndex,
      audience: $("audience").value,
    });
    $("source-title").textContent = `${excerpt.path}:${excerpt.line_start}–${excerpt.line_end}`;
    const meta = $("source-meta");
    meta.replaceChildren();
    [
      excerpt.source_id,
      excerpt.language,
      excerpt.confidence,
      excerpt.method,
      `file ${excerpt.file_sha256.slice(0, 12)}`,
      `capsule ${excerpt.capsule_id.slice(8, 20)}`,
    ].forEach((value) => {
      const item = document.createElement("span");
      item.textContent = value;
      meta.appendChild(item);
    });
    const code = $("source-code");
    code.replaceChildren();
    excerpt.lines.forEach((line) => {
      const row = document.createElement("span");
      row.className = `source-line${line.highlighted ? " highlighted" : ""}`;
      const number = document.createElement("span");
      number.className = "source-line-number";
      number.textContent = line.number;
      const text = document.createElement("span");
      text.className = "source-line-text";
      text.textContent = line.text || " ";
      row.append(number, text);
      code.appendChild(row);
    });
    $("source-drawer").hidden = false;
    code.focus();
  } catch (error) {
    setError(error);
  }
}

function fitGraph() {
  if (!state.positions.size) return;
  const points = [...state.positions.values()];
  const xs = points.map((point) => point.x);
  const ys = points.map((point) => point.y);
  const minX = Math.min(...xs) - 45;
  const maxX = Math.max(...xs) + 120;
  const minY = Math.min(...ys) - 45;
  const maxY = Math.max(...ys) + 45;
  const width = $("graph").clientWidth;
  const height = $("graph").clientHeight;
  const scale = Math.min(1.6, Math.max(0.12, Math.min(width / (maxX - minX), height / (maxY - minY)) * 0.9));
  state.zoom = {
    scale,
    x: (width - (minX + maxX) * scale) / 2,
    y: (height - (minY + maxY) * scale) / 2,
  };
  applyZoom();
}

function bindPanZoom() {
  const graph = $("graph");
  graph.addEventListener("wheel", (event) => {
    event.preventDefault();
    const factor = event.deltaY < 0 ? 1.12 : 0.89;
    state.zoom.scale = Math.max(0.1, Math.min(4, state.zoom.scale * factor));
    applyZoom();
  }, { passive: false });
  graph.addEventListener("pointerdown", (event) => {
    if (event.target.closest?.(".node, .edge-hit")) return;
    state.drag = { type: "pan", x: event.clientX, y: event.clientY, originX: state.zoom.x, originY: state.zoom.y };
    graph.setPointerCapture(event.pointerId);
  });
  graph.addEventListener("pointermove", (event) => {
    if (!state.drag) return;
    if (state.drag.type === "pan") {
      state.zoom.x = state.drag.originX + event.clientX - state.drag.x;
      state.zoom.y = state.drag.originY + event.clientY - state.drag.y;
      applyZoom();
    } else {
      const point = state.positions.get(state.drag.nodeId);
      point.x = (event.offsetX - state.zoom.x) / state.zoom.scale;
      point.y = (event.offsetY - state.zoom.y) / state.zoom.scale;
      updatePositions();
    }
  });
  graph.addEventListener("pointerup", () => { state.drag = null; });
  graph.addEventListener("pointercancel", () => { state.drag = null; });
}

function startNodeDrag(event) {
  event.stopPropagation();
  const nodeId = event.currentTarget.dataset.id;
  state.positions.get(nodeId).fixed = true;
  state.drag = { type: "node", nodeId };
  event.currentTarget.setPointerCapture(event.pointerId);
}

function applyZoom() {
  $("viewport").setAttribute("transform", `translate(${state.zoom.x},${state.zoom.y}) scale(${state.zoom.scale})`);
}

function configureChat() {
  const openai = state.chatStatus.providers.openai;
  const option = $("chat-provider").querySelector('option[value="openai"]');
  option.disabled = !openai.available;
  option.textContent = openai.available
    ? `OpenAI high-quality · ${openai.model}`
    : "OpenAI high-quality · API key required";
  if (openai.available) $("chat-provider").value = "openai";
  $("chat-provider-note").textContent = openai.available
    ? `Model reasoning is grounded in a bounded evidence package. Model: ${openai.model}.`
    : "Local mode works offline. Set OPENAI_API_KEY before launch to enable model reasoning.";
  $("chat-provider").addEventListener("change", () => {
    const selected = $("chat-provider").value;
    $("chat-provider-note").textContent = selected === "openai"
      ? `Model reasoning is grounded in a bounded evidence package. Model: ${openai.model}.`
      : "Deterministic answer assembled locally from visible graph facts.";
  });
}

function switchRightPanel(view) {
  const trace = view === "trace";
  const chat = view === "chat";
  const factory = view === "factory";
  const portfolio = view === "portfolio";
  const recovery = view === "recovery";
  const evaluation = view === "evaluation";
  const memory = view === "memory";
  const data = view === "data";
  const runtime = view === "runtime";
  const audit = view === "audit";
  const globalEvidence = factory || portfolio || recovery || evaluation || memory || data || runtime || audit;
  const companyName = selectedOperatorCompany()?.name || "Selected estate";
  $("right-context-label").textContent = globalEvidence
    ? "Global evidence plane · not estate-filtered"
    : `${companyName} · estate context`;
  $("trace-view").hidden = !trace;
  $("chat-view").hidden = !chat;
  $("factory-view").hidden = !factory;
  $("portfolio-view").hidden = !portfolio;
  $("recovery-view").hidden = !recovery;
  $("evaluation-view").hidden = !evaluation;
  $("memory-view").hidden = !memory;
  $("data-view").hidden = !data;
  $("runtime-view").hidden = !runtime;
  $("audit-view").hidden = !audit;
  $("inspector-view").hidden = trace || chat || factory || portfolio || recovery || evaluation || memory || data || runtime || audit;
  $("trace-tab").classList.toggle("active", trace);
  $("chat-tab").classList.toggle("active", chat);
  $("factory-tab").classList.toggle("active", factory);
  $("portfolio-tab").classList.toggle("active", portfolio);
  $("recovery-tab").classList.toggle("active", recovery);
  $("evaluation-tab").classList.toggle("active", evaluation);
  $("memory-tab").classList.toggle("active", memory);
  $("data-tab").classList.toggle("active", data);
  $("runtime-tab").classList.toggle("active", runtime);
  $("audit-tab").classList.toggle("active", audit);
  $("inspector-tab").classList.toggle("active", !trace && !chat && !factory && !portfolio && !recovery && !evaluation && !memory && !data && !runtime && !audit);
}

async function loadData() {
  try {
    const summary = await api("/api/data/summary");
    state.dataSummary = summary;
    const rehearsal = summary.operational_rehearsal || {};
    const cards = $("data-summary");
    cards.replaceChildren();
    [[summary.statistics.columns, "columns"], [summary.statistics.constraints, "constraints"], [summary.statistics.indexes, "indexes"], [summary.statistics.fixture_rows, "fixture rows"], [rehearsal.events || 0, "CDC events"], [rehearsal.resume_count || 0, "resumes"], [rehearsal.observed_rpo_events ?? 0, "RPO events"], [rehearsal.observed_rto_steps || 0, "RTO steps"]].forEach(([value, label]) => {
      const card = document.createElement("div");
      const number = document.createElement("strong"); number.textContent = formatNumber(value);
      const text = document.createElement("span"); text.textContent = label;
      card.append(number, text); cards.appendChild(card);
    });
    const posture = $("data-posture");
    posture.className = `audit-posture ${summary.production_ready ? "passed" : "blocked"}`;
    posture.replaceChildren();
    const title = document.createElement("strong"); title.textContent = summary.production_ready ? "Production evidence complete" : "Development proof only";
    const detail = document.createElement("p"); detail.textContent = `${summary.source_table} → ${summary.target_table} · ${summary.evidence_class}`;
    const rehearsalStatus = document.createElement("small");
    rehearsalStatus.textContent = rehearsal.status === "passed"
      ? `Offline cutover rehearsed · rollback exact · production authorization ${rehearsal.production_authorized ? "granted" : "blocked"}`
      : "Offline cutover and rollback rehearsal not verified";
    posture.append(title, detail, rehearsalStatus);
    const targets = $("data-targets"); targets.replaceChildren();
    (summary.targets || []).forEach((target) => {
      const card = document.createElement("article"); card.className = `factory-run ${target.status === "passed" ? "passed" : "blocked"}`;
      const heading = document.createElement("strong"); heading.textContent = target.dialect;
      const status = document.createElement("span"); status.className = "answer-badge"; status.textContent = `${target.status} · ${target.evidence}`;
      const table = document.createElement("code"); table.textContent = target.target_table;
      const identity = document.createElement("small"); identity.textContent = target.image_identity ? `image ${target.image_identity}` : "No live container receipt yet";
      card.append(heading, status, table, identity); targets.appendChild(card);
    });
    const checks = $("data-checks"); checks.replaceChildren();
    Object.entries(summary.checks || {}).forEach(([name, passed]) => {
      const row = document.createElement("div"); row.className = `factory-gate ${passed ? "passed" : "failed"}`;
      const status = document.createElement("strong"); status.textContent = passed ? "passed" : "blocked";
      const label = document.createElement("span"); label.textContent = name.replaceAll("_", " ");
      row.append(status, label); checks.appendChild(row);
    });
    $("data-gaps").textContent = (summary.gaps || []).join(" · ") || "No declared gaps";
    $("data-receipt-hash").textContent = summary.content_sha256 || "No receipt";
  } catch (error) { setError(error); }
}

async function loadPortfolio() {
  try {
    state.portfolio = await api("/api/portfolio/summary");
    const portfolio = state.portfolio;
    const posture = $("portfolio-posture");
    const approvalRequired = Boolean(portfolio.approval?.required);
    posture.className = `audit-posture ${approvalRequired ? "blocked" : "passed"}`;
    posture.replaceChildren();
    const title = document.createElement("strong");
    title.textContent = approvalRequired ? "Human approval required" : "Ready for bounded dispatch";
    const detail = document.createElement("p");
    detail.textContent = approvalRequired
      ? `${(portfolio.approval?.required_order_ids || []).length} high-risk work cell(s) must be approved against this exact plan hash.`
      : "No high-risk work cells or critical conflicts require approval.";
    const authority = document.createElement("small");
    authority.textContent = "Approval authority: human only · projection: read only";
    posture.append(title, detail, authority);

    const waves = $("portfolio-waves");
    waves.replaceChildren();
    (portfolio.waves || []).forEach((wave) => {
      const row = document.createElement("div");
      row.className = "portfolio-wave";
      const label = document.createElement("strong");
      label.textContent = `Wave ${wave.wave}`;
      const cells = document.createElement("div");
      wave.work_order_ids.forEach((id) => {
        const item = document.createElement("code");
        item.textContent = id;
        cells.appendChild(item);
      });
      row.append(label, cells);
      waves.appendChild(row);
    });

    const conflicts = $("portfolio-conflicts");
    conflicts.replaceChildren();
    (portfolio.conflicts || []).forEach((conflict) => {
      const row = document.createElement("div");
      row.className = `factory-gate ${conflict.severity === "critical" ? "failed" : "passed"}`;
      const severity = document.createElement("strong");
      severity.textContent = conflict.severity;
      const purpose = document.createElement("span");
      purpose.textContent = `${conflict.kind.replaceAll("_", " ")} · ${conflict.resolution}`;
      const id = document.createElement("code");
      id.textContent = conflict.id.slice(-10);
      row.append(severity, purpose, id);
      conflicts.appendChild(row);
    });
    if (!portfolio.conflicts?.length) conflicts.textContent = "No conflicts detected.";

    const orders = $("portfolio-orders");
    orders.replaceChildren();
    (portfolio.orders || []).forEach((order) => {
      const row = document.createElement("div");
      row.className = `factory-run ${["high", "critical"].includes(order.risk) ? "blocked" : "passed"}`;
      const title = document.createElement("strong");
      title.textContent = order.title;
      const risk = document.createElement("span");
      risk.textContent = `${order.risk} risk`;
      const id = document.createElement("code");
      id.textContent = order.id;
      row.append(title, risk, id);
      orders.appendChild(row);
    });
    $("portfolio-plan-hash").textContent = portfolio.content_sha256 || "No portfolio plan snapshot";
  } catch (error) {
    setError(error);
  }
}

async function loadRecovery() {
  try {
    state.recovery = await api("/api/durable/summary");
    const snapshot = state.recovery;
    const stats = snapshot.statistics || {};
    const configured = snapshot.status === "passed";
    const posture = $("recovery-posture");
    const unsafe = (stats.states?.dead_letter || 0) + (stats.states?.blocked || 0);
    posture.className = `audit-posture ${configured && unsafe === 0 ? "passed" : "blocked"}`;
    posture.replaceChildren();
    const title = document.createElement("strong");
    title.textContent = !configured ? "No durable database configured" : unsafe ? "Operator attention required" : "Recovery posture healthy";
    const detail = document.createElement("p");
    detail.textContent = !configured
      ? "Initialize work/durable/control.sqlite3 to observe live queue state."
      : `${stats.work_items || 0} work cell(s), ${stats.events || 0} durable event(s), ${unsafe} blocked or dead-lettered.`;
    posture.append(title, detail);

    const metrics = $("recovery-metrics");
    metrics.replaceChildren();
    [["Runs", stats.runs], ["Queued", stats.states?.queued], ["Running", stats.states?.running], ["Passed", stats.states?.passed], ["Dead", stats.states?.dead_letter], ["Approvals", stats.consumed_approvals]].forEach(([label, value]) => {
      const row = document.createElement("div");
      const strong = document.createElement("strong");
      strong.textContent = value || 0;
      const span = document.createElement("span");
      span.textContent = label;
      row.append(strong, span);
      metrics.appendChild(row);
    });

    const runs = $("recovery-runs");
    runs.replaceChildren();
    (snapshot.runs || []).forEach((run) => {
      const row = document.createElement("div");
      row.className = `factory-run ${run.state === "passed" ? "passed" : "blocked"}`;
      const title = document.createElement("strong"); title.textContent = run.run_id;
      const stateLabel = document.createElement("span"); stateLabel.textContent = run.state;
      const hash = document.createElement("code"); hash.textContent = (run.plan_sha256 || "").slice(0, 12);
      row.append(title, stateLabel, hash); runs.appendChild(row);
    });
    const items = $("recovery-items");
    items.replaceChildren();
    (snapshot.items || []).forEach((item) => {
      const row = document.createElement("div");
      row.className = `factory-run ${item.state === "passed" ? "passed" : "blocked"}`;
      const title = document.createElement("strong"); title.textContent = item.work_order_id;
      const stateLabel = document.createElement("span"); stateLabel.textContent = `${item.state} · attempt ${item.attempt}/${item.max_attempts}`;
      const wave = document.createElement("code"); wave.textContent = `wave ${item.wave}`;
      row.append(title, stateLabel, wave); items.appendChild(row);
    });
    const events = $("recovery-events");
    events.replaceChildren();
    (snapshot.events || []).slice(-30).reverse().forEach((event) => {
      const row = document.createElement("li");
      const title = document.createElement("strong"); title.textContent = event.kind.replaceAll("_", " ");
      const detail = document.createElement("span"); detail.textContent = `${event.run_id}${event.item_id ? ` · ${event.item_id}` : ""}`;
      row.append(title, detail); events.appendChild(row);
    });
    $("recovery-hash").textContent = snapshot.content_sha256 || "No durable snapshot";
  } catch (error) {
    setError(error);
  }
}

async function loadMemory(selectLatest = true) {
  try {
    state.memorySummary = await api("/api/memory/summary");
    const stats = state.memorySummary.statistics || {};
    const metrics = $("memory-metrics");
    metrics.replaceChildren();
    [
      ["Experiences", stats.experience_count || 0],
      ["Positive", (stats.outcomes || {}).verified_success || 0],
      ["Unchanged", (stats.outcomes || {}).accept_unchanged || 0],
      ["Negative", (stats.outcomes || {}).verified_failure || 0],
      ["Graph nodes", stats.covered_graph_nodes || 0],
      ["Paths", stats.covered_paths || 0],
    ].forEach(([label, value]) => {
      const item = document.createElement("div");
      const amount = document.createElement("strong");
      amount.textContent = String(value);
      const caption = document.createElement("span");
      caption.textContent = label;
      item.append(amount, caption);
      metrics.appendChild(item);
    });
    const list = $("memory-experiences");
    list.replaceChildren();
    const experiences = state.memorySummary.experiences || [];
    $("memory-empty").hidden = experiences.length > 0;
    experiences.forEach((experience) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = `factory-run ${experience.outcome_class === "verified_failure" ? "blocked" : "passed"}`;
      button.dataset.experienceId = experience.experience_id;
      const title = document.createElement("strong");
      title.textContent = experience.summary || experience.work_order_id;
      const meta = document.createElement("span");
      meta.textContent = `${experience.outcome_class.replaceAll("_", " ")} · ${experience.evidence_class}`;
      const identity = document.createElement("code");
      identity.textContent = experience.experience_id;
      button.append(title, meta, identity);
      button.addEventListener("click", () => loadExperience(experience.experience_id));
      list.appendChild(button);
    });
    $("memory-snapshot-hash").textContent = state.memorySummary.snapshot_sha256 || "No memory snapshot";
    if (selectLatest && experiences.length) await loadExperience(experiences[0].experience_id);
    if (!experiences.length) $("memory-detail").hidden = true;
  } catch (error) {
    setError(error);
  }
}

async function loadExperience(experienceId) {
  try {
    const experience = await api("/api/memory/experience", { id: experienceId });
    document.querySelectorAll("#memory-experiences .factory-run").forEach((item) => {
      item.classList.toggle("active", item.dataset.experienceId === experienceId);
    });
    $("memory-detail").hidden = false;
    $("memory-title").textContent = experience.knowledge.summary;
    $("memory-id").textContent = experience.experience_id;
    $("memory-badges").replaceChildren(
      answerBadge(experience.outcome.class, experience.outcome.class === "verified_failure" ? "low" : "high"),
      answerBadge(experience.evidence_class),
      answerBadge(`${experience.outcome.attempts} attempt${experience.outcome.attempts === 1 ? "" : "s"}`),
    );
    const lessons = $("memory-lessons");
    lessons.replaceChildren();
    (experience.knowledge.lessons || []).forEach((lesson) => {
      const item = document.createElement("li");
      item.textContent = lesson;
      lessons.appendChild(item);
    });
    const bindings = $("memory-bindings");
    bindings.replaceChildren();
    [...(experience.scope.graph_node_ids || []), ...(experience.scope.paths || [])].forEach((binding) => {
      const code = document.createElement("code");
      code.textContent = binding;
      bindings.appendChild(code);
    });
    $("memory-experience-hash").textContent = experience.content_sha256;
  } catch (error) {
    setError(error);
  }
}

async function loadEvaluations(selectLatest = true) {
  try {
    const payload = await api("/api/evaluations", { limit: 50 });
    state.evaluations = payload.evaluations || [];
    const container = $("evaluation-runs");
    container.replaceChildren();
    $("evaluation-empty").hidden = state.evaluations.length > 0;
    state.evaluations.forEach((evaluation) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = `factory-run ${evaluation.quality_status === "qualified" ? "passed" : "blocked"}`;
      button.dataset.evaluationKey = evaluation.evaluation_key;
      const title = document.createElement("strong");
      title.textContent = evaluation.evaluation_id;
      const meta = document.createElement("span");
      meta.textContent = `${evaluation.quality_status} · ${evaluation.cases} cases · ${Math.round((evaluation.repair_rate || 0) * 100)}% repair`;
      const identity = document.createElement("code");
      identity.textContent = evaluation.evaluation_class;
      button.append(title, meta, identity);
      button.addEventListener("click", () => loadEvaluation(evaluation.evaluation_key));
      container.appendChild(button);
    });
    if (selectLatest && state.evaluations.length) {
      await loadEvaluation(state.evaluations[0].evaluation_key);
    } else if (!state.evaluations.length) {
      $("evaluation-detail").hidden = true;
    }
  } catch (error) {
    setError(error);
  }
}

async function loadEvaluation(evaluationKey) {
  try {
    const receipt = await api("/api/evaluation", { id: evaluationKey });
    const quality = receipt.quality_gate || { status: "unreported", metrics: {}, checks: {} };
    document.querySelectorAll("#evaluation-runs .factory-run").forEach((item) => {
      item.classList.toggle("active", item.dataset.evaluationKey === evaluationKey);
    });
    $("evaluation-detail").hidden = false;
    $("evaluation-title").textContent = receipt.evaluation_id;
    $("evaluation-id").textContent = `${receipt.evaluation_class} · ${receipt.cases} completed cases`;
    $("evaluation-badges").replaceChildren(
      answerBadge(receipt.status, ["passed", "verified"].includes(receipt.status) ? "high" : "low"),
      answerBadge(quality.status, quality.status === "qualified" ? "high" : "low"),
      answerBadge(`${receipt.false_acceptances || 0} false acceptances`, receipt.false_acceptances ? "low" : "high"),
    );
    const metrics = $("evaluation-metrics");
    metrics.replaceChildren();
    const displayed = [
      [quality.metrics.repair_rate, "repair rate", true],
      [quality.metrics.correct_no_change_rate, "correct no-change", true],
      [quality.metrics.first_attempt_repair_rate, "first-attempt", true],
      [quality.metrics.evidence_selection_precision, "evidence precision", true],
      [quality.metrics.average_input_tokens, "average input tokens", false],
      [quality.metrics.estimated_cost_usd, "estimated cost USD", false],
    ];
    displayed.forEach(([value, label, percentage]) => {
      const card = document.createElement("div");
      const number = document.createElement("strong");
      number.textContent = percentage ? `${Math.round((value || 0) * 100)}%` : String(value ?? 0);
      const text = document.createElement("span");
      text.textContent = label;
      card.append(number, text);
      metrics.appendChild(card);
    });
    const checks = $("evaluation-checks");
    checks.replaceChildren();
    Object.entries(quality.checks || {}).forEach(([name, passed]) => {
      const row = document.createElement("div");
      row.className = `factory-gate ${passed ? "passed" : "failed"}`;
      const status = document.createElement("strong");
      status.textContent = passed ? "passed" : "blocked";
      const label = document.createElement("span");
      label.textContent = name.replaceAll("_", " ");
      row.append(status, label);
      checks.appendChild(row);
    });
    $("evaluation-limitations").textContent = (receipt.limitations || []).join(" ");
    $("evaluation-receipt-hash").textContent = receipt.content_sha256;
  } catch (error) {
    setError(error);
  }
}

async function loadAudit(selectLatest = true) {
  try {
    const [summary, timeline] = await Promise.all([
      api("/api/audit/summary"),
      api("/api/audit/events", { audience: $("audience").value, limit: 100 }),
    ]);
    state.auditSummary = summary;
    state.auditEvents = timeline.events || [];
    const stats = summary.statistics || {};
    const cards = $("audit-summary");
    cards.replaceChildren();
    [
      [stats.event_count || 0, "events"],
      [(stats.decisions?.blocked || 0), "blocked"],
      [stats.active_exceptions || 0, "exceptions"],
      [summary.trust_posture?.execution_status || "not evaluated", "execution"],
      [summary.trust_posture?.signed_checkpoint ? "yes" : "no", "signed"],
    ].forEach(([value, label]) => {
      const card = document.createElement("div");
      const number = document.createElement("strong");
      number.textContent = typeof value === "number" ? formatNumber(value) : value;
      const text = document.createElement("span");
      text.textContent = label;
      card.append(number, text);
      cards.appendChild(card);
    });
    const posture = summary.trust_posture || {};
    const posturePanel = $("audit-posture");
    posturePanel.className = `audit-posture ${posture.promotion_status || "not_evaluated"}`;
    posturePanel.replaceChildren();
    const postureTitle = document.createElement("strong");
    postureTitle.textContent = `Promotion ${String(posture.promotion_status || "not evaluated").replaceAll("_", " ")}`;
    const postureText = document.createElement("p");
    postureText.textContent = (posture.unresolved_gaps || []).length
      ? `Unresolved gates: ${posture.unresolved_gaps.join(", ")}.`
      : "No unresolved promotion gates.";
    posturePanel.append(postureTitle, postureText);
    renderAuditDecisionList("audit-execution", summary.execution_decisions || [], "No hardened execution decision recorded.");
    renderAuditDecisionList("audit-decisions", summary.promotion_decisions || [], "No promotion decisions recorded.");
    renderAuditTimeline(state.auditEvents);
    $("audit-checkpoint").textContent = summary.checkpoint?.ledger_head_sha256 || "No checkpoint";
    if (selectLatest && summary.promotion_decisions?.length) {
      await loadAuditDecision(summary.promotion_decisions.at(-1).id);
    }
  } catch (error) {
    setError(error);
  }
}

function renderAuditDecisionList(containerId, decisions, emptyMessage) {
  const container = $(containerId);
  container.replaceChildren();
  decisions.forEach((decision) => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `factory-run ${decision.status}`;
    const title = document.createElement("strong");
    title.textContent = decision.subject_id;
    const status = document.createElement("span");
    status.textContent = `${decision.status} · ${decision.gaps.length} gaps`;
    const id = document.createElement("code");
    id.textContent = decision.id;
    button.append(title, status, id);
    button.addEventListener("click", () => loadAuditDecision(decision.id));
    container.appendChild(button);
  });
  if (!decisions.length) container.textContent = emptyMessage;
}

async function loadAuditDecision(decisionId) {
  const decision = await api("/api/audit/decision", { id: decisionId });
  if (decision.policy_id === "release.promotion") state.auditReleaseId = decision.subject_id;
  const dossier = $("audit-dossier");
  dossier.className = `audit-dossier ${decision.status}`;
  dossier.replaceChildren();
  const title = document.createElement("strong");
  title.textContent = `${decision.status.toUpperCase()} · ${decision.policy_id}`;
  const rationale = document.createElement("p");
  rationale.textContent = decision.rationale;
  const evidenceClass = document.createElement("small");
  evidenceClass.textContent = decision.inputs?.evidence_class
    ? `Evidence class: ${decision.inputs.evidence_class.replaceAll("-", " ")}`
    : "";
  const hash = document.createElement("code");
  hash.textContent = decision.content_sha256;
  dossier.append(title, rationale);
  if (evidenceClass.textContent) dossier.append(evidenceClass);
  dossier.append(hash);
}

function renderAuditTimeline(events) {
  const list = $("audit-events");
  list.replaceChildren();
  events.forEach((event) => {
    const item = document.createElement("li");
    const marker = document.createElement("span");
    const decisionStatus = event.details?.decision?.status;
    marker.className = `station-state ${decisionStatus || "passed"}`;
    marker.textContent = event.actor.role;
    const content = document.createElement("div");
    const title = document.createElement("strong");
    title.textContent = event.action.replaceAll(".", " ").replaceAll("_", " ");
    const meta = document.createElement("small");
    meta.textContent = `${event.sequence} · ${event.subject.id} · ${event.event_sha256.slice(0, 12)}`;
    content.append(title, meta);
    item.append(marker, content);
    list.appendChild(item);
  });
}

async function loadAuditDossier() {
  if (!state.auditReleaseId) return;
  try {
    const dossier = await api("/api/audit/dossier", { release: state.auditReleaseId });
    const panel = $("audit-dossier");
    panel.replaceChildren();
    const title = document.createElement("strong");
    title.textContent = `${dossier.status.toUpperCase()} · ${dossier.release_id}`;
    const rationale = document.createElement("p");
    rationale.textContent = dossier.rationale;
    const inventory = document.createElement("p");
    inventory.textContent = `${dossier.evidence_inventory.length} evidence items · ${dossier.runtime_decisions.length} runtime decisions · ${dossier.execution_decisions.length} execution decisions · ${dossier.gaps.length} unresolved gaps`;
    const hash = document.createElement("code");
    hash.textContent = dossier.content_sha256;
    panel.append(title, rationale, inventory, hash);
  } catch (error) {
    setError(error);
  }
}

function renderRuntimeProjection(runtime, container) {
  const projection = runtime || { state: "static_only", confidence: 0.35, observation_count: 0, evidence_classes: [], operations: [] };
  container.className = `runtime-projection ${projection.state}`;
  container.replaceChildren();
  const stateLabel = document.createElement("strong");
  stateLabel.textContent = projection.state.replaceAll("_", " ");
  const confidence = document.createElement("span");
  confidence.textContent = `${Math.round((projection.confidence || 0) * 100)}% trust · ${projection.observation_count || 0} observations`;
  const classes = document.createElement("code");
  classes.textContent = (projection.evidence_classes || []).join(" · ") || "No runtime evidence attached";
  const operations = document.createElement("span");
  operations.textContent = (projection.operations || []).join(", ");
  container.append(stateLabel, confidence, classes);
  if (operations.textContent) container.appendChild(operations);
}

async function loadRuntimeRuns(selectLatest = true) {
  try {
    const payload = await api("/api/runtime/summary");
    state.runtimeRuns = payload.runs || [];
    const stats = payload.statistics || {};
    const summary = $("runtime-summary");
    summary.replaceChildren();
    [[stats.run_count || 0, "runs"], [stats.event_count || 0, "events"], [stats.contradicted_edges || 0, "contradictions"]].forEach(([value, label]) => {
      const card = document.createElement("div");
      const number = document.createElement("strong");
      number.textContent = formatNumber(value);
      const text = document.createElement("span");
      text.textContent = label;
      card.append(number, text);
      summary.appendChild(card);
    });
    const container = $("runtime-runs");
    container.replaceChildren();
    $("runtime-empty").hidden = state.runtimeRuns.length > 0;
    state.runtimeRuns.forEach((run) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = `factory-run ${run.development_status}`;
      const title = document.createElement("strong");
      title.textContent = run.source_system;
      const meta = document.createElement("span");
      meta.textContent = `${run.event_count} events · mainframe ${run.mainframe_status}`;
      const identity = document.createElement("code");
      identity.textContent = run.run_id;
      button.append(title, meta, identity);
      button.dataset.runId = run.run_id;
      button.addEventListener("click", () => loadRuntimeRun(run.run_id));
      container.appendChild(button);
    });
    if (selectLatest && state.runtimeRuns.length) await loadRuntimeRun(state.runtimeRuns[0].run_id);
    if (!state.runtimeRuns.length) $("runtime-detail").hidden = true;
  } catch (error) {
    setError(error);
  }
}

async function loadRuntimeRun(runId) {
  try {
    const run = await api("/api/runtime/run", { id: runId });
    document.querySelectorAll("#runtime-runs .factory-run").forEach((item) => {
      item.classList.toggle("active", item.dataset.runId === runId);
    });
    $("runtime-detail").hidden = false;
    $("runtime-title").textContent = run.source_system;
    $("runtime-id").textContent = `${run.run_id} · ${run.adapter_id}`;
    $("runtime-badges").replaceChildren(
      answerBadge(run.policies.development_readiness.status, run.policies.development_readiness.status === "passed" ? "high" : "low"),
      answerBadge(`mainframe ${run.policies.mainframe_equivalence.status}`, run.policies.mainframe_equivalence.status === "passed" ? "high" : "low"),
      answerBadge(`${run.event_count} events`),
    );
    const policies = $("runtime-policies");
    policies.replaceChildren();
    Object.entries(run.policies).forEach(([name, policy]) => {
      const row = document.createElement("div");
      row.className = `factory-gate ${policy.status}`;
      const status = document.createElement("strong");
      status.textContent = policy.status;
      const label = document.createElement("span");
      label.textContent = name.replaceAll("_", " ");
      const gaps = document.createElement("code");
      gaps.textContent = `${(policy.gaps || []).length} gaps`;
      row.append(status, label, gaps);
      policies.appendChild(row);
    });
    const events = $("runtime-events");
    events.replaceChildren();
    run.events.forEach((event) => {
      const item = document.createElement("li");
      const marker = document.createElement("span");
      marker.className = `station-state ${event.assertion === "observed" ? "passed" : "blocked"}`;
      marker.textContent = event.evidence_class;
      const content = document.createElement("div");
      const title = document.createElement("strong");
      title.textContent = event.operation.replaceAll("_", " ");
      const meta = document.createElement("small");
      meta.textContent = event.entity_id;
      content.append(title, meta);
      item.append(marker, content);
      events.appendChild(item);
    });
    $("runtime-limitations").textContent = (run.limitations || []).join(" ");
    $("runtime-receipt-hash").textContent = run.content_sha256;
  } catch (error) {
    setError(error);
  }
}

async function loadFactoryRuns(selectLatest = true) {
  try {
    const payload = await api("/api/factory/runs", { limit: 50 });
    state.factoryRuns = payload.runs || [];
    const container = $("factory-runs");
    container.replaceChildren();
    $("factory-empty").hidden = state.factoryRuns.length > 0;
    state.factoryRuns.forEach((run) => {
      const button = document.createElement("button");
      button.type = "button";
      button.className = `factory-run ${run.status}`;
      const title = document.createElement("strong");
      title.textContent = run.title;
      const meta = document.createElement("span");
      meta.textContent = `${run.status} · ${run.attempts} attempt${run.attempts === 1 ? "" : "s"}`;
      const identity = document.createElement("code");
      identity.textContent = run.run_id;
      button.append(title, meta, identity);
      button.dataset.runKey = run.run_key;
      button.addEventListener("click", () => loadFactoryRun(run.run_key));
      container.appendChild(button);
    });
    if (selectLatest && state.factoryRuns.length) {
      await loadFactoryRun(state.factoryRuns[0].run_key);
    } else if (!state.factoryRuns.length) {
      $("factory-detail").hidden = true;
    }
  } catch (error) {
    setError(error);
  }
}

async function loadFactoryRun(runKey) {
  try {
    const payload = await api("/api/factory/run", {
      id: runKey,
      audience: $("audience").value,
    });
    const receipt = payload.receipt;
    const summary = state.factoryRuns.find((item) => item.run_key === runKey);
    document.querySelectorAll("#factory-runs .factory-run").forEach((item) => {
      item.classList.toggle("active", item.dataset.runKey === runKey);
    });
    $("factory-detail").hidden = false;
    $("factory-title").textContent = summary?.title || receipt.work_order_id;
    $("factory-id").textContent = receipt.run_id;
    const badges = $("factory-badges");
    badges.replaceChildren(
      answerBadge(receipt.status, receipt.status === "passed" ? "high" : "low"),
      answerBadge(`${receipt.attempts} attempt${receipt.attempts === 1 ? "" : "s"}`),
      answerBadge(`${receipt.event_count} events`),
    );
    renderFactoryGates(receipt.verification?.gates || []);
    renderFactorySecurity(receipt.execution_security);
    renderFactoryIntelligence(receipt.intelligence);
    renderFactoryTimeline(payload.events || []);
    const paths = $("factory-paths");
    paths.replaceChildren();
    (receipt.changed_paths || []).forEach((path) => {
      const code = document.createElement("code");
      code.textContent = path;
      paths.appendChild(code);
    });
    if (!receipt.changed_paths?.length) paths.textContent = "No accepted file changes.";
    $("factory-receipt-hash").textContent = receipt.content_sha256;
  } catch (error) {
    setError(error);
  }
}

function renderFactorySecurity(security) {
  const posture = security || {
    status: "advisory",
    backend: "host-process",
    production_ready: false,
    gaps: ["hardened-execution-not-configured"],
  };
  const container = $("factory-security");
  container.className = `audit-posture ${posture.production_ready ? "passed" : "blocked"}`;
  container.replaceChildren();
  const title = document.createElement("strong");
  title.textContent = `${String(posture.status).replaceAll("_", " ")} · ${posture.backend}`;
  const detail = document.createElement("p");
  detail.textContent = posture.production_ready
    ? "Signed admission, scoped identities, and OCI gate isolation were enforced."
    : `Not production ready: ${(posture.gaps || []).join(", ") || "enforcement evidence missing"}.`;
  const evidence = document.createElement("small");
  const required = posture.required_agent_actions || [];
  const authorized = posture.authorized_agent_actions || [];
  evidence.textContent = posture.evidence_class
    ? `${posture.evidence_class.replaceAll("-", " ")} · ${authorized.length}/${required.length} required agent actions attested`
    : "No signed execution evidence attached";
  const hash = document.createElement("code");
  hash.textContent = posture.execution_policy_sha256 || "No hardened execution policy attached";
  container.append(title, detail, evidence, hash);
}

function renderFactoryIntelligence(intelligence) {
  const posture = intelligence || {
    mode: "unreported",
    provider: "unknown",
    model: null,
    calls: 0,
    input_tokens: 0,
    output_tokens: 0,
    estimated_cost_usd: 0,
  };
  const container = $("factory-intelligence");
  container.replaceChildren();
  const heading = document.createElement("strong");
  heading.textContent = `${String(posture.mode).replaceAll("-", " ")} · ${posture.provider}`;
  const model = document.createElement("p");
  model.textContent = posture.model
    ? `Model ${posture.model}; ${posture.calls || 0} independently receipted call(s).`
    : "Deterministic reference worker; no model-performance claim is made.";
  const metrics = document.createElement("div");
  metrics.className = "factory-intelligence-metrics";
  [
    ["Calls", posture.calls || 0],
    ["Input tokens", posture.input_tokens || 0],
    ["Output tokens", posture.output_tokens || 0],
    [
      "Estimated cost",
      posture.cost_estimate_available
        ? `$${Number(posture.estimated_cost_usd || 0).toFixed(4)}`
        : "not configured",
    ],
  ].forEach(([label, value]) => {
    const item = document.createElement("span");
    const amount = document.createElement("b");
    amount.textContent = String(value);
    const caption = document.createElement("small");
    caption.textContent = label;
    item.append(amount, caption);
    metrics.appendChild(item);
  });
  const hash = document.createElement("code");
  hash.textContent = posture.content_sha256 || "No intelligence receipt attached";
  container.append(heading, model, metrics, hash);
}

function renderFactoryGates(gates) {
  const container = $("factory-gates");
  container.replaceChildren();
  gates.forEach((gate) => {
    const row = document.createElement("div");
    row.className = `factory-gate ${gate.status}`;
    const status = document.createElement("strong");
    status.textContent = gate.status;
    const name = document.createElement("span");
    name.textContent = gate.id;
    const hash = document.createElement("code");
    hash.textContent = gate.output_sha256.slice(0, 12);
    row.append(status, name, hash);
    container.appendChild(row);
  });
}

function renderFactoryTimeline(events) {
  const list = $("factory-timeline");
  list.replaceChildren();
  events.forEach((event) => {
    const item = document.createElement("li");
    const marker = document.createElement("span");
    marker.className = `station-state ${event.state.toLowerCase()}`;
    marker.textContent = event.state;
    const content = document.createElement("div");
    const title = document.createElement("strong");
    title.textContent = event.kind.replaceAll("_", " ");
    const meta = document.createElement("small");
    const extras = [
      `station ${event.sequence}`,
      event.payload?.attempt !== undefined ? `attempt ${event.payload.attempt}` : null,
      event.payload?.redacted ? "private artifact redacted" : null,
    ].filter(Boolean);
    meta.textContent = extras.join(" · ");
    content.append(title, meta);
    item.append(marker, content);
    list.appendChild(item);
  });
}

function resetChat() {
  state.chatHistory = [];
  const messages = $("chat-messages");
  messages.replaceChildren();
  const welcome = document.createElement("article");
  welcome.className = "chat-message assistant";
  const text = document.createElement("p");
  text.textContent = "Conversation cleared. Ask a question grounded in the current audience view.";
  welcome.appendChild(text);
  messages.appendChild(welcome);
}

async function submitChat(event) {
  event.preventDefault();
  const input = $("chat-question");
  const question = input.value.trim();
  if (!question) return;
  input.value = "";
  appendChatMessage("user", question);
  const loading = appendChatMessage("assistant loading", "Retrieving evidence and constructing a grounded answer…");
  $("send-chat").disabled = true;
  try {
    const answer = await apiPost("/api/chat", {
      question,
      focus_node_id: state.selectedId,
      focus_edge_id: state.selectedEdgeId,
      audience: $("audience").value,
      provider: $("chat-provider").value,
      depth: Number($("depth").value),
      history: state.chatHistory,
    });
    loading.remove();
    renderChatAnswer(answer);
    state.chatHistory.push({ role: "user", content: question });
    state.chatHistory.push({ role: "assistant", content: answer.answer });
    state.chatHistory = state.chatHistory.slice(-8);
    renderChatSuggestions(answer.follow_up_questions || []);
    highlightGrounding(
      answer.grounding.node_ids || [],
      answer.grounding.edge_ids || [],
    );
  } catch (error) {
    loading.remove();
    appendChatMessage("assistant", `I could not answer that question. ${error.message}`);
  } finally {
    $("send-chat").disabled = false;
    input.focus();
  }
}

function appendChatMessage(role, content) {
  const article = document.createElement("article");
  article.className = `chat-message ${role}`;
  const paragraph = document.createElement("p");
  paragraph.textContent = content;
  article.appendChild(paragraph);
  $("chat-messages").appendChild(article);
  article.scrollIntoView({ block: "end", behavior: "smooth" });
  return article;
}

function renderChatAnswer(answer) {
  const article = document.createElement("article");
  article.className = "chat-message assistant";
  const meta = document.createElement("div");
  meta.className = "answer-meta";
  meta.append(
    answerBadge(`${answer.confidence.level} confidence`, answer.confidence.level),
    answerBadge(answer.provider === "openai" ? answer.model : "local evidence"),
    answerBadge(`${answer.grounding.node_ids.length} nodes`),
  );
  const summary = document.createElement("p");
  summary.textContent = answer.answer;
  article.append(meta, summary);

  (answer.sections || []).forEach((section) => {
    const container = document.createElement("section");
    container.className = "answer-section";
    const heading = document.createElement("h4");
    heading.textContent = section.heading;
    const body = document.createElement("p");
    body.textContent = section.body;
    container.append(heading, body);
    if (section.citation_ids?.length) {
      const markers = document.createElement("small");
      markers.textContent = section.citation_ids.map((item) => `[${item}]`).join(" ");
      container.appendChild(markers);
    }
    article.appendChild(container);
  });

  if (answer.citations?.length) {
    const details = document.createElement("details");
    details.className = "answer-section";
    const summaryElement = document.createElement("summary");
    summaryElement.textContent = `Evidence (${answer.citations.length})`;
    const list = document.createElement("ol");
    list.className = "citation-list";
    answer.citations.forEach((citation) => {
      const item = document.createElement("li");
      const lines = citation.line_start
        ? `:${citation.line_start}${citation.line_end && citation.line_end !== citation.line_start ? `–${citation.line_end}` : ""}`
        : "";
      const path = document.createElement("code");
      path.textContent = `[${citation.id}] ${citation.path || citation.source_id}${lines}`;
      const provenance = document.createElement("span");
      provenance.textContent = ` · ${citation.confidence || "unclassified"} · ${citation.method || "source"}`;
      item.append(path, provenance);
      list.appendChild(item);
    });
    details.append(summaryElement, list);
    article.appendChild(details);
  }

  const notes = [answer.confidence.rationale, ...(answer.limitations || [])].filter(Boolean);
  if (notes.length) {
    const limitations = document.createElement("div");
    limitations.className = "limitations";
    limitations.textContent = notes.join(" ");
    article.appendChild(limitations);
  }
  $("chat-messages").appendChild(article);
  article.scrollIntoView({ block: "end", behavior: "smooth" });
}

function answerBadge(text, className = "") {
  const badge = document.createElement("span");
  badge.className = `answer-badge ${className}`.trim();
  badge.textContent = text;
  return badge;
}

function renderChatSuggestions(questions) {
  const container = $("chat-suggestions");
  container.replaceChildren();
  questions.slice(0, 4).forEach((question) => {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = question;
    container.appendChild(button);
  });
}

function highlightGrounding(nodeIds, edgeIds) {
  const grounded = new Set(nodeIds);
  const groundedEdges = new Set(edgeIds);
  document.querySelectorAll(".node").forEach((item) => {
    item.classList.toggle("grounded", grounded.has(item.dataset.id));
  });
  document.querySelectorAll(".edge").forEach((item) => {
    if (!item.classList.contains("selected")) {
      item.classList.toggle("active", groundedEdges.has(item.dataset.id));
    }
  });
}

function shorten(value, limit) { return value.length > limit ? `${value.slice(0, limit - 1)}…` : value; }

function setError(error) {
  if (isAbortError(error)) return;
  $("status-dot").classList.remove("online");
  $("status-dot").classList.add("error");
  setConnectionStatus(error.message);
  console.error(error);
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { boxesIntersect, compactGraphLabel, graphLabels, labelPlacements };
}
if (typeof document !== "undefined") initialize();
