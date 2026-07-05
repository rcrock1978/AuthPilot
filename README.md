# AuthPilot

> **Prior-authorization automation for clinics and specialty practices.**
> From chart to payer decision — without the chase.

[![Status](https://img.shields.io/badge/status-v1.0-blue)](#roadmap)
[![License](https://img.shields.io/badge/license-Proprietary-lightgrey)](#license)
[![Constitution](https://img.shields.io/badge/governance-5%20principles-navy)](.specify/memory/constitution.md)
[![Spec](https://img.shields.io/badge/spec-001--prior--auth--automation-teal)](specs/001-prior-auth-automation/spec.md)

---

## What is AuthPilot?

AuthPilot is a multi-tenant SaaS platform that automates the **prior authorization (PA)** workflow — the approval your insurance company demands before it will pay for a procedure, medication, or imaging study.

Today this work is done by hand. A billing manager opens the patient's chart, finds the right clinical notes, copies them into a payer-specific form, writes a medical-necessity letter, faxes or uploads it to the payer, and then calls the payer every few days until a decision comes back. When a PA is denied, the team drafts an appeal from scratch.

AuthPilot replaces that workflow with an AI-assisted pipeline that **assembles PA packets, drafts payer-grounded medical-necessity narratives, submits to the clearinghouse, tracks every status update, and drafts denial appeals** — all while keeping a complete, tamper-evident audit trail.

## Why do we need it?

The American Medical Association's 2024 physician survey found that physicians complete an average of **43 PAs per week**, that **93%** report care delays tied to the process, and that **85%** describe the burden as "high or extremely high." Every delayed or denied PA is a delayed procedure, a denied claim, or a written-off visit.

For a clinic doing 200 PAs per month, even modest automation pays back quickly:

| Outcome | Target | Source |
|---|---|---|
| Reduction in packet-assembly time | ≥ **70%** | SC-002 |
| AI-drafted narratives accepted (with minor or no edits) | ≥ **80%** | SC-003 |
| Reduction in PA follow-up hours | ≥ **50%** | SC-004 |
| Appeal drafts addressing the specific denial reason | ≥ **90%** | SC-005 |
| End-to-end status update latency (p95) | ≤ **5 min** | SC-009 |

## Highlights

- **Payer rule library** — search by payer, plan, and CPT in under 30 seconds; document checklist, medical-necessity criteria, and submission method in one view.
- **Auto-assembled PA packets** — pulls clinical data from the EHR via FHIR R4 (US Core); maps each document to the payer requirement it satisfies; flags missing items before submission.
- **AI-drafted medical-necessity narratives** — grounded in payer-specific clinical guidelines with citations; Ragas eval gate; human-in-the-loop approval.
- **Submission + status tracking** — single clearinghouse REST API with fax fallback, 4-hour polling, webhook ingestion, and real-time SLA dashboard.
- **Denial appeal drafting** — per-reason evidence, same safety guarantees as the narrative agent.
- **Multi-tenant SaaS** — Postgres row-level security on every table; Hibernate filters as a defense-in-depth layer; tenant-isolation tests in CI with zero violations permitted.
- **HIPAA-aligned** — append-only audit trail with a hash chain, PHI redaction before every model call, output safety guardrails, 10-year retention.

## Who it's for

| Role | What they do in AuthPilot |
|---|---|
| **Billing Manager** | Owns the end-to-end PA workflow; configures payer rules, approves high-risk changes, manages appeals, reviews analytics. |
| **Prior-Auth Specialist** | Day-to-day operator; assembles packets, reviews narrative drafts, submits PAs, tracks status. |
| **Clinic Admin** | Manages provider accounts, user permissions, tenant settings, audit logs. |

## Architecture

The system is built as a monorepo with three deployables:

```text
┌─────────────────────┐    ┌─────────────────────┐    ┌─────────────────────┐
│      Frontend       │    │     Backend API     │    │     AI Service      │
│  Next.js 15 + RSC   │◄──►│  Java 21 + Spring   │◄──►│  Python 3.12 +      │
│  React 19 + shadcn  │    │  Boot 3.x + JPA     │    │  FastAPI + LangChain│
│  Tailwind + SSE     │    │  Hibernate + RLS    │    │  pgvector + Ragas   │
└─────────────────────┘    └─────────────────────┘    └─────────────────────┘
                                  │              ▲
                                  ▼              │
                          ┌──────────────────────────────┐
                          │   Azure Service Bus (events) │
                          │   per-PA sessions · DLQ     │
                          └──────────────────────────────┘
                                  │              ▲
                                  ▼              │
                          ┌──────────────────────────────┐
                          │  PostgreSQL + pgvector        │
                          │  Redis (cache + sessions)     │
                          │  Append-only audit + RLS      │
                          └──────────────────────────────┘
```

Bounded contexts: **Payer Rules**, **Packet Assembly**, **Submission & Tracking**, **Appeals**, **Reporting**. Dependencies point strictly inward (Constitution Principle II: Domain ← Application ← Infrastructure ← Presentation); cross-context collaboration goes through events. ArchUnit tests in CI prevent cross-context imports.

## Tech stack

| Layer | Technology | Why |
|---|---|---|
| Backend | Java 21 + Spring Boot 3.x | Mature ecosystem; Hibernate + JPA + RLS; ArchUnit for architecture rules. |
| AI service | Python 3.12 + FastAPI + LangChain + pgvector + Ragas | Standard RAG stack; Ragas is the canonical eval harness. |
| Frontend | Next.js 15 (App Router) + React 19 + Tailwind + shadcn/ui | Server components and streaming for the worklist dashboard. |
| Storage | PostgreSQL + pgvector, Redis | One database for transactional data + embeddings; Redis for hot cache. |
| Messaging | Azure Service Bus | Durable async events between bounded contexts; per-PA sessions. |
| Observability | OpenTelemetry, daily-rotated NDJSON logs, Grafana, App Insights | Constitution-mandated; full AI cost + latency tracking. |
| Deployment | Docker, Kubernetes (AKS), Helm, Terraform | Cloud-first on Azure; portable to AWS/GCP. |

## Quick start

```bash
# Bring up the local dev stack (Postgres+pgvector, Redis, Service Bus emulator,
# clearinghouse stub, mailcatcher).
make quickstart-up

# Apply migrations + seed tenants/users + load payer-rule fixtures.
make db-migrate
make quickstart-seed
make quickstart-load-rules

# Get a dev JWT for a seeded billing manager and call the API.
export TOKEN=$(make quickstart-token SCOPE=billing-manager)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/v1/payer-rules
```

The full end-to-end validation harness (V1–V10) lives in [`specs/001-prior-auth-automation/quickstart.md`](specs/001-prior-auth-automation/quickstart.md) and covers the rule library, packet assembly, narrative drafting, submission, status tracking, worklist, tenant isolation, optimistic locking, rule approval, and notification fan-out.

### Quality gates

```bash
make quality-gates
```

Runs backend unit + integration tests, AI Ragas evals, frontend lint, and Playwright E2E. Equivalent to the CI pipeline.

## Project layout

```text
AuthPilot/
├── backend/                  # Java 21 + Spring Boot 3.x
│   ├── src/main/java/com/authpilot/
│   │   ├── pa-payer-rules/       # Payer rule library + risk classification
│   │   ├── pa-packet-assembly/   # FHIR pulls, gap detection, narratives
│   │   ├── pa-submission-tracking/  # Submit + poll + webhook + SLA
│   │   ├── pa-appeals/           # Denial appeal drafting
│   │   ├── pa-reporting/         # Worklist projection
│   │   └── shared/               # Auth, audit, RLS, events, notifications
│   ├── src/main/resources/db/migration/  # Flyway migrations V0–V10
│   └── src/test/java/            # JUnit 5 + Mockito + ArchUnit
├── ai-service/                # Python 3.12 + FastAPI + LangChain + Ragas
├── frontend/                  # Next.js 15 (App Router) + React 19
├── infra/                     # Terraform, Helm, CI, docker-compose, SLO config
├── docs/                      # Architecture, runbooks, presentation, client docs
└── specs/001-prior-auth-automation/
    ├── spec.md                # Source of truth
    ├── plan.md                # Architecture decisions
    ├── research.md            # Phase 0 output
    ├── data-model.md          # Phase 1 output
    ├── contracts/             # OpenAPI + event catalog
    ├── quickstart.md          # V1–V10 validation harness
    └── tasks.md               # Ordered, file-grounded task list
```

## Governance

Every feature is built under a five-principle constitution:

1. **Spec-first development** — code, tests, and docs are generated from and validated against the spec.
2. **Clean architecture and DDD** — bounded contexts, dependency direction enforced by ArchUnit.
3. **Quality gates are non-negotiable** — p95 read < 200ms, write < 400ms, AI first-token < 1.5s, 99.9% availability during business hours, zero tenant-isolation violations.
4. **Security and compliance by design** — HIPAA-aligned controls, RLS, append-only audit, PHI redaction, output safety guardrails.
5. **AI quality and observability** — citations, Ragas eval gate, human-in-the-loop, full token + cost + latency tracing.

See [`.specify/memory/constitution.md`](.specify/memory/constitution.md) for the full text.

### PR traceability

Per Constitution Principle IV, every PR MUST reference the relevant `FR-###` (functional requirement) and `SC-###` (success criterion) IDs from [`specs/001-prior-auth-automation/spec.md`](specs/001-prior-auth-automation/spec.md).

## Roadmap

| Quarter | Milestone |
|---|---|
| **Q3 2026** | MVP — payer rules + packet assembly + submission + worklist. |
| **Q4 2026** | Narrative drafting + appeals + multi-tenant pilot with 3 clinics. |
| **Q1 2027** | GA — full feature set; 50–500 PAs / month per tenant; 10–50 tenants. |
| **Q2 2027** | Optimization — caching, model distillation, payer-portal direct integrations. |

## What is in scope for v1

- Three personas (billing manager, prior-auth specialist, clinic admin) with role-based access control.
- Payer rule library with risk-classified change approval (auto-apply low risk, require approval for high risk).
- FHIR R4 (US Core) pull-based EHR integration.
- LLM-drafted medical-necessity narratives with citations and Ragas eval gate.
- LLM-drafted denial appeals.
- Submission via single clearinghouse REST API, with fax as a fallback.
- Polling (4-hour default) and webhook status tracking.
- Worklist dashboard with real-time SLA state and in-app + email notifications.
- Multi-tenant isolation with RLS, audit trail, 10-year retention.

## What is out of scope for v1

- Mobile applications (responsive web only).
- On-premises self-hosting (cloud-first).
- Localization beyond English (architecture is i18n-ready; not localized at launch).
- Direct payer-portal integrations (the clearinghouse abstracts these).
- SMS notifications (in-app + email only at launch).

## Documentation

- **Client-facing overview**: [`docs/CLIENT_README.md`](docs/CLIENT_README.md)
- **LinkedIn pitch**: [`docs/LINKEDIN_PITCH.md`](docs/LINKEDIN_PITCH.md)
- **Stakeholder presentation**: [`docs/AuthPilot-Presentation.pptx`](docs/AuthPilot-Presentation.pptx) (regenerate with `python3 docs/build_presentation.py`)
- **Architecture**: [`docs/architecture.md`](docs/architecture.md)
- **Runbooks**: [`docs/runbooks/`](docs/runbooks/)
- **Spec / Plan / Tasks**: [`specs/001-prior-auth-automation/`](specs/001-prior-auth-automation/)
- **Agent runtime guidance**: [`AGENTS.md`](AGENTS.md)

## License

Proprietary — internal AuthPilot. All rights reserved.
