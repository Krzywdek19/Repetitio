import { test, expect, vi } from "vitest";
import { renew } from "../src/features/auth/session";
test("serializes rotation and blocks another attempt after ambiguous loss", async () => {
  vi.stubGlobal("navigator", {
    locks: { request: (_: string, job: () => Promise<void>) => job() },
  });
  const fetch = vi
    .fn()
    .mockResolvedValueOnce(
      Response.json({ headerName: "X-CSRF", token: "test" }),
    )
    .mockRejectedValueOnce(Error("offline"));
  vi.stubGlobal("fetch", fetch);
  const a = renew();
  expect(renew()).toBe(a);
  await expect(a).rejects.toThrow("offline");
  await expect(renew()).rejects.toMatchObject({ status: 401 });
  expect(fetch).toHaveBeenCalledTimes(2);
  vi.unstubAllGlobals();
});
