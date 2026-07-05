# Async Events: AuthPilot Prior Authorization

**Date**: 2026-07-03 | **Feature**: `001-prior-auth-automation`

AuthPilot uses Azure Service Bus (Spring Cloud Stream binder in the backend) for inter-service messaging and for outbound notifications. Topics are versioned (`v1`) and JSON-encoded. All events carry `tenant_id`, `event_id`, `event_type`, `occurred_at`, and OpenTelemetry `traceparent`.

Topics:

| Topic | Producer | Consumer | Purpose |
|---|---|---|---|
| `pa.lifecycle.v1` | `pa-packet-assembly`, `pa-submission-tracking` | `pa-reporting` (projection), web (SSE) | Worklist refresh (SC-006) |
| `pa.submission.v1` | `pa-submission-tracking` | `pa-reporting`, notifications | Submission receipt |
| `pa.status.v1` | `pa-submission-tracking` | `pa-reporting`, notifications | Clearinghouse status update (SC-009) |
| `pa.appeal.v1` | `pa-appeals` | `pa-reporting` | Appeal lifecycle |
| `rule.change.v1` | `pa-payer-rules` | `pa-payer-rules` (review queue), notifications | Payer rule change ingested (FR-017) |
| `notification.send.v1` | any | notification dispatcher | In-app + email fan-out (FR-016) |
| `audit.event.v1` | any | audit writer (append-only) | Tamper-evident chain |

## Envelope (common)

```json
{
  "event_id": "9c2c…",
  "event_type": "pa.status.changed",
  "tenant_id": "f3d4…",
  "occurred_at": "2026-07-03T10:15:00Z",
  "traceparent": "00-…",
  "data": { /* event-specific */ }
}
```

## Events

### `pa.lifecycle.v1`

- `pa.created`
- `pa.assemble.started`
- `pa.assemble.completed`
- `pa.assemble.gap_blocked`
- `pa.submitted`
- `pa.approved`
- `pa.denied`
- `pa.withdrawn`
- `pa.closed`

### `pa.status.v1`

- `pa.status.changed` — emitted for every clearinghouse status update, regardless of source (`polling` or `webhook`). The `latency_ms` field is the time from `clearinghouse.occurred_at` to `authpilot.received_at`, used to validate SC-009.

```json
{
  "data": {
    "prior_auth_id": "…",
    "source": "webhook",
    "raw_status": "APPROVED",
    "mapped_status": "approved",
    "clearinghouse_occurred_at": "2026-07-03T10:10:00Z",
    "authpilot_received_at": "2026-07-03T10:12:30Z",
    "latency_ms": 150000
  }
}
```

### `pa.submission.v1`

- `pa.submission.received`
- `pa.submission.failed`

### `pa.appeal.v1`

- `pa.appeal.drafted`
- `pa.appeal.submitted`
- `pa.appeal.decided`

### `rule.change.v1`

- `rule.change.ingested` — emitted at ingestion time. Carries `risk_class` (`low` or `high`).
- `rule.change.auto_applied` — emitted when `risk_class = low` and the change is applied.
- `rule.change.pending_approval` — emitted when `risk_class = high`; downstream notifications target billing-managers (FR-017).
- `rule.change.approved` / `rule.change.rejected`

```json
{
  "data": {
    "rule_change_id": "…",
    "payer_rule_id": "…",
    "payer_id": "BCBS",
    "plan_id": "PPO-GOLD",
    "cpt_code": "73721",
    "risk_class": "high",
    "diff": { "document_checklist": { "added": ["imaging_report"] } }
  }
}
```

### `notification.send.v1`

- `notification.send.requested` — fan-out to in-app + email per `NotificationPreference`. The dispatcher is idempotent on `event_id`.

```json
{
  "data": {
    "user_id": "…",
    "category": "sla_warning",
    "subject": "PA-1234 approaching payer deadline",
    "body": "…",
    "prior_auth_id": "…"
  }
}
```

### `audit.event.v1`

Every state-changing action in any bounded context publishes a `audit.event.v1` message. The audit writer persists the row to the append-only `audit_event` table (Constitution Principle IV).

## Ordering and idempotency

- Per-`prior_auth_id` ordering: events on a single PA are delivered in order using Service Bus sessions keyed on `prior_auth_id`.
- All consumers MUST be idempotent on `event_id` (recorded in a `processed_event` table).

## DLQ

Each topic has a paired dead-letter queue. Messages in DLQ trigger a PagerDuty alert and a manual-review runbook; they are never auto-replayed.
