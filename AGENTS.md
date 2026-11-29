# Instructions for AI Coding Agents

Before making changes, read:
1. README.md
2. docs/PROJECT_CONTEXT.md
3. docs/ARCHITECTURE.md
4. docs/ROADMAP.md
5. docs/DECISIONS.md
6. docs/AI_HANDOFF.md

## Non-negotiable project rules

- Preserve the default branch name master. Do not rename it.
- Inspect the current branch, git status, latest commits, source tree and tests before editing.
- The repository is the source of truth. Verify implementation in code; documentation alone does not prove a feature works.
- Do not discard, overwrite or reformat unrelated work.
- Prefer small, complete vertical slices with tests over large batches of stubs.
- Update docs/ROADMAP.md after verified progress and record significant design changes in docs/DECISIONS.md.
- Keep README.md and setup instructions accurate.
- Never commit credentials, API keys, private merchant data, .env files or production data.
- Use synthetic data for local development and demos.
- Financial arithmetic, balances, permissions and transaction status must be deterministic backend responsibilities. Do not delegate them to an LLM.
- Require explicit human approval before consequential external actions.
- Clearly distinguish implemented, simulated and planned capabilities.

## Completion report

At the end of each task, report:
- Branch and commit hash
- Files changed
- Tests/build commands run and their results
- What remains incomplete
- The next smallest useful task
