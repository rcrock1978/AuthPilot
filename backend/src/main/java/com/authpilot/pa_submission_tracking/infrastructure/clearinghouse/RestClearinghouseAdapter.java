package com.authpilot.pa_submission_tracking.infrastructure.clearinghouse;

import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "authpilot.clearinghouse.mode", havingValue = "rest", matchIfMissing = true)
public class RestClearinghouseAdapter implements ClearinghouseAdapter {

    private final RestClient client;

    public RestClearinghouseAdapter(@Value("${authpilot.clearinghouse.base-url}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
    }

    @Override
    public SubmitResult submit(UUID tenantId, UUID priorAuthId, byte[] payload) {
        var resp = client.post()
            .uri("/submissions")
            .body(payload)
            .retrieve()
            .body(SubmitResponse.class);
        return new SubmitResult(resp.reference(), sha256(payload));
    }

    @Override
    public PollPage poll(UUID tenantId, OffsetDateTime since) {
        var resp = client.get()
            .uri(uri -> uri.path("/decisions").queryParam("since", since.toString()).build())
            .retrieve()
            .body(PollResponse.class);
        return new PollPage(resp.updates());
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public record SubmitResponse(String reference) {}
    public record PollResponse(java.util.List<DecisionUpdate> updates) {}
}
