# SPENDY - Frontend

Vite + React (JavaScript) + Tailwind CSS v4. Folder structure per **Table 5** of the
SPENDY Technical Blueprint (Ch. 4.2, feature-first layout).

Current state - M2 (parts 1-3) + auth screens + app shell + Dashboard:

- Routes per Table 4 (`src/app/router.jsx`); `AuthLayout` (chrome-free) for
  /login and /register; `AppLayout` is the full responsive shell per approved
  Screen 3 / Screen 12 (desktop top bar + sidebar, phone tab bar + drawer,
  active highlighting, fake sidebar widgets).
- **Dashboard (Screen 3)**: Net balance hero, Income/Expenses summary wells,
  Budget snapshot with progress bars and status chips, Recent activity (latest
  five rows), all computed in code (`src/features/dashboard/computeDashboard.js`)
  from the canonical dataset (`src/lib/data/sampleDataset.js` - 18 transactions,
  1-9 Dec 2026, PKR, per Design Spec Ch 6 / Tables 13-15). A dev-only
  "recon" panel (bottom-right toggle, hidden in production builds) asserts the
  computed figures against Table 14's targets.
- Login and Register pages match approved Screens 1-2; fake in-memory auth
  (`src/features/auth/authState.js`) - Log out in the drawer returns to /login.
- Axios API client (`src/lib/api/`), TanStack Query provider, PWA scaffold
  per M2 parts 2-3. Shared PKR formatting in `src/lib/format/money.js`.
- v1.2 design tokens in `src/styles/index.css` (`@theme`); Lato/Montserrat.
- **All transactions (Screen 4)**: month header with reconciled totals,
  grouped signed rows (canonical anatomy), debounced search across
  description/notes, additive filters with removable chips (date range, type,
  category, payment method), sort menu, "Load 10 more" windowing, and the four
  designed states (loading skeleton, new-account, no-match, error) — a dev-only
  "states" pill (bottom-right) previews each. Row click opens the Screen 6
  details modal with delete confirmation and an 8-second undo; the undo works
  on a local copy of the sample data (M5 replaces it with real queries).
- **Transaction details (Screen 6)**: 560 px modal titled with the category
  name; summary block (44 px tile, description, type label, 28 px bold signed
  amount); meta rows Date / Category / Payment method / Notes (em dash when
  absent) / Synchronization / Added on / Last updated. The Synchronization row
  reads "Synced to server · <date>, 13:02" with a check-circle for all current
  items; rows saved offline (Screen 5) show the orange clock badge instead.
  Footer split: Delete (danger outline) left, Edit (primary) right - Edit
  opens the Screen 5 form pre-filled; Delete opens the 440 px confirmation
  ("...permanently removed from your history. Your net balance, category
  totals and the Food budget (now 94.0%) will be recalculated.") and an 8 s
  undo toast. On phones the modal becomes a full-screen sheet with a sticky
  footer; Escape/overlay click close.
- **Add/Edit transaction (Screen 5)**: route-mounted 560 px modal that
  becomes a full-screen sheet on phones. Expense/Income pill selector swaps
  fields in place (Source label, income sources, info alert); Rs.-prefixed
  24 px amount input with the spec error ("Enter an amount greater than 0"),
  required marks on Description/Amount/Category, searchable category picker
  with pastel tiles, Save disabled (pale #a9dfce) until valid, Saving spinner,
  dirty-close confirmation. Save/update writes to a shared store
  (TransactionsStore) so the list, Dashboard hero/wells and Budget Watch
  recompute immediately; toasts are global ("{desc} added to {category}",
  delete + 8 s Undo). Offline saves (dev toggle "Offline (simulated)" in the
  transactions states pill, or real offline) store local-only rows with the
  clock badge, orange "Saved on this device - waiting to sync" details row and
  a "N waiting to sync" topbar pill.
- Not yet: Budgets/Analytics/Categories/Settings content (placeholders),
  route guards, real auth (M4),
  real data queries (M5), service worker (M10).

Run: `npm install`, then `npm run dev` (http://localhost:5173).
