import { useState, type ReactNode } from "react";
import { useRead, paged, type Page, useWrite } from "../api/query";
import { api, Problem } from "../api/http";
import { Data, Pager, Failure } from "./Feedback";
export function Collection<T extends { id: string } | { attemptId: string }>({
  path,
  row,
}: {
  path: string;
  row: (item: T) => ReactNode;
}) {
  const [page, set] = useState(0);
  const q = useRead<Page<T>>(paged(path, page));
  return (
    <Data query={q}>
      {(data) => (
        <>
          {data.items.map((item) => (
            <div key={"id" in item ? item.id : item.attemptId} className="row">
              {row(item)}
            </div>
          ))}
          <Pager data={data} go={set} />
        </>
      )}
    </Data>
  );
}
export function Conflict({
  error,
  reload,
}: {
  error: Error | null;
  reload: () => void;
}) {
  return (
    <>
      <Failure error={error} />
      {error instanceof Problem && error.status === 409 && (
        <button
          type="button"
          onClick={() => {
            if (confirm("Discard this draft and reload from the server?"))
              reload();
          }}
        >
          Reload latest
        </button>
      )}
    </>
  );
}
export function NameForm<
  T extends { id: string; name: string; version: number },
>({
  path,
  kind,
  item,
  saved,
}: {
  path: string;
  kind: string;
  item?: T;
  saved: (value: T) => void;
}) {
  const [name, set] = useState(item?.name ?? "");
  const mutation = useWrite(
    () =>
      api<T>(path, {
        method: item ? "PUT" : "POST",
        body: { name, version: item?.version },
      }),
    (result) => {
      if (!item) set("");
      saved(result);
    },
  );
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        mutation.mutate();
      }}
    >
      <label>
        {kind} name
        <input
          value={name}
          onChange={(e) => set(e.target.value)}
          required
          maxLength={120}
        />
      </label>
      <button type="submit" disabled={!name.trim() || mutation.isPending}>
        {item ? "Rename" : "Create"} {kind.toLowerCase()}
      </button>
      <Conflict error={mutation.error} reload={() => location.reload()} />
    </form>
  );
}
export function Remove({
  path,
  label,
  warning,
  done,
}: {
  path: string;
  label: string;
  warning: string;
  done: () => void;
}) {
  const del = useWrite(() => api<void>(path, { method: "DELETE" }), done);
  return (
    <>
      <button
        disabled={del.isPending}
        onClick={() => {
          if (confirm(warning)) del.mutate();
        }}
      >
        Delete {label}
      </button>
      <Failure error={del.error} />
    </>
  );
}
