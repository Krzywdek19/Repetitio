import { toggle } from "../src/features/flashcards/Cards";
import { test, expect } from "vitest";
test("associations survive selection on another page without mutating snapshots", () => {
  const original = ["a", "b"];
  expect(toggle(toggle(original, "c"), "b")).toEqual(["a", "c"]);
  expect(original).toEqual(["a", "b"]);
});
