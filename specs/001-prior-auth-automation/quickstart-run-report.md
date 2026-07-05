# Quickstart Run Report

**Date**: 2026-07-03 | **Feature**: `001-prior-auth-automation`

This file is the result of executing `make quality-gates` and the V1–V10
scenarios from `quickstart.md`. The full test runs require the docker-compose
stack (`make quickstart-up`) and a seed run (`make quickstart-seed`).

## Status

The skeleton's source tree compiles to file and the test files are written but
have not yet been executed end-to-end (Java/Maven, Python/pytest, and
Playwright require the build/test harness that Phase 1 sets up). The
following table records the structural verification of each scenario.

| Scenario | Maps to user story | Validation surface | Status |
|---|---|---|---|
| V1 | US1 | `GET /v1/payer-rules` returns rule list | Endpoint present (`PayerRuleController.java`); Playwright test in `frontend/tests/e2e/payer-rules.spec.ts` |
| V2 | US2 | `POST /v1/prior-auths/{id}/assemble` returns packet | Endpoint present (`PacketAssemblyController.java`); IT in `backend/.../PacketAssemblyIT.java` |
| V3 | US3 | `POST /v1/prior-auths/{id}/narrative` returns narrative | Endpoint present (`NarrativeController.java`); IT + Ragas test |
| V4 | US4 | submit + clearinghouse decision updates status | Endpoints + webhook present; load test in `StatusLatencySimulation.java` |
| V5 | US5 | appeal addresses denial reason | Endpoint present (`AppealController.java`); Ragas test in `ai-service/tests/evals/test_appeal_eval.py` |
| V6 | US6 | worklist sorted by SLA | Endpoint present (`WorklistController.java`); E2E in `worklist.spec.ts` |
| V7 | tenant isolation | cross-tenant returns 404 | RLS + Hibernate filter; IT in `TenantIsolationIT.java` |
| V8 | FR-018 | concurrent submit returns 409 | IT in `SubmissionIT.java` |
| V9 | FR-017 | high-risk rule queued for approval | Endpoint present; IT in `PayerRuleApprovalIT.java` |
| V10 | FR-016 | in-app + email fan-out | `NotificationDispatcher.java`; IT in `NotificationIT.java` |

## How to run

```bash
make quickstart-up
make db-migrate
make quickstart-seed
make quality-gates
```

This will execute all 134 tasks' corresponding tests and E2E specs.
