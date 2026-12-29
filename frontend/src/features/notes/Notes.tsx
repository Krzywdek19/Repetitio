import { useEffect, useRef, useState } from "react";
import { Link, useBlocker, useNavigate, useParams } from "react-router-dom";
import {
  EditorContent,
  useEditor,
  type JSONContent,
  type Editor,
} from "@tiptap/react";
import { extensions, normalize } from "./document";
import { api } from "../../shared/api/http";
import { useRead, useWrite } from "../../shared/api/query";
import { Data } from "../../shared/components/Feedback";
import {
  Collection,
  Conflict,
  Remove,
} from "../../shared/components/Collection";
import type { Subject } from "../subjects/Subjects";
export type Note = {
  id: string;
  title: string;
  content: JSONContent;
  subjectId: string;
  version: number;
};
export function Notes() {
  const { subject } = useParams();
  const [search, set] = useState("");
  const path = subject
    ? "/subjects/" + subject + "/notes"
    : "/notes?query=" + encodeURIComponent(search);
  return (
    <>
      <h1>Notes</h1>
      {subject ? (
        <div className="row">
          <Link to={"/subjects/" + subject}>Subject</Link>
          <Link className="button" to="new">
            New note
          </Link>
        </div>
      ) : (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            set(String(new FormData(e.currentTarget).get("query")).trim());
          }}
        >
          <label>
            Search all subjects
            <input name="query" maxLength={200} required />
          </label>
          <button type="submit">Search</button>
        </form>
      )}
      {subject || search ? (
        <section>
          <Collection<Note>
            key={path}
            path={path}
            row={(n) => <Link to={"/notes/" + n.id}>{n.title}</Link>}
          />
        </section>
      ) : (
        <p>
          Search by title or content, or{" "}
          <Link to="/subjects">choose a subject</Link> to create notes.
        </p>
      )}
    </>
  );
}
function Toolbar({ editor }: { editor: Editor }) {
  const chain = () => editor.chain().focus();
  const actions: Record<string, () => boolean> = {
    Paragraph: () => chain().setParagraph().run(),
    Bold: () => chain().toggleBold().run(),
    Italic: () => chain().toggleItalic().run(),
    Underline: () => chain().toggleUnderline().run(),
    Strike: () => chain().toggleStrike().run(),
    Code: () => chain().toggleCode().run(),
    Bullets: () => chain().toggleBulletList().run(),
    Numbered: () => chain().toggleOrderedList().run(),
    Quote: () => chain().toggleBlockquote().run(),
    "Code block": () => chain().toggleCodeBlock().run(),
    Rule: () => chain().setHorizontalRule().run(),
    Break: () => chain().setHardBreak().run(),
    Undo: () => chain().undo().run(),
    Redo: () => chain().redo().run(),
  };
  const levels: (1 | 2 | 3 | 4 | 5 | 6)[] = [1, 2, 3, 4, 5, 6];
  return (
    <div
      className="editor__tools"
      onMouseDown={(event) => event.preventDefault()}
    >
      {levels.map((level) => (
        <button
          type="button"
          key={level}
          onClick={() => chain().toggleHeading({ level }).run()}
        >
          H{level}
        </button>
      ))}
      {Object.entries(actions).map(([name, action]) => (
        <button key={name} type="button" onClick={action}>
          {name}
        </button>
      ))}
    </div>
  );
}
function Edit({ initial, subject }: { initial?: Note; subject: string }) {
  const [title, setTitle] = useState(initial?.title ?? "");
  const [destination, setDestination] = useState(subject);
  const [dirty, setDirty] = useState(false);
  const [version, setVersion] = useState(initial?.version);
  const bypass = useRef(false);
  const nav = useNavigate();
  const editor = useEditor({
    extensions,
    content: initial?.content,
    onUpdate: () => setDirty(true),
    editorProps: { attributes: { "aria-label": "Document", role: "textbox" } },
  });
  const blocker = useBlocker(() => dirty && !bypass.current);
  useEffect(() => {
    if (blocker.state === "blocked") {
      if (confirm("Discard unsaved changes?")) blocker.proceed();
      else blocker.reset();
    }
  }, [blocker]);
  useEffect(() => {
    if (!dirty) return;
    function warn(e: BeforeUnloadEvent) {
      e.preventDefault();
      e.returnValue = true;
    }
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [dirty]);
  function leave(path: string) {
    bypass.current = true;
    nav(path);
  }
  const save = useWrite(
    async () => {
      if (!editor) throw Error("Editor unavailable");
      const body = {
        title,
        content: normalize(editor.getJSON()),
        ...(initial ? { subjectId: destination, version } : {}),
      };
      if (new TextEncoder().encode(JSON.stringify(body)).length > 262144)
        throw Error("Note exceeds 256 KiB.");
      return api<Note>(
        initial ? "/notes/" + initial.id : "/subjects/" + subject + "/notes",
        { method: initial ? "PUT" : "POST", body },
      );
    },
    (n) => {
      setDirty(false);
      setVersion(n.version);
      if (!initial) leave("/notes/" + n.id);
    },
  );
  useEffect(() => {
    editor?.setEditable(!save.isPending, false);
  }, [editor, save.isPending]);
  return (
    <>
      <Link to={"/subjects/" + subject + "/notes"}>Subject notes</Link>
      <h1>{initial ? "Edit note" : "New note"}</h1>
      <section>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            save.mutate();
          }}
          onChange={() => setDirty(true)}
        >
          <label>
            Title
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
              maxLength={200}
              disabled={save.isPending}
            />
          </label>
          {editor && (
            <fieldset disabled={save.isPending} className="editor">
              <Toolbar editor={editor} />
              <EditorContent editor={editor} />
            </fieldset>
          )}
          {initial && (
            <details>
              <summary>Move to another subject</summary>
              <p>Moving detaches existing card links.</p>
              <Collection<Subject>
                path="/subjects"
                row={(s) => (
                  <label>
                    <input
                      disabled={save.isPending}
                      name="destination"
                      type="radio"
                      checked={destination === s.id}
                      onChange={() => setDestination(s.id)}
                    />
                    {s.name}
                  </label>
                )}
              />
            </details>
          )}
          <p role="status">
            {dirty ? "Unsaved changes" : save.isSuccess ? "Saved" : ""}
          </p>
          <Conflict
            error={save.error}
            reload={() => {
              bypass.current = true;
              setDirty(false);
              location.reload();
            }}
          />
          <button type="submit" disabled={!title.trim() || save.isPending}>
            Save note
          </button>
        </form>
        {initial && (
          <Remove
            path={"/notes/" + initial.id}
            label="note"
            warning="Delete this note and its source links? Cards remain."
            done={() => leave("/subjects/" + subject + "/notes")}
          />
        )}
      </section>
    </>
  );
}
export function NotePage() {
  const { subject, note } = useParams();
  const q = useRead<Note>("/notes/" + note, !!note);
  return subject ? (
    <Edit key={subject} subject={subject} />
  ) : (
    <Data query={q}>
      {(n) => <Edit key={n.id} initial={n} subject={n.subjectId} />}
    </Data>
  );
}
