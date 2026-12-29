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
    const errors = [];
    const writes = [];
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
    for (const [name, expected] of [
      [/CardDemo/, "every cent"], [/iDempiere/, "No ERP connection"],
      [/CloudBank/, "No cloud environment"], [/Retail/, "availability-legacy"],
      [/APAC Accounting/, "No trusted original run"], [/Logistics/, "Writer inventory incomplete"]
    ]) {
      await choose(name);
      await check(expected);
    }
    await choose("Inspect history");
    await choose(/race-01/);
    await choose(/run-017/);
    await choose(/attempt-1/);
    await check("Observed differences · hold_status");
    await choose(/attempt-2/);
    await check("100 / 101 observations");
    await check("Missing fields · final_stock");
    await page.screenshot({path: resolve(root, "work/browser-inspection/workloads.png"), fullPage: true});
    await page.setViewportSize({width: 390, height: 800});
    await choose(/Retail/);
    await check("availability-legacy");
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

    // Delay an old summary, then restore the same estate under a new selection.
    let release, signal;
    const held = new Promise(resolve => {release = resolve;});
    const seen = new Promise(resolve => {signal = resolve;});
    await page.route("**/summary?**", async route => {
      signal();
      await held;
      await route.fulfill({status: 502, body: "stale"}).catch(() => {});
    }, {times: 1});
    await choose(/APAC Accounting/);
    await seen;
    await choose(/Logistics/);
    await check("Writer inventory incomplete");
    await choose(/APAC Accounting/);
    await check("No trusted original run");
    release();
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
