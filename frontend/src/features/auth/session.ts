import { useSyncExternalStore } from "react";
import { request, bind, Problem } from "../../shared/api/http";
import { client } from "../../shared/api/query";
type Credentials = { email: string; password: string };
export type Account = { id: string; email: string; createdAt: string };
const marker = "repetitio.session",
  blocked = "repetitio.rotation";
let access: string | null = null,
  account: Account | null | undefined,
  flight: Promise<void> | undefined;
let epoch = localStorage.getItem(marker);
const listeners = new Set<() => void>();
function publish(value: Account | null) {
  if (value?.id !== account?.id) client.clear();
  account = value;
  listeners.forEach((fn) => fn());
}
function clear() {
  access = null;
  publish(null);
}
window.addEventListener("storage", (e) => {
  if (e.key === marker && epoch !== localStorage.getItem(marker)) clear();
});
function exclusive<T>(job: () => Promise<T>) {
  if (!navigator.locks)
    return Promise.reject(
      new Error("A secure context with Web Locks is required."),
    );
  return navigator.locks.request("repetitio.auth", job);
}
async function post<T>(action: string, body?: Credentials) {
  const csrf = await request<{ headerName: string; token: string }>(
    "/auth/csrf",
    { cookie: true },
  );
  if (action === "refresh" || action === "login")
    localStorage.setItem(blocked, "pending");
  return request<T>("/auth/" + action, {
    method: "POST",
    body,
    cookie: true,
    headers: {
      [csrf.headerName]: csrf.token,
      ...(action === "logout" ? { Authorization: "Bearer " + access } : {}),
    },
  });
}
async function establish(credentials?: Credentials) {
  const rotating = !credentials;
  if (
    rotating &&
    (localStorage.getItem(blocked) || epoch !== localStorage.getItem(marker))
  )
    throw new Problem(401);

  const { accessToken } = await post<{ accessToken: string }>(
    credentials ? "login" : "refresh",
    credentials,
  );
  localStorage.removeItem(blocked);
  if (credentials) {
    epoch = crypto.randomUUID();
    localStorage.setItem(marker, epoch);
  }
  const user = await request<Account>("/users/me", {
    headers: { Authorization: "Bearer " + accessToken },
  });
  if (rotating && account && account.id !== user.id) throw new Problem(401);
  access = accessToken;
  publish(user);
}
export function renew() {
  return (flight ??= exclusive(() => establish())
    .catch((error) => {
      clear();
      throw error;
    })
    .finally(() => {
      flight = undefined;
    }));
}
bind({
  token: () => access,
  identity: () =>
    account && epoch === localStorage.getItem(marker)
      ? account.id + ":" + epoch
      : null,
  renew,
});
export function signIn(credentials: Credentials, register: boolean) {
  return exclusive(async () => {
    if (register) await post("register", credentials);
    await establish(credentials);
  });
}
export async function logout() {
  if (!access) return;
  const token = access;
  try {
    await exclusive(async () => {
      if (epoch !== localStorage.getItem(marker)) return;
      try {
        await post("logout");
      } catch (error) {
        if (!(
          error instanceof Problem &&
          error.status === 401 &&
          token === access
        ))
          throw error;
        await establish();
        await post("logout");
      }
    });
  } finally {
    if (epoch === localStorage.getItem(marker)) {
      localStorage.setItem(blocked, "signed-out");
      localStorage.setItem(marker, crypto.randomUUID());
    }
    clear();
  }
}
export function useAccount() {
  return useSyncExternalStore(
    (fn) => {
      listeners.add(fn);
      return () => {
        listeners.delete(fn);
      };
    },
    () => account,
  );
}
