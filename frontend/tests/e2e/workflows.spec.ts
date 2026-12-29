import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";

test("two accounts, rich materials, manual retry and goal-based study", async ({
  page,
}) => {
  test.setTimeout(90000);
  page.setDefaultTimeout(7500);
  const link = (name: string) =>
    page.getByRole("link", { name, exact: true }).click();
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true }).click();
  const field = (name: string) => page.getByLabel(name, { exact: true });
  const heading = (name: string) =>
    expect(page.getByRole("heading", { name, exact: true })).toBeVisible();
  const password = randomUUID();
  const email = randomUUID() + "@example.test";
  async function auth(address: string, register: boolean) {
    if (register) await link("Create account");
    await field("Email").fill(address);
    await field("Password").fill(password);
    await button(register ? "Register" : "Sign in");
    await heading("Dashboard");
  }
  const logout = async () => {
    await link("Account");
    await button("Sign out");
    await heading("Sign in");
  };
  await page.goto("/login");
  await auth(email, true);
  await logout();
  await auth(email, false);
  const second = await page.context().newPage();
  await Promise.all([page.reload(), second.goto("/")]);
  await heading("Dashboard");
  await expect(
    second.getByRole("heading", { name: "Dashboard" }),
  ).toBeVisible();
  await second.close();
  await page.bringToFront();
  await link("Subjects");
  await field("Subject name").fill("Biology");
  await button("Create subject");
  await heading("Biology");
  const subject = page.url();
  await page.getByRole("main").getByRole("link", { name: "Notes" }).click();
  await link("New note");
  await field("Title").fill("Respiration");
  const doc = page.locator(".tiptap");
  await doc.click();
  await button("Bold");
  await expect(doc).toBeFocused();
  await page.keyboard.type("ATP");
  await expect(doc.locator("strong")).toHaveText("ATP");
  await button("Save note");
  await heading("Edit note");
  await page.reload();
  await expect(doc.locator("strong")).toHaveText("ATP");
  await doc.click();
  await page.keyboard.press("End");
  await page.keyboard.type(" production");
  await button("Save note");
  await expect(page.getByText("Saved", { exact: true })).toBeVisible();
  await page.reload();
  await expect(doc).toContainText("ATP production");
  await page.goto(subject);
  await link("Decks");
  await field("Deck name").fill("Cells");
  await button("Create deck");
  await heading("Cells");
  const deck = page.url();
  async function card(q: string) {
    await link("New card");
    await field("Question").fill(q);
    await field("Answer").fill("Mitochondria");
    await field("Use Respiration").check();
    await button("Save card");
    await heading("Cells");
    await expect(page.getByRole("link", { name: q })).toBeVisible();
  }
  await card("Where is ATP generated?");
  await link("Algorithm");
  await page.getByRole("spinbutton").fill("0.92");
  await button("Apply FSRS");
  await expect(page.getByText(/Current method: FSRS/)).toBeVisible();
  await link("Back to deck");
  await link("Study");
  await button("Start manual session");
  await heading("Where is ATP generated?");
  await expect(page.getByText("Mitochondria")).toHaveCount(0);
  await button("Reveal answer");
  const attempts: {
    body: string | null;
    key: string | undefined;
    url: string;
  }[] = [];
  const match = /\/items\/[^/]+\/attempts\/[^/]+$/;
  await page.route(match, async (route) => {
    const req = route.request();
    if (req.method() !== "PUT") return route.continue();
    attempts.push({
      body: req.postData(),
      key: req.headers()["idempotency-key"],
      url: req.url(),
    });
    if (attempts.length === 1) {
      const res = await route.fetch();
      expect(res.status()).toBe(201);
      await route.abort("failed");
    } else await route.continue();
  });
  await expect(page.getByText(/Measuring foreground activity/)).toBeVisible();
  await expect.poll(() => page.evaluate(() => document.hasFocus())).toBe(true);
  // Stay above the backend's 250 ms minimum measurement.
  await page.waitForTimeout(350);
  await button("GOOD");
  await button("Retry grade");
  await expect(page.getByText(/FINISHED/)).toBeVisible();
  expect(attempts).toHaveLength(2);
  expect(attempts[1]).toEqual(attempts[0]);
  expect(attempts[0].key).toBeTruthy();
  expect(
    JSON.parse(attempts[0].body ?? "{}").activeMillis,
  ).toBeGreaterThanOrEqual(250);
  await page.unroute(match);
  await link("Back to deck");
  await link("Statistics");
  await expect(page.getByText(/Page 1 · 1 total/)).toBeVisible();
  await link("Back to deck");
  await card("Which organelle?");
  await link("Planning");
  await page.getByLabel(/Daily budget/).fill("900");
  await field("IANA time zone").fill("Europe/Warsaw");
  await button("Save preferences");
  await expect(page.getByText(/Revision 1 · SETTINGS/).first()).toBeVisible();
  await page
    .getByLabel(/Target date/)
    .fill(new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
  await button("Save goal");
  await expect(page.getByText(/Revision 2 · CREATE/).first()).toBeVisible();
  await page.reload();
  await button("Start recommended session");
  await heading("Which organelle?");
  await button("Reveal answer");
  await page.getByLabel("Include valid active time with this grade").uncheck();
  const untimed = page.waitForRequest(
    (r) => r.method() === "PUT" && match.test(r.url()),
  );
  await button("EASY");
  expect((await untimed).postDataJSON()).toEqual({ rating: "EASY" });
  await expect(page.getByText(/FINISHED/)).toBeVisible();
  await logout();
  await auth(randomUUID() + "@example.test", true);
  await page.goto(deck);
  await expect(page.getByRole("alert")).toContainText("unavailable");
  await expect(page.getByText("Cells")).toHaveCount(0);
  await logout();
});
