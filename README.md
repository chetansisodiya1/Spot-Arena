# PaperMarket

A paper-trading crypto platform: live market prices, simulated money. Practice spot trading,
watchlists, alerts, quests, streaks and social features without risking real funds.

- `frontend/` — Next.js 15 web app, also deployable to Cloudflare Workers with OpenNext.
- `backend-springboot/` — Spring Boot 4 API, MySQL, Flyway migrations and live market feeds.

## Quick start

Requirements: Node.js 22+, Java 21+, Maven and MySQL.

```bash
# 1. API
cd backend-springboot
DB_PASSWORD='your-mysql-password' \
DEV_AUTH_BYPASS=true \
SOCIAL_ENABLED=true \
mvn spring-boot:run

# 2. Web
cd frontend
cp .env.example .env.local
# Set SESSION_ENCRYPTION_KEY (openssl rand -base64 32).
# Leave the Google client IDs blank for the local dev sign-in shortcut.
npm install
npm run dev
```

Open http://localhost:3000 and click **Log in**. The API runs on http://localhost:8080.

Flyway owns the schema and applies `backend-springboot/src/main/resources/db/migration/` on
startup. The API uses `ddl-auto=validate`, so migrations must match the entities.

## Authentication

In production, the browser gets a Google ID token through Google Identity Services. The API
verifies it, provisions the user, and returns PaperMarket's own HS256 JWT. The web app keeps that
session in a sealed cookie.

Set the same public client ID on both sides:

- API: `GOOGLE_CLIENT_ID`, plus a random `JWT_SECRET`.
- Web: `GOOGLE_CLIENT_ID` (server) and `NEXT_PUBLIC_GOOGLE_CLIENT_ID` (browser).
- Add the web origin to the Google OAuth client's authorized JavaScript origins.

Keep `DEV_AUTH_BYPASS=true` on the API only for local development; the web app uses it only when
no Google client ID is configured outside production.

## Market data

Binance WebSocket ticks are the primary feed. If the stream goes stale, the API falls back to
Binance REST polling, then to Coinbase REST for the featured markets. Prices are served to the
browser over SSE.

## Payments

Dodo Payments top-ups are wired for checkout, order sync and signed webhooks at
`POST /api/v1/payments/dodo/webhook`. Top-ups convert USD to paper cash at 100 paper cash per $1.

For local test mode, put the `DODO_*` values in the gitignored `backend-springboot/.env`
(auto-loaded at startup), set `PAYMENTS_ENABLED=true`, and point the Dodo webhook at a public
tunnel URL ending in `/api/v1/payments/dodo/webhook`. Production values stay documented and
commented in `deploy/.env.production.example`.

## Tests

```bash
cd backend-springboot && mvn test
cd frontend && npm run lint && npm test
cd frontend && npm run test:e2e   # needs the web and API running
```

## Deploy

```bash
cd backend-springboot
cp deploy/.env.production.example deploy/.env.production
# Fill in MySQL, Google, JWT and domain values.
docker compose -f docker-compose.prod.yml --env-file deploy/.env.production --profile caddy up -d --build
```

The API compose stack includes MySQL and optional Caddy HTTPS. The web app deploys separately:

```bash
cd frontend
npm run cf:deploy
```

Paper trading only. Optional Dodo top-ups buy paper cash; there are no crypto deposits, withdrawals or real-money trades.
