# Quickstart Validation Guide: Prior Authorization Automation

**Date**: 2026-07-03 | **Feature**: `001-prior-auth-automation`

This guide is a runnable validation harness that proves the AuthPilot prior-authorization platform works end-to-end against the spec. It is **not** the implementation plan — implementation lives in `tasks.md` and the source tree. Use this guide to validate each user story is independently testable.

## Prerequisites

- Docker (or a local k8s cluster via `kind` / `minikube`).
- `make`, `curl`, `jq`.
- A FHIR R4 server (we use the public HAPI test server: `https://hapi.fhir.org/baseR4`).
- A stub clearinghouse account (the local `clearinghouse-stub` container implements the same REST surface as the production clearinghouse).
- An OpenAI-compatible LLM endpoint configured for the AI service (the default profile uses Azure OpenAI; a local Ollama profile is provided for offline runs).

## Setup

```bash
# 1. Bring up Postgres + Redis + Service Bus emulator + the two services
make quickstart-up

# 2. Apply migrations
make db-migrate

# 3. Seed a tenant + a billing-manager + a prior-auth-specialist + a clinic-admin
make quickstart-seed

# 4. Load fixture payer rules
make quickstart-load-rules

# 5. Sign in as the seeded billing-manager (prints a JWT)
TOKEN=$(make quickstart-token SCOPE=billing-manager)
export TOKEN
```

## Validation scenarios

Each scenario below maps to a user story in `spec.md` and an acceptance scenario. Run the scenario, then check the asserted outcome.

### V1 — Payer rule library (US1)

```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/v1/payer-rules?payer_id=BCBS&plan_id=PPO-GOLD&cpt_code=73721" | jq .
```

Expected: a `PayerRule` JSON object with `pa_required=true`, a non-empty `document_checklist`, and `submission_method=clearinghouse_rest`. **SC-001**: the call returns in under 30 seconds (typically < 200ms locally).

### V2 — Auto-assembled packet (US2)

```bash
PA_ID=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"patient_fhir_id":"example","payer_id":"BCBS","plan_id":"PPO-GOLD","cpt_code":"73721"}' \
  http://localhost:8080/v1/prior-auths | jq -r .id)

curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/v1/prior-auths/$PA_ID/assemble" | jq .
```

Expected: a `Packet` with `gap_status` of `none` or `has_gaps` and one `PacketItem` per requirement in the payer rule. **SC-002**: time from `assemble` start to `assembled` is at least 70% less than the documented manual baseline (the baseline is measured by the `pa.manual_baseline_seconds` fixture; the test asserts `assemble_seconds < baseline * 0.30`).

### V3 — Narrative drafting (US3)

```bash
curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/v1/prior-auths/$PA_ID/narrative" | jq .
```

Expected: a `PacketNarrative` with `status=drafting` initially, transitioning to `awaiting_review` after a few seconds. `eval_scores.groundedness >= 0.8` and `cited_chunks` is non-empty. **SC-003**: a follow-up call to the eval harness (`make eval-narrative NARRATIVE_ID=...`) records the draft for the approval-rate calculation.

### V4 — Submission and status (US4)

```bash
# Submit
SUBMIT=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "If-Match: 0" \
  "http://localhost:8080/v1/prior-auths/$PA_ID/submit" | jq -r '.id,.channel')

# Drive the stub clearinghouse to a decision
make clearinghouse-decide PA_ID=$PA_ID STATUS=APPROVED SOURCE=webhook

# Watch the worklist
curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/v1/worklist?status=submitted" | jq .
```

Expected: the PA appears in the worklist as `in_review`, then transitions to `approved` within the configured poll interval (4h default) or instantly if the webhook path is used. **SC-006**: dashboard reflects the new status within 5 seconds of the `pa.status.changed` event being processed. **SC-009**: end-to-end latency from clearinghouse decision to dashboard is < 5 minutes at p95.

### V5 — Appeal (US5)

```bash
# Reject first
make clearinghouse-decide PA_ID=$PA_ID STATUS=DENIED REASON="Insufficient clinical justification" SOURCE=webhook

# Draft appeal
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"denial_reason":"Insufficient clinical justification","submit":false}' \
  "http://localhost:8080/v1/prior-auths/$PA_ID/appeal" | jq .
```

Expected: an `Appeal` with `status=drafting` and a `draft_letter` that cites each denial reason with supporting clinical evidence. **SC-005**: the `eval-appeal` script scores the draft ≥ 0.9 against the denial-reason ground truth.

### V6 — Worklist and SLA (US6)

```bash
curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/v1/worklist" | jq .
```

Expected: pending PAs sorted by `sla_remaining_days` ascending, each row showing `payer_id`, `cpt_code`, `age_days`, `sla_state` (`on_track`/`warn`/`breach`). **SC-006**: any submission or status change appears in the worklist within 5 seconds of the underlying event (validated by the SSE stream `make worklist-stream`).

### V7 — Tenant isolation (SC-008)

```bash
TOKEN_B=$(make quickstart-token SCOPE=billing-manager TENANT=other-tenant)
curl -s -H "Authorization: Bearer $TOKEN_B" \
  "http://localhost:8080/v1/prior-auths/$PA_ID" | jq .
```

Expected: HTTP 404 — `other-tenant` cannot see tenant A's PA. The CI test suite asserts this for every endpoint and rejects any tenant-key violation.

### V8 — Optimistic locking (FR-018)

```bash
# Two concurrent submits
for i in 1 2; do
  curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "If-Match: 1" \
    "http://localhost:8080/v1/prior-auths/$PA_ID/submit" -o /tmp/submit-$i.json &
done
wait

cat /tmp/submit-1.json /tmp/submit-2.json
```

Expected: one returns `202` with a `Submission`; the other returns `409` with `code=pa_version_mismatch`. Only one clearinghouse submission is recorded.

### V9 — Rule approval workflow (FR-017)

```bash
# Trigger a high-risk rule change
make rule-change-ingest RULE_ID=... RISK=high

# Verify it's queued for approval
curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/v1/payer-rules?status=pending_approval" | jq .
```

Expected: the rule has `status=pending_approval` and a `PayerRuleChange` with `risk_class=high`, `auto_applied=false`. Calling `POST /v1/payer-rules/{id}/approvals` with `{decision: approved}` flips `status=active` and writes an audit row. Low-risk changes auto-apply without the approval step.

### V10 — Notification fan-out (FR-016)

```bash
# Trigger an SLA warning
make sla-warn PA_ID=$PA_ID

# Check inbox + outbound email
curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/v1/notifications" | jq .
make mailcatcher-list
```

Expected: a `Notification` row with `category=sla_warning` is visible in the inbox; the same notification appears in the local mailcatcher. Disabling email for `sla_warning` via `PUT /v1/notifications/preferences` and re-triggering should produce an inbox entry but no email.

## Quality gates (must pass for the spec to be considered implemented)

Run `make quality-gates` to execute:

- Lint (backend + AI service + frontend) — zero errors.
- Unit + integration tests — 100% pass.
- Tenant-isolation test suite — zero violations (SC-008).
- AI eval suite (Ragas) — narrative faithfulness ≥ 0.8, appeal accuracy ≥ 0.9, prompt-injection catch rate ≥ 0.99.
- ArchUnit — no cross-bounded-context dependency violations.
- Performance budget smoke test — p95 read < 200ms, p95 write < 400ms, AI first-token < 1.5s.
- OpenAPI contract test — every endpoint declared in `contracts/openapi.yaml` is reachable and schema-valid.

## Teardown

```bash
make quickstart-down
```

## References

- Spec: `specs/001-prior-auth-automation/spec.md`
- Plan: `specs/001-prior-auth-automation/plan.md`
- Data model: `specs/001-prior-auth-automation/data-model.md`
- REST contract: `specs/001-prior-auth-automation/contracts/openapi.yaml`
- Event contract: `specs/001-prior-auth-automation/contracts/events.md`
- Research: `specs/001-prior-auth-automation/research.md`
