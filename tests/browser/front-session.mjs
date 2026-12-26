// Real front-page DOM and decision script. Hold individual API replies in the page.
import assert from "node:assert/strict";
import { fileURLToPath } from "node:url";

export async function inspectFrontSession(browser) {
  const page = await browser.newPage();
  const errors = [];
  page.on("pageerror", error => errors.push(error.message));
  const viewer = new URL("../../knowledge/viewer/", import.meta.url);
  const origin = "http://127.0.0.1";
  try {
    await page.route("**/*", route => {
      const url = new URL(route.request().url());
      if (url.origin === origin && ["/", "/decisions.js"].includes(url.pathname)) {
        const file = url.pathname === "/" ? "index.html" : "decisions.js";
        return route.fulfill({path:fileURLToPath(new URL(file, viewer))});
      }
      return route.fulfill({status:200, body:"", contentType:"text/javascript"});
    });
    await page.addInitScript(() => {
      window.LightyearContext = {state:{estate:"carddemo", campaignId:"retained"}};
      const workload_id = "workload:carddemo-intcalc";
      const session = name => ({
        actor:{name}, token:name, id:name, roles:["normalization-approver"],
        expires_at:new Date(Date.now()+3600000).toISOString()
      });
      const item = {
        status:"pending", workload_id, id:"rounding", entry_sha256:"a".repeat(64),
        ledger_sha256:"b".repeat(64), workload_name:"Fixture",
        rule:{scope:"fixture", reason:"rounding", owner:"Owner", behavior:"cent", review_after:"2099-01-01"}
      };
      window.calls = [];
      window.blocked = {};
      window.fetch = async (path, options) => {
        const action = path.split("/").pop();
        const user = options.headers.Authorization?.slice(7);
        const data = JSON.parse(options.body || "{}");
        window.calls.push([action, user]);
        const response = {
          status: {enabled:true, authentication:"individual-local-credential", workload_id, message:"Ready"},
          session: session(data.credential), logout:{}, review:item,
          queue:{items:[{...item, workload_name:user + " queue"}], runs:[], events:[]},
          approve:{actor:{name:user}, payload:data, occurred_at:new Date().toISOString(),
                   content_sha256:"c".repeat(64)}
        }[action];
        if (!response) throw Error("Unexpected API action");
        const gate = action === "session" && data.credential.startsWith("cancel") ? "login"
          : action === "queue" && user === "First" && window.calls.some(([op]) => op === "approve")
            ? "refresh" : null;
        return {ok:true, headers:new Headers({"content-type":"application/json"}), json:async () => {
          if (gate) await new Promise(resolve => { window.blocked[gate] = resolve; });
          return response;
        }};
      };
    });
    await page.goto(origin + "/");
    const login = async name => {
      await page.click("#operator-sign-in");
      await page.fill("#operator-credential", name);
      await page.click('#operator-form [type="submit"]');
    };
    const release = name => page.evaluate(async key => {
      window.blocked[key]();
      delete window.blocked[key];
      // A new task follows all microtasks in the delayed request chain.
      await new Promise(resolve => setTimeout(resolve, 0));
    }, name);
    for (const name of ["cancelButton", "cancelEscape"]) {
      await login(name);
      await page.waitForFunction(() => !!window.blocked.login);
      if (name === "cancelButton") await page.click("#cancel-operator");
      else await page.keyboard.press("Escape");
      await page.locator("#operator-dialog").waitFor({state:"hidden"});
      await release("login");
      assert.equal(await page.textContent("#operator-session-label"), "No operator session");
      assert.equal(await page.evaluate(n => window.calls.some(([op, u]) => op === "logout" && u === n), name), true);
    }
    await login("First");
    await page.click(".decision-card");
    await page.fill("#normalization-reason", "Synthetic approval");
    const date = await page.locator("#normalization-review-date").getAttribute("min");
    await page.fill("#normalization-review-date", date);
    await page.getByRole("button", {name:"Approve and sign"}).click();
    await page.waitForFunction(() => !!window.blocked.refresh);
    await page.click("#operator-sign-out");
    await login("Second");
    await page.waitForFunction(() => document.querySelector("#operator-session-label").textContent.includes("Second"));
    await release("refresh");
    await page.getByText("Second queue", {exact:true}).waitFor();
    const reviews = () => page.evaluate(() => window.calls.filter(([op]) => op === "review"));
    assert.deepEqual(await reviews(), [["review", "First"]]);
    assert.equal(await page.locator(".normalization-form").count(), 0);
    assert.doesNotMatch(await page.textContent("#decision-message"), /First/);
    await page.click(".decision-card");
    await page.locator("#normalization-owner").waitFor();
    assert.equal(await page.inputValue("#normalization-owner"), "Second");
    assert.deepEqual(await reviews(), [["review", "First"], ["review", "Second"]]);
    assert.deepEqual(errors, []);
  } finally {
    await page.close();
  }
}
