# Runbooks

Operational runbooks for the AuthPilot prior-authorization automation platform.

## 01 — Clearinghouse outage

**Symptom**: `clearinghouse-decide` Makefile target returns non-2xx, or `StatusPollingScheduler` logs non-zero failure rate.

**Mitigation**:
1. Inspect logs: `kubectl logs -l app=authpilot-backend | grep clearinghouse`
2. Check the clearinghouse status page (link in vault).
3. If the clearinghouse is down for > 1 hour, set `authpilot.clearinghouse.mode=stub` in the Helm values and restart the backend.
4. Existing PAs continue to be tracked via the in-memory stub queue; the production REST adapter will be re-enabled once the clearinghouse recovers.

## 02 — EHR unreachable

**Symptom**: `ResilientFhirClient` logs `EHR unreachable after N attempts`.

**Mitigation**:
1. The packet assembly service throws `ResourceAccessException`; the controller returns a 503 to the user.
2. Users see a "EHR temporarily unavailable, please retry" message.
3. No automatic retry; the user must click "Re-assemble" once the EHR is back.

## 03 — AI eval failure

**Symptom**: Ragas golden-set tests fail in CI.

**Mitigation**:
1. Inspect the failing eval score: `make eval-narrative NARRATIVE_ID=...` or `make eval-appeal APPEAL_ID=...`.
2. If groundedness < 0.7, the offending prompt template is captured in `ai_interaction_log`; review the retrieved chunks.
3. Roll back the prompt template change; do not ship if Ragas fails.
4. File an ADR if the threshold needs to change.

## 04 — SLA breach spike

**Symptom**: `SlaEvaluator` shows a sudden uptick in `sla_breach` notifications.

**Mitigation**:
1. Check the worklist dashboard for the affected payer/plan.
2. Verify the clearinghouse is responding (runbook 01).
3. If a specific payer is the source, the billing manager can submit a manual appeal citing the clearinghouse outage.
