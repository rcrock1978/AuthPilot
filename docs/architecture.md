# AuthPilot Architecture

**Date**: 2026-07-03 | **Status**: living document

AuthPilot is a multi-tenant SaaS that automates prior-authorization (PA) workflows for clinics and specialty practices. The platform is implemented as a monorepo with three deployables: a Spring Boot 3.x backend, a Python 3.12 AI service, and a Next.js 15 frontend.

## Bounded contexts

The backend is split into packages per bounded context. Dependencies point strictly inward (Constitution Principle II: Domain ← Application ← Infrastructure ← Presentation), and contexts do not depend on each other directly — cross-context collaboration goes through async events on Azure Service Bus or through the `shared/` package.

| Context | Owns | Talks to |
|---|---|---|
| `pa-payer-rules` | `PayerRule`, `PayerRuleChange`; clearinghouse feed ingest; risk classification (FR-017) | shared (audit, notifications) |
| `pa-packet-assembly` | `PriorAuth`, `Packet`, `PacketItem`, `PacketNarrative`; FHIR pulls; gap detection (FR-004) | shared |
| `pa-submission-tracking` | `Submission`, `StatusEvent`, `SlaThreshold`; clearinghouse submit/poll/webhook | shared |
| `pa-appeals` | `Appeal`; appeal drafting via AI service | shared |
| `pa-reporting` | read-model projections; worklist view | none (read-only) |
| `shared` | `Tenant`, `app_user`, audit, notifications, OIDC, RLS, OpenTelemetry | — |

## Event flow

```
[AI service]  -- narrative.drafted --> [shared.messaging]  -- pa.status.v1 --> [pa-reporting]
[clearinghouse] -- webhook --> [pa-submission-tracking]  -- pa.status.v1 --> [pa-reporting] --> [SSE] --> [frontend]
[pa-submission-tracking] -- poll (default 4h) --> [pa-submission-tracking] (same path)
```

All events are wrapped in `EventEnvelope` (see `shared/messaging/EventEnvelope.java`) and routed through Spring Cloud Stream with the Azure Service Bus binder.

## Multi-tenant isolation

- Every table carries a NOT NULL `tenant_id` column.
- Postgres RLS policies (V2 migration) restrict reads/writes to the session's `app.current_tenant` value.
- Hibernate `@FilterDef` + `@Filter` adds a defense-in-depth layer at the JPA level.
- The `TenantContextFilter` reads `tenant_id` from the JWT and activates the filter for the duration of the request.
- ArchUnit tests in CI prevent cross-context imports (Constitution Principle II).
- Tenant-isolation integration tests (T027) assert zero cross-tenant leakage (SC-008).

## AI safety

- Every model call is preceded by PHI redaction (`safety/pii_redactor.py`) using Presidio + custom regex for SSN, MRN, NPI, phone.
- Every output passes an output safety guardrail (`safety/output_guard.py`) that blocks fabricated citations, dangerous advice, and residual PHI.
- Every call is logged to `ai_interaction_log` with the redacted prompt, redacted response, cited chunk IDs, eval scores, and the OpenTelemetry trace id.
- Ragas evals gate drafts (groundedness ≥ 0.7, faithfulness ≥ 0.7, appeal denial accuracy ≥ 0.9).

## Deployment

- Backend → Docker → AKS via Helm (`infra/helm/authpilot/`).
- AI service → Docker → AKS via Helm.
- Frontend → Next.js standalone output → AKS.
- Terraform (`infra/terraform/`) provisions the Azure landing zone: AKS, Postgres Flexible Server with pgvector, Redis, Service Bus, App Insights.
- CI in GitHub Actions runs lint → build → test → AI evals → SAST/SCA → secret scan → container sign on every PR.
- The local dev stack is `make quickstart-up`.
