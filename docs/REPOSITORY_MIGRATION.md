# Repository Migration and AI Tool Portability

This guide covers moving RetailIQ to a newly created GitHub repository while preserving the ability to continue with different AI coding tools.

## Recommended approach: preserve Git history

Do not delete the old remote until the replacement repository has been created and verified. A normal clone contains the full history unless it was made with `--depth`.

1. Make sure all intended changes are committed and pushed to the old repository.
2. Clone the old repository and verify it is not a shallow clone:

```bash
git clone https://github.com/OLD_OWNER/OLD_REPOSITORY.git retailiq
cd retailiq
git rev-parse --is-shallow-repository
git status
git log --oneline --decorate -10
```

The shallow-repository command should print `false`.

3. Create a new empty GitHub repository. Do not initialize it with a README, license or .gitignore because those already exist in this project.
4. Replace the remote and push the existing branch/history:

```bash
git remote rename origin old-origin
git remote add origin https://github.com/NEW_OWNER/NEW_REPOSITORY.git
git push -u origin master
```

5. If the project uses additional branches or tags that must be retained, push them deliberately:

```bash
git push origin --all
git push origin --tags
```

6. On GitHub, set `master` as the default branch, enable GitHub Actions, and verify both backend and frontend workflows run.
7. Recreate repository secrets, variables, environments, branch protection and app permissions only if they are actually used. Never copy secret values into Git.
8. Update any external integrations or deployment webhooks to point to the new repository.
9. Clone the new repository into a clean directory and verify setup and CI before archiving/deleting the old repository.

If the old repository must be deleted first, retain a verified local full clone and a separate backup. Do not delete the only copy of the Git history.

## Alternative: mirror migration

For a full repository mirror (all refs), use a bare mirror clone and mirror push:

```bash
git clone --mirror https://github.com/OLD_OWNER/OLD_REPOSITORY.git
cd OLD_REPOSITORY.git
git push --mirror https://github.com/NEW_OWNER/NEW_REPOSITORY.git
```

A mirror push replaces refs at the destination. Use it only on a newly created empty repository and understand that it copies all refs, including remote-tracking refs. Do not use it to overwrite an existing destination containing work.

## AI coding tool portability

The canonical, vendor-neutral instruction file is `AGENTS.md`. Supporting project context lives in:

- `README.md` — setup and product overview.
- `docs/PROJECT_CONTEXT.md` — product intent, stack and invariants.
- `docs/ARCHITECTURE.md` — implemented architecture and limitations.
- `docs/ROADMAP.md` — numbered tracks and status.
- `docs/DECISIONS.md` — durable architecture/product decisions.
- `docs/AI_HANDOFF.md` — startup protocol and reusable prompt.

Tool-specific instruction files should remain short pointers to `AGENTS.md`; do not maintain conflicting copies of the rules. The repository itself is the shared memory across tools.

## After migration smoke check

From a fresh clone:

```bash
git status --short
git branch --show-current
git log -1 --oneline
./scripts/verify-local.sh
```

Also verify:
- GitHub Actions backend and frontend workflows execute.
- No secret or real merchant data was committed.
- `.env.example` contains placeholders only.
- Docker Compose starts the expected local PostgreSQL service.
- The AI tool can read `AGENTS.md` and the documentation tree.
