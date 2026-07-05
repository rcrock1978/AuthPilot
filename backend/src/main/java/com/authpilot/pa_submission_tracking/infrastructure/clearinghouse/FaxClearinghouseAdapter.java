package com.authpilot.pa_submission_tracking.infrastructure.clearinghouse;

import com.authpilot.pa_submission_tracking.domain.Submission;
import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "authpilot.clearinghouse.fax-enabled", havingValue = "true")
public class FaxClearinghouseAdapter implements ClearinghouseAdapter {

    @Override
    public SubmitResult submit(UUID tenantId, UUID priorAuthId, byte[] payload) {
        String ref = "FAX-" + priorAuthId + "-" + OffsetDateTime.now().toEpochSecond();
        return new SubmitResult(ref, sha256(payload));
    }

    @Override
    public PollPage poll(UUID tenantId, OffsetDateTime since) {
        return new PollPage(List.of());
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
