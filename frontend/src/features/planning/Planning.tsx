import { Link, useParams } from "react-router-dom";
import { useState } from "react";
import { api, Problem } from "../../shared/api/http";
import { useRead, useWrite, client } from "../../shared/api/query";
import { Data, Failure } from "../../shared/components/Feedback";
import { OpenRun } from "../learning/Study";
import { budget, goalChange, time, type Plan, type Preferences } from "./model";
function Summary({ p }: { p: Preferences }) {
  return (
    <p>
      Revision {p.version} · {p.action} · {p.zone} ·{" "}
      {p.dailySeconds == null ? "No budget" : p.dailySeconds + " s/day"} ·{" "}
      {p.paused ? "Paused" : "Enabled"} ·{" "}
      {p.goal ? (
        <>
          Target {p.goal.target.date} (cutoff {p.goal.target.cutoff}) ·{" "}
          {p.goal.after} {p.goal.next?.date}
        </>
      ) : (
        "Long-term study"
      )}
    </p>
  );
}
function Settings({ p, path }: { p: Preferences; path: string }) {
  const [after, set] = useState(p.goal?.after ?? "CONTINUE");
  const write = useWrite(
    async ({
      endpoint,
      body,
    }: {
      endpoint: string;
      body?: ReturnType<typeof goalChange> | ReturnType<typeof budget>;
    }) => {
      try {
        return await api<Preferences>(path + "/" + endpoint, {
          method: "PUT",
          body,
        });
      } catch (e) {
        if (e instanceof Problem && [404, 409].includes(e.status))
          void client.invalidateQueries();
        throw e;
      }
    },
  );
  return (
    <section>
      <h2>Preferences</h2>
      <Summary p={p} />
      <div className="grid">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            write.mutate({
              endpoint: "settings",
              body: budget(new FormData(e.currentTarget), p.version),
            });
          }}
        >
          <label>
            Daily budget (seconds)
            <input
              name="seconds"
              type="number"
              min={1}
              max={86400}
              defaultValue={p.dailySeconds ?? ""}
            />
          </label>
          <small>Leave blank to remove the soft budget.</small>
          <label>
            IANA time zone
            <input required name="zone" list="zones" defaultValue={p.zone} />
          </label>
          <datalist id="zones">
            {["UTC", ...Intl.supportedValuesOf("timeZone")].map((z) => (
              <option key={z}>{z}</option>
            ))}
          </datalist>
          <label>
            <input type="checkbox" name="paused" defaultChecked={p.paused} />
            Pause recommendations
          </label>
          <button type="submit" disabled={write.isPending}>
            Save preferences
          </button>
        </form>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            const form = new FormData(e.currentTarget);
            write.mutate({
              endpoint: "goal",
              body: goalChange(p, String(form.get("action")), form),
            });
          }}
        >
          <label>
            Goal action
            <select name="action">
              {p.goal ? (
                <>
                  <option>EDIT</option>
                  <option>REPLACE</option>
                </>
              ) : (
                <option>CREATE</option>
              )}
            </select>
          </label>
          <label>
            Target date ({p.zone})
            <input
              type="date"
              required
              name="date"
              defaultValue={p.goal?.target.date}
            />
          </label>
          <label>
            After deadline
            <select
              name="after"
              value={after}
              onChange={(e) => set(e.target.value)}
            >
              <option>CONTINUE</option>
              <option>PAUSE</option>
              <option>NEXT_GOAL</option>
            </select>
          </label>
          {after === "NEXT_GOAL" && (
            <label>
              Next date
              <input
                type="date"
                required
                name="nextDate"
                defaultValue={p.goal?.next?.date}
              />
            </label>
          )}
          <button type="submit" disabled={write.isPending}>
            Save goal
          </button>
          {p.goal && (
            <button
              type="button"
              disabled={write.isPending}
              onClick={() => {
                if (confirm("Cancel the active goal?"))
                  write.mutate({
                    endpoint: "goal",
                    body: goalChange(p, "CANCEL"),
                  });
              }}
            >
              Cancel goal
            </button>
          )}
        </form>
      </div>
      <button
        disabled={write.isPending}
        onClick={() => write.mutate({ endpoint: "settlement" })}
      >
        Settle elapsed deadlines
      </button>
      <Failure error={write.error} />
      {write.isSuccess && <p role="status">Saved</p>}
    </section>
  );
}
function History({ path }: { path: string }) {
  const [cursors, set] = useState<number[]>([]);
  const before = cursors.at(-1);
  const q = useRead<Preferences[]>(
    path + "/revisions?size=10" + (before ? "&before=" + before : ""),
  );
  return (
    <section>
      <h2>Revision history</h2>
      <Data query={q}>
        {(rows) => (
          <>
            {!rows.length && <p>No revisions.</p>}
            {rows.map((p) => (
              <div key={p.version}>
                <small>{new Date(p.effectiveAt).toLocaleString()}</small>
                <Summary p={p} />
              </div>
            ))}
            <button
              disabled={!before}
              onClick={() => set(cursors.slice(0, -1))}
            >
              Newer
            </button>
            <button
              disabled={rows.length !== 10}
              onClick={() => set([...cursors, rows[rows.length - 1].version])}
            >
              Older
            </button>
          </>
        )}
      </Data>
    </section>
  );
}
function Recommendation({ plan, deck }: { plan: Plan; deck: string }) {
  const { facts: f, forecast: h } = plan;
  return (
    <section>
      <h2>Recommended study</h2>
      <p>
        {f.unseen} new · {f.due} due · {f.overdue} overdue · {f.futureDue}{" "}
        future · {f.pendingPractice} pending practice
      </p>
      <p>
        Measured today{" "}
        {f.missingToday && !f.measuredMillisToday
          ? "Unavailable"
          : time(f.measuredMillisToday)}{" "}
        · {f.missingToday} missing measurements
      </p>
      {plan.reasons.map((reason) => (
        <p key={reason}>{reason}</p>
      ))}
      {plan.recommendations.length && !plan.preferences.paused ? (
        <OpenRun deck={deck} options={{ revision: plan.revision }} />
      ) : (
        <p>No recommended session available.</p>
      )}
      {plan.resume.map((r) => (
        <p key={r.cardId + r.sessionId}>
          <Link to={"/decks/" + deck + "/study/" + r.sessionId}>
            Resume practice
          </Link>{" "}
          · eligible {new Date(r.eligibleAt).toLocaleString()}
        </p>
      ))}
      <details>
        <summary>
          Selection · {plan.recommendations.length} cards ·{" "}
          {time(h.selectedMillis)}
        </summary>
        {plan.recommendations.map((t) => (
          <p key={t.cardId}>
            {t.kind} · {t.reason} · {time(t.millis)} · baseline{" "}
            {t.baselineDueAt ?? "unseen"} · effective{" "}
            {t.effectiveDueAt ?? "new"}
          </p>
        ))}
      </details>
      <h2>Estimated pace</h2>
      {Object.entries(plan.estimates).map(([kind, e]) => (
        <p key={kind}>
          {kind} · {time(e.millis)} · {e.source}{" "}
          {e.fallback ? "(fallback)" : ""} · {e.observations} samples
        </p>
      ))}
      <h2>Experimental conditional forecast</h2>
      <p>
        {h.status} · {h.days} days · through {plan.horizon}
      </p>
      <p>
        Workload {time(h.workloadMillis)} · capacity {time(h.capacityMillis)} ·
        shortfall {time(h.shortfallMillis)} · unmet today {h.unmetToday} ·
        accelerated {h.accelerated}
      </p>
      {h.assumptions.map((a) => (
        <p key={a}>{a}</p>
      ))}
    </section>
  );
}
export function Planning() {
  const deck = useParams().deck ?? "",
    parent = "/decks/" + deck,
    path = parent + "/planning";
  const q = useRead<Preferences>(path + "/settings"),
    plan = useRead<Plan>(path + "/plan");
  return (
    <>
      <nav className="row">
        <Link to={parent}>Back to deck</Link>
        <Link to={parent + "/study"}>Manual study</Link>
        <button onClick={() => client.invalidateQueries()}>Refresh plan</button>
      </nav>
      <h1>Adaptive planning</h1>
      <Data query={q}>
        {(p) => <Settings key={p.version} p={p} path={path} />}
      </Data>
      <Data query={plan}>{(p) => <Recommendation plan={p} deck={deck} />}</Data>
      <History key={path} path={path} />
    </>
  );
}
