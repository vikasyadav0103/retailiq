# RetailIQ Backend

Spring Boot 3.5.7 REST API (Java 21), PostgreSQL 17 and Flyway.

## Requirements
- JDK 21
- Maven 3.9+
- Docker Engine / Docker Desktop with Docker Compose

## Local setup
From repository root:
```bash
cp .env.example .env
docker compose up -d --wait postgres
```
Set a local JWT secret of at least 32 UTF-8 bytes before starting the backend:
```bash
export RETAILIQ_JWT_SECRET='local-only-retailiq-jwt-secret-change-me-32bytes'
```
Run the API:
```bash
cd backend
mvn spring-boot:run
```
API listens on port 8080. Replace the development fallback JWT secret before every non-local deployment.

## Authentication
- Register: POST /api/v1/auth/register
- Login: POST /api/v1/auth/login
- Merchant APIs require Authorization: Bearer <accessToken>.
- Default access-token lifetime is 3600 seconds.
- The demo profile seeds synthetic data but does not create an owner login for that merchant. Register a separate authenticated workspace.
- Configure the frontend origin with the retailiq.frontend-origin property (default http://localhost:5173).

## Run tests
Start PostgreSQL, then:
```bash
mvn clean verify
```
Existing controller integration tests use the test profile. JWT filter behavior has dedicated unit tests for matching tenant, cross-tenant rejection and invalid tokens. A non-test deployment profile must be smoke-tested before release.

## Full local verification
From repository root:
```bash
./scripts/verify-local.sh
```
The script starts local PostgreSQL, runs backend Maven verification and builds the frontend. It does not deploy the application.

## Health endpoints
- GET http://localhost:8080/api/v1/system/health
- GET http://localhost:8080/actuator/health

## Database
- Database/schema: retailiq
- Flyway migrations: src/main/resources/db/migration
- Hibernate schema mode: validate; Flyway owns schema changes.

## Demo reset
From repository root: ./scripts/reset-demo.sh --confirm. This deletes the local Docker Compose PostgreSQL volume. Never use against shared or remote databases.
