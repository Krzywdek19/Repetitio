import { expect, test } from "vitest";
import { selection } from "../src/features/learning/Algorithms";
test("sends catalogue parameters only and preserves the version", () => {
  const form = new FormData();
  form.set("desiredRetention", "0.92");
  const option = {
    algorithm: "FSRS",
    implementationVersion: "fsrs6-1",
    parameters: [
      {
        name: "desiredRetention",
        type: "decimal",
        unit: "fraction",
        minimum: 0.8,
        maximum: 0.97,
        precision: 2,
        defaultValue: 0.9,
      },
    ],
  };
  expect(selection(option, form, 4)).toMatchObject({
    parameters: { desiredRetention: 0.92 },
    version: 4,
  });
  expect(selection({ ...option, parameters: [] }, form, 5).parameters).toEqual(
    {},
  );
});
