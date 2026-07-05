# AuthPilot

Specification-driven prior-authorization automation platform for clinics and specialty practices.

- **Spec**: `specs/001-prior-auth-automation/spec.md`
- **Plan**: `specs/001-prior-auth-automation/plan.md`
- **Tasks**: `specs/001-prior-auth-automation/tasks.md`
- **Quickstart**: `specs/001-prior-auth-automation/quickstart.md`
- **Runtime guidance**: `AGENTS.md`

## Stack

- Backend: Java 21 + Spring Boot 3.x (multi-module, bounded contexts)
- AI service: Python 3.12 + FastAPI + LangChain + pgvector + Ragas
- Frontend: Next.js 15 (App Router) + React 19 + Tailwind + shadcn/ui
- Storage: PostgreSQL + pgvector, Redis
- Messaging: Azure Service Bus
- Deployment: Docker + Kubernetes (AKS), Helm

## Quick start

```bash
make quickstart-up       # bring up Postgres, Redis, Service Bus, clearinghouse-stub, mailcatcher
make db-migrate          # apply Flyway migrations
make quickstart-seed     # seed tenants + users
make quickstart-load-rules  # load payer-rule fixtures
export TOKEN=$(make quickstart-token SCOPE=billing-manager)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/v1/payer-rules
```

See `specs/001-prior-auth-automation/quickstart.md` for the full end-to-end validation harness (V1–V10).

## Quality gates

```bash
make quality-gates
```

Runs backend tests, AI evals, frontend lint, and Playwright E2E.

## PR traceability

Per Constitution Principle IV: every PR MUST reference the relevant `FR-###` (functional requirement) and `SC-###` (success criterion) IDs from `specs/001-prior-auth-automation/spec.md`.

## License

Proprietary — internal AuthPilot.
# AuthPilot
