type Target = { id: string; date: string; cutoff: string };
export type Preferences = {
  version: number;
  action: string;
  effectiveAt: string;
  zone: string;
  dailySeconds: number | null;
  paused: boolean;
  goal?: { target: Target; after: string; next?: Target };
};
export type Plan = {
  asOf: string;
  horizon: string;
  preferences: Preferences;
  revision: string;
  facts: {
    unseen: number;
    due: number;
    overdue: number;
    futureDue: number;
    pendingPractice: number;
    measuredMillisToday: number;
    missingToday: number;
  };
  estimates: Record<
    string,
    { millis: number; source: string; observations: number; fallback: boolean }
  >;
  forecast: {
    status: string;
    days: number;
    capacityMillis: number | null;
    workloadMillis: number;
    shortfallMillis: number | null;
    unmetToday: number;
    accelerated: number;
    selectedMillis: number;
    assumptions: string[];
  };
  recommendations: {
    cardId: string;
    kind: string;
    reason: string;
    millis: number;
    baselineDueAt?: string;
    effectiveDueAt?: string;
  }[];
  resume: { sessionId: string; cardId: string; eligibleAt: string }[];
  reasons: string[];
};
export function time(ms?: number | null) {
  return ms == null ? "Unavailable" : (ms / 1000).toLocaleString() + " s";
}
export function goalChange(p: Preferences, action: string, form?: FormData) {
  const after = form?.get("after");
  return {
    version: p.version,
    action,
    goalId: p.goal?.target.id,
    ...(action === "CANCEL"
      ? {}
      : {
          date: form?.get("date"),
          after,
          ...(after === "NEXT_GOAL" ? { nextDate: form?.get("nextDate") } : {}),
        }),
  };
}
export function budget(form: FormData, version: number) {
  const seconds = form.get("seconds");
  return {
    version,
    dailySeconds: seconds ? Number(seconds) : null,
    zone: form.get("zone"),
    paused: form.has("paused"),
  };
}
