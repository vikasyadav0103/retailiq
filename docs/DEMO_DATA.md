# Synthetic Demo Dataset

## Start with demo data
The backend seeds a synthetic merchant workspace only when the Spring profile `demo` is active:

```bash
docker compose up -d --wait postgres
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

Open the frontend at its Vite URL and select the seeded workspace **RetailIQ Demo Store**. The demo merchant is created with currency INR.

## Seed contents
- 1 synthetic merchant: RetailIQ Demo Store.
- 6 products with stock and reorder levels.
- 13 sales spread across the previous 13 days.
- 6 operating expenses.
- 3 receivables, including one overdue invoice.
- 2 products at or below reorder level.

All customer names, references and transactions are fabricated. No real merchant or customer data is used.

## Idempotency and reset
The seeder checks for the reserved business name before inserting. Re-running the application with the `demo` profile does not duplicate the seeded workspace. It does not overwrite an existing demo workspace.

To fully recreate the local dataset, from the repository root run:

```bash
./scripts/reset-demo.sh --confirm
```

**Destructive operation:** this command executes `docker compose down -v` and permanently deletes the local PostgreSQL Docker volume, including any other data in that volume. Back up anything important first. The script then starts PostgreSQL and launches the backend with the `demo` profile.

Never point this script at a non-local or shared database.
