package com.authpilot.pa_packet_assembly.presentation;

import com.authpilot.pa_packet_assembly.infrastructure.PacketNarrativeRepository;
import com.authpilot.pa_packet_assembly.domain.PacketNarrative;
import com.authpilot.pa_packet_assembly.infrastructure.ai.AiServiceClient;
import com.authpilot.shared.application.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/v1/prior-auths")
public class NarrativeController {

    private final PacketNarrativeRepository repository;
    private final AiServiceClient aiClient;
    private final AuditService auditService;

    public NarrativeController(PacketNarrativeRepository repository,
                               AiServiceClient aiClient,
                               AuditService auditService) {
        this.repository = repository;
        this.aiClient = aiClient;
        this.auditService = auditService;
    }

    @PostMapping("/{id}/narrative")
    public ResponseEntity<PacketNarrative> draft(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());

        PacketNarrative n = new PacketNarrative();
        n.setId(UUID.randomUUID());
        n.setPacketId(id);
        n.setTenantId(tenantId);
        n.setStatus(PacketNarrative.Status.drafting);
        n.setCreatedAt(OffsetDateTime.now());
        n.setUpdatedAt(OffsetDateTime.now());
        repository.save(n);

        // Async dispatch to AI service in a fuller impl; skeleton blocks briefly.
        var aiResp = aiClient.draftNarrative(id);
        n.setDraftText(aiResp.draftText());
        n.setCitedChunksJson(aiResp.citedChunksJson());
        n.setEvalScoresJson(aiResp.evalScoresJson());
        n.setStatus(PacketNarrative.Status.awaiting_review);
        n.setUpdatedAt(OffsetDateTime.now());
        repository.save(n);

        auditService.record(tenantId, actorId, null, "pa.narrative.drafted",
            "packet_narrative", n.getId(), null,
            String.format("{\"eval\":%s}", n.getEvalScoresJson() == null ? "{}" : n.getEvalScoresJson()));
        return ResponseEntity.accepted().body(n);
    }
}
