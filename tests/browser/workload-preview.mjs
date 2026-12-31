import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { createInterface } from "node:readline";
import { once } from "node:events";
import { resolve } from "node:path";

async function swapInitialReplies(context, url) {
  const tabs = await Promise.all([context.newPage(), context.newPage()]);
  const responses = [];
  try {
    await Promise.all(tabs.map(async tab => {
      await tab.route("**/campaigns?**", async route => {
        const response = await route.fetch();
        responses.push({route, response, body: await response.json()});
        if (responses.length === 2) {
          const [a, b] = responses;
          await Promise.all([a.route.fulfill({response: b.response}), b.route.fulfill({response: a.response})]);
        }
      }, {times: 1});
      await tab.goto(url);
      await tab.getByRole("button", {name: /Logistics/}).click();
      await tab.getByRole("button", {name: "Inspect history"}).click();
      await tab.getByText(/This view is unavailable/).waitFor({timeout: 10000});
      assert.equal(await tab.locator("#detail > *").count(), 0);
    }));
    const [a, b] = responses.map(item => item.body);
    assert.equal(a.request_sequence, b.request_sequence);
    assert.equal(a.selection_generation, b.selection_generation);
    assert.notEqual(a.request_id, b.request_id);
    assert.notEqual(a.navigation_id, b.navigation_id);
    assert.notEqual(a.snapshot_id, b.snapshot_id);
    await Promise.all(tabs.map(async tab => {
      await tab.getByRole("button", {name: "Refresh catalog"}).click();
      await tab.getByRole("button", {name: /Logistics/}).click();
      await tab.getByRole("button", {name: "Inspect history"}).click();
      await tab.getByRole("button", {name: /race-01/}).waitFor();
    }));
  } finally {
    await Promise.all(tabs.map(tab => tab.close()));
  }
}

async function verifyIsolation(page) {
  const choose = name => page.getByRole("button", {name}).click();
  const blank = async message => {
    await page.getByText(message).waitFor({timeout: 12000});
    assert.equal(await page.locator("#catalog button, #detail > *").count(), 0);
    await choose("Refresh catalog");
    await page.getByText(/Choose a workload/).waitFor();
  };
  const change = (resource, edit) => page.route("**/" + resource + "?**", async route => {
    const response = await route.fetch();
    const body = await response.json();
    edit(body);
    await route.fulfill({response, json: body});
  }, {times: 1});
  for (const name of [/CardDemo/, /iDempiere/, /CloudBank/, /Retail/, /Logistics/, /APAC Accounting/]) {
    await choose(name);
    await page.locator(".inventory").waitFor();
    await page.evaluate(() => window.dispatchEvent(new Event("offline")));
    await blank(/Disconnected/);
    await change("summary", data => { data.read_context = "replaced"; });
    await choose(name);
    await blank(/Access ended/);
  }
  for (const edit of [
    data => { data.resource = "runs"; },
    data => { data.schema = "tower.read/1.4"; },
    data => { data.filters = {start: "1", run: "wrong"}; },
    data => { data.returned++; },
    data => { data.remaining_ms = 0; }
  ]) {
    await choose(/CloudBank/);
    await change("campaigns", edit);
    await choose("Inspect history");
    await blank(/This view is unavailable/);
  }
  await choose(/Logistics/);
  await choose("Inspect history");
  await choose(/race-01/);
  await choose(/run-017/);
  await change("evidence", data => { data.items[0].evidence = "attempt-2"; });
  await choose(/attempt-1/);
  await blank(/This view is unavailable/);
  // Change only a field under test during ordinary renewal of a visible panel.
  await choose(/Retail/);
  await page.locator(".inventory").waitFor();
  await change("summary", data => { data.inventory.attempts = -1; });
  await blank(/This view is unavailable/);
  await change("summary", data => { data.pilot.steps[0].stats[0][0] = "999"; });
  await choose(/Retail/);
  await blank(/This view is unavailable/);
  await choose(/Logistics/);
  await page.locator(".pilot").waitFor();
  await change("summary", data => { data.allowed_actions = []; });
  await blank(/Access ended/);
  const openEvidence = async (name, campaign, run) => {
    await choose(name);
    await choose("Inspect history");
    await choose(campaign);
    await choose(run);
    await choose(/attempt-1/);
    await page.locator("#detail progress").waitFor();
  };
  await openEvidence(/CloudBank/, /scale/, /run-011/);
  await change("evidence", data => { data.items[0].original_missing = ["other"]; });
  await blank(/This view is unavailable/);
  // The two CloudBank runs both call their first attempt "attempt-1".
  // Keep the response envelope intact while substituting a valid sibling row.
  let sibling;
  await change("evidence", data => { sibling = data.items[0]; });
  await openEvidence(/CloudBank/, /scale/, /run-010/);
  assert.equal(sibling.sequence, 10);
  await choose(/run-011/);
  await change("evidence", data => { data.items[0] = sibling; });
  await choose(/attempt-1/);
  await blank(/This view is unavailable/);
  await openEvidence(/Logistics/, /race-01/, /run-017/);
  await change("evidence", data => { data.items[0].observed = 102; });
  await blank(/This view is unavailable/);
  await openEvidence(/Logistics/, /race-01/, /run-017/);
  const childRequests = [];
  const watch = req => {
    if (/\/(runs|attempts|evidence)\?/.test(req.url())) childRequests.push(req.url().split("?")[0]);
  };
  page.on("request", watch);
  await change("campaigns", data => Object.assign(data, {
    items: [], status: "empty", total: 0, returned: 0, truncated: false, next_cursor: null
  }));
  await blank(/This view is unavailable/);
  page.off("request", watch);
  assert.deepEqual(childRequests, []);
  await choose(/Retail/);
  await page.locator(".inventory").waitFor();
  await page.evaluate(() => document.dispatchEvent(new Event("freeze")));
  await blank(/View suspended/);
}

// Only the hosted browser job starts the isolated examples. No action server or stored user.
export async function inspectWorkloads(browser, root) {
  const server = spawn(process.env.PYTHON || "python", ["-B", "-m", "lightyear_preview", "--synthetic"], {
    cwd: root, env: { ...process.env, PYTHONPATH: resolve(root, "src") }, stdio: ["ignore", "pipe", "inherit"]
  });
  const lines = createInterface({input: server.stdout});
  let page;
  try {
    const [url] = await Promise.race([
      once(lines, "line", { signal: AbortSignal.timeout(15000) }),
      once(server, "exit").then(() => { throw Error("Preview exited before startup"); })
    ]);
    assert.match(url, /^http:\/\/localhost:\d+\/$/);
    const context = await browser.newContext();
    try {
      await swapInitialReplies(context, url);
    } finally {
      await context.close();
    }
    page = await browser.newPage({viewport: {width: 1280, height: 840}});
    const errors = [], writes = [];
    page.on("pageerror", e => errors.push(e.message));
    page.on("request", req => {
      if (req.method() !== "GET" || !req.url().startsWith(url)) writes.push(req.method());
    });
    await page.goto(url);
    const choose = name => page.getByRole("button", {name}).click();
    const check = text => page.getByText(text, {exact: false}).first().waitFor();
    await check("Choose a workload");
    assert.equal(await page.locator("#catalog button").count(), 6);
    assert.equal(await page.locator("#detail > *").count(), 0);
    await verifyIsolation(page);
    await choose(/Retail/);
    await check("Checkout kept waiting");
    await choose("Next step");
    await check("Leave time for the last byte");
    await choose(/Rollback/);
    await check("2,042");
    await choose("Next step");
    await check("Would the same upgrade take less effort?");
    await choose("Previous");
    await check("1,295");
    await choose(/Logistics/);
    await check("A hundred orders");
    assert.equal(await page.locator(".pilot").getByText("2,042").count(), 0);
    await choose(/Transfer/);
    await check("Forbidden operations denied");
    await choose(/Before commit/);
    await check("Transactions aborted");
    await choose(/After commit/);
    await check("Switches recognized");
    await choose("Start over");
    await check("A hundred orders");
    await choose(/APAC Accounting/);
    await check("No trusted original run");
    assert.equal(await page.locator(".pilot").count(), 0);
    for (const [name, expected, counts] of [
      [/CardDemo/, "every cent", "2111"], [/iDempiere/, "No ERP connection", "2111"],
      [/CloudBank/, "No cloud environment", "2222"], [/Retail/, "availability-legacy", "2000"],
      [/APAC Accounting/, "No trusted original run", "2000"], [/Logistics/, "Writer inventory incomplete", "2112"]
    ]) {
      await choose(name);
      await check(expected);
      assert.deepEqual(await page.locator(".inventory dd").allTextContents(), [...counts]);
    }
    await choose("Inspect history");
    await choose(/race-01/);
    await choose(/run-017/);
    await choose(/attempt-1/);
    await check("Observed differences · hold_status");
    await choose(/attempt-2/);
    await check("100 / 101 observations");
    await check("Gap · Different");
    await check("Missing fields · final_stock");
    await page.screenshot({path: resolve(root, "work/browser-inspection/workloads.png"), fullPage: true});
    await page.setViewportSize({width: 390, height: 800});
    await choose(/Retail/);
    await check("availability-legacy");
    await choose(/Trial/);
    await check("Proposed teams");
    assert.ok(await page.evaluate(() => document.body.scrollWidth <= innerWidth));
    await choose("Inspect history");
    await check("No recorded examples");
    assert.equal(await page.locator("progress").count(), 0);
    assert.ok(await page.evaluate(() => document.body.scrollWidth <= innerWidth));
    await choose(/CloudBank/);
    await choose("Inspect history");
    const evidence = req => {
      if (new URL(req.url()).pathname.endsWith("/evidence")) writes.push("unexpected evidence");
    };
    page.on("request", evidence);
    await choose(/pending-sample/);
    await check("No recorded examples");
    assert.equal(await page.locator("progress").count(), 0);
    page.off("request", evidence);
    await choose(/^scale/);
    for (const [run, count] of [[/run-010/, 0], [/run-011/, 3]]) {
      await choose(run);
      await choose(/attempt-1/);
      await check("Original · " + count + " / 4");
      await check("Candidate · 4 / 4");
      await check("Paired · " + count + " / 4");
    }

    // Withhold the next history response. Losing inspect on the summary must clear open evidence first.
    let withdrawn = false;
    await page.route("**/campaigns?**", route => { if (!withdrawn) return route.continue(); });
    await page.route("**/summary?**", async route => {
      const response = await route.fetch();
      withdrawn = true;
      await route.fulfill({response, json: {...await response.json(), allowed_actions: []}});
    });
    await check("Access ended");
    assert.equal(await page.locator("#detail > *").count(), 0);
    await page.unroute("**/campaigns?**");
    await choose("Refresh catalog");
    await choose(/Logistics/);
    await check("Writer inventory incomplete");
    assert.equal(await page.locator(".pilot").count(), 0);
    await choose("Inspect history");
    await choose(/race-01/);
    await choose(/run-017/);
    await page.locator(".stage p").filter({hasText: "attempt-1"}).waitFor();
    assert.equal(await page.locator(".pilot").count(), 0);
    assert.equal(await page.getByRole("button", {name: /attempt-/}).count(), 0);

    // Simulate a transport that still delivers a late failure after abort.
    await page.evaluate(() => {
      const original = window.fetch;
      window.fetch = (input, init) => {
        const target = new URL(input, location.href);
        if (!target.pathname.endsWith("/summary") || target.searchParams.get("estate") !== "apac") {
          return original.call(window, input, init);
        }
        window.fetch = original;
        window.heldSignal = init.signal;
        window.heldReply = new Promise(resolve => { window.finishReply = resolve; });
        return window.heldReply;
      };
    });
    await choose(/APAC Accounting/);
    await page.waitForFunction(() => !!window.finishReply);
    await choose(/Logistics/);
    await check("Writer inventory incomplete");
    await choose(/APAC Accounting/);
    await check("No trusted original run");
    assert.deepEqual(await page.evaluate(async () => {
      window.finishReply(new Response("stale", {status: 502}));
      const reply = await window.heldReply;
      await new Promise(resolve => requestAnimationFrame(resolve));
      return [window.heldSignal.aborted, reply.status];
    }), [true, 502]);
    assert.match(await page.locator("#detail").innerText(), /No trusted original run/);
    await page.route("**/catalog?**", route => route.fulfill({status: 401, body: "{}"}));
    await check("Access ended");
    assert.equal(await page.locator("#catalog button, #detail > *").count(), 0);
    assert.deepEqual(writes, []);
    assert.deepEqual(errors, []);
  } finally {
    lines.close();
    await page?.close();
    server.kill();
  }
}
