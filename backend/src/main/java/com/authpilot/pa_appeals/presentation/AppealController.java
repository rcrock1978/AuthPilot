package com.authpilot.pa_appeals.presentation;

import com.authpilot.pa_appeals.application.AppealService;
import com.authpilot.pa_appeals.domain.Appeal;
import com.authpilot.shared.application.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/v1/prior-auths")
public class AppealController {

    private final AppealService service;
    private final AuditService auditService;

    public AppealController(AppealService service, AuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    public record AppealRequest(String denial_reason, Boolean submit) {}

    @PostMapping("/{id}/appeal")
    public ResponseEntity<Appeal> create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody AppealRequest body) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());
        Appeal appeal = service.draft(tenantId, actorId, id, body.denial_reason());
        if (Boolean.TRUE.equals(body.submit())) {
            appeal.setStatus(Appeal.Status.submitted);
            appeal.setSubmittedAt(OffsetDateTime.now());
            appeal.setUpdatedAt(OffsetDateTime.now());
            auditService.record(tenantId, actorId, null, "pa.appeal.submitted",
                "appeal", appeal.getId(), id, null);
        }
        return ResponseEntity.ok(appeal);
    }
}
