package com.authpilot.pa_submission_tracking.domain.clearinghouse;

import com.authpilot.pa_submission_tracking.domain.Submission;

import java.util.UUID;

/**
 * Adapter surface for the clearinghouse. Production and stub adapters share
 * this contract so the rest of the system never branches on transport.
 */
public interface ClearinghouseAdapter {
    SubmitResult submit(UUID tenantId, UUID priorAuthId, byte[] payload);
    PollPage poll(UUID tenantId, java.time.OffsetDateTime since);

    record SubmitResult(String reference, String payloadHash) {}
    record PollPage(java.util.List<DecisionUpdate> updates) {}
    record DecisionUpdate(UUID priorAuthId, String rawStatus, String mappedStatus, java.time.OffsetDateTime occurredAt) {}
}
