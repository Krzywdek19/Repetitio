import { test, expect, vi, afterEach } from "vitest";
import { render } from "@testing-library/react";
import { request } from "../src/shared/api/http";
import { App } from "../src/app/App";
afterEach(() => {
  vi.unstubAllGlobals();
});
test("protects the dashboard", async () => {
  const page = render(<App />);
  expect((await page.findByRole("heading")).textContent).toBe("Sign in");
});
test("reports rate limits without repeating the mutation", async () => {
  const fetch = vi.fn().mockResolvedValue(
    Response.json(
      { detail: "Wait" },
      {
        status: 429,
        headers: {
          "Content-Type": "application/problem+json",
          "Retry-After": "60",
        },
      },
    ),
  );
  vi.stubGlobal("fetch", fetch);
  await expect(request("/subjects", { method: "POST" })).rejects.toThrow(
    "Wait Try again after",
  );
  await expect(request("/subjects", { method: "POST" })).rejects.toMatchObject({
    status: 429,
  });
  expect(fetch).toHaveBeenCalledTimes(1);
});
