# ReservationETS: Web prototype

Next.js (App Router) + TypeScript (strict) + Tailwind CSS. The behaviour follows `../shared/SPEC.md`, which the
Android app shares. The UI is in French. There is no backend: the data is bundled and the "live" part is simulated
in the browser.

## Commands

| What | Command |
|---|---|
| Install | `npm install` |
| Dev server (http://localhost:3000) | `npm run dev` |
| Production build / run | `npm run build` then `npm start` |
| Lint | `npm run lint` |
| Format (Prettier, 4 spaces, 120 cols) | `npm run format` (`npm run format:check` to only check) |
| All tests (Vitest) | `npm test` |
| One test file | `npx vitest run src/domain/reservation.test.ts` |
| One test by name | `npx vitest run -t "neverGoPastFreeUntil"` |
| Copy the shared data | `npm run sync-data` |

## Data

Next.js refuses imports from outside the project, so the app reads `src/data/campus.json`, a copy of
`../shared/campus.json`. `npm run sync-data` refreshes the copy and runs automatically before `dev`, `build` and
`test`. The copy is checked in on purpose, so the project still builds on its own. Never edit it by hand: change
`shared/generate-campus.mjs` and regenerate.

## Layout

- `src/domain/`: the rules in plain TypeScript (clock, live drift, crowding, noise, availability and "free until",
  filters, search, itinerary, reservation, summaries) with their tests (`*.test.ts`). Pure functions with the state
  as first parameter; no React.
- `src/state/`: `campusStore.ts`, the client store (Observer subject + lazy singleton) holding the simulated clock,
  the live feed, favorites, reservations and the home filters; `useCampus.ts` reads it with
  `useSyncExternalStore`. The server always sees a "not ready" snapshot, so time-dependent values are computed only
  in the browser and hydration never mismatches.
- `src/components/`: UI pieces; `components/views/` has one view per screen.
- `src/app/`: routes. `/`, `/pavillon/[buildingId]`, `/pavillon/[buildingId]/etage/[floor]`, `/salle/[roomId]`,
  `/salle/[roomId]/itineraire`, `/salle/[roomId]/reserver`, `/reservations`, `/alertes`.

Favorites and reservations are stored in `localStorage` (`reservationets.favorites`, `reservationets.reservations`).

## Choices where the spec was open

- Demo clock: outside 07:00–23:00 or on a weekend, the app shows the next weekday at 14:30. Before 07:00 on a weekday,
  "next weekday" is the same day. The demo clock then moves with real time and stops at 22:59.
- "Free until" only counts alerts that would make the room unavailable (critical on its building/floor, or an info
  closure on its floor). Warnings never end a free period.
- A reservation can only be made for a room that is available now; later slots stay within today's free period.
- Overlap is checked across all rooms: a person cannot be in two places at once.
