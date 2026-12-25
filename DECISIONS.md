# SPENDY — architecture decisions (redesigned build, Dec 2026)

- **A1. Single-service deployment.** The built React bundle is embedded into
  the Spring Boot jar (`Dockerfile` stage 2) and served same-origin. This
  avoids CORS entirely and keeps the `__Host-` refresh cookie first-party,
  which cross-origin (Vercel + separate API) hosting would break.
- **A2. Paisa storage.** All monetary values are BIGINT paisa; the UI formats
  `PKR 1,250` (whole rupees, comma separators, no decimals) per the design
  system's voice rules. Equal splits use integer floor shares with the payer
  absorbing the rounding remainder, so no paisa is ever lost.
- **A3. Balance ledger.** Group balances are computed, never stored:
  pairwise debt(a→b) = Σ shares a owes for b's payments − Σ shares b owes for
  a's payments + settlements b→a − settlements a→b. "You Owe" on cards is the
  negated per-group net; member rows show the pairwise figure directly.
- **A4. Expense rows.** A group-expense row shows "Settled" when the viewer's
  outstanding pairwise debt to that expense's payer is ≤ 0, matching the
  design's settled/your-share states.
- **A5. Liquid Glass.** The exact gradients, blur/saturate values, inset
  highlight shadows and specular rows are ported verbatim from the uploaded
  screen markup; the shell carries the design's layered radial background so
  the blur has a recognizable backdrop. The header toggle persists to
  `localStorage` (`spendy-liquid-glass`) and `@supports`/JS feature detection
  downgrades to the design's `liquid_glass_off` solid surfaces.
- **A6. Categories.** The design's four student categories (Food, Transport,
  Academics, Utilities) plus Other are seeded per account; category
  management screens are intentionally absent, matching the design set.
- **A7. Income tracking removed.** The redesign shows expenses and group
  splits only; the V2 migration drops income semantics from `transactions`.
- **A8. Offline sync removed.** The old change-log/outbox engine had no
  surface in the redesigned screens and was removed with V2.
- **A9. Forgot password.** E-mail delivery is out of scope for a free tier:
  registration shows ten one-time recovery codes; `POST /auth/recovery/verify`
  consumes one and issues a session, and `POST /auth/password-reset/confirm`
  (allowed within 10 minutes of a consumed code) sets the new password and
  revokes all sessions.
- **A10. Production seeds nothing.** `DevSeed` runs only under the dev
  profile with `SEED_DEMO_DATA=true`; the prod profile fails fast without its
  four required environment variables.
