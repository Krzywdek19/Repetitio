import { Editor } from "@tiptap/react";
import { test, expect } from "vitest";
import { normalize, extensions } from "../src/features/notes/document";
test("round trips headings, marks, lists, breaks and code without extension attributes", () => {
  const editor = new Editor({
    extensions,
    content:
      "<h2>Topic</h2><p><strong>A</strong><br><em>B</em><u>C</u><s>D</s><code>E</code></p><ol><li>Item</li></ol><ul><li>X</li></ul><pre><code>let x</code></pre><blockquote>quote</blockquote><hr>",
  });
  const doc = normalize(editor.getJSON());
  expect(JSON.stringify(doc)).not.toMatch(/language|start/);
  expect(doc.content?.[0].attrs).toEqual({ level: 2 });
  editor.commands.setContent(doc);
  expect(normalize(editor.getJSON())).toEqual(doc);
  editor.destroy();
});
test("rejects foreign content and excessive text", () => {
  expect(() =>
    normalize({ type: "doc", content: [{ type: "image" }] }),
  ).toThrow();
  expect(() =>
    normalize({
      type: "doc",
      content: [
        {
          type: "paragraph",
          content: [{ type: "text", text: "x".repeat(100001) }],
        },
      ],
    }),
  ).toThrow();
});
