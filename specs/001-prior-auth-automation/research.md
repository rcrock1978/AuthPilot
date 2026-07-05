# Research: Prior Authorization Automation

**Date**: 2026-07-03 | **Feature**: `001-prior-auth-automation`

This document records architectural and best-practice research for the AuthPilot prior-authorization automation platform. It resolves the technical unknowns and dependency choices surfaced in `plan.md` and is consumed by Phase 1 design artifacts (`data-model.md`, `contracts/`, `quickstart.md`).

## R1. Backend stack — Spring Boot 3.x + Java 21

- **Decision**: Spring Boot 3.x on Java 21 for the core backend (PA bounded contexts, REST API, persistence, messaging, security).
- **Rationale**:
  - Constitution mandates Spring Boot for the primary stack and aligns with the team's existing platform skills.
  - Spring Data JPA + Hibernate pair cleanly with PostgreSQL row-level security (RLS) via Hibernate filters for multi-tenant isolation.
  - Spring Cloud Stream is the abstraction over Azure Service Bus and RabbitMQ required by the constitution.
  - ArchUnit (constitution Principle II) ships first-class for Spring and lets us enforce bounded-context dependency rules in CI.
  - Java 21 virtual threads reduce the cost of high-concurrency I/O on FHIR pulls, clearinghouse polling, and webhook ingestion.
- **Alternatives considered**:
  - **Quarkus / Micronaut** — faster cold start, but the team has no production track record; the constitution favors Spring Boot; deferred.
  - **Node.js (NestJS)** — Constitution lists Next.js 15 for frontend only; backend must be Spring Boot per technology constraints.
- **Best-practice references**:
  - Bounded contexts as packages (not separate services) for MVP; extract to services only when deploy or team boundaries demand.
  - Use Spring Modulith package conventions so ArchUnit can verify the dependency-direction rule (Domain ← Application ← Infrastructure ← Presentation).
  - Hibernate `@FilterDef` + `@Filter` (with `tenant_id` predicate) plus Postgres RLS policies as a defense-in-depth pair.

## R2. AI service — Python 3.12 + LangChain + pgvector

- **Decision**: A separate Python 3.12 AI service (FastAPI) for medical-necessity narrative drafting, denial-appeal drafting, retrieval, and eval.
- **Rationale**:
  - LangChain and LlamaIndex are the most mature Python frameworks for RAG + agent workflows; both integrate with pgvector.
  - FastAPI gives async I/O, OpenAPI generation, and pydantic validation, matching the OpenAPI contract emitted by the Java service.
  - Ragas is the standard eval harness for groundedness, faithfulness, and answer relevance — required by Constitution Principle V.
  - Separation lets the Java and Python stacks scale and version independently while sharing Postgres (read/write through the same DB) and OpenTelemetry traces.
- **Alternatives considered**:
  - **LangChain4j in Spring Boot** — keeps a single runtime but constrains the AI ecosystem and tooling (Ragas, LlamaIndex, prompt-eval libraries are Python-first). Deferred to a future "narrative-v2" spike.
  - **Direct OpenAI/Anthropic SDK calls without LangChain** — loses observability of retrieval/agent steps, harder to swap models, harder to enforce guardrails uniformly. Rejected.
- **Best-practice references**:
  - Always run retrieval-augmented generation with explicit citation extraction; LLM must return structured citations validated against the retrieved chunks.
  - Apply PII redaction (Presidio or a custom regex) before any model call and a post-generation safety filter (regex + classifier) before surfacing drafts to users.
  - Persist every prompt + response + retrieved-chunk IDs + eval scores to the `ai_interaction_log` table for audit and continuous improvement.

## R3. Frontend — Next.js 15 App Router + React 19

- **Decision**: Next.js 15 with the App Router, React 19 server components, Tailwind CSS, shadcn/ui, and Playwright for E2E.
- **Rationale**:
  - Constitution specifies Next.js 15 as the frontend stack.
  - App Router + RSC lets the worklist and payer-rule pages stream data server-side, satisfying SC-006 (< 5s dashboard staleness) and SC-001 (rule lookup < 30s) without a custom BFF.
  - shadcn/ui provides accessible primitives needed for HIPAA-affecting workflows; tailwind keeps the bundle small.
  - Playwright covers E2E for the three primary user journeys (assemble → submit → track, appeal, rule review).
- **Alternatives considered**:
  - **Vite + React Router** — smaller, faster dev, but loses server components and streaming; rejected because the constitution names Next.js 15.
  - **Remix** — strong data-loading story but no institutional familiarity; rejected.

## R4. EHR integration — FHIR R4 (US Core) pull

- **Decision**: Use the HAPI FHIR client (Java) on the backend to pull patient `DocumentReference`, `DiagnosticReport`, `Observation`, and `Condition` resources via FHIR R4 (US Core).
- **Rationale**:
  - Spec (clarification 2026-07-02) commits to FHIR R4 with US Core profile, pull-based queries.
  - HAPI FHIR is the canonical Java client and supports SMART-on-FHIR OAuth2 (required for production EHRs).
  - All retrieved FHIR resources are stored as JSONB in Postgres with a `tenant_id` RLS predicate; raw PHI is never sent to the AI service — only redacted excerpts plus document IDs.
- **Alternatives considered**:
  - **HL7v2 over MLLP** — still common in older EHRs but not aligned with the spec; would require an adapter per vendor. Rejected for MVP.
  - **Direct DB extract** — bypasses EHR consent and breaks HIPAA; rejected.
- **Best-practice references**:
  - Cache FHIR `Patient` and reference data in Redis with a short TTL to bound QPS on the EHR.
  - Use `prefer=handling=strict` to surface server-side validation errors; retry transient errors with exponential backoff (edge case: "EHR unreachable").

## R5. Payer submission and status — clearinghouse REST + polling + webhook

- **Decision**: A single clearinghouse REST API is the primary submission and status channel. Polling runs on a configurable schedule (default 4h). Webhooks (where the clearinghouse supports them) are accepted on a dedicated endpoint and processed within 5 minutes end-to-end (SC-009).
- **Rationale**:
  - Spec clarification 2026-07-02 commits to a single clearinghouse REST API + polling + optional webhooks.
  - Polling and webhook paths share a single `ClearinghouseAdapter` interface so the rest of the system never branches on transport.
  - Webhook ingestion is authenticated with HMAC and replay-protected (timestamp + nonce store); failures fall back to the next poll.
- **Alternatives considered**:
  - **Direct payer portals** — not viable at scale; rejected.
  - **Per-payer integrations** — out of scope for MVP; the clearinghouse abstracts this away.

## R6. Multi-tenant isolation

- **Decision**: Row-level security (RLS) in Postgres, plus Hibernate filters, plus ArchUnit tests in CI (SC-008: zero violations permitted).
- **Rationale**:
  - Constitution Principle IV requires "row-level security with a tenant key on every table".
  - Defense in depth: the DB rejects cross-tenant rows even if application code has a bug; ArchUnit and integration tests catch the bug before deploy.
- **Alternatives considered**:
  - **Schema-per-tenant** — stronger isolation but breaks Flyway migrations and complicates cross-tenant reporting. Rejected for MVP.
  - **Database-per-tenant** — too operationally heavy for 10–50 tenants in year 1. Rejected.

## R7. Optimistic locking on prior-authorization state

- **Decision**: A `@Version` field on the `PriorAuth` aggregate; conflicting state-changing actions return HTTP 409 with a `pa_version_mismatch` code; the UI reloads the latest state and surfaces a toast.
- **Rationale**:
  - Spec (FR-018, clarification 2026-07-03) requires preventing duplicate payer submissions under concurrency.
  - JPA's `@Version` is the idiomatic solution; pairs with the audit trail (the losing actor's action is still logged).

## R8. Payer-rule ingestion and risk classification

- **Decision**: Incoming payer-rule changes are classified at ingestion time. Low-risk changes (turnaround time, minor text corrections) auto-apply; high-risk changes (document requirements, medical-necessity criteria, submission method) are queued for billing-manager approval.
- **Rationale**:
  - FR-017 (clarification 2026-07-03) requires the two-track workflow.
  - Classification lives in the `pa-payer-rules` bounded context, owned by the billing-manager role; audit-trail entries record the auto-applied or queued decision.
- **Alternatives considered**:
  - **Always-require-approval** — safer but bottlenecks daily operations with 50–500 PAs/month per tenant.
  - **Always-auto-apply** — fastest but unsafe; risk of silently invalidating in-flight packets.

## R9. Notifications — in-app + email

- **Decision**: Two channels only for MVP: in-app inbox (real-time via SSE/websocket) and email (SMTP via Azure Communication Services). Each user has a `notification_preferences` row (per category opt-out).
- **Rationale**:
  - FR-016 (clarification 2026-07-03) defines the channel set.
  - In-app inbox keeps the daily work inside the dashboard; email covers time-sensitive items reaching users outside the app.
- **Alternatives considered**:
  - **SMS** — out of scope; rejected for MVP.
  - **Push notifications (mobile)** — out of scope per assumptions; rejected.

## R10. Data retention — 10 years

- **Decision**: Completed/closed PAs and their supporting clinical documents are retained for 10 years from the close date; audit-trail records follow the same window. A scheduled job purges records past the retention window.
- **Rationale**:
  - Clarification 2026-07-03 commits to 10 years.
  - 10 years covers most state laws and the longest typical payer dispute window; matches the conservative end of HIPAA-compatible retention.
  - Purged data is hashed-logged in a separate "deletion evidence" table for the audit trail.

## R11. Observability

- **Decision**: OpenTelemetry traces across backend, AI service, and frontend (browser RUM). Structured NDJSON logs under `logs/{service}/{yyyy-MM-dd}.json`, daily-rotated, compressed. Metrics via OpenTelemetry → Prometheus; dashboards in Grafana.
- **Rationale**:
  - Constitution mandates OpenTelemetry and the daily-rotated NDJSON format.
  - Traces propagate the `pa_id`, `tenant_id`, and `traceparent` across webhook → service → AI service → DB so SLA breaches (SC-009) are debuggable.
- **Best-practice references**:
  - Every AI call records tokens, cost, latency, retrieved-chunk IDs, eval scores, and the model deployment name to the `ai_interaction_log` table.
  - Redact PHI from logs at the framework boundary; never log raw `note_text` or `observation_value`.

## R12. Security baseline

- **Decision**: OAuth2/OIDC via the customer's IdP (Auth0/Entra ID) for the frontend; service-to-service via mTLS inside the cluster. RBAC enforced in the backend, not the frontend.
- **Rationale**:
  - HIPAA-aligned controls require BAA-covered identity; per-tenant IdP is the simplest model for clinics.
  - mTLS inside the cluster satisfies the constitution's zero-trust posture.
- **Best-practice references**:
  - All `ai_*` endpoints require a `purpose` header and an internal-API token; the AI service rejects calls without it.
  - PII redaction before any model call (R2) is the primary PHI-exfil defense.

## Open questions

None. All NEEDS CLARIFICATION items in `plan.md` Technical Context are resolved by this research or by the prior clarify sessions.
