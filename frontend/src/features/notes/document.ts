import type { JSONContent } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
export const extensions = [
  StarterKit.configure({ link: false, trailingNode: false }),
];
const blocks = [
  "paragraph",
  "heading",
  "bulletList",
  "orderedList",
  "blockquote",
  "codeBlock",
  "horizontalRule",
];
const children: Record<string, string[]> = {
  root: ["doc"],
  doc: blocks,
  blockquote: blocks,
  listItem: blocks,
  bulletList: ["listItem"],
  orderedList: ["listItem"],
  heading: ["text", "hardBreak"],
  paragraph: ["text", "hardBreak"],
  codeBlock: ["text"],
};
export function normalize(doc: JSONContent) {
  let count = 0,
    length = 0;
  function visit(
    node: JSONContent,
    parent: string,
    depth: number,
  ): JSONContent {
    const type = node.type;
    if (!type || !children[parent]?.includes(type))
      throw Error("Unsupported note structure");
    if (++count > 2000 || depth > 20)
      throw Error("Limit notes to 2,000 nodes and 20 levels.");
    const result: JSONContent = { type };
    if (type === "heading") {
      const level = node.attrs?.level;
      if (!Number.isInteger(level) || level < 1 || level > 6)
        throw Error("Invalid heading");
      result.attrs = { level };
    }
    if (type === "text") {
      if (!node.text || (length += node.text.length) > 100000)
        throw Error("Check note text (100,000 character limit).");
      result.text = node.text;
      if (node.marks?.length)
        result.marks = node.marks.map(({ type }) => {
          if (!["bold", "italic", "underline", "strike", "code"].includes(type))
            throw Error("Unsupported formatting");
          return { type };
        });
    }
    if (node.content?.length)
      result.content = node.content.map((child) =>
        visit(child, type, depth + 1),
      );
    return result;
  }
  return visit(doc, "root", 0);
}
