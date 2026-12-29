import { test, vi, expect, afterEach } from "vitest";
import { api, bind } from "../src/shared/api/http";
afterEach(() => {
  vi.unstubAllGlobals();
});
test("never retries an old write with another account's credentials", async () => {
  let id = "one";
  bind({
    identity: () => id,
    token: () => id,
    renew: async () => {
      id = "two";
    },
  });
  const fetch = vi.fn().mockResolvedValue(new Response(null, { status: 401 }));
  vi.stubGlobal("fetch", fetch);
  await expect(api("/subjects", { method: "POST" })).rejects.toMatchObject({
    status: 401,
  });
  expect(fetch).toHaveBeenCalledTimes(1);
});
test("recovers one unauthorized request in the same session", async () => {
  let token = "expired";
  bind({
    identity: () => "one",
    token: () => token,
    renew: async () => {
      token = "current";
    },
  });
  const fetch = vi
    .fn()
    .mockResolvedValueOnce(new Response(null, { status: 401 }))
    .mockResolvedValueOnce(Response.json({ items: [] }));
  vi.stubGlobal("fetch", fetch);
  expect(await api("/subjects")).toEqual({ items: [] });
  expect(fetch).toHaveBeenCalledTimes(2);
});
