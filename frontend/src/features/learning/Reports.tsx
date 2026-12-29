import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useRead } from "../../shared/api/query";
import { Data } from "../../shared/components/Feedback";
import { Collection } from "../../shared/components/Collection";
type Outcomes = {
  again: number;
  hard: number;
  good: number;
  easy: number;
  attempts: number;
  recallFraction: number | null;
};
export type Stats = {
  asOf: string;
  zone: string;
  window: string;
  unseen: number;
  due: number;
  scheduled: number;
  introduced: number;
  uniqueCardsReviewed: number;
  activeDays: number;
  activeSeconds: number | null;
  all: Outcomes;
  firstAttempts: Outcomes;
  practice: Outcomes;
};
type Review = {
  attemptId: string;
  reviewedAt: string;
  rating: string;
  kind: string;
  algorithm: string;
  sessionId: string;
  flashcardId: string;
  baselineDueAt: string;
  effectiveDueAt: string;
  timing?: { quality: string; activeMillis: number | null };
};
export function fraction(value: number | null) {
  return value == null
    ? "No attempts"
    : value.toLocaleString(undefined, {
        style: "percent",
        maximumFractionDigits: 1,
      });
}
export function Reports() {
  const parent = "/decks/" + useParams().deck,
    path = parent + "/learning";
  const stats = useRead<Stats>(path + "/statistics");
  const [filters, set] = useState("");
  return (
    <>
      <Link to={parent}>Back to deck</Link>
      <h1>Study statistics</h1>
      <Data query={stats}>
        {(s) => (
          <section>
            <h2>Observed recall</h2>
            <p>
              {s.window} · {s.zone} · as of {new Date(s.asOf).toLocaleString()}
            </p>
            <p>
              {s.unseen} new · {s.due} due · {s.scheduled} scheduled ·{" "}
              {s.introduced} introduced
            </p>
            <p>
              {s.uniqueCardsReviewed} distinct cards reviewed · {s.activeDays}{" "}
              active days · active time{" "}
              {s.activeSeconds == null ? "unavailable" : s.activeSeconds + " s"}
            </p>
            <div className="grid">
              {Object.entries({
                "All attempts": s.all,
                "First attempts": s.firstAttempts,
                Practice: s.practice,
              }).map(([name, o]) => (
                <div key={name}>
                  <h3>{name}</h3>
                  <p>
                    {fraction(o.recallFraction)} · {o.attempts} attempts
                  </p>
                  <p>
                    Again {o.again} · Hard {o.hard} · Good {o.good} · Easy{" "}
                    {o.easy}
                  </p>
                </div>
              ))}
            </div>
          </section>
        )}
      </Data>
      <section>
        <h2>Review history</h2>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            const params = new URLSearchParams();
            new FormData(e.currentTarget).forEach((value, k) => {
              if (String(value).trim()) params.set(k, String(value).trim());
            });
            set(params.toString());
          }}
        >
          <div className="grid">
            <label>
              Card ID
              <input name="flashcardId" />
            </label>
            <label>
              Session ID
              <input name="sessionId" />
            </label>
          </div>
          <button type="submit">Filter reviews</button>
          <button type="reset" onClick={() => set("")}>
            Clear filters
          </button>
        </form>
        <Collection<Review>
          key={filters}
          path={path + "/reviews" + (filters ? "?" + filters : "")}
          row={(r) => (
            <div>
              <strong>
                {r.kind} · {r.rating} · {r.algorithm}
              </strong>
              <p>
                {new Date(r.reviewedAt).toLocaleString()} ·{" "}
                {r.timing?.activeMillis == null
                  ? "Time unavailable"
                  : r.timing.activeMillis / 1000 + " s"}{" "}
                · {r.timing?.quality ?? "No timing"}
              </p>
              <details>
                <summary>Review details</summary>Card {r.flashcardId}
                <br />
                Session {r.sessionId}
                <br />
                Baseline {r.baselineDueAt}
                <br />
                Effective {r.effectiveDueAt}
              </details>
            </div>
          )}
        />
      </section>
    </>
  );
}
