# AI Coding Tool Handoff

RetailIQ must remain maintainable when development moves between ChatGPT, Claude Code, Cursor, GitHub Copilot, Windsurf, Codex or another coding assistant.

## First-session protocol

1. Read `AGENTS.md`, `README.md`, `docs/PROJECT_CONTEXT.md`, `docs/ARCHITECTURE.md`, `docs/ROADMAP.md` and `docs/DECISIONS.md`.
2. Inspect `git status`, current branch, recent commits and full source tree.
3. Inspect relevant implementation, tests, migrations and CI workflows at the current HEAD.
4. Summarise verified current state and identify the smallest useful next task.
5. Do not assume old chat summaries or roadmap checkmarks prove the current code works.

## Project invariants

- Keep the default branch named `master`, unless the repository owner explicitly changes this policy.
- Never force-push, reset away work or overwrite another contributor's changes.
- Fetch latest remote state before editing and build changes on current HEAD.
- Financial calculations, authorization, tenant isolation and transaction state remain deterministic backend responsibilities.
- LLMs do not receive action tools and cannot execute external actions.
- Keep merchant/customer data synthetic; do not commit secrets or local `.env`.
- Keep the architecture provider-agnostic; do not add a major framework/provider without explaining and recording the decision.
- Keep API behavior, setup docs and roadmap synchronized with actual code.
- Prefer a tested end-to-end slice over broad scaffolding.

## Engineering workflow

1. Choose the next incomplete item in `docs/ROADMAP.md`, respecting dependencies and user priorities.
2. Inspect current code and tests before designing a change.
3. Implement the smallest complete change.
4. Add regression, boundary and failure-path tests.
5. Run backend tests/build and/or frontend build as appropriate; use `./scripts/verify-local.sh` for full local verification.
6. Update `docs/ROADMAP.md`, `docs/ARCHITECTURE.md`, `docs/DECISIONS.md` or setup docs when affected.
7. Review diff for secrets, generated files, unrelated edits and accidental behavior changes.
8. Commit with a conventional, descriptive message.
9. Inspect CI run results and logs after push.
10. Report commit hash, files changed, checks and exact remaining limitations.

## Suggested continuation prompt

```text
Continue the RetailIQ project from this repository. Read AGENTS.md and follow its mandatory reading order. Inspect the actual current branch, git status, latest commit, source tree, tests, migrations and CI before changing anything. Treat source code and test evidence as authoritative; do not trust stale chat context or roadmap status without verification. Preserve existing work and the master branch. Identify the next smallest incomplete vertical slice in docs/ROADMAP.md, implement it with tests, update relevant documentation, run checks, commit safely and verify CI. Never claim a test or CI passed unless you inspected its result. Report the commit hash, changed files, checks, limitations and next task.
```

## Repository is the memory

When switching AI tools or starting a new chat, provide the repository and the suggested continuation prompt. The durable context is stored in tracked files, Git history, tests, migrations and CI—not in one provider's chat memory. If context is missing, reconstruct it from those sources rather than redesigning or restarting the project.

## Handoff checklist for humans

- Push all wanted commits before deleting or archiving the old remote.
- Create the replacement repository and preserve the default branch name `master`.
- Push the complete Git history if continuity matters (see [Repository Migration](REPOSITORY_MIGRATION.md)).
- Verify Actions workflows are enabled and secrets/environment variables are recreated in the new repository.
- Reconnect any AI coding tool to the new repository; do not copy credentials into tracked files.
