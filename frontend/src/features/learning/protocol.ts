import type { Rating } from "./Algorithms";
export type Offer = {
  sessionId: string;
  itemId: string;
  attemptId: string;
  kind: string;
  question: string;
  answer: string;
};
export type View = {
  status:
    | "ACTIVE"
    | "FINISHED"
    | "WAITING"
    | "COMPLETED"
    | "EXHAUSTED"
    | "EXPIRED"
    | "SUPERSEDED"
    | "STALE";
  total: number;
  accepted: number;
  offer?: Offer;
  nextEligibleAt?: string;
};
export function grade(
  path: string,
  o: Offer,
  rating: Rating,
  activeMillis?: number,
) {
  return {
    url: path + "/items/" + o.itemId + "/attempts/" + o.attemptId,
    key: crypto.randomUUID(),
    body: { rating, ...(activeMillis ? { activeMillis } : {}) },
  };
}
export function clock(start: number) {
  let last = start,
    action = start,
    total = 0;
  return (now: number, visible: boolean, interaction = false) => {
    const delta = now - last;
    if (visible && delta > 0 && delta <= 1500 && now - action <= 30000)
      total += delta;
    if (interaction) action = now;
    last = now;
    return total >= 250 && total <= 300000 ? Math.floor(total) : undefined;
  };
}
export function resumable(view: View) {
  return view.status === "ACTIVE" || view.status === "WAITING";
}
