import { expect, test } from "vitest";
import { budget, goalChange, time } from "../src/features/planning/model";
test("keeps local dates unchanged at DST boundaries and sends nextDate only for successor", () => {
  const p = {
    version: 2,
    zone: "Europe/Warsaw",
    paused: false,
    dailySeconds: null,
    action: "SETTINGS",
    effectiveAt: "",
  };
  const f = new FormData();
  f.set("date", "2027-03-28");
  f.set("after", "NEXT_GOAL");
  f.set("nextDate", "2027-04-04");
  expect(goalChange(p, "CREATE", f)).toMatchObject({
    date: "2027-03-28",
    nextDate: "2027-04-04",
  });
  expect(goalChange(p, "CANCEL", f)).not.toHaveProperty("date");
});
test("clears an empty budget and distinguishes missing measurements", () => {
  const f = new FormData();
  f.set("seconds", "");
  expect(budget(f, 0).dailySeconds).toBeNull();
  expect(time(null)).not.toEqual(time(0));
  expect(time(2500)).toContain((2.5).toLocaleString());
});
