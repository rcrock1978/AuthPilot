# AuthPilot — Client Documentation

**Prior-authorization automation for clinics and specialty practices.**

---

## What is AuthPilot?

AuthPilot is a multi-tenant SaaS platform that automates the **prior authorization (PA)** workflow — the approval process insurance companies require before they will pay for a procedure, medication, or imaging study.

Today, this work is done by hand. A billing manager opens the patient's chart, finds the right clinical notes and lab results, copies them into a payer-specific form, writes a medical-necessity letter, faxes or uploads it to the payer, and then calls the payer every few days until a decision comes back. The work is repetitive, slow, and error-prone — and when a PA is denied, the team has to draft an appeal from scratch.

AuthPilot replaces that workflow with an AI-assisted pipeline that assembles PA packets, drafts payer-grounded medical-necessity narratives, submits to the clearinghouse, tracks every status update, and drafts denial appeals — all while keeping a complete, tamper-evident audit trail.

## Why do we need it?

Prior authorization is one of the most expensive administrative burdens in U.S. healthcare. The American Medical Association's 2024 physician survey found that **physicians complete an average of 43 PAs per week**, that **93% report care delays** tied to the process, and that **85% describe the burden as "high" or "extremely high"**. Every delayed or denied PA is a delayed procedure, a denied claim, or a written-off visit.

For a clinic doing 200 PAs per month, even modest automation pays back quickly:

- **70% reduction** in the time spent assembling packets (spec success criterion SC-002).
- **50% reduction** in staff hours spent on PA follow-up (SC-004).
- **80% accept-with-minor-edits** rate on AI-drafted medical-necessity narratives (SC-003).
- **90% correct denial-reason addressing** on AI-drafted appeals (SC-005).

Beyond labor savings, the platform closes revenue that is currently lost to:

- **Incomplete packets** that get bounced and require resubmission.
- **Missed payer deadlines** because nothing tracks SLA aging.
- **Inconsistent medical-necessity language** across providers.
- **Slow appeals** on denials that would have been overturned with a stronger letter.

## Who is it for?

Three personas use AuthPilot:

| Role | What they do |
|---|---|
| **Billing Manager** | Owns the end-to-end PA workflow; configures payer rules, approves high-risk rule changes, manages appeals, reviews analytics. |
| **Prior-Auth Specialist** | Day-to-day operator; assembles packets, reviews narrative drafts, submits PAs, tracks status. Cannot modify payer rules. |
| **Clinic Admin** | Manages provider accounts, user permissions, tenant settings, audit logs. Cannot submit PAs or draft narratives. |

## How does it work?

### End-to-end user journey

1. **Look up the rule.** A specialist opens AuthPilot and searches for a payer plan and procedure code. The system returns the exact document checklist, medical-necessity criteria, and submission method required by that plan. *Time: under 30 seconds.*
2. **Assemble the packet.** AuthPilot pulls the relevant clinical notes, lab results, imaging reports, and history from the EHR via FHIR R4, maps each document to the payer requirement it satisfies, and flags any gaps. The specialist reviews, fills the gaps, and approves.
3. **Draft the narrative.** With one click, the AI agent drafts a medical-necessity letter grounded in payer-specific clinical guidelines, with citations. The specialist reviews, edits if needed, and approves.
4. **Submit.** The system submits the packet to the clearinghouse via REST (with fax as a fallback) and records the clearinghouse reference. A status-update agent polls the clearinghouse every 4 hours and accepts webhook callbacks for instant updates.
5. **Track SLA.** Every PA appears on the worklist dashboard, sorted by days remaining before the payer deadline. Warnings fire at 5 days; breach notifications at 7.
6. **Appeal if denied.** When a denial comes back, the AI agent drafts an appeal letter that addresses each denial reason with supporting clinical evidence. The billing manager reviews and submits.

### Workflow diagram

```
                              ┌──────────────────────┐
   Billing Manager /  ──────► │   Payer Rule Library │
   PA Specialist              │  (search by payer,   │
                              │  plan, CPT)          │
                              └──────────┬───────────┘
                                         │ requirements
                                         ▼
   ┌──────────┐  FHIR R4 pull  ┌──────────────────────┐
   │   EHR    │ ─────────────► │  Packet Assembly     │
   │ (FHIR)   │                │  (gap detection)    │
   └──────────┘                └──────────┬───────────┘
                                         │ assembled packet
                                         ▼
                              ┌──────────────────────┐
                              │  Narrative Drafting   │
                              │  (LLM + RAG,         │
                              │   cited guidelines)  │
                              └──────────┬───────────┘
                                         │ approved draft
                                         ▼
                              ┌──────────────────────┐
                              │  Submission + Status  │ ◄── clearinghouse
                              │  (REST + fax + poll  │     REST + webhook
                              │   + webhook)         │
                              └──────────┬───────────┘
                                         │ status events
                                         ▼
   ┌─────────────┐                 ┌──────────────────────┐
   │  Worklist   │ ◄──────────────► │  SLA + Notifications │
   │  Dashboard  │  SSE stream     │  (in-app + email)    │
   └─────────────┘                 └──────────────────────┘
                                         │ denial
                                         ▼
                              ┌──────────────────────┐
                              │  Appeal Drafting      │
                              │  (per-reason evidence)│
                              └──────────────────────┘
```

## Design principles

AuthPilot is built to five non-negotiable principles, ratified in the project constitution:

1. **Spec-first development.** Every feature is a written spec; code, tests, and documentation are generated from and validated against it.
2. **Clean architecture and DDD.** Bounded contexts (`Payer Rules`, `Packet Assembly`, `Submission & Tracking`, `Appeals`, `Reporting`) own their data; dependencies point strictly inward. Cross-context work happens through events.
3. **Quality gates are non-negotiable.** p95 read < 200ms, write < 400ms, AI first-token < 1.5s, 99.9% availability during business hours. Tenant-isolation tests in CI with zero violations permitted. AI eval thresholds gate every release.
4. **HIPAA-aligned security and compliance.** Multi-tenant row-level security on every table. Append-only, tamper-evident audit trail. PHI redaction before every model call. Output safety guardrails on every AI draft. Prompt-injection defense and PII checks at every interaction.
5. **AI quality and observability.** Every AI output is grounded with citations. Human-in-the-loop checkpoints for high-impact actions. Every LLM call is traced (tokens, cost, latency, outcome) for audit and continuous improvement.

## Tech stack

| Layer | Technology | Why |
|---|---|---|
| **Backend API** | Java 21 + Spring Boot 3.x | Mature ecosystem; first-class Hibernate for RLS; ArchUnit enforces bounded contexts in CI. |
| **AI Service** | Python 3.12 + FastAPI + LangChain + pgvector + Ragas | LangChain + pgvector for retrieval-augmented generation; Ragas is the standard eval harness for groundedness, faithfulness, and answer relevance. |
| **Frontend** | Next.js 15 (App Router) + React 19 + Tailwind + shadcn/ui | Server components and streaming for the worklist dashboard; shadcn provides accessible primitives for clinical workflows. |
| **Storage** | PostgreSQL + pgvector, Redis | One database for transactional data and embeddings; Redis for hot payer-rule cache and sessions. |
| **Messaging** | Azure Service Bus | Durable async events between bounded contexts; per-`pa_id` ordering via sessions. |
| **Observability** | OpenTelemetry, daily-rotated NDJSON logs, Grafana, App Insights | Constitution-mandated observability; full token + cost + latency tracking for AI calls. |
| **Deployment** | Docker, Kubernetes (AKS), Helm, Terraform | Cloud-first on Azure; portable to AWS/GCP. |

## Multi-tenant isolation

AuthPilot is multi-tenant SaaS. Every table carries a `tenant_id` column. Two enforcement layers:

- **Postgres row-level security (RLS)** is the canonical boundary. The RLS policies in the database migrations read a session variable `app.current_tenant` (set on every JDBC connection by a Hibernate `StatementInspector`) and reject any row whose tenant id does not match.
- **Hibernate `@Filter`** adds a defense-in-depth layer at the JPA level. Every entity in every bounded context declares the filter; the request filter activates it per request.

Tenant-isolation integration tests run in CI on every PR; zero cross-tenant reads are permitted (success criterion SC-008).

## AI safety

AuthPilot uses large language models for narrative and appeal drafting. The AI surface is wrapped in a five-layer safety net:

1. **PHI redaction** (Presidio + custom regex for SSN, MRN, NPI, phone) before every model call. Raw clinical text never leaves the trusted zone.
2. **Structured retrieval** from a curated `guideline_chunk` table. The LLM can only cite chunks that were actually retrieved; fabricated citations are detectable.
3. **Ragas eval gate.** Every draft is scored for groundedness, faithfulness, and answer relevance before it is shown to the user. Drafts below threshold are regenerated with tightened context.
4. **Output safety guardrail.** A regex + classifier checks for fabricated PMIDs, dangerous advice, and residual PHI. Blocked drafts are never returned.
5. **Human-in-the-loop.** Drafts are returned in `awaiting_review` status. A user must explicitly approve, reject, or request revision before the draft is attached to a submission. The user decision is recorded so SC-003 (accept rate) can be tracked over time.

## Compliance and audit

- **HIPAA-aligned controls.** BAA-covered; PHI handling; append-only audit trail with a hash chain.
- **10-year retention.** Completed PAs, audit records, and AI interaction logs are retained for 10 years from the close date (configurable per tenant). Purged records leave a deletion-evidence hash.
- **Tamper-evident audit.** Audit rows are append-only at the database level (BEFORE UPDATE/DELETE triggers raise an exception). Every row carries a `row_hash` linked to the prior row's hash.
- **PR traceability.** Every PR references the relevant `FR-###` and `SC-###` IDs from the spec. The constitution enforces this in governance.

## How to use it

### Quickstart for developers

```bash
git clone <repo>
cd AuthPilot
make quickstart-up       # Postgres, Redis, Service Bus emulator, clearinghouse stub, mailcatcher
make db-migrate          # apply Flyway migrations
make quickstart-seed     # seed tenants + users
make quickstart-load-rules  # load payer-rule fixtures
export TOKEN=$(make quickstart-token SCOPE=billing-manager)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/v1/payer-rules
```

### Day-to-day operations

The full validation harness lives in `specs/001-prior-auth-automation/quickstart.md` and includes ten end-to-end scenarios (V1–V10) covering the rule library, packet assembly, narrative drafting, submission, status tracking, worklist, tenant isolation, optimistic locking, rule approval, and notification fan-out.

## What is in scope for v1

- Three personas (billing manager, prior-auth specialist, clinic admin) with role-based access control.
- Payer rule library with risk-classified change approval (auto-apply low risk, require approval for high risk).
- FHIR R4 (US Core) pull-based EHR integration.
- LLM-drafted medical-necessity narratives with citations and Ragas eval gate.
- LLM-drafted denial appeals.
- Submission via single clearinghouse REST API, with fax as a fallback.
- Polling (4h default) and webhook status tracking.
- Worklist dashboard with real-time SLA state and in-app + email notifications.
- Multi-tenant isolation with RLS, audit trail, 10-year retention.

## What is out of scope for v1

- Mobile applications (responsive web only).
- On-premises self-hosting (cloud-first).
- Localization beyond English (architecture is i18n-ready; not localized at launch).
- Direct payer-portal integrations (the clearinghouse abstracts these away).
- SMS notifications (in-app + email only at launch).

## Success criteria (measurable)

| ID | Target |
|---|---|
| SC-001 | Look up payer requirements in under 30 seconds. |
| SC-002 | Auto-assembled packets reduce manual assembly time by ≥ 70%. |
| SC-003 | AI narratives accepted (with minor or no edits) ≥ 80% of the time. |
| SC-004 | Submission + status agent reduces PA follow-up hours by ≥ 50%. |
| SC-005 | Appeal drafts address denial reasons correctly ≥ 90% of the time. |
| SC-006 | Dashboard reflects status events within 5 seconds. |
| SC-007 | 99.9% availability during business hours (06:00–22:00 US/Eastern, Mon–Fri). |
| SC-008 | Tenant-isolation tests in CI: zero violations. |
| SC-009 | Status updates from clearinghouse → dashboard within 5 minutes (p95). |

## Glossary

- **PA (Prior Authorization)**: Approval from a health insurer required before a procedure, medication, or imaging study is performed.
- **Payer**: The insurance company (e.g., BCBS, UnitedHealthcare, Aetna).
- **Clearinghouse**: An intermediary that routes PAs to multiple payers via a single integration.
- **FHIR R4 (US Core)**: The standard API for exchanging clinical data. US Core is the US-specific implementation guide.
- **RAG (Retrieval-Augmented Generation)**: An AI pattern in which the model is given relevant documents (retrieved from a knowledge base) as context, rather than relying solely on its training.
- **Ragas**: An open-source evaluation framework for RAG systems. Scores groundedness, faithfulness, and answer relevance.
- **RLS (Row-Level Security)**: A Postgres feature that restricts which rows a query can return based on a session variable or expression.
- **MUST principle**: A normative statement in the constitution that is non-negotiable.
- **CPT code**: A medical procedure code (Current Procedural Terminology) used by payers to identify what is being requested.

## Contact and support

- **Repository**: internal AuthPilot
- **Spec / plan / tasks**: `specs/001-prior-auth-automation/`
- **Runtime guidance for agents**: `AGENTS.md`
- **Architecture overview**: `docs/architecture.md`
- **Runbooks**: `docs/runbooks/`
