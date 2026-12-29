import { Link, useParams } from "react-router-dom";
import { api } from "../../shared/api/http";
import { useRead, useWrite } from "../../shared/api/query";
import { Data } from "../../shared/components/Feedback";
import { Conflict } from "../../shared/components/Collection";
type Parameter = {
  name: string;
  type: string;
  unit: string;
  minimum: number;
  maximum: number;
  precision: number;
  defaultValue: number;
};
type Descriptor = {
  algorithm: string;
  implementationVersion: string;
  name: string;
  summary: string;
  advantage: string;
  limitation: string;
  recommendedUse: string;
  parameters: Parameter[];
};
export type Rating = "AGAIN" | "HARD" | "GOOD" | "EASY";
export type Catalogue = {
  algorithms: Descriptor[];
  ratings: {
    rating: Rating;
    meaning: string;
    sm2Quality: number;
    fsrsGrade: number;
    recalled: boolean;
  }[];
};
export type Settings = {
  algorithm: string;
  implementationVersion: string;
  parameters: Record<string, number>;
  version: number;
  available: Descriptor[];
  disabledReasons: Record<string, string>;
};
export function selection(
  option: Pick<
    Descriptor,
    "parameters" | "algorithm" | "implementationVersion"
  >,
  form: FormData,
  version: number,
) {
  const parameters = Object.fromEntries(
    option.parameters.map((p) => [p.name, Number(form.get(p.name))]),
  );
  return {
    algorithm: option.algorithm,
    implementationVersion: option.implementationVersion,
    parameters,
    version,
  };
}
export function Algorithms() {
  const parent = "/decks/" + useParams().deck,
    path = parent + "/learning/settings";
  const catalogue = useRead<Catalogue>("/learning/algorithms"),
    settings = useRead<Settings>(path);
  const update = useWrite((body: ReturnType<typeof selection>) =>
    api<Settings>(path, { method: "PUT", body }),
  );
  return (
    <>
      <Link to={parent}>Back to deck</Link>
      <h1>Review algorithm</h1>
      <Data query={settings}>
        {(s) => (
          <Data query={catalogue}>
            {(c) => (
              <>
                <p>
                  Current method: {s.algorithm} · {s.implementationVersion}.
                  Switching preserves review history and assigned dates. Future
                  ratings use the selected method. Open sessions may become
                  stale. A higher FSRS retention target generally shortens
                  intervals and increases workload. It is not your observed
                  recall.
                </p>
                <div className="grid">
                  {c.algorithms.map((a) => {
                    const enabled = s.available.some(
                      (d) =>
                        d.algorithm === a.algorithm &&
                        d.implementationVersion === a.implementationVersion,
                    );
                    return (
                      <section key={a.algorithm + ":" + s.version}>
                        <h2>{a.name}</h2>
                        <p>{a.summary}</p>
                        <p>
                          <strong>Strength:</strong> {a.advantage}
                        </p>
                        <p>
                          <strong>Limit:</strong> {a.limitation}
                        </p>
                        <p>
                          <strong>Best for:</strong> {a.recommendedUse}
                        </p>
                        <small>
                          {a.implementationVersion} ·{" "}
                          {enabled
                            ? "Available"
                            : (s.disabledReasons[a.algorithm] ?? "Unavailable")}
                        </small>
                        <form
                          onSubmit={(e) => {
                            e.preventDefault();
                            update.mutate(
                              selection(
                                a,
                                new FormData(e.currentTarget),
                                s.version,
                              ),
                            );
                          }}
                        >
                          {a.parameters.map((p) => (
                            <label key={p.name}>
                              {p.name} ({p.unit}, {p.minimum}–{p.maximum},
                              default {p.defaultValue})
                              <input
                                type="number"
                                required
                                name={p.name}
                                min={p.minimum}
                                max={p.maximum}
                                step={1 / 10 ** p.precision}
                                defaultValue={
                                  s.algorithm === a.algorithm
                                    ? (s.parameters[p.name] ?? p.defaultValue)
                                    : p.defaultValue
                                }
                              />
                            </label>
                          ))}
                          <button
                            type="submit"
                            disabled={!enabled || update.isPending}
                          >
                            Apply {a.algorithm}
                          </button>
                        </form>
                      </section>
                    );
                  })}
                </div>
                <Conflict
                  error={update.error}
                  reload={() => settings.refetch()}
                />
                {update.isSuccess && <p role="status">Settings saved</p>}
                <section>
                  <h2>Rating guide</h2>
                  {c.ratings.map((r) => (
                    <p key={r.rating}>
                      {r.rating} · {r.meaning} · SM-2 {r.sm2Quality}, FSRS{" "}
                      {r.fsrsGrade} · {r.recalled ? "recalled" : "missed"}
                    </p>
                  ))}
                  <h2>Worked example</h2>
                  <p>
                    Rate a new card GOOD, then GOOD again two days later. SM-2
                    (sm2-1) assigns 1 then 6 days. FSRS (fsrs6-1) at 0.90
                    retention assigns 2 then 11 days. Each interval starts at
                    the actual review. These examples illustrate scheduling, not
                    a forecast of your performance.
                  </p>
                </section>
              </>
            )}
          </Data>
        )}
      </Data>
    </>
  );
}
