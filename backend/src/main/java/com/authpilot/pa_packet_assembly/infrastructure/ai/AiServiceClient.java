package com.authpilot.pa_packet_assembly.infrastructure.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class AiServiceClient {

    private final RestClient client;
    private final String internalToken;

    public AiServiceClient(@Value("${authpilot.ai-service.base-url}") String baseUrl,
                           @Value("${authpilot.ai-service.internal-token}") String internalToken) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.internalToken = internalToken;
    }

    public NarrativeDraftResponse draftNarrative(UUID packetId) {
        return client.post()
            .uri("/narrative")
            .header("Authorization", "Bearer " + internalToken)
            .body(new NarrativeDraftRequest(packetId.toString(), "", "", "", java.util.List.of()))
            .retrieve()
            .body(NarrativeDraftResponse.class);
    }

    public record NarrativeDraftRequest(String pa_id, String payer_id, String plan_id, String cpt_code, java.util.List<String> clinical_excerpts) {}
    public record NarrativeDraftResponse(String narrative_id, String draftText, String citedChunksJson, String evalScoresJson) {}

    public AppealDraftResponse draftAppeal(UUID paId, String denialReason) {
        return client.post()
            .uri("/appeal")
            .header("Authorization", "Bearer " + internalToken)
            .body(new AppealDraftRequest(paId.toString(), denialReason, java.util.List.of()))
            .retrieve()
            .body(AppealDraftResponse.class);
    }

    public record AppealDraftRequest(String pa_id, String denial_reason, java.util.List<String> clinical_excerpts) {}
    public record AppealDraftResponse(String appeal_id, String draftText, String citedEvidenceJson, String evalScoresJson) {}
}
