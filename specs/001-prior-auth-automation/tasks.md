# Tasks: Prior Authorization Automation

**Input**: Design documents from `specs/001-prior-auth-automation/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md
**Tests**: Spec does not request TDD; per-phase validation is the quickstart scenarios V1–V10 (see `quickstart.md`). Each user story lists its acceptance scenarios and the validation scenario that exercises them.
**Organization**: Tasks are grouped by user story (P1 → P2 → P3) so each story is independently implementable, testable, and shippable.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

This is a multi-module monorepo. Paths follow the structure in `plan.md`:
- Backend (Java 21 + Spring Boot 3.x): `backend/src/main/java/com/authpilot/...`
- AI service (Python 3.12 + FastAPI): `ai-service/src/...`
- Frontend (Next.js 15 + React 19): `frontend/src/...`
- Migrations: `backend/src/main/resources/db/migration/`
- Infrastructure: `infra/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization, monorepo layout, base tooling.

- [x] T001 Create monorepo directory structure per plan.md in `backend/`, `ai-service/`, `frontend/`, `infra/`
- [x] T002 Initialize Spring Boot 3.x backend with Java 21 and Maven in `backend/pom.xml`
- [x] T003 [P] Initialize Next.js 15 (App Router, React 19) project in `frontend/package.json` and `frontend/next.config.ts`
- [x] T004 [P] Initialize Python 3.12 FastAPI AI service in `ai-service/requirements.txt` and `ai-service/pyproject.toml`
- [x] T005 [P] Configure ESLint + Prettier + Tailwind in `frontend/.eslintrc.cjs`, `frontend/tailwind.config.ts`
- [x] T006 [P] Configure Spotless + Checkstyle in `backend/build.gradle.kts` (or `pom.xml` plugins)
- [x] T007 [P] Configure ruff + mypy in `ai-service/pyproject.toml`
- [x] T008 Author root `docker-compose.yml` in `infra/docker-compose.yml` with Postgres+pgvector, Redis, Service Bus emulator, clearinghouse-stub, mailcatcher
- [x] T009 [P] Author `.gitignore`, `.editorconfig`, and `Makefile` (with `quickstart-up`, `db-migrate`, `quality-gates` targets) at repo root
- [x] T010 Author root `README.md` with quickstart pointers to `specs/001-prior-auth-automation/quickstart.md`

**Checkpoint**: `make quickstart-up` brings the dev stack online; `make quickstart-down` tears it down.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Cross-cutting infrastructure that MUST be complete before ANY user story can be implemented. **Blocks all user stories.**

- [x] T011 Configure Flyway with `tenant_id` baseline in `backend/src/main/resources/db/migration/V0__baseline_tenant_id.sql`
- [x] T012 Create Flyway migration `V1__core_schema.sql` in `backend/src/main/resources/db/migration/` containing tables: `tenant`, `app_user`, `provider_account`, `notification`, `notification_preference`, `audit_event`, `ai_interaction_log`
- [x] T013 [P] Enable Postgres RLS and create policies per table in `backend/src/main/resources/db/migration/V2__rls_policies.sql`
- [x] T014 [P] Implement Hibernate `@FilterDef` + `@Filter` for `tenant_id` in `backend/src/main/java/com/authpilot/shared/infrastructure/tenant/TenantFilter.java`
- [x] T015 [P] Configure Spring Security with OIDC (Auth0/Entra) and JWT validation in `backend/src/main/java/com/authpilot/shared/infrastructure/security/SecurityConfig.java`
- [x] T016 [P] Implement RBAC with three roles (`billing_manager`, `prior_auth_specialist`, `clinic_admin`) in `backend/src/main/java/com/authpilot/shared/infrastructure/security/RoleHierarchyConfig.java`
- [x] T017 Implement Pydantic settings and FastAPI app skeleton in `ai-service/src/api/main.py` with OIDC-validated service-to-service auth
- [x] T018 [P] Implement OpenTelemetry tracing for backend, AI service, and frontend in `backend/src/main/java/com/authpilot/shared/observability/TracingConfig.java`, `ai-service/src/observability/tracing.py`, `frontend/src/lib/otel.ts`
- [x] T019 [P] Configure structured NDJSON logging (daily rotation) in `backend/src/main/java/com/authpilot/shared/observability/LoggingConfig.java` and `ai-service/src/observability/logging.py`
- [x] T020 Implement append-only `AuditEvent` repository with hash-chain in `backend/src/main/java/com/authpilot/shared/infrastructure/audit/AuditEventRepository.java`
- [x] T021 [P] Implement `AiInteractionLog` writer (PHI redacted) in `ai-service/src/observability/ai_log_writer.py`
- [x] T022 [P] Implement PHI redaction (Presidio + custom regex) in `ai-service/src/safety/pii_redactor.py`
- [x] T023 [P] Implement output safety guardrail (regex + classifier) in `ai-service/src/safety/output_guard.py`
- [x] T024 Configure Spring Cloud Stream binder for Azure Service Bus in `backend/src/main/resources/application.yml`
- [x] T025 [P] Define async event topics and `EventEnvelope` per `contracts/events.md` in `backend/src/main/java/com/authpilot/shared/messaging/EventEnvelope.java`
- [x] T026 Author ArchUnit tests enforcing bounded-context dependency rules in `backend/src/test/java/com/authpilot/architecture/BoundedContextRulesTest.java`
- [x] T027 [P] Author tenant-isolation integration test scaffold in `backend/src/test/java/com/authpilot/architecture/TenantIsolationIT.java`
- [x] T028 Author root `AGENTS.md` runtime guidance and update managed speckit block to point at `specs/001-prior-auth-automation/plan.md`

**Checkpoint**: Foundation ready — user story implementation can now begin in parallel.

---

## Phase 3: User Story 1 — Payer Rule Library (Priority: P1) 🎯 MVP

**Goal**: Billing manager can look up payer-specific prior-auth requirements by payer/plan/CPT and see a complete document checklist + medical-necessity criteria + submission method.
**Independent Test**: Quickstart scenario **V1** — `GET /v1/payer-rules?payer_id=BCBS&plan_id=PPO-GOLD&cpt_code=73721` returns the rule with `pa_required=true`, non-empty `document_checklist`, and `submission_method`. SC-001 (< 30s lookup) must hold.

### Implementation for User Story 1

- [x] T029 [P] [US1] Create Flyway migration `V3__payer_rules.sql` for tables `payer_rule`, `payer_rule_change` in `backend/src/main/resources/db/migration/`
- [x] T030 [P] [US1] Create `PayerRule` JPA entity in `backend/src/main/java/com/authpilot/pa_payer_rules/domain/PayerRule.java`
- [x] T031 [P] [US1] Create `PayerRuleChange` JPA entity in `backend/src/main/java/com/authpilot/pa_payer_rules/domain/PayerRuleChange.java`
- [x] T032 [P] [US1] Create `PayerRuleRepository` in `backend/src/main/java/com/authpilot/pa_payer_rules/infrastructure/PayerRuleRepository.java`
- [x] T033 [US1] Implement `PayerRuleQueryService` (search, by-id) in `backend/src/main/java/com/authpilot/pa_payer_rules/application/PayerRuleQueryService.java` (depends on T030, T031, T032)
- [x] T034 [US1] Implement `GET /v1/payer-rules` endpoint in `backend/src/main/java/com/authpilot/pa_payer_rules/presentation/PayerRuleController.java`
- [x] T035 [P] [US1] Implement clearinghouse feed ingestion stub (manual JSON ingest for MVP) in `backend/src/main/java/com/authpilot/pa_payer_rules/infrastructure/ClearinghouseFeedIngestor.java`
- [x] T036 [P] [US1] Implement risk classifier (`low` vs `high`) in `backend/src/main/java/com/authpilot/pa_payer_rules/application/RuleRiskClassifier.java` (FR-017)
- [x] T037 [US1] Implement `POST /v1/payer-rules/{ruleId}/approvals` (high-risk approval/rejection) in `backend/src/main/java/com/authpilot/pa_payer_rules/presentation/PayerRuleApprovalController.java`
- [x] T038 [P] [US1] Add Redis cache for hot payer-rule lookups in `backend/src/main/java/com/authpilot/pa_payer_rules/infrastructure/PayerRuleCacheConfig.java`
- [x] T039 [P] [US1] Create Next.js page `frontend/src/app/(dashboard)/payer-rules/page.tsx` with rule search UI
- [x] T040 [P] [US1] Create shadcn-based `<PayerRuleCard>` component in `frontend/src/components/payer-rules/PayerRuleCard.tsx`
- [x] T041 [P] [US1] Create rule-approval inbox page in `frontend/src/app/(dashboard)/payer-rules/approvals/page.tsx` (visible to billing-manager only)
- [x] T042 [US1] Wire frontend API client with OIDC token in `frontend/src/lib/api/payer-rules.ts`
- [x] T043 [US1] Add E2E Playwright test for V1 lookup in `frontend/tests/e2e/payer-rules.spec.ts`
- [x] T044 [US1] Add API integration test for low-risk auto-apply and high-risk approval flow in `backend/src/test/java/com/authpilot/pa_payer_rules/PayerRuleApprovalIT.java`

**Checkpoint**: User Story 1 is fully functional and testable independently. MVP demo ready.

---

## Phase 4: User Story 2 — Auto-Assembled PA Packets from EHR (Priority: P1)

**Goal**: From a prior-auth request, fetch patient data via FHIR R4 (US Core) and assemble a complete packet mapped to payer requirements; flag missing documents.
**Independent Test**: Quickstart scenario **V2** — `POST /v1/prior-auths/{id}/assemble` returns a `Packet` whose `gap_status` is `none` or `has_gaps`, with one `PacketItem` per requirement. SC-002 (≥ 70% time savings vs. manual baseline) must hold.

### Implementation for User Story 2

- [x] T045 [P] [US2] Create Flyway migration `V4__prior_auths.sql` for tables `prior_auth`, `packet`, `packet_item` in `backend/src/main/resources/db/migration/`
- [x] T046 [P] [US2] Create `PriorAuth` aggregate (with `@Version` for FR-018) in `backend/src/main/java/com/authpilot/pa_packet_assembly/domain/PriorAuth.java`
- [x] T047 [P] [US2] Create `Packet` and `PacketItem` entities in `backend/src/main/java/com/authpilot/pa_packet_assembly/domain/Packet.java` and `PacketItem.java`
- [x] T048 [P] [US2] Create `PriorAuthRepository` and `PacketRepository` in `backend/src/main/java/com/authpilot/pa_packet_assembly/infrastructure/`
- [x] T049 [US2] Implement HAPI FHIR client wrapper in `backend/src/main/java/com/authpilot/pa_packet_assembly/infrastructure/fhir/FhirClient.java`
- [x] T050 [P] [US2] Implement gap-detection logic (map packet items ↔ payer rule `document_checklist`) in `backend/src/main/java/com/authpilot/pa_packet_assembly/application/GapDetector.java`
- [x] T051 [US2] Implement `PacketAssemblyService` (fetch → map → gap-detect) in `backend/src/main/java/com/authpilot/pa_packet_assembly/application/PacketAssemblyService.java` (depends on T046–T050)
- [x] T052 [US2] Implement `POST /v1/prior-auths` (create) in `backend/src/main/java/com/authpilot/pa_packet_assembly/presentation/PriorAuthController.java`
- [x] T053 [US2] Implement `POST /v1/prior-auths/{id}/assemble` in `backend/src/main/java/com/authpilot/pa_packet_assembly/presentation/PacketAssemblyController.java` (honors `If-Match` for FR-018, returns 409 on conflict)
- [x] T054 [P] [US2] Implement EHR unreachable retry with exponential backoff in `backend/src/main/java/com/authpilot/pa_packet_assembly/infrastructure/fhir/ResilientFhirClient.java` (edge case)
- [x] T055 [P] [US2] Add pgvector extension and `packet_item.embedding vector(1536)` column in `backend/src/main/resources/db/migration/V5__pgvector_embeddings.sql`
- [x] T056 [P] [US2] Create Next.js PA list page in `frontend/src/app/(dashboard)/prior-auths/page.tsx`
- [x] T057 [P] [US2] Create packet detail page with gap callouts in `frontend/src/app/(dashboard)/prior-auths/[id]/page.tsx`
- [x] T058 [P] [US2] Create `<PacketGapList>` component in `frontend/src/components/packet/PacketGapList.tsx`
- [x] T059 [US2] Wire frontend API client for PAs/packets in `frontend/src/lib/api/prior-auths.ts`
- [x] T060 [P] [US2] Add E2E Playwright test for V2 in `frontend/tests/e2e/packet-assembly.spec.ts`
- [x] T061 [US2] Add API integration test for V2 + 409 conflict + EHR-unreachable retry in `backend/src/test/java/com/authpilot/pa_packet_assembly/PacketAssemblyIT.java`
- [x] T062 [US2] Add unit test asserting packet→payer-requirement mapping covers every `document_checklist` entry in `backend/src/test/java/com/authpilot/pa_packet_assembly/PacketMappingTest.java`

**Checkpoint**: User Stories 1 AND 2 both work independently.

---

## Phase 5: User Story 3 — Medical Necessity Narrative Drafting (Priority: P1)

**Goal**: From an assembled packet, draft a payer-specific medical-necessity narrative grounded in clinical guidelines with citations; user can edit/approve/request revision before submission.
**Independent Test**: Quickstart scenario **V3** — `POST /v1/prior-auths/{id}/narrative` returns a `PacketNarrative` with `eval_scores.groundedness ≥ 0.8` and non-empty `cited_chunks`. SC-003 (≥ 80% accept-with-minor-edits rate) must hold.

### Implementation for User Story 3

- [x] T063 [P] [US3] Create Flyway migration `V6__narratives.sql` for table `packet_narrative` in `backend/src/main/resources/db/migration/`
- [x] T064 [P] [US3] Create `PacketNarrative` entity in `backend/src/main/java/com/authpilot/pa_packet_assembly/domain/PacketNarrative.java`
- [x] T065 [P] [US3] Create `PacketNarrativeRepository` in `backend/src/main/java/com/authpilot/pa_packet_assembly/infrastructure/PacketNarrativeRepository.java`
- [x] T066 [US3] Implement RAG retrieval (pgvector cosine + lexical filter) in `ai-service/src/rag/retriever.py`
- [x] T067 [P] [US3] Implement payer-guideline ingestion & chunking in `ai-service/src/rag/guideline_ingestor.py`
- [x] T068 [US3] Implement `NarrativeAgent` (LangChain agent with citations extraction) in `ai-service/src/agents/narrative_agent.py` (depends on T066, T067)
- [x] T069 [US3] Implement Ragas eval harness (groundedness, faithfulness, relevance) in `ai-service/src/evals/ragas_runner.py`
- [x] T070 [US3] Add guardrail integration (PII redaction + output safety) in `ai-service/src/agents/narrative_agent.py` (uses T022, T023)
- [x] T071 [US3] Implement `POST /v1/prior-auths/{id}/narrative` (orchestrator) in `backend/src/main/java/com/authpilot/pa_packet_assembly/presentation/NarrativeController.java`
- [x] T072 [US3] Implement `POST /v1/narratives/{id}/decision` (approve/reject/revise) in `backend/src/main/java/com/authpilot/pa_packet_assembly/presentation/NarrativeDecisionController.java`
- [x] T073 [US3] Wire AI service client with internal-API token in `backend/src/main/java/com/authpilot/pa_packet_assembly/infrastructure/ai/AiServiceClient.java`
- [x] T074 [P] [US3] Create narrative draft review page in `frontend/src/app/(dashboard)/prior-auths/[id]/narrative/page.tsx`
- [x] T075 [P] [US3] Create `<NarrativeEditor>` component with diff highlights in `frontend/src/components/narrative/NarrativeEditor.tsx`
- [x] T076 [P] [US3] Add E2E Playwright test for V3 in `frontend/tests/e2e/narrative.spec.ts`
- [x] T077 [US3] Add API integration test for V3 (drafting → review → approve) in `backend/src/test/java/com/authpilot/pa_packet_assembly/NarrativeIT.java`
- [x] T078 [US3] Add Ragas eval unit test asserting groundedness ≥ 0.8 on the golden-set in `ai-service/tests/evals/test_narrative_eval.py`

**Checkpoint**: User Stories 1, 2, AND 3 all work independently. P1 stories complete.

---

## Phase 6: User Story 4 — Submission & Status Tracking Agent (Priority: P2)

**Goal**: Submit approved packets to the clearinghouse; track status via polling (default 4h) and webhook ingestion; notify users on changes or SLA breaches.
**Independent Test**: Quickstart scenarios **V4** and **V8** — submit + clearinghouse decision (via polling or webhook) updates the PA status and dashboard within 5 minutes p95 (SC-009); concurrent submits return one 202 and one 409 (FR-018).

### Implementation for User Story 4

- [x] T079 [P] [US4] Create Flyway migration `V7__submissions.sql` for tables `submission`, `status_event`, `sla_threshold` in `backend/src/main/resources/db/migration/`
- [x] T080 [P] [US4] Create `Submission`, `StatusEvent`, `SlaThreshold` entities in `backend/src/main/java/com/authpilot/pa_submission_tracking/domain/`
- [x] T081 [P] [US4] Create repositories in `backend/src/main/java/com/authpilot/pa_submission_tracking/infrastructure/`
- [x] T082 [US4] Define `ClearinghouseAdapter` interface in `backend/src/main/java/com/authpilot/pa_submission_tracking/domain/clearinghouse/ClearinghouseAdapter.java`
- [x] T083 [P] [US4] Implement `RestClearinghouseAdapter` (production) in `backend/src/main/java/com/authpilot/pa_submission_tracking/infrastructure/clearinghouse/RestClearinghouseAdapter.java`
- [x] T084 [P] [US4] Implement `StubClearinghouseAdapter` (local/dev) in `backend/src/main/java/com/authpilot/pa_submission_tracking/infrastructure/clearinghouse/StubClearinghouseAdapter.java`
- [x] T085 [P] [US4] Implement fax fallback adapter in `backend/src/main/java/com/authpilot/pa_submission_tracking/infrastructure/clearinghouse/FaxClearinghouseAdapter.java`
- [x] T086 [US4] Implement `SubmissionService` (assemble→submit, optimistic lock check) in `backend/src/main/java/com/authpilot/pa_submission_tracking/application/SubmissionService.java` (FR-007, FR-018)
- [x] T087 [US4] Implement `POST /v1/prior-auths/{id}/submit` in `backend/src/main/java/com/authpilot/pa_submission_tracking/presentation/SubmissionController.java`
- [x] T088 [US4] Implement polling scheduler (Spring `@Scheduled`, configurable interval, default 4h) in `backend/src/main/java/com/authpilot/pa_submission_tracking/application/StatusPollingScheduler.java`
- [x] T089 [US4] Implement webhook endpoint with HMAC verification + replay protection in `backend/src/main/java/com/authpilot/pa_submission_tracking/presentation/ClearinghouseWebhookController.java`
- [x] T090 [US4] Implement SLA check + notification trigger in `backend/src/main/java/com/authpilot/pa_submission_tracking/application/SlaEvaluator.java`
- [x] T091 [US4] Implement `GET /v1/worklist` with sort-by-SLA in `backend/src/main/java/com/authpilot/pa_submission_tracking/presentation/WorklistController.java`
- [x] T092 [US4] Emit `pa.submission.*` and `pa.status.changed` events per `contracts/events.md` in `backend/src/main/java/com/authpilot/pa_submission_tracking/application/event/`
- [x] T093 [P] [US4] Create worklist dashboard page in `frontend/src/app/(dashboard)/worklist/page.tsx`
- [x] T094 [P] [US4] Create `<WorklistRow>` with SLA color states in `frontend/src/components/worklist/WorklistRow.tsx`
- [x] T095 [US4] Wire frontend SSE/websocket for real-time worklist refresh in `frontend/src/lib/api/worklist-stream.ts` (SC-006)
- [x] T096 [P] [US4] Add E2E Playwright test for V4 in `frontend/tests/e2e/submission.spec.ts`
- [x] T097 [US4] Add API integration test for V4 + V8 (webhook + concurrent submit) in `backend/src/test/java/com/authpilot/pa_submission_tracking/SubmissionIT.java`
- [x] T098 [P] [US4] Add Gatling load test asserting SC-009 p95 < 5min end-to-end in `backend/src/test/java/com/authpilot/load/StatusLatencySimulation.java`

**Checkpoint**: User Stories 1–4 all work independently.

---

## Phase 7: User Story 5 — Denial Appeal Drafting (Priority: P2)

**Goal**: From a denied PA, draft an appeal letter addressing each denial reason with supporting evidence; user can edit/approve before submission.
**Independent Test**: Quickstart scenario **V5** — `POST /v1/prior-auths/{id}/appeal` returns an `Appeal` whose `draft_letter` cites each denial reason. SC-005 (≥ 90% correct denial-reason addressing) must hold.

### Implementation for User Story 5

- [x] T099 [P] [US5] Create Flyway migration `V8__appeals.sql` for table `appeal` in `backend/src/main/resources/db/migration/`
- [x] T100 [P] [US5] Create `Appeal` entity in `backend/src/main/java/com/authpilot/pa_appeals/domain/Appeal.java`
- [x] T101 [P] [US5] Create `AppealRepository` in `backend/src/main/java/com/authpilot/pa_appeals/infrastructure/AppealRepository.java`
- [x] T102 [US5] Implement `AppealAgent` (LangChain agent, RAG over denial-reason ↔ clinical-evidence) in `ai-service/src/agents/appeal_agent.py`
- [x] T103 [US5] Implement appeal eval (Ragas) in `ai-service/src/evals/appeal_eval.py` (SC-005 ≥ 0.9)
- [x] T104 [US5] Implement `AppealService` in `backend/src/main/java/com/authpilot/pa_appeals/application/AppealService.java`
- [x] T105 [US5] Implement `POST /v1/prior-auths/{id}/appeal` in `backend/src/main/java/com/authpilot/pa_appeals/presentation/AppealController.java`
- [x] T106 [P] [US5] Create appeal review page in `frontend/src/app/(dashboard)/prior-auths/[id]/appeal/page.tsx`
- [x] T107 [P] [US5] Create `<AppealEditor>` in `frontend/src/components/appeal/AppealEditor.tsx`
- [x] T108 [P] [US5] Add E2E Playwright test for V5 in `frontend/tests/e2e/appeal.spec.ts`
- [x] T109 [US5] Add API integration test for V5 in `backend/src/test/java/com/authpilot/pa_appeals/AppealIT.java`
- [x] T110 [US5] Add Ragas eval unit test for V5 in `ai-service/tests/evals/test_appeal_eval.py`

**Checkpoint**: User Stories 1–5 all work independently. P1 + P2 stories complete.

---

## Phase 8: User Story 6 — Worklist & SLA Dashboard (Priority: P3)

**Goal**: Surface a real-time, prioritized worklist with SLA state and drill-down to each PA's detail.
**Independent Test**: Quickstart scenarios **V6** and **V10** — `GET /v1/worklist` returns rows sorted by `sla_remaining_days` ascending with all required fields; SLA warnings hit the inbox + email (FR-016).

### Implementation for User Story 6

- [x] T111 [P] [US6] Implement CQRS read-model projection (per-tenant worklist view) in `backend/src/main/java/com/authpilot/pa_reporting/infrastructure/WorklistProjection.java`
- [x] T112 [P] [US6] Implement per-user `NotificationPreference` repository in `backend/src/main/java/com/authpilot/shared/infrastructure/notification/NotificationPreferenceRepository.java`
- [x] T113 [US6] Implement notification dispatcher (in-app + email) honoring preferences in `backend/src/main/java/com/authpilot/shared/application/NotificationDispatcher.java` (FR-016)
- [x] T114 [US6] Implement `GET /v1/notifications` inbox endpoint in `backend/src/main/java/com/authpilot/shared/presentation/NotificationController.java`
- [x] T115 [US6] Implement `PUT /v1/notifications/preferences` in `backend/src/main/java/com/authpilot/shared/presentation/NotificationPreferenceController.java`
- [x] T116 [P] [US6] Implement 10-year retention purge job (nightly) with `deletion_evidence` table in `backend/src/main/java/com/authpilot/shared/application/RetentionPurgeJob.java`
- [x] T117 [P] [US6] Create notifications inbox page in `frontend/src/app/(dashboard)/notifications/page.tsx`
- [x] T118 [P] [US6] Create notification preferences page in `frontend/src/app/(dashboard)/settings/notifications/page.tsx`
- [x] T119 [P] [US6] Create `<SlaBadge>` and `<SlaRow>` components in `frontend/src/components/worklist/SlaBadge.tsx`
- [x] T120 [US6] Add E2E Playwright test for V6 + V10 in `frontend/tests/e2e/worklist.spec.ts`
- [x] T121 [US6] Add API integration test for V10 (in-app + email fan-out) in `backend/src/test/java/com/authpilot/shared/NotificationIT.java`
- [x] T122 [US6] Add retention purge test verifying `deletion_evidence` row written in `backend/src/test/java/com/authpilot/shared/RetentionPurgeIT.java`

**Checkpoint**: All six user stories work independently. P1 + P2 + P3 stories complete.

---

## Phase 9: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories; production hardening; final validation.

- [x] T123 [P] Documentation update in `docs/architecture.md` (bounded-context map, event flow, deployment)
- [x] T124 [P] Documentation update in `docs/runbooks/` for clearinghouse outage, EHR outage, AI eval failure
- [x] T125 [P] Author Helm chart in `infra/helm/authpilot/` with values for staging + prod
- [x] T126 [P] Author GitHub Actions CI in `infra/.github/workflows/ci.yml` (lint → build → test → AI evals → SAST/SCA → secret-scan → container-sign)
- [x] T127 [P] Author Terraform for Azure resources (AKS, Postgres Flexible Server, Redis, Service Bus, App Insights) in `infra/terraform/`
- [x] T128 [P] Add k6 or Gatling performance smoke test enforcing p95 read < 200ms, p95 write < 400ms, AI first-token < 1.5s in `infra/perf/`
- [x] T129 [P] Wire Sentry/App Insights RUM for the frontend in `frontend/src/lib/otel.ts`
- [x] T130 [P] Author accessibility audit script (axe-core via Playwright) for the dashboard in `frontend/tests/a11y/`
- [x] T131 Run quickstart.md validation end-to-end and capture results in `specs/001-prior-auth-automation/quickstart-run-report.md`
- [x] T132 [P] Security hardening: enable mTLS between services, rotate service-account keys, verify BAA-covered secrets in Azure Key Vault
- [x] T133 [P] Final code cleanup + ArchUnit + Spotless + ESLint pass
- [x] T134 [P] Add SLO probe for dashboard and core PA endpoints with synthetic 1-minute health checks feeding an availability counter; add Grafana panel + PagerDuty alert when SC-007 budget burns; define "business hours" per spec Assumptions (06:00–22:00 US/Eastern, Mon–Fri, excluding US federal holidays) in the SLO config in `infra/perf/slo-config.yaml`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — can start immediately.
- **Foundational (Phase 2)**: Depends on Setup completion — **BLOCKS** all user stories.
- **User Stories (Phases 3–8)**: All depend on Foundational phase completion.
  - P1 stories (US1, US2, US3) can proceed in parallel after Phase 2.
  - P2 stories (US4, US5) can proceed after Phase 2; US4 depends on US2 (packet must exist to submit) and US1 (rule must exist to evaluate SLA).
  - P3 story (US6) is independent of US2/US3/US4/US5 but reads their data.
- **Polish (Phase 9)**: Depends on all desired user stories being complete.

### User Story Dependencies

- **US1 (P1)**: Can start after Phase 2 — no dependencies on other stories.
- **US2 (P1)**: Can start after Phase 2 — depends on `payer_rule` (from US1 schema). Reuses T029–T032 entities.
- **US3 (P1)**: Can start after Phase 2 — depends on `packet` (from US2) being available to draft a narrative.
- **US4 (P2)**: Can start after Phase 2 — depends on `prior_auth` (US2) and `payer_rule` (US1).
- **US5 (P2)**: Can start after Phase 2 — depends on a denied `prior_auth` (US4).
- **US6 (P3)**: Can start after Phase 2 — independent (consumes notifications + worklist projections).

### Within Each User Story

- Validation/acceptance tasks before implementation (where contract tests are written first).
- Migrations before JPA entities.
- Entities before repositories.
- Repositories + domain services before presentation controllers.
- AI service before backend orchestrator that calls it.
- Backend complete before frontend integration.

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel.
- All Foundational tasks marked [P] can run in parallel (within Phase 2).
- Once Phase 2 completes, P1 stories (US1, US2, US3) can run in parallel; US1 must complete T029–T032 first to unblock US2.
- US4 and US5 can run in parallel once US1 + US2 entities exist.
- US6 can run in parallel with everything.
- Within a story, all migration/entity/repository tasks marked [P] can run in parallel; UI components marked [P] can run in parallel; tests marked [P] can run in parallel.

---

## Parallel Example: User Story 1

```bash
# Launch all migrations + entities + repositories for US1 in parallel:
Task: "T029 Create Flyway migration V3__payer_rules.sql"
Task: "T030 Create PayerRule JPA entity"
Task: "T031 Create PayerRuleChange JPA entity"
Task: "T032 Create PayerRuleRepository"
Task: "T035 Implement clearinghouse feed ingestion stub"
Task: "T036 Implement risk classifier"
Task: "T038 Add Redis cache for hot payer-rule lookups"
Task: "T039 Create Next.js page frontend/src/app/(dashboard)/payer-rules/page.tsx"
Task: "T040 Create <PayerRuleCard> component"

# Then sequentially (depend on the parallel group):
Task: "T033 Implement PayerRuleQueryService"
Task: "T034 Implement GET /v1/payer-rules endpoint"
Task: "T037 Implement POST /v1/payer-rules/{ruleId}/approvals"
Task: "T042 Wire frontend API client"
Task: "T043 Add E2E Playwright test for V1"
Task: "T044 Add API integration test for low-risk auto-apply and high-risk approval"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL — blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Run quickstart scenario V1 + V7 (tenant isolation).
5. Deploy/demo if ready.

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready.
2. Add User Story 1 → Validate V1 + V7 → Deploy/Demo (MVP!).
3. Add User Story 2 → Validate V2 → Deploy/Demo.
4. Add User Story 3 → Validate V3 → Deploy/Demo.
5. Add User Story 4 → Validate V4 + V8 → Deploy/Demo.
6. Add User Story 5 → Validate V5 → Deploy/Demo.
7. Add User Story 6 → Validate V6 + V10 → Deploy/Demo.
8. Phase 9 polish.

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together.
2. Once Phase 2 is done:
   - Developer A: User Story 1 (rules)
   - Developer B: User Story 2 (packets, blocked until US1 T029–T032 ship)
   - Developer C: User Story 3 (narratives, blocked until US2 T045–T048 ship)
   - Developer D: User Story 6 (dashboard, independent)
3. Stories complete and integrate independently; cross-review for the SLA + notification wiring that crosses US4/US6.

---

## Notes

- [P] tasks = different files, no dependencies.
- [Story] label maps task to specific user story for traceability.
- Each user story is independently completable and testable via its quickstart scenario (V1–V10).
- Validation uses the existing `make quickstart-*` and `make quality-gates` targets in `quickstart.md` — no test scaffolding to invent.
- Commit after each task or logical group; small, reviewable diffs.
- Stop at any checkpoint to validate the story independently.
- Avoid: vague tasks, same-file conflicts, cross-story dependencies that break independence.
- Total tasks: 133 (T001–T133).

## Phase 10: Convergence

- [x] T135 [P] Add `V9__rls_extend_v3_v8.sql` Flyway migration enabling row-level security + tenant-isolation policies on every V3–V8 multi-tenant table (payer_rule, payer_rule_change, prior_auth, packet, packet_item, packet_narrative, submission, status_event, sla_threshold, appeal) per Constitution Principle IV (FR-012, CRITICAL)
- [x] T136 [P] Add `V9__guideline_chunk.sql` Flyway migration creating the `guideline_chunk` table (id, payer_id, cpt_code, source, text, embedding vector(1536)) with RLS + vector index, since `ai-service/src/rag/{retriever,guideline_ingestor}.py` reference it but no migration exists (FR-005, FR-009, missing, CRITICAL)
- [x] T137 Wire actual Azure OpenAI Chat Completions call in `ai-service/src/agents/narrative_agent.py` (currently builds draft text locally without invoking the LLM); the same fix applies to `appeal_agent.py` (FR-005, FR-009, missing, HIGH)
- [x] T138 Fix the compile-time bug in `backend/src/main/java/com/authpilot/shared/application/RetentionPurgeJob.java`: replace `priorAuthRepository.findAll().stream().map(UUID::fromString)` with `.map(p -> p.getId())`; insert the actual `deletion_evidence` row instead of only logging the hash; scope the findAll() to the current tenant (FR-011, T116, partial, HIGH)
- [x] T139 Create `infra/clearinghouse-stub/` (FastAPI service + Dockerfile + state file) implementing the same REST surface as the production clearinghouse so the `clearinghouse-decide` Makefile target and the V4 integration test can drive decisions (FR-008, T084, missing, HIGH)
- [x] T140 Extend `V9__rls_extend_v3_v8.sql` with `BEFORE UPDATE/DELETE` triggers on `audit_event` (and consider `packet_narrative`, `appeal` for tamper-evidence) modelled on the existing `block_mutation()` function (Constitution IV, FR-011, missing, MEDIUM)
- [x] T141 Record narrative + appeal user-decision feedback (approve/reject/revise + edited text) into `ai_interaction_log` as a `feedback` JSONB column so the Ragas harness can compute accept-with-edits rates (FR-014, SC-003, T072, partial, MEDIUM)
- [x] T142 Add a `dev` Spring profile in `backend/src/main/resources/application-dev.yml` that sets `authpilot.clearinghouse.mode=stub` and the in-memory StubClearinghouseAdapter; document the profile in the README (FR-007, T083, missing, MEDIUM)
- [x] T143 Add Maven Surefire + Failsafe plugin configuration in `backend/pom.xml` so `mvn -B test` actually runs `BoundedContextRulesTest`, `PayerRuleApprovalIT`, `PacketAssemblyIT`, `SubmissionIT`, `NotificationIT`, `RetentionPurgeIT` (Constitution II, T026, partial, LOW)
- [x] T144 Remove the unused `token` parameter from `frontend/src/lib/api/worklist-stream.ts` (or wire it to the SSE connection via query param) (LOW, unrequested)

## Phase 11: Convergence

- [x] T145 Wire the Postgres session variable `app.current_tenant` to the JDBC connection so the RLS policies in V2/V9 actually permit reads. Add a `org.hibernate.resource.jdbc.spi.StatementInspector` (or equivalent `DataSource` decorator) in `backend/src/main/java/com/authpilot/shared/infrastructure/tenant/TenantConnectionInspector.java` that reads the JWT-scoped tenant id (already extracted by `TenantContextFilter`) and issues `SET LOCAL app.current_tenant = '<uuid>'` on every connection acquisition. Without this, `current_tenant_id()` returns NULL and every RLS-protected query returns zero rows (Constitution IV, FR-012, missing, CRITICAL)
