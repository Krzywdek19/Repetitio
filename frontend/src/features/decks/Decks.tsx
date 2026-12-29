import { Link, useNavigate, useParams } from "react-router-dom";
import {
  Collection,
  NameForm,
  Remove,
} from "../../shared/components/Collection";
import { Data } from "../../shared/components/Feedback";
import { useRead } from "../../shared/api/query";
import type { Card } from "../flashcards/Cards";
export type Deck = {
  id: string;
  name: string;
  version: number;
  subjectId: string;
  defaultDeck: boolean;
};
export function Decks() {
  const parent = "/subjects/" + useParams().subject;
  const path = parent + "/decks",
    nav = useNavigate();
  return (
    <>
      <Link to={parent}>Subject</Link>
      <h1>Decks</h1>
      <div className="grid">
        <section>
          <Collection<Deck>
            path={path}
            row={(d) => (
              <>
                <Link to={"/decks/" + d.id}>{d.name}</Link>
                {d.defaultDeck && <small>Default</small>}
              </>
            )}
          />
        </section>
        <section>
          <NameForm<Deck>
            kind="Deck"
            path={path}
            saved={(d) => nav("/decks/" + d.id)}
          />
        </section>
      </div>
    </>
  );
}
export function DeckPage() {
  const path = "/decks/" + useParams().deck,
    nav = useNavigate();
  const q = useRead<Deck>(path);
  return (
    <Data query={q}>
      {(d) => (
        <>
          <Link to={"/subjects/" + d.subjectId + "/decks"}>All decks</Link>
          <h1>{d.name}</h1>
          <nav className="row">
            <Link className="button" to="cards/new">
              New card
            </Link>
            <Link to="algorithm">Algorithm</Link>
            <Link to="study">Study</Link>
            <Link to="planning">Planning</Link>
            <Link to="statistics">Statistics</Link>
          </nav>
          <section>
            <h2>Flashcards</h2>
            <Collection<Card>
              path={path + "/flashcards"}
              row={(c) => (
                <Link className="text" to={"/cards/" + c.id}>
                  {c.question}
                </Link>
              )}
            />
          </section>
          <section>
            <h2>Manage deck</h2>
            <NameForm
              key={d.id + ":" + d.version}
              item={d}
              kind="Deck"
              path={path}
              saved={() => q.refetch()}
            />
            {d.defaultDeck ? (
              <p>The default deck cannot be deleted.</p>
            ) : (
              <>
                <p>
                  Only empty decks without review or planning history can be
                  deleted.
                </p>
                <Remove
                  label="deck"
                  warning="Delete this empty deck and discard unfinished sessions?"
                  path={path}
                  done={() => nav("/subjects/" + d.subjectId + "/decks")}
                />
              </>
            )}
          </section>
        </>
      )}
    </Data>
  );
}
