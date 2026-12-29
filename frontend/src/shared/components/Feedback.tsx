import type { ReactNode } from "react";
import type { UseQueryResult } from "@tanstack/react-query";
import type { Page } from "../api/query";
export function Failure({ error }: { error: Error | null }) {
  return error ? (
    <p role="alert" className="feedback__error">
      {error.message}
    </p>
  ) : null;
}
export function Data<T>({
  query,
  children,
}: {
  query: UseQueryResult<T>;
  children: (data: T) => ReactNode;
}) {
  if (query.isError)
    return (
      <div>
        <Failure error={query.error} />
        <button type="button" onClick={() => query.refetch()}>
          Reload
        </button>
      </div>
    );
  if (query.isPending) return <p role="status">Loading…</p>;
  return children(query.data);
}
export function Pager<T>({
  data,
  go,
}: {
  data: Page<T>;
  go: (page: number) => void;
}) {
  return (
    <div className="row">
      {!data.items.length && <p>No results.</p>}
      <button
        type="button"
        disabled={!data.page}
        onClick={() => go(data.page - 1)}
      >
        Previous
      </button>
      <span>
        Page {data.page + 1} · {data.totalElements} total
      </span>
      <button
        type="button"
        disabled={
          (data.page + 1) * data.size >= data.totalElements ||
          data.page >= 10000
        }
        onClick={() => go(data.page + 1)}
      >
        Next
      </button>
    </div>
  );
}
