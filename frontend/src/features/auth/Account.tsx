import { useEffect, useState } from "react";
import { Outlet, Navigate, Link } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { Failure } from "../../shared/components/Feedback";
import { renew, logout, signIn, useAccount } from "./session";
export function Protected() {
  const user = useAccount();
  useEffect(() => {
    if (user === undefined) void renew().catch(() => {});
  }, [user]);
  if (user === undefined) return <p>Restoring session…</p>;
  return user ? <Outlet /> : <Navigate to="/login" replace />;
}
export function Access({ register = false }: { register?: boolean }) {
  const user = useAccount();
  const mutation = useMutation({
    mutationFn: (form: FormData) =>
      signIn(
        {
          email: String(form.get("email")).trim(),
          password: String(form.get("password")),
        },
        register,
      ),
  });
  if (user) return <Navigate to="/" replace />;
  return (
    <main className="access">
      <div className="shell__brand">Repetitio</div>
      <section>
        <h1>{register ? "Create account" : "Sign in"}</h1>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            mutation.mutate(new FormData(e.currentTarget));
          }}
        >
          <label>
            Email
            <input
              name="email"
              autoComplete="email"
              type="email"
              required
              maxLength={254}
            />
          </label>
          <label>
            Password
            <input
              name="password"
              autoComplete={register ? "new-password" : "current-password"}
              type="password"
              minLength={15}
              maxLength={128}
              required
            />
          </label>
          <small>Use 15–128 characters.</small>
          <Failure error={mutation.error} />
          <button type="submit" disabled={mutation.isPending}>
            {register ? "Register" : "Sign in"}
          </button>
        </form>
        {register ? (
          <Link to="/login">Sign in</Link>
        ) : (
          <Link to="/register">Create account</Link>
        )}
      </section>
    </main>
  );
}
export function AccountPage() {
  const user = useAccount();
  const [busy, setBusy] = useState(false);
  return (
    user && (
      <section>
        <h1>Account</h1>
        <p>{user.email}</p>
        <p>Joined {new Date(user.createdAt).toLocaleDateString()}</p>
        <button
          disabled={busy}
          onClick={() => {
            setBusy(true);
            void logout().catch(() =>
              alert(
                "Local session cleared. Server logout could not be confirmed.",
              ),
            );
          }}
        >
          Sign out
        </button>
      </section>
    )
  );
}
