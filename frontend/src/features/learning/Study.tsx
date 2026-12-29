import { useEffect, useRef, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { useAccount } from "../auth/session";
import { api, Problem } from "../../shared/api/http";
import { Data, Failure } from "../../shared/components/Feedback";
import { client, useRead, useWrite } from "../../shared/api/query";
import type { Settings, Rating } from "./Algorithms";
import { type View, type Offer, clock, grade, resumable } from "./protocol";
type Candidate = { flashcardId: string; kind: string; dueAt?: string };
function useReference(deck: string) {
  return "repetitio.run." + useAccount()?.id + "." + deck;
}
export function OpenRun({
  deck,
  options,
}: {
  deck: string;
  options: { revision: string } | { limit: number; settingsVersion: number };
}) {
  const parent = "/decks/" + deck,
    nav = useNavigate(),
    key = useReference(deck);
  const planned = "revision" in options;
  const [retry, set] = useState<{ id: string; body: typeof options }>();
  const opening = useMutation({
    mutationFn: ({ id, body }: { id: string; body: typeof options }) =>
      api<{ sessionId: string }>(
        parent + (planned ? "/planning" : "/learning") + "/sessions/" + id,
        { method: "PUT", body },
      ),
    onSuccess: (data) => {
      localStorage.setItem(key, data.sessionId);
      nav(parent + "/study/" + data.sessionId);
    },
    onError: (e) => {
      if (e instanceof Problem && [400, 404, 409].includes(e.status)) {
        set(undefined);
        void client.invalidateQueries();
      }
    },
  });
  return (
    <>
      <button
        disabled={opening.isPending}
        className="button"
        onClick={() => {
          const payload = retry ?? { id: crypto.randomUUID(), body: options };
          set(payload);
          opening.mutate(payload);
        }}
      >
        {opening.isError && retry
          ? "Retry original opening"
          : planned
            ? "Start recommended session"
            : "Start manual session"}
      </button>
      <Failure error={opening.error} />
    </>
  );
}
export function Study() {
  const deck = useParams().deck ?? "",
    parent = "/decks/" + deck,
    path = parent + "/learning";
  const [limit, set] = useState("20");
  const valid = Number.isInteger(+limit) && +limit >= 1 && +limit <= 50;
  const queue = useRead<Candidate[]>(
    path + "/queue?limit=" + Number(limit),
    valid,
  );
  const settings = useRead<Settings>(path + "/settings");
  const last = localStorage.getItem(useReference(deck));
  return (
    <>
      <Link to={parent}>Back to deck</Link>
      <h1>Manual study</h1>
      {last && (
        <p>
          <Link to={last}>Check last session</Link>
        </p>
      )}
      <section>
        <label>
          Card limit
          <input
            type="number"
            min={1}
            max={50}
            value={limit}
            onChange={(e) => set(e.target.value)}
          />
        </label>
        {valid ? (
          <Data query={settings}>
            {(s) => (
              <Data query={queue}>
                {(cards) => (
                  <>
                    <h2>Queue preview</h2>
                    {cards.length ? (
                      <>
                        <ol>
                          {cards.map((c) => (
                            <li key={c.flashcardId}>
                              {c.kind} ·{" "}
                              {c.dueAt
                                ? new Date(c.dueAt).toLocaleString()
                                : "Unseen"}
                            </li>
                          ))}
                        </ol>
                        <OpenRun
                          deck={deck}
                          options={{
                            limit: +limit,
                            settingsVersion: s.version,
                          }}
                        />
                      </>
                    ) : (
                      <p>No cards are ready.</p>
                    )}
                  </>
                )}
              </Data>
            )}
          </Data>
        ) : (
          <p>Choose 1–50 cards.</p>
        )}
      </section>
    </>
  );
}
function useTiming(url: string) {
  const elapsed = useRef<() => number | undefined>(() => undefined);
  const [state, set] = useState("Timing optional");
  useEffect(() => {
    let active = true,
      stop = () => {};
    void api<void>(url, { method: "PUT" })
      .then(() => {
        if (!active) return;
        const sample = clock(performance.now());
        const tick = () =>
          sample(performance.now(), !document.hidden && document.hasFocus());
        const interact = () =>
          sample(
            performance.now(),
            !document.hidden && document.hasFocus(),
            true,
          );
        const pause = () => sample(performance.now(), false);
        elapsed.current = tick;
        const timer = setInterval(tick, 500);
        const events = ["keydown", "pointerdown", "pointermove", "scroll"];
        events.forEach((e) => window.addEventListener(e, interact));
        document.addEventListener("visibilitychange", pause);
        window.addEventListener("blur", pause);
        window.addEventListener("focus", pause);
        set("Measuring foreground activity");
        stop = () => {
          clearInterval(timer);
          events.forEach((e) => window.removeEventListener(e, interact));
          document.removeEventListener("visibilitychange", pause);
          window.removeEventListener("blur", pause);
          window.removeEventListener("focus", pause);
        };
      })
      .catch(() => {
        if (active) set("Timing unavailable. You can still grade.");
      });
    return () => {
      active = false;
      stop();
    };
  }, [url]);
  return { elapsed, state };
}
function Attempt({ offer, path }: { offer: Offer; path: string }) {
  const [includeTime, setIncludeTime] = useState(true);
  const [shown, reveal] = useState(false);
  const { elapsed, state } = useTiming(
    path + "/attempts/" + offer.attemptId + "/start",
  );
  const [pending, set] = useState<ReturnType<typeof grade>>();
  const busy = useRef(false);
  const submit = useMutation({
    mutationFn: (g: ReturnType<typeof grade>) =>
      api(g.url, {
        method: "PUT",
        headers: { "Idempotency-Key": g.key },
        body: g.body,
      }),
    onSuccess: () => client.invalidateQueries(),
    onError: (e) => {
      busy.current = false;
      if (e instanceof Problem && [404, 409].includes(e.status))
        void client.invalidateQueries();
    },
  });
  function send(g: ReturnType<typeof grade>) {
    if (busy.current) return;
    busy.current = true;
    set(g);
    submit.mutate(g);
  }
  const ratings: Rating[] = ["AGAIN", "HARD", "GOOD", "EASY"];
  return (
    <section>
      <small>
        {offer.kind} · {state}
      </small>
      <label className="row">
        <input
          type="checkbox"
          checked={includeTime}
          disabled={!!pending}
          onChange={(event) => setIncludeTime(event.target.checked)}
        />
        Include valid active time with this grade
      </label>
      <h2 className="text">{offer.question}</h2>
      {!shown ? (
        <button onClick={() => reveal(true)}>Reveal answer</button>
      ) : (
        <>
          <p className="text">{offer.answer}</p>
          <div className="row">
            {pending ? (
              <button disabled={!submit.isError} onClick={() => send(pending)}>
                {submit.isError ? "Retry grade" : "Submitting…"}
              </button>
            ) : (
              ratings.map((r) => (
                <button
                  key={r}
                  onClick={() =>
                    send(
                      grade(
                        path,
                        offer,
                        r,
                        includeTime ? elapsed.current() : undefined,
                      ),
                    )
                  }
                >
                  {r}
                </button>
              ))
            )}
          </div>
          <Failure error={submit.error} />
        </>
      )}
    </section>
  );
}
function Status({ view, path }: { view: View; path: string }) {
  const finish = useWrite(() =>
    api<void>(path + "/completion", { method: "PUT" }),
  );
  const wake = view.nextEligibleAt;
  useEffect(() => {
    if (view.status !== "WAITING" || !wake) return;
    const timer = setTimeout(
      () => void client.invalidateQueries({ queryKey: [path] }),
      Math.max(500, Date.parse(wake) - Date.now() + 100),
    );
    return () => clearTimeout(timer);
  }, [view, path, wake]);
  return (
    <>
      <p role="status">
        {view.status} · {view.accepted} / {view.total} presentations
      </p>
      {view.status === "ACTIVE" && view.offer && (
        <Attempt key={view.offer.attemptId} path={path} offer={view.offer} />
      )}
      {view.status === "WAITING" && wake && (
        <p>Next presentation at {new Date(wake).toLocaleString()}</p>
      )}
      {resumable(view) ? (
        <div className="row">
          <button
            onClick={() => client.invalidateQueries({ queryKey: [path] })}
          >
            Check session
          </button>
          <button
            disabled={finish.isPending}
            onClick={() => {
              if (confirm("End this session early?")) finish.mutate();
            }}
          >
            Finish early
          </button>
          <Failure error={finish.error} />
        </div>
      ) : (
        <p>This session has ended. Open a new session to continue.</p>
      )}
    </>
  );
}
export function Run() {
  const { deck, session } = useParams(),
    parent = "/decks/" + deck,
    path = parent + "/learning/sessions/" + session;
  const q = useRead<View>(path);
  return (
    <>
      <nav className="row">
        <Link to={parent}>Back to deck</Link>
        <Link to={parent + "/study"}>Manual study</Link>
      </nav>
      <h1>Study session</h1>
      <Data query={q}>{(v) => <Status view={v} path={path} />}</Data>
    </>
  );
}
