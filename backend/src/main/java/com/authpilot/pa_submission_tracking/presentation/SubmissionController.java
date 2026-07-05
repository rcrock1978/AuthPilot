package com.authpilot.pa_submission_tracking.presentation;

import com.authpilot.pa_submission_tracking.application.SubmissionService;
import com.authpilot.pa_submission_tracking.domain.Submission;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/prior-auths")
public class SubmissionController {

    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<?> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());
        try {
            Submission s = service.submit(tenantId, actorId, id);
            return ResponseEntity.accepted().body(s);
        } catch (ObjectOptimisticLockingFailureException ex) {
            return ResponseEntity.status(409)
                .body(new ErrorBody("pa_version_mismatch", "Prior auth was modified by another user. Please reload."));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409)
                .body(new ErrorBody("invalid_state", ex.getMessage()));
        }
    }

    public record ErrorBody(String code, String message) {}
}
