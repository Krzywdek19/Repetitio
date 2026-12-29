const base = import.meta.env.VITE_API_ORIGIN || "http://localhost:8080";
const messages: Record<number, string> = {
  400: "Check the submitted fields.",
  401: "Sign in again or check your credentials.",
  403: "Access denied. Check your session.",
  404: "This resource is unavailable.",
  409: "Conflict. Reload the latest version before trying again.",
  429: "Rate limit reached.",
  503: "Service temporarily unavailable.",
};
export class Problem extends Error {
  constructor(
    readonly status: number,
    detail?: string,
    readonly retryAt = 0,
  ) {
    super(
      [
        messages[status] ?? "Request failed.",
        detail,
        retryAt
          ? "Try again after " + new Date(retryAt).toLocaleTimeString()
          : "",
      ]
        .filter(Boolean)
        .join(" "),
    );
  }
}
const limits = new Map<string, number>();
type Options = {
  method?: "GET" | "POST" | "PUT" | "DELETE";
  body?: unknown;
  signal?: AbortSignal;
  headers?: Record<string, string>;
  cookie?: boolean;
};
export function request<T>(path: string, options?: Options): Promise<T>;
export async function request(
  path: string,
  { method = "GET", body, signal, headers, cookie }: Options = {},
): Promise<unknown> {
  const scope = method + ":" + path.split("?")[0];
  const until = limits.get(scope);
  if (until && Date.now() < until) throw new Problem(429, undefined, until);
  limits.delete(scope);
  const response = await fetch(base + "/api/v1" + path, {
    method,
    signal: AbortSignal.any([
      AbortSignal.timeout(15000),
      ...(signal ? [signal] : []),
    ]),
    credentials: cookie ? "include" : "omit",
    cache: "no-store",
    headers: {
      ...(body === undefined ? {} : { "Content-Type": "application/json" }),
      ...headers,
    },
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    const retry = response.headers.get("Retry-After");
    const when = retry
      ? /^\d+$/.test(retry)
        ? Date.now() + Number(retry) * 1000
        : Date.parse(retry)
      : 0;
    if (response.status === 429 && when > Date.now()) limits.set(scope, when);
    const data = response.headers.get("content-type")?.includes("problem+json")
      ? await response.json().catch(() => null)
      : null;
    throw new Problem(
      response.status,
      typeof data?.detail === "string" ? data.detail : undefined,
      when,
    );
  }
  const raw = await response.text();
  return raw ? JSON.parse(raw) : undefined;
}
export type Session = {
  token: () => string | null;
  identity: () => string | null;
  renew: () => Promise<void>;
};
let auth: Session | null = null;
export function bind(session: Session) {
  auth = session;
}
export async function api<T>(path: string, opts: Options = {}): Promise<T> {
  const identity = auth?.identity();
  const check = () => {
    if (!identity || identity !== auth?.identity()) throw new Problem(401);
  };
  const call = async () => {
    check();
    const token = auth?.token();
    if (!token) throw new Problem(401);
    const result = await request<T>(path, {
      ...opts,
      headers: { ...opts.headers, Authorization: "Bearer " + token },
    });
    check();
    return result;
  };
  const before = auth?.token();
  try {
    return await call();
  } catch (error) {
    if (!(error instanceof Problem && error.status === 401 && before && auth))
      throw error;
    check();
    opts.signal?.throwIfAborted();
    if (auth.token() === before) await auth.renew();
    opts.signal?.throwIfAborted();
    return call();
  }
}
