/* Workload selection stays in this Tower. No tokens, campaign IDs or stored defaults. */
(() => {
  const picker = document.getElementById("discovery-workload");
  const context = document.getElementById("discovery-description");
  const initial = document.body.dataset.discovery;
  const references = {
    carddemo: "carddemo-reference",
    idempiere: "oracle-customer-large",
    cloudbank: "cloudbank-reference"
  };
  const entries = Object.keys(references);
  const keyFor = company => entries.find(key => references[key] === company);
  function sync(key, available, detail) {
    for (const item of picker.options) {
      item.disabled = entries.includes(item.value) && !available.includes(item.value);
    }
    picker.value = key || "";
    picker.disabled = false;
    context.textContent = detail;
  }
  if (entries.includes(initial)) {
    document.addEventListener("DOMContentLoaded", () => window.controlTowerDecisions.showPanel("discovery"));
  }
  const pilot = initial === "logistics" || initial === "retail";
  if (pilot) {
    sync(initial, document.body.dataset.references.split(" "), "Synthetic pilot · Read only");
  }
  window.LightyearDiscovery = {
    company: references[initial],
    syncReference(company, problem) {
      const options = document.getElementById("customer-context").options;
      const key = keyFor(company.id);
      sync(key, Array.from(options, option => keyFor(option.value)), "Reference graph · " + problem.name);
      if (initial && key && location.search !== "?discovery=" + key) {
        history.replaceState(null, "", "/?discovery=" + key);
      }
    }
  };
  // Do not restore a previously selected form value over a different active graph.
  const active = () => pilot ? initial : keyFor(document.getElementById("customer-context").value);
  window.addEventListener("pageshow", () => { picker.value = active() || ""; });
  picker.addEventListener("change", () => {
    const key = picker.value;
    const chosen = picker.selectedOptions[0];
    picker.value = active() || "";
    if (!chosen || chosen.disabled || key === active()) return;
    if (!pilot && (!document.getElementById("operator-sign-out").hidden ||
        document.getElementById("audience").value === "verifier" ||
        document.getElementById("workflow-campaign").value !== "retained") &&
        !window.confirm("Leave this view? The picker opens a new page and does not sign you out.")) return;
    // A fresh document prevents late graph responses or a retained campaign from crossing estates.
    const link = document.createElement("a");
    link.rel = "noreferrer";
    link.href = "/?discovery=" + encodeURIComponent(key);
    link.click();
  });
})();
