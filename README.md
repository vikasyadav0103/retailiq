# RetailIQ

**AI-powered business intelligence for small merchants.**

- Team: Innov8Labs
- Product track: Merchant Growth AI
- Tagline: From transactions to intelligence. From intelligence to action.

RetailIQ brings merchant sales, expenses, inventory and receivables into one workspace. It provides deterministic business summaries, directional cash-flow and demand baselines, an optional context-aware AI copilot, advisory recommendations and payment-reminder drafts with merchant review.

## Current implementation

- Java 21, Spring Boot 3.5.7, Spring Data JPA, PostgreSQL 17 and Flyway.
- React 18, TypeScript, Vite and Lucide frontend.
- Merchant registration/login using BCrypt, short-lived JWT access tokens and rotating opaque refresh tokens in HttpOnly cookies.
- Merchant-scoped product, sales, expense, inventory and receivable APIs.
- Dashboard summary, deterministic 30-day cash-flow baseline and product-demand analysis.
- Optional OpenAI Responses API adapter; disabled by default, no tools, `store=false`, environment-only credentials.
- AI Copilot with merchant-context selection, intent classification and conservative response checks.
- Deterministic recommendations and human review workflow.
- Due-soon/overdue payment reminder drafts, optional LLM wording and deterministic fallback.
- Authenticated actor attribution and append-only database triggers for recommendation/reminder lifecycle events.
- Docker Compose, Flyway migrations and GitHub Actions backend/frontend CI.

See [Architecture](docs/ARCHITECTURE.md), [Project Context](docs/PROJECT_CONTEXT.md), [Roadmap](docs/ROADMAP.md) and [AI Handoff](docs/AI_HANDOFF.md) for scope and limitations.

## Important product and safety boundaries

- Hackathon MVP; **not production-ready financial software**.
- Recorded net means recorded sales minus recorded expenses; it is not bank balance or cash-on-hand.
- Cash-flow projection is directional operating movement, not a bank-balance forecast.
- Demand estimates are deterministic baselines, not trained or guaranteed predictions.
- The LLM explains selected merchant facts; it does not calculate authoritative balances, authorize users or execute tools/actions.
- Prompt defenses and response validation are not proof of semantic grounding or immunity to prompt injection.
- Recommendation approval does not execute purchases, payments or inventory changes.
- Reminder approval does not send email, SMS or WhatsApp.
- Merchant UUID path values are not authentication. Protected APIs require JWT authentication and tenant checks.
- Audit events are protected from ordinary UPDATE/DELETE through database triggers, but privileged database operators can still alter the database. Cryptographic hash chaining, retention and external archival are not yet implemented.
- Use synthetic data only. Never commit credentials, tokens, real merchant/customer data or local `.env` files.

## Quick start

Requirements:
- Docker Engine/Desktop with Compose
- JDK 21
- Maven 3.9+
- Node.js 22+ and npm

From repository root:

```bash
cp .env.example .env
docker compose up -d --wait postgres
export RETAILIQ_JWT_SECRET='local-only-retailiq-jwt-secret-change-me-32bytes'
```

Terminal 1:

```bash
cd backend
mvn spring-boot:run
```

Terminal 2:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The frontend API base defaults to http://localhost:8080/api/v1.

Full local verification:

```bash
./scripts/verify-local.sh
```

The script starts the local PostgreSQL service, runs Maven verification and builds the frontend. It does not deploy the application. See [Backend setup](backend/README.md) and [Frontend setup](frontend/README.md).

## Configuration

Copy `.env.example` to `.env` and inspect every value. Never use development fallbacks outside local development.

Important variables:
- `RETAILIQ_JWT_SECRET`: random secret with at least 32 UTF-8 bytes.
- `RETAILIQ_JWT_TTL_SECONDS`: access-token TTL; default 900 seconds.
- `RETAILIQ_REFRESH_COOKIE_SECURE`: set `true` behind HTTPS.
- `RETAILIQ_COPILOT_PROVIDER`: `disabled` by default; set `openai` to enable.
- `OPENAI_API_KEY`, `OPENAI_BASE_URL`, `OPENAI_MODEL`: optional provider configuration.

## Repository map

- `backend/`: Spring Boot API, domain services, security and Flyway migrations.
- `frontend/`: React/TypeScript application.
- `docs/`: architecture, decisions, roadmap, project context and AI handoff.
- `scripts/`: local verification and explicitly-confirmed demo reset.
- `AGENTS.md`: canonical instructions for AI coding agents.

## Continuing with any AI coding tool

Start with `AGENTS.md` and follow the reading order in it. Tool-specific instruction files point back to that canonical guide. The repository—not an individual chat, model, or vendor—is the persistent source of truth.

A ready-to-use continuation prompt is in [docs/AI_HANDOFF.md](docs/AI_HANDOFF.md). Repository migration guidance is in [docs/REPOSITORY_MIGRATION.md](docs/REPOSITORY_MIGRATION.md).

## CI

GitHub Actions runs backend verification and frontend build workflows. Always inspect the latest workflow runs after pushing; do not infer success from a commit being created.
