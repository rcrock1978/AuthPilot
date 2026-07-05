package com.authpilot.pa_packet_assembly.presentation;

import com.authpilot.pa_packet_assembly.domain.PacketNarrative;
import com.authpilot.pa_packet_assembly.infrastructure.PacketNarrativeRepository;
import com.authpilot.shared.application.AuditService;
import com.authpilot.shared.infrastructure.ai.AiFeedbackWriter;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/v1/narratives")
public class NarrativeDecisionController {

    private final PacketNarrativeRepository repository;
    private final AuditService auditService;
    private final AiFeedbackWriter feedbackWriter;

    public NarrativeDecisionController(PacketNarrativeRepository repository,
                                       AuditService auditService,
                                       AiFeedbackWriter feedbackWriter) {
        this.repository = repository;
        this.auditService = auditService;
        this.feedbackWriter = feedbackWriter;
    }

    public record DecisionRequest(String decision, String edited_text, String comments) {}

    @PostMapping("/{id}/decision")
    public ResponseEntity<PacketNarrative> decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody DecisionRequest body) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());
        PacketNarrative n = repository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("narrative not found: " + id));
        switch (body.decision()) {
            case "approved" -> {
                n.setStatus(PacketNarrative.Status.approved);
                n.setApprovedBy(actorId);
                n.setApprovedAt(OffsetDateTime.now());
                if (body.edited_text() != null) n.setDraftText(body.edited_text());
            }
            case "rejected" -> n.setStatus(PacketNarrative.Status.rejected);
            case "revise" -> {
                n.setStatus(PacketNarrative.Status.revising);
                n.setRevisionCount(n.getRevisionCount() + 1);
                if (body.edited_text() != null) n.setDraftText(body.edited_text());
            }
            default -> throw new IllegalArgumentException("unknown decision: " + body.decision());
        }
        n.setUpdatedAt(OffsetDateTime.now());
        repository.save(n);
        auditService.record(tenantId, actorId, null, "pa.narrative." + body.decision(),
            "packet_narrative", id, null, null);
        // FR-014: record the user feedback signal so the eval harness can
        // compute SC-003. The interaction_id is the narrative id; the eval
        // harness joins via packet_id and timestamp if a per-call interaction
        // id is required.
        feedbackWriter.record(id, body.decision(), body.edited_text(), body.comments());
        return ResponseEntity.ok(n);
    }
}
