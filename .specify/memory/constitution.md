<!--
  Sync Impact Report
  Version change: (empty template) → 1.0.0
  Added sections: Core Principles (I–V), Technology & Infrastructure Constraints,
                  Development Workflow & Quality Gates, Governance
  Removed sections: none
  Templates requiring updates: none — first fill, templates remain compatible.
  Follow-up TODOs: none.
-->

# AuthPilot Constitution

## Core Principles

### I. Spec-First Development (SDD)
Every feature starts as a written specification. The spec is the single source of truth — code, tests, and documentation are generated from and validated against it. No implementation begins without an approved spec. All changes must maintain traceability from requirements to code to tests.

### II. Clean Architecture & Domain-Driven Design
Strict dependency rules MUST be enforced: dependencies point inward (Domain → Application → Infrastructure → Presentation). Bounded contexts (Payer Rules, Packet Assembly, Submission & Tracking, Appeals, Reporting) define clear ownership and module boundaries. CQRS separates command and query responsibilities. Ubiquitous language MUST be maintained across the codebase and documented in a shared glossary.

### III. Quality Gates (NON-NEGOTIABLE)
All acceptance criteria MUST pass in CI before any merge. Security checks (SAST, SCA, secret scanning), tenant-isolation tests, and performance budgets (p95 read < 200ms, write < 400ms, AI first-token < 1.5s) MUST be enforced at the pipeline level. AI evaluation thresholds for relevance, faithfulness, and task success MUST gate all AI-related changes.

### IV. Security & Compliance by Design
HIPAA-aligned controls are mandatory: BAA, PHI handling, audit trails. Multi-tenant isolation MUST use row-level security with a tenant key on every table. Audit logs MUST be append-only and tamper-evident. Prompt-injection defense, PII redaction before model calls, and output safety checks are required for all AI features.

### V. AI Quality & Observability
Every AI output MUST be grounded with citations and pass evaluation thresholds before being surfaced to users. Human-in-the-loop checkpoints are required for high-impact actions (submissions, appeals). All LLM/agent/tool calls MUST be traced (tokens, cost, latency, outcome) for audit and continuous improvement. Guardrails for prompt-injection, PII, and output safety MUST be applied to every AI interaction.

## Technology & Infrastructure Constraints

- **Primary stack**: Spring Boot (Java) + Python AI services + Next.js 15
- **Storage**: PostgreSQL + pgvector via Spring Data JPA / Hibernate
- **Caching**: Redis
- **Messaging**: Azure Service Bus / RabbitMQ via Spring Cloud Stream
- **Deployment**: Docker + Kubernetes (AKS), Helm/Kustomize
- **Cloud**: Cloud-first on Azure; portable design to AWS/GCP
- **Observability**: OpenTelemetry with daily-rotated structured JSON logs (NDJSON)
- **Logging format**: `logs/{service}/{yyyy-MM-dd}.json` — compressed, retained per data class policy
- **AI integration**: MCP (Model Context Protocol) + internal gRPC

## Development Workflow & Quality Gates

1. SDD lifecycle is followed for every feature: specify → clarify → plan → tasks → implement → converge.
2. CI/CD with trunk-based development: PR checks run lint → build → test → AI evals → SAST/SCA → secret scan → container sign → deploy.
3. Feature flags decouple deploy from release; all flags are managed and audited.
4. Database migrations use Flyway/Liquibase with backward-compatible, expand-contract changes.
5. Architecture boundaries are enforced by ArchUnit tests in CI.
6. Every PR MUST include or reference traceability to the relevant requirement IDs (`FR-###` for functional requirements, `SC-###` for success criteria).

## Governance

The constitution supersedes all other practices and must be verified during PR review. Amendments require documentation of the change, explicit approval, and a migration plan for affected artifacts. Complexity must be justified by a clear need; simplicity is the default. Use `AGENTS.md` for runtime development guidance and command references.

**Version**: 1.0.0 | **Ratified**: 2026-07-01 | **Last Amended**: 2026-07-01
