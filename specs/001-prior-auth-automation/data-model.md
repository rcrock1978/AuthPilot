# Data Model: Prior Authorization Automation

**Date**: 2026-07-03 | **Feature**: `001-prior-auth-automation`

This document defines the domain entities, fields, relationships, validation rules, and state transitions for AuthPilot's prior-authorization automation platform. It is consumed by the JPA entities (backend), the FastAPI pydantic models (AI service), and the frontend TypeScript types.

All tables include `tenant_id` (NOT NULL, indexed) and are protected by Postgres row-level security plus a Hibernate `@Filter` to enforce multi-tenant isolation (FR-012, SC-008).

## Bounded contexts

| Context | Purpose | Owns |
|---|---|---|
| `pa-payer-rules` | Insurance plan rules + ingestion + risk classification | `PayerRule`, `PayerRuleChange`, `PayerRuleApproval` |
| `pa-packet-assembly` | Pull EHR data, assemble packet, gap detection | `PriorAuth` (early lifecycle), `Packet`, `PacketItem`, `EhrFetchJob` |
| `pa-submission-tracking` | Submit to clearinghouse, poll/webhook status, SLA | `PriorAuth` (lifecycle from submitted), `Submission`, `StatusEvent`, `SlaThreshold` |
| `pa-appeals` | Denial reasoning, appeal drafting, submission | `Appeal`, `AppealItem` |
| `pa-reporting` | Aggregations, dashboards, exports | Read-model projections only |
| `shared` | Cross-cutting: tenants, users, audit, notifications, AI logs | `Tenant`, `User`, `Role`, `AuditEvent`, `Notification`, `NotificationPreference`, `AiInteractionLog` |

## Entities

### Tenant

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `name` | text NOT NULL | Practice name |
| `external_id` | text UNIQUE NOT NULL | IdP tenant id (Auth0/Entra) |
| `clearinghouse_account_ref` | text | Clearinghouse account id |
| `notification_sender_email` | text | From-address for outbound email |
| `retention_years` | smallint NOT NULL DEFAULT 10 | Per-tenant override; defaults to constitution-mandated 10 |
| `created_at` | timestamptz NOT NULL | |

### User

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL FK → tenant | |
| `external_id` | text NOT NULL | IdP subject claim |
| `email` | text NOT NULL | |
| `display_name` | text | |
| `role` | enum(`billing_manager`, `prior_auth_specialist`, `clinic_admin`) NOT NULL | FR-015 |
| `status` | enum(`active`, `invited`, `disabled`) | |
| `created_at` | timestamptz NOT NULL | |

UNIQUE (`tenant_id`, `external_id`).

### ProviderAccount (per-tenant)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL FK → tenant | |
| `npi` | text NOT NULL | National Provider Identifier |
| `legal_name` | text NOT NULL | |
| `payer_contracts` | jsonb | Per-payer contract metadata |
| `created_at` | timestamptz NOT NULL | |

UNIQUE (`tenant_id`, `npi`).

### PayerRule

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL FK → tenant | NULL-tenant for shared/global rules |
| `payer_id` | text NOT NULL | Clearinghouse payer id |
| `plan_id` | text NOT NULL | Clearinghouse plan id |
| `cpt_code` | text NOT NULL | |
| `pa_required` | boolean NOT NULL | |
| `document_checklist` | jsonb NOT NULL | `[{code, label, optional}]` |
| `medical_necessity_criteria` | text NOT NULL | |
| `submission_method` | enum(`clearinghouse_rest`, `fax`) NOT NULL | |
| `turnaround_days` | smallint | |
| `version` | int NOT NULL DEFAULT 1 | Monotonically increasing per (`tenant_id`, `payer_id`, `plan_id`, `cpt_code`) |
| `status` | enum(`active`, `pending_approval`, `archived`) | |
| `source` | enum(`clearinghouse_feed`, `manual`) | |
| `created_at` / `updated_at` | timestamptz | |

UNIQUE (`tenant_id`, `payer_id`, `plan_id`, `cpt_code`, `version`).

### PayerRuleChange (audit of incoming feed)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL | |
| `payer_rule_id` | UUID FK → payer_rule | |
| `risk_class` | enum(`low`, `high`) NOT NULL | FR-017 |
| `diff` | jsonb NOT NULL | Field-level diff vs. current rule |
| `auto_applied` | boolean NOT NULL | |
| `received_at` | timestamptz NOT NULL | |
| `applied_at` | timestamptz | |
| `decided_by` | UUID FK → user | When `auto_applied = false` |
| `decision` | enum(`approved`, `rejected`, NULL) | |

### PriorAuth (aggregate root)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL FK → tenant | |
| `patient_fhir_id` | text NOT NULL | EHR-side id |
| `provider_id` | UUID FK → provider_account | |
| `payer_id` | text NOT NULL | |
| `plan_id` | text NOT NULL | |
| `cpt_code` | text NOT NULL | |
| `payer_rule_id` | UUID FK → payer_rule (latest active) | |
| `status` | enum(`draft`, `assembling`, `assembled`, `gap_blocked`, `submitted`, `in_review`, `approved`, `denied`, `appealed`, `appeal_approved`, `appeal_denied`, `withdrawn`, `closed`) | |
| `version` | int NOT NULL DEFAULT 0 | `@Version` for FR-018 optimistic locking |
| `submitted_at` / `decision_at` | timestamptz | |
| `created_by` | UUID FK → user | |
| `created_at` / `updated_at` | timestamptz | |

#### State transitions

```
draft → assembling → assembled → submitted → in_review → approved
                                            ↘ denied → appealed → appeal_approved
                                                       ↘ appeal_denied
                                                                ↘ closed
assembled → gap_blocked → assembling (after data refresh)
* → withdrawn → closed
```

Transitions are enforced by the `PriorAuth` aggregate; every transition writes an `AuditEvent`.

### Packet

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `prior_auth_id` | UUID NOT NULL UNIQUE FK | One packet per PA |
| `tenant_id` | UUID NOT NULL | |
| `assembled_at` | timestamptz | |
| `gap_status` | enum(`none`, `has_gaps`, `blocked`) | FR-004 |
| `gap_report` | jsonb | List of missing/unavailable items |
| `narrative_id` | UUID FK → packet_narrative (nullable) | |

### PacketItem

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `packet_id` | UUID NOT NULL FK → packet | |
| `requirement_code` | text NOT NULL | Maps to `PayerRule.document_checklist[].code` |
| `fhir_resource_type` | text NOT NULL | `DocumentReference`, `DiagnosticReport`, etc. |
| `fhir_resource_id` | text NOT NULL | |
| `redacted_excerpt` | text | PII-redacted snippet sent to AI service |
| `embedding` | vector(1536) | pgvector — only when used for retrieval |

### PacketNarrative

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `packet_id` | UUID NOT NULL FK → packet | |
| `tenant_id` | UUID NOT NULL | |
| `draft_text` | text | |
| `cited_chunks` | jsonb | `[{chunk_id, source, score}]` |
| `eval_scores` | jsonb | `{groundedness, faithfulness, relevance}` |
| `status` | enum(`drafting`, `awaiting_review`, `approved`, `rejected`, `revising`) | |
| `revision_count` | int NOT NULL DEFAULT 0 | |
| `approved_by` | UUID FK → user | |
| `approved_at` | timestamptz | |

### Submission

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `prior_auth_id` | UUID NOT NULL FK | |
| `tenant_id` | UUID NOT NULL | |
| `channel` | enum(`clearinghouse_rest`, `fax`) NOT NULL | FR-007 |
| `clearinghouse_reference` | text | |
| `submitted_by` | UUID FK → user | |
| `submitted_at` | timestamptz NOT NULL | |
| `payload_hash` | text NOT NULL | For audit reproducibility |

### StatusEvent (clearinghouse → AuthPilot)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `prior_auth_id` | UUID NOT NULL FK | |
| `tenant_id` | UUID NOT NULL | |
| `source` | enum(`polling`, `webhook`) NOT NULL | |
| `raw_status` | text NOT NULL | Clearinghouse-side code |
| `mapped_status` | enum(`in_review`, `approved`, `denied`, `additional_info_required`) | |
| `received_at` | timestamptz NOT NULL | |
| `processed_at` | timestamptz | |
| `latency_ms` | int | Derived for SC-009 |

### Appeal

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `prior_auth_id` | UUID NOT NULL FK | |
| `tenant_id` | UUID NOT NULL | |
| `denial_reason` | text NOT NULL | |
| `draft_letter` | text | |
| `cited_evidence` | jsonb | |
| `status` | enum(`drafting`, `awaiting_review`, `submitted`, `approved`, `denied`, `withdrawn`) | |
| `submitted_at` | timestamptz | |
| `created_by` | UUID FK → user | |

### SlaThreshold (per payer rule)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL | |
| `payer_rule_id` | UUID FK | |
| `warn_at_days` | smallint NOT NULL | |
| `breach_at_days` | smallint NOT NULL | |
| `notify_user_ids` | UUID[] | Recipients for the SLA notification |

### Notification

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL | |
| `user_id` | UUID FK → user | |
| `category` | enum(`sla_warning`, `sla_breach`, `status_change`, `gap_blocked`, `appeal_prompt`, `rule_pending_approval`) | |
| `channel` | enum(`in_app`, `email`) NOT NULL | |
| `subject` | text | |
| `body` | text | |
| `prior_auth_id` | UUID FK | |
| `sent_at` | timestamptz NOT NULL | |
| `read_at` | timestamptz | |

### NotificationPreference (per user per category)

| Field | Type | Notes |
|---|---|---|
| `user_id` | UUID FK | |
| `category` | enum(...) | |
| `email_enabled` | boolean NOT NULL DEFAULT true | FR-016 |
| `in_app_enabled` | boolean NOT NULL DEFAULT true | |

PK (`user_id`, `category`).

### AuditEvent (append-only)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL | |
| `actor_user_id` | UUID FK → user (nullable for system actions) | |
| `actor_role` | text | |
| `action` | text NOT NULL | `pa.submitted`, `rule.approved`, `appeal.drafted`, etc. |
| `subject_type` | text NOT NULL | |
| `subject_id` | UUID NOT NULL | |
| `prior_auth_id` | UUID FK | Optional join key |
| `diff` | jsonb | |
| `occurred_at` | timestamptz NOT NULL | |
| `prev_hash` | text | Tamper-evidence chain (Constitution IV) |
| `row_hash` | text NOT NULL | |

No UPDATE or DELETE allowed at the DB level (trigger-enforced).

### AiInteractionLog (FR-013, V)

| Field | Type | Notes |
|---|---|---|
| `id` | UUID PK | |
| `tenant_id` | UUID NOT NULL | |
| `purpose` | text NOT NULL | `narrative_draft`, `appeal_draft`, etc. |
| `model` | text NOT NULL | Deployment name (Azure OpenAI deployment) |
| `model_version` | text | |
| `prompt_template_id` | text | |
| `prompt_redacted` | text | PHI redacted |
| `response_redacted` | text | |
| `cited_chunk_ids` | UUID[] | |
| `eval_scores` | jsonb | Ragas output |
| `guardrail_flags` | jsonb | `prompt_injection`, `pii_leak`, etc. |
| `latency_ms` | int | |
| `tokens_in` / `tokens_out` | int | |
| `cost_usd` | numeric(10,6) | |
| `trace_id` | text | OpenTelemetry |
| `created_at` | timestamptz NOT NULL | |

## Validation rules (excerpt)

- `PayerRule` requires non-empty `document_checklist` when `pa_required = true`.
- `Packet` cannot transition to `submitted` while `gap_status = 'blocked'` (FR-004).
- `PriorAuth.version` increments on every state-changing action; conflicting writes return HTTP 409 (FR-018).
- `AuditEvent` is immutable (DB trigger + JPA `readonly` mapping).
- `Notification` is sent only when the matching `NotificationPreference` has the channel enabled.
- `AiInteractionLog.prompt_redacted` and `response_redacted` MUST NOT contain `note_text` or `observation_value` raw values — verified by a CI guardrail test.

## Indexes

- `prior_auth (tenant_id, status, submitted_at DESC)` — worklist query.
- `prior_auth (tenant_id, payer_id, plan_id, cpt_code)` — packet lookup.
- `status_event (tenant_id, prior_auth_id, received_at DESC)` — latest-event lookup for SC-009.
- `payer_rule (tenant_id, payer_id, plan_id, cpt_code, status)` — rule lookup by spec.
- `audit_event (tenant_id, occurred_at DESC)` and `(subject_type, subject_id, occurred_at DESC)`.
- `ai_interaction_log (tenant_id, created_at DESC)` and `(purpose, created_at DESC)`.

## Retention (clarification 2026-07-03)

- Completed/closed PAs and their clinical documents: 10 years from close date.
- `audit_event`: 10 years.
- `ai_interaction_log`: 10 years.
- `notification`: 2 years (operational need only).
- A nightly job purges expired rows and writes a `deletion_evidence` row with a hash of the purged record ids.
