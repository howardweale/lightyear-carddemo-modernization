/* Human decision surface. Credentials stay in memory, never browser storage. */
(() => {
  const byId = (id) => document.getElementById(id);
  const state = { token: null, session: null, items: [], runs: [], selected: null, enabled: false, busy: false, pendingWorkload: null };
  const node = (tag, text, className) => {
    const item = document.createElement(tag);
    if (text !== undefined) item.textContent = text;
    if (className) item.className = className;
    return item;
  };
  const estateFor = (workload) => workload?.startsWith('cloudbank:') ? 'cloudbank' : workload?.startsWith('workload:carddemo-') ? 'carddemo' : null;
  const matchesEstate = (item) => window.LightyearContext.state.campaignId === 'retained' && estateFor(item.workload_id) === window.LightyearContext.state.estate;
  let authorityWorkload = null, sso = null, expiry, generation = 0;
  const q = new URLSearchParams(location.search);
  if (q.has("code") || q.has("error")) window.history.replaceState(null, "", "/");
  const title = (value) => value.replaceAll('-', ' ').replace(/^./, (letter) => letter.toUpperCase());
  const message = (text, error = false) => {
    byId('decision-message').textContent = text;
    byId('decision-message').classList.toggle('decision-error', error);
  };
  async function request(path, payload) {
    const epoch = generation;
    const headers = { Accept: 'application/json' };
    if (state.token) headers.Authorization = `Bearer ${state.token}`;
    if (payload !== undefined) headers['Content-Type'] = 'application/json';
    const response = await fetch(`/api/decisions/${path}`, { method: payload === undefined ? 'GET' : 'POST', headers, body: payload === undefined ? undefined : JSON.stringify(payload), cache: 'no-store', credentials: 'omit' });
    const contentType = response.headers.get('content-type') || '';
    if (!contentType.includes('application/json')) throw new Error('Open the live Control Tower to use decisions. This copy has no decision API.');
    const result = await response.json();
    if (epoch !== generation) {
      if ((path === 'session' || path === 'sso-finish') && response.ok && result.token) {
        // A canceled sign-in can still succeed on the server. End only that session.
        void fetch('/api/decisions/logout', {
          method: 'POST', headers: { Authorization: 'Bearer ' + result.token, 'Content-Type': 'application/json' },
          body: '{}', credentials: 'omit', cache: 'no-store'
        }).catch(() => {});
      }
      if (path === "logout" && response.ok) return result;
      throw Error(path === "logout" ? "Sign-out failed" : "Session changed");
    }
    if (!response.ok) {
      if (response.status === 401 && path !== 'session') clearSession();
      throw new Error(result.error || 'The request could not be completed. Refresh before retrying.');
    }
    return result;
  }
  const PANELS = ['queue', 'run', 'convergence', 'discovery'];
  const WORKSPACES = { queue: 'decision-workspace', run: 'run-workspace', convergence: 'convergence-workspace', discovery: 'discovery-workspace' };
  function showPanel(panel = 'queue') {
    if (!PANELS.includes(panel)) panel = 'queue';
    PANELS.forEach((name) => {
      byId(WORKSPACES[name]).hidden = name !== panel;
      byId(`show-${name}`).setAttribute('aria-pressed', String(name === panel));
    });
    document.body.classList.toggle('decision-mode', panel === 'queue');
    document.body.classList.toggle('report-mode', panel === 'run' || panel === 'convergence');
    if (typeof window.updateGraphPresentation === 'function') window.updateGraphPresentation();
    if (panel === 'discovery' && typeof window.fitGraph === 'function') requestAnimationFrame(window.fitGraph);
    if (panel === 'run' && window.LightyearRun) window.LightyearRun.reload();
    if (panel === 'convergence' && window.LightyearConvergence) window.LightyearConvergence.reload();
  }
  function showQueue(show = true) { showPanel(show ? 'queue' : 'discovery'); }
  function sessionChrome() {
    byId('operator-session-label').textContent = state.session ? `${state.session.actor.name} · session ends ${new Date(state.session.expires_at).toLocaleTimeString()}` : 'No operator session';
    byId('operator-sign-in').hidden = !!state.session;
    byId('operator-sign-out').hidden = !state.session;
    byId('download-session').disabled = !state.session;
  }
  function activate(session) {
    generation++;
    state.token = session.token; delete session.token; state.session = session;
    clearTimeout(expiry);
    expiry = setTimeout(clearSession, Math.max(0, Date.parse(session.expires_at) - Date.now()));
    sessionChrome();
  }
  window.addEventListener('pageshow', e => { if (e.persisted) clearSession(); });
  function clearSession() {
    generation++;
    clearTimeout(expiry);
    state.pendingWorkload = null;
    state.busy = false;
    byId('operator-form').querySelector('[type="submit"]').disabled = false;
    byId('operator-credential').value = '';
    byId('operator-dialog').close();
    message('');
    state.token = null; state.session = null; state.selected = null; state.items = []; state.runs = [];
    byId('decision-items').replaceChildren(); byId('decision-runs').replaceChildren(); byId('decision-events').replaceChildren();
    byId('decision-detail').replaceChildren(node('h2', 'Sign in to review and decide'));
    byId('decision-count').textContent = ''; sessionChrome();
  }
  function renderItems() {
    if (window.LightyearContext.state.campaignId !== 'retained') {
      byId('decision-count').textContent = '';
      byId('decision-items').replaceChildren(node('p', 'Use the campaign authorization above to accept database execution terms. Normalization approvals belong to the retained estate workflow.', 'decision-empty'));
      return;
    }
    const scoped = state.items.filter(matchesEstate);
    const pending = scoped.filter((item) => item.status !== 'approved');
    byId('decision-count').textContent = String(pending.length);
    const filter = byId('decision-filter').value;
    const items = scoped.filter((item) => filter === 'all' || (filter === 'approved' ? item.status === 'approved' : item.status !== 'approved'));
    const container = byId('decision-items'); container.replaceChildren();
    if (!items.length) container.append(node('p', filter === 'pending' ? 'No normalization decisions are waiting. Approved entries remain available under All normalizations.' : 'No entries match this view.', 'decision-empty'));
    for (const item of items) {
      const button = node('button', undefined, 'decision-card'); button.type = 'button';
      button.classList.toggle('selected', state.selected?.id === item.id);
      button.setAttribute('aria-pressed', String(state.selected?.id === item.id));
      button.append(node('span', title(item.status), `decision-badge ${item.status}`), node('strong', title(item.id)), node('span', item.workload_name), node('small', `Review by ${item.rule.review_after}`));
      button.addEventListener('click', () => review(item.id)); container.append(button);
    }
  }
  function detailField(list, label, text) {
    const row = node('div'); row.append(node('dt', label), node('dd', text)); list.append(row);
  }
  function decisionTrace(record, status) {
    const section = node('section', undefined, 'decision-trace');
    section.append(node('h3', `Recorded decision · ${title(status)}`));
    const list = node('dl');
    detailField(list, 'Decided by', record.actor.name);
    detailField(list, 'When', new Date(record.occurred_at).toLocaleString());
    detailField(list, 'Owner', record.payload.owner);
    detailField(list, 'Reason', record.payload.reason);
    detailField(list, 'Review date', record.payload.review_after || 'Rejected — no approval granted');
    section.append(list, node('small', `Signed record ${record.content_sha256.slice(0, 16)}…`)); return section;
  }
  async function review(id) {
    const epoch = generation;
    const estate = window.LightyearContext.state.estate;
    try {
      const item = await request('review', { entry_id: id });
      if (epoch !== generation || estate !== window.LightyearContext.state.estate || !matchesEstate(item)) return;
      state.selected = item; renderItems(); renderDetail(item);
      message(`Reviewing ${title(item.id)}. This evidence view is recorded in your session.`);
    } catch (error) { if (epoch === generation) message(error.message, true); }
  }
  function renderDetail(item) {
    const epoch = generation;
    const container = byId('decision-detail'); container.replaceChildren();
    container.append(node('p', item.workload_name, 'decision-eyebrow'), node('h2', title(item.id)));
    const evidence = node('dl', undefined, 'decision-evidence');
    detailField(evidence, 'Scope', item.rule.scope);
    detailField(evidence, 'Allowed difference', item.rule.behavior);
    detailField(evidence, 'Ledger rationale', item.rule.reason);
    detailField(evidence, 'Current ledger owner', item.rule.owner);
    detailField(evidence, 'Ledger review date', item.rule.review_after);
    container.append(evidence);
    const binding = node('details'); binding.append(node('summary', 'Evidence binding'));
    binding.append(node('p', item.ledger_path || 'spec/comparison-normalizations.json'), node('code', `Entry ${item.entry_sha256}`), node('code', `Ledger ${item.ledger_sha256}`)); binding.append(node('pre', JSON.stringify(item.rule, null, 2))); container.append(binding);
    if (item.latest_decision) container.append(decisionTrace(item.latest_decision, item.status));
    const form = node('form', undefined, 'normalization-form');
    form.append(node('h3', item.latest_decision ? 'Record a new decision' : 'Own the decision'));
    const reasonLabel = node('label', 'Why is this acceptable, or why should it be rejected?'); reasonLabel.htmlFor = 'normalization-reason';
    const reason = node('textarea'); reason.id = 'normalization-reason'; reason.required = true; reason.maxLength = 2000; reason.rows = 3;
    const ownerLabel = node('label', 'Named owner'); ownerLabel.htmlFor = 'normalization-owner';
    const owner = node('input'); owner.id = 'normalization-owner'; owner.required = true; owner.maxLength = 200; owner.value = state.session.actor.name;
    const dateLabel = node('label', 'Review date (approval expires at 00:00 UTC)'); dateLabel.htmlFor = 'normalization-review-date';
    const expiry = node('input'); expiry.id = 'normalization-review-date'; expiry.type = 'date';
    const tomorrow = new Date(); tomorrow.setUTCDate(tomorrow.getUTCDate() + 1);
    expiry.min = tomorrow.toISOString().slice(0, 10);
    const max = new Date(); max.setUTCDate(max.getUTCDate() + 366); expiry.max = [max.toISOString().slice(0, 10), item.rule.review_after].sort()[0];
    const buttons = node('div', undefined, 'decision-actions');
    const approve = node('button', 'Approve and sign', 'primary-button'); approve.type = 'submit'; approve.value = 'approved';
    const reject = node('button', 'Reject and sign', 'secondary-button'); reject.type = 'submit'; reject.value = 'rejected';
    buttons.append(approve, reject); form.append(reasonLabel, reason, ownerLabel, owner, dateLabel, expiry, node('p', `Signed for ${state.session.actor.name} by the Control Tower decision service.`, 'decision-signing-note'), buttons);
    if (!state.session.roles.includes('normalization-approver')) { approve.disabled = true; reject.disabled = true; }
    let retryPayload = null;
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (state.busy || epoch !== generation || state.selected !== item || !form.isConnected) return;
      if (!matchesEstate(item)) { message('The selected estate changed. Review its decision before signing.', true); return; }
      const outcome = event.submitter?.value || 'approved';
      if (outcome === 'approved' && !expiry.value) { expiry.focus(); message('Choose a review date before approving.', true); return; }
      const values = { entry_id: item.id, entry_sha256: item.entry_sha256, ledger_sha256: item.ledger_sha256, previous_decision_sha256: item.latest_decision?.content_sha256 || null, outcome, reason: reason.value, owner: owner.value, review_after: expiry.value || null };
      const payload = retryPayload && JSON.stringify(retryPayload.values) === JSON.stringify(values) ? retryPayload.payload : { ...values, request_id: crypto.randomUUID() };
      retryPayload = { values, payload };
      state.busy = true; approve.disabled = true; reject.disabled = true;
      try {
        const record = await request('approve', payload);
        if (epoch !== generation) return;
        // Only selecting a card may record a view. Never open a review after an async refresh.
        if (state.selected === item && matchesEstate(item)) {
          state.selected = null;
          container.replaceChildren(decisionTrace(record, outcome));
          message(`${title(outcome)} by ${record.actor.name}. Select the entry again to review it.`);
        }
        await refresh();
      } catch (error) {
        if (epoch !== generation || state.selected !== item) return;
        message(error.message, true); approve.disabled = false; reject.disabled = false;
      } finally { if (epoch === generation) state.busy = false; }
    });
    container.append(form);
  }
  function download(value, filename) {
    const url = URL.createObjectURL(new Blob([JSON.stringify(value, null, 2) + '\n'], { type: 'application/json' }));
    const anchor = node('a'); anchor.href = url; anchor.download = filename; anchor.click(); setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  async function renderRuns() {
    const container = byId('decision-runs'); container.replaceChildren();
    if (window.LightyearContext.state.estate !== 'carddemo') return;
    if (!state.runs.length) container.append(node('p', 'No historical proof is recorded here. The headless engine owns new proof runs.', 'decision-empty'));
    for (const run of state.runs.slice(0, 10)) {
      const card = node('article', undefined, 'decision-run');
      card.append(node('strong', `INTCALC · ${title(run.status)}`), node('small', `${run.run_id} · Local reference proof`));
      card.append(node('p', 'Historical journal state. Current execution health and qualification must be checked against engine receipts.'));
      container.append(card);
    }
  }
  function renderEvents(events) {
    const container = byId('decision-events'); container.replaceChildren();
    for (const event of [...events].reverse().filter(event => window.LightyearContext.state.campaignId === 'retained' && estateFor(event.payload.workload_id || authorityWorkload) === window.LightyearContext.state.estate)) {
      const line = node('article', undefined, 'decision-event');
      line.append(node('strong', `${event.actor.name} · ${title(event.kind.replaceAll('_', '-'))}`), node('span', new Date(event.occurred_at).toLocaleString()));
      if (event.payload.entry_id) line.append(node('span', title(event.payload.entry_id)));
      if (event.payload.reason) line.append(node('p', event.payload.reason));
      container.append(line);
    }
  }
  let refreshing = null;
  async function refresh() {
    const epoch = generation;
    if (!state.token || refreshing === epoch) return;
    refreshing = epoch;
    const estate = window.LightyearContext.state.estate;
    try {
      const result = await request('queue');
      if (epoch !== generation || estate !== window.LightyearContext.state.estate) return;
      state.items = result.items; state.runs = result.runs;
      renderItems(); renderEvents(result.events); await renderRuns();
    } catch (error) { if (epoch === generation) message(error.message, true); }
    finally {
      if (refreshing === epoch) refreshing = null;
      if (epoch === generation && estate !== window.LightyearContext.state.estate) refresh();
    }
  }
  async function openProof(workloadId) {
    showQueue();
    if (!state.enabled) { message('Start the local decision service to view the decision journal.', true); return; }
    if (workloadId !== 'workload:carddemo-intcalc') { message('This journal has historical INTCALC proofs only. See the engine action plan for other estates.'); return; }
    if (!state.token) { state.pendingWorkload = workloadId; signIn(); return; }
    const epoch = generation;
    await refresh();
    if (epoch !== generation) return;
    byId('decision-runs').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    message('Viewing historical proofs. The Control Tower cannot dispatch work.');
  }
  window.controlTowerDecisions = { openProof, showQueue, showPanel };
  PANELS.forEach((panel) => byId(`show-${panel}`).addEventListener('click', () => showPanel(panel)));
  byId('refresh-decisions').addEventListener('click', refresh);
  byId('decision-filter').addEventListener('change', renderItems);
  async function signIn() {
    if (!state.enabled || sso === null || state.token) return;
    if (!sso) { byId('operator-error').textContent = ''; byId('operator-dialog').showModal(); return; }
    try {
      const binding = Array.from(crypto.getRandomValues(new Uint8Array(32)),
        x => x.toString(16).padStart(2, '0')).join('');
      const start = await request('sso-start', {binding});
      sessionStorage.setItem('tower-flow', binding);
      location.assign(start.url);
    } catch (error) { message(error.message, true); }
  }
  byId('operator-sign-in').addEventListener('click', signIn);
  byId('cancel-operator').addEventListener('click', clearSession);
  byId('operator-dialog').addEventListener('cancel', event => { event.preventDefault(); clearSession(); });
  byId('operator-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    if (sso !== false || !state.enabled || state.token || !byId('operator-dialog').open) return;
    const button = event.currentTarget.querySelector('[type="submit"]');
    if (button.disabled) return;
    button.disabled = true;
    let epoch = generation;
    try {
      const session = await request('session', { credential: byId('operator-credential').value });
      if (epoch !== generation) return;
      activate(session);
      epoch = generation;
      byId('operator-credential').value = ''; byId('operator-dialog').close(); sessionChrome();
      message(`Signed in as ${session.actor.name}. Select an entry to review the evidence.`); await refresh();
      if (epoch === generation && state.pendingWorkload) {
        const workload = state.pendingWorkload; state.pendingWorkload = null; await openProof(workload);
      }
    } catch (error) { if (epoch === generation) byId('operator-error').textContent = error.message; }
    finally { if (epoch === generation) button.disabled = false; }
  });
  byId('operator-sign-out').addEventListener('click', async () => {
    const end = request('logout', {});
    clearSession();
    try { await end; } catch (error) {
      if (!state.token && error.message !== 'Session changed') message('Check server sign-out.', true);
    }
  });
  byId('download-session').addEventListener('click', async () => {
    try { download(await request('session-export'), `control-tower-session-${state.session.id}.json`); }
    catch (error) { message(error.message, true); }
  });
  function contextChanged() {
    state.selected = null;
    byId('decision-detail').replaceChildren(node('h2', 'Select and review a decision for this estate'));
    byId('decision-events').replaceChildren(); byId('decision-runs').replaceChildren();
    renderItems();
    byId('operator-sign-in').disabled = !state.enabled || (window.LightyearContext.state.campaignId !== 'retained' || estateFor(authorityWorkload) !== window.LightyearContext.state.estate);
    if (window.LightyearContext.state.campaignId !== 'retained') message('Campaign authorization uses its own operator credential above. Existing normalization approvals do not authorize database execution or spending.');
    else if (state.enabled && (window.LightyearContext.state.campaignId !== 'retained' || estateFor(authorityWorkload) !== window.LightyearContext.state.estate)) message('The configured decision authority belongs to another estate. Selecting an estate does not grant signing authority.');
    else if (state.enabled) message('Review the selected estate decision. Approvals are current authority, not a historical run status.');
    refresh();
  }
  document.addEventListener('tower-context-change', contextChanged);
  showQueue(); sessionChrome();
  request('status').then(async status => {
    if (!['individual-local-credential', 'oidc-code-pkce'].includes(status.authentication)) throw Error('Unrecognized sign-in mode');
    state.enabled = status.enabled;
    authorityWorkload = status.workload_id;
    sso = status.authentication === 'oidc-code-pkce';
    if (sso) byId('operator-sign-in').textContent = 'Sign in with your organization';
    message(status.message, !status.enabled);
    contextChanged();
    if (!sso || !(q.has('code') || q.has('error'))) return;
    const binding = sessionStorage.getItem('tower-flow');
    sessionStorage.removeItem('tower-flow');
    if (!binding || q.has('error') || q.getAll('state').length !== 1 ||
        q.getAll('code').length !== 1 || q.getAll('iss').length > 1) {
      message('Sign-in incomplete. Start again in this tab.', true);
      return;
    }
    const payload = {binding, state:q.get('state'), code:q.get('code')};
    if (q.has('iss')) payload.iss = q.get('iss');
    const session = await request('sso-finish', payload);
    activate(session);
    sessionChrome();
    await refresh();
  }).catch(error => { byId('operator-sign-in').disabled = !state.enabled; message(error.message, true); });
  setInterval(() => { if (state.token) refresh(); }, 30000);
})();
