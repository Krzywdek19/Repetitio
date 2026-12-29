import { expect, test } from "vitest";
import { fraction } from "../src/features/learning/Reports";
test("no attempts is different from zero recall", () => {
  expect(fraction(null)).toBe("No attempts");
  expect(fraction(0)).not.toBe(fraction(null));
});
