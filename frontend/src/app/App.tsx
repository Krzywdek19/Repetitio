import { Reports } from "../features/learning/Reports";
import { Dashboard } from "./Dashboard";
import { Planning } from "../features/planning/Planning";
import { Study, Run } from "../features/learning/Study";
import { Algorithms } from "../features/learning/Algorithms";
import { CardPage } from "../features/flashcards/Cards";
import { Decks, DeckPage } from "../features/decks/Decks";

import { Subjects, SubjectPage } from "../features/subjects/Subjects";
import { QueryClientProvider } from "@tanstack/react-query";
import { createBrowserRouter, RouterProvider } from "react-router-dom";
import { client } from "../shared/api/query";
import { Shell } from "./layouts/Shell";
import { Protected, Access, AccountPage } from "../features/auth/Account";
import "../styles/main.scss";
const router = createBrowserRouter([
  { path: "/login", element: <Access /> },
  { path: "/register", element: <Access register /> },
  {
    element: <Protected />,
    hydrateFallbackElement: <p role="status">Loading workspace…</p>,
    children: [
      {
        element: <Shell />,
        children: [
          { index: true, element: <Dashboard /> },
          { path: "account", element: <AccountPage /> },
          { path: "subjects", element: <Subjects /> },
          { path: "subjects/:subject", element: <SubjectPage /> },
          {
            path: "notes",
            lazy: async () => ({
              Component: (await import("../features/notes/Notes")).Notes,
            }),
          },
          {
            path: "subjects/:subject/notes",
            lazy: async () => ({
              Component: (await import("../features/notes/Notes")).Notes,
            }),
          },
          {
            path: "subjects/:subject/notes/new",
            lazy: async () => ({
              Component: (await import("../features/notes/Notes")).NotePage,
            }),
          },
          {
            path: "notes/:note",
            lazy: async () => ({
              Component: (await import("../features/notes/Notes")).NotePage,
            }),
          },
          { path: "subjects/:subject/decks", element: <Decks /> },
          { path: "decks/:deck", element: <DeckPage /> },
          { path: "decks/:deck/cards/new", element: <CardPage /> },
          { path: "cards/:card", element: <CardPage /> },
          { path: "decks/:deck/algorithm", element: <Algorithms /> },
          { path: "decks/:deck/study", element: <Study /> },
          { path: "decks/:deck/study/:session", element: <Run /> },
          { path: "decks/:deck/planning", element: <Planning /> },
          { path: "decks/:deck/statistics", element: <Reports /> },
          { path: "*", element: <h1>Page unavailable</h1> },
        ],
      },
    ],
  },
]);
export function App() {
  return (
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>
  );
}
