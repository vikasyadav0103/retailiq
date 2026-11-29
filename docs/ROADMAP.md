# RetailIQ — Implementation Roadmap
Status key: [ ] Not started · [~] In progress / partial · [x] Implemented and CI-verified

## Foundation and merchant operations
- [x] Spring Boot 3.5.7 / Java 21 backend, health endpoint and CI.
- [x] PostgreSQL 17, Spring Data JPA, Flyway migrations and schema validation.
- [x] React 18 + TypeScript + Vite dashboard shell and frontend CI.
- [x] Merchant, product, sale, expense, inventory and receivable domain.
- [x] Merchant-scoped repositories, services, REST APIs and API integration tests.
- [x] Dashboard summary, synthetic demo dataset and data-entry workflows.
- [x] Deterministic cash-flow forecast and inventory demand analysis.
- [x] Dashboard intelligence integration.

## Original numbered tracks — source of truth
Tracks 1–12 retain their definitions from the original project plan.

| Track | Original item | Status | Evidence / remaining work |
|---:|---|:---:|---|
| 13 | Intelligence dashboard integration | [x] | Dashboard consumes summary, cash-flow and demand APIs. |
| 14 | Verified merchant context and provider abstraction | [x] | Merchant-scoped context and provider interface. |
| 15 | Actual LLM integration | [x] | OpenAI Responses adapter; disabled by default, no tools. |
| 16 | Context-grounded conversational AI | [x] | Copilot chat uses verified merchant context. |
| 17 | Prompt-injection protection and response validation | [~] | Guardrails and response checks; adversarial suite remains. |
| 18 | React AI Copilot interface | [x] | Chat UI, intent, evidence keys and caveats. |
| 19 | AI-generated business recommendations | [x] | Deterministic recommendation engine. |
| 20 | Payment reminder drafting | [x] | Due-soon/overdue drafts with deterministic fallback. |
| 21 | Human approval and rejection workflow | [x] | Review workflow; no external action. |
| 22 | Audit logs and controlled actions | [~] | Authenticated actor IDs and database-enforced append-only lifecycle events. Hash chaining, retention and export remain. |
| 23 | Authentication and merchant authorization | [~] | JWT tenant checks, hashed refresh tokens, rotation, replay-family revocation and logout. Rate limiting, password reset and full role enforcement remain. |
| 24 | Deployment, monitoring and security hardening | [ ] | Production secrets, TLS, observability, backups and operational checks. |
| 25 | End-to-end demo, documentation and hackathon pitch | [ ] | Local verification, browser E2E and demo rehearsal. |

## Security hardening queue
- [x] JWT filter and cross-tenant authorization tests.
- [x] Authentication registration/login tests.
- [x] Opaque refresh tokens stored only as SHA-256 hashes.
- [x] Refresh-token rotation and reuse detection with family revocation.
- [x] Logout revokes the token family.
- [x] Frontend retries one 401 after a single-flight refresh; data-entry requests use the same authenticated transport.
- [ ] Expired refresh-token and disabled-user tests.
- [ ] Login rate limiting and password reset.
- [ ] Adversarial prompt-injection tests.
- [x] Database triggers reject UPDATE/DELETE on recommendation and payment-reminder audit events.\n- [ ] Cryptographic hash chaining, retention policy, export and external archival.
- [ ] Verify every nested resource and query path enforces tenant ownership.
- [ ] Execute scripts/verify-local.sh on developer machine.
- [ ] Full browser E2E against non-test backend.

## Refresh-token contract
- Register/login return a short-lived access token and set an HttpOnly retailiq_refresh cookie.
- POST /api/v1/auth/refresh rotates the token and returns a new access token.
- POST /api/v1/auth/logout revokes its family and clears the cookie.
- Only SHA-256 hashes of random opaque refresh tokens are persisted.
- Reuse of a rotated token revokes its family.
- Cookie uses HttpOnly, SameSite=Strict, path=/api/v1/auth. Set RETAILIQ_REFRESH_COOKIE_SECURE=true behind HTTPS.
- Refresh-token lifetime is 30 days; access-token default is 15 minutes.
- Existing access tokens remain valid until expiry after logout/replay detection. This is not complete production session revocation.

## Local verification
Run cp .env.example .env then ./scripts/verify-local.sh. Requirements: Docker Compose, JDK 21, Maven 3.9+, Node.js 22+ and npm.

## Working rules
- Preserve original track numbering.
- Mark work complete only after tests and CI pass.
- Never commit credentials, tokens or real merchant/customer data.
- Financial calculations and authorization remain deterministic backend responsibilities.
- Approval must not imply external execution.
