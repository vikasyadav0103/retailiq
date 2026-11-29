# Contributing to RetailIQ

## Before you start

Read README.md and the documents in docs/. Check the current state of master and inspect existing code before making changes.

## Branch policy

The project owner wants the default branch to remain master so work can continue across AI coding tools. For this project, make changes on master unless Vikas explicitly requests a separate branch. Never rename or force-reset master.

## Development workflow

1. Pull the latest master.
2. Identify one small task from docs/ROADMAP.md.
3. Implement the task without changing unrelated files.
4. Add or update tests.
5. Run the relevant build and tests.
6. Update documentation and roadmap status.
7. Commit with a clear message.

## Commit message examples

- feat(api): add merchant dashboard summary endpoint
- feat(ml): add baseline product demand forecast
- fix(inventory): handle missing stock snapshots
- test(cashflow): cover projection edge cases
- docs: update local setup instructions

## Security and data

- Never commit secrets or real customer/merchant data.
- Use .env.example for safe configuration placeholders.
- Use synthetic demo records.
- Do not log sensitive financial or personal data.

## Quality bar

A feature is not complete until it runs, has appropriate tests, handles failure cases and is documented. Do not mark roadmap items complete for code stubs alone.
