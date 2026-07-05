# Implementation Plan: Prior Authorization Automation

**Branch**: `001-prior-auth-automation` | **Date**: 2026-07-01 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-prior-auth-automation/spec.md`

## Summary

AuthPilot automates prior authorization workflows for clinics and specialty practices. It assembles PA packets from EHR data, drafts medical-necessity narratives via LLM, submits to payers via clearinghouse, tracks status via polling, and drafts denial appeals. A worklist dashboard provides SLA visibility. Built as a multi-tenant SaaS with Spring Boot (Java) backend, Next.js 15 frontend, and Python AI services.

## Technical Context

**Language/Version**: Java 21 + Spring Boot 3.x + Python 3.12 (AI services) + TypeScript 5.x (Next.js 15 frontend)

**Primary Dependencies**:
- Backend: Spring Boot, Spring Data JPA / Hibernate, Spring Security, Spring Cloud Stream, Spring Cache (Redis), LangChain4j, Jakarta Validation, Flyway, ArchUnit
- AI Service: LangChain, LlamaIndex, FastAPI, pgvector, FHIR client, Ragas (eval)
- Frontend: Next.js 15 (App Router), React 19, Tailwind CSS, shadcn/ui, Playwright

**Storage**: PostgreSQL + pgvector (vector embeddings), Redis (cache + session), Azure Blob (log archives)

**Testing**: JUnit 5 + Mockito + ArchUnit (backend), pytest + Ragas (AI), Playwright (frontend E2E), Gatling (load)

**Target Platform**: Linux (Docker + Kubernetes / AKS)

**Project Type**: Web application — backend API (Spring Boot) + AI service (Python) + frontend (Next.js)

**Performance Goals**: API reads p95 < 200ms, writes p95 < 400ms, AI first-token < 1.5s, dashboard refresh < 5s

**Constraints**: HIPAA compliance (BAA, PHI handling, audit trails), multi-tenant row-level isolation, < 5s dashboard staleness

**Scale/Scope**: Multi-tenant SaaS — 10–50 tenants MVP, 50–200 PAs/day, 5–25 concurrent users

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Notes |
|-----------|--------|-------|
| I. Spec-First Development | ✅ PASS | Spec written, 18 FRs, 9 SCs, 6 user stories all validated |
| II. Clean Architecture & DDD | ✅ PASS | Bounded contexts defined (Payer Rules, Packet Assembly, Submission & Tracking, Appeals, Reporting); CQRS, Command/Query bus planned |
| III. Quality Gates | ✅ PASS | Performance budgets (p95 < 200ms/400ms/1.5s), tenant-isolation tests, AI eval thresholds all specified |
| IV. Security & Compliance | ✅ PASS | HIPAA controls, RBAC (3 roles), multi-tenant RLS, audit trail, PII redaction all required |
| V. AI Quality & Observability | ✅ PASS | Guardrails, human-in-the-loop, eval harness, tracing all specified |

**GATE: PASS — all principles satisfied. Proceeding to Phase 0.**

## Project Structure

### Documentation (this feature)

```text
specs/001-prior-auth-automation/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   ├── openapi.yaml
│   └── events.md
└── tasks.md             # Phase 2 output (/speckit.tasks)
```

### Source Code (repository root)

```text
backend/
├── pom.xml
├── src/main/java/com/authpilot/
│   ├── pa-payer-rules/
│   │   ├── domain/
│   │   ├── application/
│   │   ├── infrastructure/
│   │   └─- presentation/
│   ├── pa-packet-assembly/
│   ├── pa-submission-tracking/
│   ├── pa-appeals/
│   ├── pa-reporting/
│   └── shared/
│       ├── domain/
│       ├── infrastructure/
│       └── presentation/
├── src/main/resources/
│   ├── db/migration/
│   └── application.yml
└── src/test/java/

ai-service/
├── requirements.txt
├── Dockerfile
├── src/
│   ├── api/
│   ├── rag/
│   ├── agents/
│   └── evals/
└── tests/

frontend/
├── package.json
├── next.config.ts
├── tailwind.config.ts
├── src/
│   ├── app/
│   ├── components/
│   └── lib/
└── tests/

infra/
├── terraform/        # Azure landing zone (AKS, Postgres, Redis, Service Bus, App Insights)
├── helm/authpilot/   # Helm chart for backend, ai-service, frontend, ingress
├── perf/             # k6/Gatling scripts + SLO config (slo-config.yaml)
├── .github/workflows/# CI: lint -> build -> test -> AI evals -> SAST/SCA -> secret-scan -> sign
└── docker-compose.yml# Local dev stack
```

**Structure Decision**: Multi-module backend with bounded contexts as packages (not separate services for MVP), Python AI service as a separate deployable, Next.js 15 frontend with App Router. Monorepo at the repository root.

## Complexity Tracking

No constitution violations to justify.
