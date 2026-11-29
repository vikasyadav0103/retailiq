# RetailIQ — Persistent Project Context

This document is the durable product and engineering context for developers and AI coding tools. Source code, tests, migrations and current Git history remain authoritative when this document and implementation disagree.

## Identity and product

- Product: RetailIQ
- Team: Innov8Labs
- Product focus: Merchant Growth AI
- Positioning: AI-powered business intelligence and controlled business task preparation for small merchants.
- Tagline: From transactions to intelligence. From intelligence to action.

RetailIQ helps independent retailers and small merchants understand recorded sales, expenses, inventory and receivables; identify operating risks; estimate near-term demand/cash-flow movement; and prepare reviewable actions.

## Problem and target users

Small merchants often have fragmented operational records, limited visibility into cash movement, inventory uncertainty and delayed customer payments. Initial users are independent retailers, kirana/convenience stores and small distributors.

Do not assume every merchant has a POS, inventory API, bank feed or Paytm integration. The current demo is based on merchant-entered or synthetic structured records.

## Current implemented product surface

1. Merchant registration/login, JWT access authentication and rotating opaque refresh-token cookies.
2. Merchant-scoped product, sales, expenses, inventory and receivables management.
3. Dashboard summary using recorded transactions.
4. Directional 30-day cash-flow baseline and product-demand/reorder analysis.
5. Optional AI Copilot using selected merchant facts and a provider adapter.
6. Deterministic recommendation generation and merchant approve/reject/complete lifecycle.
7. Payment reminder draft generation/edit/review; no delivery integration.
8. Lifecycle event history for recommendations and reminders, authenticated actor attribution and database append-only triggers.

Use the roadmap and source tree for exact current status. Do not present planned integrations as implemented.

## Architecture and stack

- Backend: Java 21, Spring Boot 3.5.7, Spring Data JPA, Hibernate, Maven.
- Database: PostgreSQL 17; Flyway owns schema evolution; Hibernate uses schema validation.
- Frontend: React 18, TypeScript, Vite.
- Local orchestration: Docker Compose.
- LLM: provider abstraction; OpenAI Responses API adapter is optional and disabled by default.
- CI: GitHub Actions for backend and frontend.

Python ML service, trained forecasting models, bank/POS integrations, pgvector, workflow engines and real-world action execution are not currently implemented. Evaluate them only when justified by a concrete requirement and record significant decisions.

## Non-negotiable correctness boundaries

- Backend owns financial arithmetic, transaction state, permissions, tenant isolation and audit persistence.
- Recorded net = recorded sales − recorded expenses. It is not a bank balance or cash balance.
- Cash-flow forecast is a directional operating projection, not opening/closing bank balance.
- Inventory suggestions are advisory and must be checked against supplier lead times and constraints.
- LLM output is explanatory. It must not be trusted for authoritative arithmetic, transaction status, authorization or action execution.
- Merchant-provided values and retrieved content are untrusted input to the LLM.
- Prompt-injection controls and regex response checks reduce risk; they do not prove semantic grounding or eliminate prompt injection.
- Approval of a recommendation does not purchase stock, make payments or change inventory.
- Approval of a payment reminder does not send a message.
- Merchant UUID path routing is not authentication; enforce JWT identity and merchant ownership.
- Audit append-only triggers protect against ordinary application-level UPDATE/DELETE, not privileged DB administrators. Hash chaining and external archival remain unfinished.
- Use synthetic records in demos and tests. Never commit real customer/merchant financial data or secrets.

## Persistent development rules

1. Read `AGENTS.md`, then the documentation listed there.
2. Inspect current branch, status, latest commit, source tree and tests before editing.
3. Treat code/tests/migrations as proof; roadmap is a plan/status record, not proof.
4. Implement one small vertical slice with tests.
5. Update roadmap and decision log when appropriate.
6. Run relevant checks and inspect CI after pushing.
7. Preserve existing work; never force-reset or force-push.
8. Report exact commit, changed files, checks, limitations and next task.

## Current engineering priorities

See [ROADMAP.md](ROADMAP.md). Current security work includes:
- Track 17: stronger prompt-injection handling and response validation; semantic grounding/adversarial coverage is still incomplete.
- Track 22: append-only audit lifecycle events; cryptographic hash chaining, retention and export remain.
- Track 23: JWT tenant checks and refresh rotation are implemented; role enforcement, rate limiting, password reset and additional hardening remain.
- Track 24: deployment, monitoring and operational security.
- Track 25: browser end-to-end verification, final demo and pitch.

## Definition of done

A task is complete only when implementation, tests, documentation and CI evidence support the claim. Mark roadmap items [x] only after verification; otherwise use [~] or [ ].
