import { test, expect } from "vitest";
import { clock, grade, resumable } from "../src/features/learning/protocol";
test("excludes suspended, background and idle samples", () => {
  const sample = clock(0);
  expect(sample(100, true)).toBeUndefined();
  expect(sample(500, true)).toBe(500);
  sample(1000, false);
  sample(32000, true);
  expect(sample(32500, true, true)).toBe(500);
  expect(sample(33000, true)).toBe(1000);
});
test("grade binds the server offer and frozen timing", () => {
  const g = grade(
    "/sessions/s",
    {
      sessionId: "s",
      attemptId: "a",
      itemId: "i",
      kind: "NEW",
      question: "Q",
      answer: "A",
    },
    "GOOD",
    420,
  );
  expect(g.url).toBe("/sessions/s/items/i/attempts/a");
  expect(g.body).toEqual({ rating: "GOOD", activeMillis: 420 });
});
test("waiting can resume but stale cannot", () => {
  expect(resumable({ status: "WAITING", accepted: 1, total: 2 })).toBe(true);
  expect(resumable({ status: "STALE", accepted: 1, total: 2 })).toBe(false);
});
