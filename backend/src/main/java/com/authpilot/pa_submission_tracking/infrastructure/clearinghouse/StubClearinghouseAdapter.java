package com.authpilot.pa_submission_tracking.infrastructure.clearinghouse;

import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Local-dev stub. The frontend and the `clearinghouse-decide` Makefile target
 * POST a decision to this adapter's in-memory queue.
 */
@Component
@ConditionalOnProperty(name = "authpilot.clearinghouse.mode", havingValue = "stub")
public class StubClearinghouseAdapter implements ClearinghouseAdapter {

    private final List<DecisionUpdate> queue = new CopyOnWriteArrayList<>();

    public void enqueue(DecisionUpdate u) {
        queue.add(u);
    }

    @Override
    public SubmitResult submit(UUID tenantId, UUID priorAuthId, byte[] payload) {
        return new SubmitResult("STUB-" + priorAuthId, sha256(payload));
    }

    @Override
    public PollPage poll(UUID tenantId, OffsetDateTime since) {
        var sinceOrZero = since == null ? OffsetDateTime.MIN : since;
        List<DecisionUpdate> due = queue.stream()
            .filter(u -> !u.occurredAt().isBefore(sinceOrZero))
            .toList();
        queue.removeAll(due);
        return new PollPage(due);
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
