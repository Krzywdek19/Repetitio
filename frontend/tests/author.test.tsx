import { test, expect } from "vitest";
import { render, fireEvent } from "@testing-library/react";
import { QueryClientProvider } from "@tanstack/react-query";
import { client } from "../src/shared/api/query";
import { NameForm, Conflict } from "../src/shared/components/Collection";
import { Problem } from "../src/shared/api/http";
test("blank names cannot be submitted", () => {
  const ui = render(
    <QueryClientProvider client={client}>
      <NameForm kind="Subject" path="/subjects" saved={() => {}} />
    </QueryClientProvider>,
  );
  fireEvent.change(ui.getByLabelText("Subject name"), {
    target: { value: "  " },
  });
  expect(ui.getByText("Create subject").hasAttribute("disabled")).toBe(true);
});
test("conflicts offer explicit reload", () => {
  expect(
    render(<Conflict error={new Problem(409)} reload={() => {}} />).getByText(
      "Reload latest",
    ),
  ).toBeTruthy();
});
