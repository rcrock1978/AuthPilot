package com.authpilot.pa_payer_rules.presentation;

import com.authpilot.pa_payer_rules.application.PayerRuleApprovalService;
import com.authpilot.pa_payer_rules.domain.PayerRuleChange;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Billing-manager approval for high-risk payer-rule changes (FR-017).
 * Lower-privileged roles get a 403.
 */
@RestController
@RequestMapping("/v1/payer-rules")
public class PayerRuleApprovalController {

    private final PayerRuleApprovalService service;

    public PayerRuleApprovalController(PayerRuleApprovalService service) {
        this.service = service;
    }

    public record DecisionRequest(String decision, String notes) {}

    @PostMapping("/{ruleChangeId}/approvals")
    @PreAuthorize("hasRole('billing_manager')")
    public ResponseEntity<PayerRuleChange> decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID ruleChangeId,
            @RequestBody DecisionRequest body) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());
        PayerRuleChange.Decision decision =
            PayerRuleChange.Decision.valueOf(body.decision().toLowerCase());
        PayerRuleChange updated = service.decide(tenantId, actorId, ruleChangeId, decision, OffsetDateTime.now());
        return ResponseEntity.ok(updated);
    }
}
