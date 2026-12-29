import { QueryClient, useQuery, useMutation } from "@tanstack/react-query";
import { api } from "./http";
export const client = new QueryClient({
  defaultOptions: {
    queries: { retry: false, staleTime: 15000, refetchOnWindowFocus: false },
    mutations: { retry: false },
  },
});
export function useRead<T>(path: string, enabled = true) {
  return useQuery({
    queryKey: [path],
    queryFn: ({ signal }) => api<T>(path, { signal }),
    enabled,
  });
}
export function useWrite<T, R = void>(
  save: (input: T) => Promise<R>,
  onSaved?: (result: R) => void,
) {
  return useMutation({
    mutationFn: save,
    onSuccess: (result) => {
      onSaved?.(result);
      void client.invalidateQueries();
    },
  });
}
export type Page<T> = {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
};
export function paged(path: string, page: number) {
  return path + (path.includes("?") ? "&" : "?") + "page=" + page + "&size=10";
}
