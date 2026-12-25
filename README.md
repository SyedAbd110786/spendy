# SPENDY — redesigned build (personal + group expenses)

Mobile-first PWA per the uploaded SPENDY UI design (Dec 2026): a React 19 +
Vite + Tailwind 4 frontend and a Spring Boot 3 (Java 21) backend over
PostgreSQL, deployed as ONE service — the built frontend is embedded in the
Spring Boot jar and served from the same origin that exposes `/api`.

```
spendy-app/
├── backend/                 Spring Boot 3, Flyway, PostgreSQL 16
│   └── src/main/resources/db/migration/
│       ├── V1__schema.sql   users, sessions, categories, transactions
│       └── V2__redesign.sql groups, group_members, group_expenses, settlements
├── frontend/                React SPA — 10 screens, Liquid Glass styling
├── Dockerfile               multi-stage build (frontend → jar → JRE runtime)
├── render.yaml              Render blueprint: free Docker service, JWT auto-generated
├── docker-compose.yml       PostgreSQL 16 on localhost:5433 for local development
└── .env.example             environment contract
```

## Screens (all from the uploaded design)

Sign in / Create account → Home (net expense, monthly bar chart, recent
transactions, group activity) → Expenses (search + category chips) → Groups
(you owe / owed to you, member stacks) → Group detail (balances, shared
expenses) → Settle Up → New Group → Add Expense (personal or group split) →
Profile. Liquid Glass is a first-class theme with an ON/OFF toggle in every
header (persisted per device); browsers without `backdrop-filter` get the
solid-surface fallback automatically.

## Run locally (developer path)

Prereqs: JDK 21, Node 20+, Docker (or any PostgreSQL 16).

```bash
docker compose up -d                        # PostgreSQL on :5433 (db spendy_dev)
cd backend && ./mvnw spring-boot:run        # dev profile: Flyway migrates, seeds demo data
cd frontend && npm install && npm run dev   # Vite on :5173, proxies /api → :8080
```

Demo login (dev seed): `hamza.tariq@nu.edu.pk` / `campus2026` — Hamza has the
December expenses from the design plus three sample groups (Hostel Roommates,
Semester Trip — Naran, FYP Hardware Team). Tests: `./mvnw test` (needs
`spendy_test` on the same Postgres) and `npm run test` (frontend unit tests).

## Run tests

```bash
cd backend  && ./mvnw test    # 19 integration tests on spendy_test
cd frontend && npm run test   # 5 formatting/unit tests
cd frontend && npm run build  # production bundle
```

## Deploy for free (Render + Neon)

One free Render web service (Docker runtime) + one free Neon PostgreSQL.
Render auto-detects `render.yaml`: you paste only your three Neon values and
JWT_SECRET is generated for you. Full click-by-click instructions live in the
SPENDY-Deploy-Guide document that accompanies this ZIP.

Environment variables (prod profile, no defaults — the app refuses to boot
without them, which is intentional):

| Variable | Meaning |
|---|---|
| `DATABASE_URL` | Neon JDBC URL: `jdbc:postgresql://<host>-pooler.aws.neon.tech/neondb?user=…&password=…&sslmode=require` |
| `DB_USERNAME` / `DB_PASSWORD` | Neon credentials |
| `JWT_SECRET` | 64+ random characters (Render generates it from render.yaml) |

Health check path: `/api/health` (unauthenticated). After deploy, open the
`*.onrender.com` URL and register a new account — production never seeds demo
data. Free-tier behaviour: Render sleeps the service after ~15 idle minutes
(first request then takes about a minute); Neon autosuspends after ~5 idle
minutes and offers 1 GB storage per project on its free plan.

## Security notes

- Access token in memory, refresh token in an `__Host-spendy_rt` httpOnly
  Secure SameSite=Lax cookie with rotation and reuse detection; CSRF token
  travels with the refresh call.
- BCrypt password hashing, 5-attempts/15-min rate limiting on auth, recovery
  codes (shown once at registration) power the forgot-password flow.
- All data endpoints are user-scoped; group data is member-scoped.
