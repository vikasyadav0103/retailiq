# RetailIQ — Architecture
Status: evolving; implementation and limitations are distinguished.

## Implemented components
- React merchant dashboard and merchant-scoped Spring Boot API.
- PostgreSQL persistence managed by Flyway.
- Dashboard summary, deterministic cash-flow forecast and product-demand baseline.
- Merchant authentication with BCrypt passwords, short-lived JWT access tokens and tenant-path authorization.
- Optional LLM Copilot with no tools or external action capability.
- Deterministic recommendation and payment-reminder workflows with lifecycle audit events.

## Authentication and session lifecycle
- Registration/login create an access token and opaque refresh token.
- Refresh token is delivered only in an HttpOnly cookie named retailiq_refresh; JSON contains the access token only.
- Cookie attributes: HttpOnly, SameSite=Strict, path=/api/v1/auth. Set RETAILIQ_REFRESH_COOKIE_SECURE=true in HTTPS deployments.
- Refresh tokens are 256-bit random values encoded base64url. Only SHA-256 hashes are persisted.
- Refresh rotates tokens within a family. Reuse of a revoked token revokes all active tokens in that family.
- Logout revokes the family represented by the cookie and clears it.
- The React API transport sends credentials, refreshes on a 401 once per concurrent refresh wave, updates the short-lived access token, then retries the original request once. If refresh fails, local access token and merchant selection are cleared and the user must sign in again.
- Data-entry forms use the same shared transport so sales, inventory and other writes also benefit from refresh-and-retry.
- Refresh lifetime is 30 days; access-token default is 15 minutes.
- Access tokens are stateless and remain valid until expiry after logout/replay detection. Immediate access-token revocation is not implemented.
- Cookie-based refresh requires HTTPS, strict origin validation, CSRF review and browser E2E verification. SameSite=Strict is additional mitigation, not a complete security review.
- Expired-token cleanup, password-reset/session revocation, login throttling, device/session management and distributed rate limiting remain unimplemented.
- Test-profile bypass remains test-only; default profile enforces JWT and merchant ownership.

## Audit event integrity\n- Recommendation and payment-reminder lifecycle events are append-only at the database layer. PostgreSQL triggers reject UPDATE and DELETE operations; corrections must be represented as new events.\n- This protects against ordinary application-level mutation, but it is not cryptographic tamper evidence against a database administrator or privileged database process. Hash chaining, retention policy, export and external archival remain future hardening.\n\n## Data and AI safety
- Use synthetic demo data only. Never commit credentials, tokens or real customer/financial information.
- Financial calculations and authorization are deterministic backend responsibilities.
- LLMs explain verified facts only and have no external action tools.
- Recommendation/reminder approval does not execute purchases, payments or message delivery.
- Forecasted operating movement is not bank balance or closing cash.

## Local verification
Use scripts/verify-local.sh with Docker Compose, JDK 21, Maven and Node.js 22+. CI is the verification authority; developer-machine verification remains outstanding.
