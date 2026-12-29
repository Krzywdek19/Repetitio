import { useState } from "react";
import { Link } from "react-router-dom";
import { Data, Pager } from "../shared/components/Feedback";
import { useRead, paged, type Page } from "../shared/api/query";
import type { Subject } from "../features/subjects/Subjects";
import type { Deck } from "../features/decks/Decks";
import { fraction, type Stats } from "../features/learning/Reports";
import type { Plan } from "../features/planning/model";
function Summary({ deck }: { deck: Deck }) {
  const path = "/decks/" + deck.id;
  const stats = useRead<Stats>(path + "/learning/statistics");
  const plan = useRead<Plan>(path + "/planning/plan");
  return (
    <>
      <section>
        <h2>
          <Link to={path}>{deck.name}</Link>
        </h2>
        <Data query={stats}>
          {(s) => (
            <>
              <div className="grid">
                {Object.entries({
                  "New cards": s.unseen,
                  "Due now": s.due,
                  "First-attempt recall": fraction(
                    s.firstAttempts.recallFraction,
                  ),
                }).map(([label, v]) => (
                  <div className="panel" key={label}>
                    {label}
                    <h2>{v}</h2>
                  </div>
                ))}
              </div>
              <div className="row">
                <Link className="button" to={path + "/study"}>
                  Study
                </Link>
                <Link to={path + "/statistics"}>Activity and history</Link>
                <Link to={path + "/cards/new"}>New card</Link>
              </div>
            </>
          )}
        </Data>
      </section>
      <section>
        <h2>Today’s recommendation</h2>
        <Data query={plan}>
          {(p) => (
            <p>
              {p.preferences.paused
                ? "Planning paused"
                : p.recommendations.length + " cards recommended"}{" "}
              · {p.resume.length} pending practice references
            </p>
          )}
        </Data>
        <Link to={path + "/planning"}>View plan and budget</Link>
      </section>
    </>
  );
}
function ChooseDeck({ subject }: { subject: Subject }) {
  const [page, go] = useState(0),
    [choice, set] = useState("");
  const path = "/subjects/" + subject.id;
  const decks = useRead<Page<Deck>>(paged(path + "/decks", page));
  return (
    <>
      <div className="row">
        <Link to={path}>Open subject</Link>
        <Link to={path + "/notes"}>Subject notes</Link>
        <Link to={path + "/decks"}>Manage decks</Link>
      </div>
      <Data query={decks}>
        {(data) => {
          const current =
            data.items.find((d) => d.id === choice) ?? data.items[0];
          return (
            <>
              <div className="row">
                <label>
                  Deck
                  <select
                    value={current?.id ?? ""}
                    onChange={(e) => set(e.target.value)}
                  >
                    {data.items.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name}
                      </option>
                    ))}
                  </select>
                </label>
                {data.totalElements > data.size && (
                  <Pager data={data} go={go} />
                )}
              </div>
              {current ? <Summary deck={current} /> : <p>No decks.</p>}
            </>
          );
        }}
      </Data>
    </>
  );
}
export function Dashboard() {
  const [page, go] = useState(0),
    [choice, set] = useState("");
  const subjects = useRead<Page<Subject>>(paged("/subjects", page));
  return (
    <>
      <h1>Dashboard</h1>
      <Data query={subjects}>
        {(data) => {
          const current =
            data.items.find((s) => s.id === choice) ?? data.items[0];
          return current ? (
            <>
              <div className="row">
                <label>
                  Subject
                  <select
                    value={current.id}
                    onChange={(e) => set(e.target.value)}
                  >
                    {data.items.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.name}
                      </option>
                    ))}
                  </select>
                </label>
                {data.totalElements > data.size && (
                  <Pager data={data} go={go} />
                )}
              </div>
              <ChooseDeck key={current.id} subject={current} />
            </>
          ) : (
            <section>
              <h2>Start your library</h2>
              <p>Create a subject to organize notes and study decks.</p>
              <Link className="button" to="/subjects">
                Create a subject
              </Link>
            </section>
          );
        }}
      </Data>
    </>
  );
}
