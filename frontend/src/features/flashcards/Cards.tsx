import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api } from "../../shared/api/http";
import {
  Collection,
  Conflict,
  Remove,
} from "../../shared/components/Collection";
import { Data } from "../../shared/components/Feedback";
import { useRead, useWrite } from "../../shared/api/query";
import type { Note } from "../notes/Notes";
export type Card = {
  id: string;
  subjectId: string;
  deckId: string;
  question: string;
  answer: string;
  version: number;
  sourceNoteIds: string[];
};
export function toggle(ids: string[], id: string) {
  return ids.includes(id) ? ids.filter((i) => i !== id) : [...ids, id];
}
function Form({
  deck,
  subject,
  card,
}: {
  deck: string;
  subject: string;
  card?: Card;
}) {
  const [question, setQuestion] = useState(card?.question ?? "");
  const [answer, setAnswer] = useState(card?.answer ?? "");
  const [ids, set] = useState(card?.sourceNoteIds ?? []);
  const nav = useNavigate(),
    back = "/decks/" + deck;
  const save = useWrite(
    () =>
      api<Card>(card ? "/flashcards/" + card.id : back + "/flashcards", {
        method: card ? "PUT" : "POST",
        body: { question, answer, sourceNoteIds: ids, version: card?.version },
      }),
    () => nav(back),
  );
  return (
    <>
      <Link to={back}>Back to deck</Link>
      <h1>{card ? "Edit card" : "New card"}</h1>
      <section>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            save.mutate();
          }}
        >
          <label>
            Question
            <textarea
              required
              maxLength={4000}
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
            />
          </label>
          <label>
            Answer
            <textarea
              required
              maxLength={8000}
              value={answer}
              onChange={(e) => setAnswer(e.target.value)}
            />
          </label>
          <h2>Source notes ({ids.length}/50)</h2>
          <Collection<Note>
            path={"/subjects/" + subject + "/notes"}
            row={(n) => (
              <>
                <input
                  type="checkbox"
                  aria-label={"Use " + n.title}
                  checked={ids.includes(n.id)}
                  disabled={ids.length >= 50 && !ids.includes(n.id)}
                  onChange={() => set(toggle(ids, n.id))}
                />
                <Link to={"/notes/" + n.id}>{n.title}</Link>
              </>
            )}
          />
          <Conflict error={save.error} reload={() => location.reload()} />
          <button
            type="submit"
            disabled={!question.trim() || !answer.trim() || save.isPending}
          >
            Save card
          </button>
        </form>
        {card && (
          <Remove
            path={"/flashcards/" + card.id}
            label="card"
            warning="Delete the card and schedule? Review history remains."
            done={() => nav(back)}
          />
        )}
      </section>
    </>
  );
}
export function CardPage() {
  const { deck, card } = useParams();
  const d = useRead<{ subjectId: string }>("/decks/" + deck, !!deck);
  const c = useRead<Card>("/flashcards/" + card, !!card);
  return deck ? (
    <Data query={d}>
      {(v) => <Form key={deck} deck={deck} subject={v.subjectId} />}
    </Data>
  ) : (
    <Data query={c}>
      {(v) => (
        <Form
          key={v.id + ":" + v.version}
          deck={v.deckId}
          subject={v.subjectId}
          card={v}
        />
      )}
    </Data>
  );
}
