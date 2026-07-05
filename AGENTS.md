# AuthPilot

Specification-driven project scaffolded with [Spec Kit](https://github.com/github/spec-kit) v0.11.6 + OpenCode. No application code exists yet — implementation tasks pending.

## Workflow

Use the speckit pipeline in order — each step produces input for the next:

1. **`/speckit.constitution`** — Fill in `.specify/memory/constitution.md` first.
2. **`/speckit.specify`** — Describe a feature in natural language → generates `specs/NNN-feature/spec.md`.
3. **`/speckit.clarify`** — Resolve up to 5 ambiguities in the spec before planning.
4. **`/speckit.plan`** — Produces `plan.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`. Also updates this file's managed section (below).
5. **`/speckit.checklist`** — Generate requirements-quality checklists (optional, before tasks).
6. **`/speckit.tasks`** — Creates `tasks.md` with ordered, file-grounded tasks per user story.
7. **`/speckit.implement`** — Execute tasks sequentially (TDD: tests before code).
8. **`/speckit.converge`** — Check code against artifacts, append remaining work.

Also available: `/speckit.analyze` (read-only consistency check), `/speckit.taskstoissues` (GitHub issue export).

## Key facts

- Commands use **dot notation**: `speckit.specify` not `speckit specify`.
- **No build/test/lint tooling is configured yet** — set up during Phase 1 of the first implementation.
- Outline of workflow: `.opencode/commands/speckit.*.md`
- Engine config: `.specify/`
- Agent skills installed at `.agents/skills/` — 54 skills covering Next.js, Azure, PostgreSQL, testing, agent workflows, and UI.
- **PR traceability**: every PR MUST reference the relevant `FR-###` (functional requirement) and `SC-###` (success criterion) IDs from `specs/001-prior-auth-automation/spec.md` (per constitution Principle IV governance).

<!-- SPECKIT START -->
For additional context about technologies to be used, project structure,
shell commands, and other important information, read the current plan
at specs/001-prior-auth-automation/plan.md
<!-- SPECKIT END -->

## Managed section

The block between `<!-- SPECKIT START -->` and `<!-- SPECKIT END -->` is **auto-managed** by the `speckit.agent-context.update` extension hook (runs after `/speckit.plan`). Do not edit it directly.
