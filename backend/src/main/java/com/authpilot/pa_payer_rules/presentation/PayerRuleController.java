package com.authpilot.pa_payer_rules.presentation;

import com.authpilot.pa_payer_rules.domain.PayerRule;
import com.authpilot.pa_payer_rules.application.PayerRuleQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Payer rule read API (FR-001). Tenant id is taken from the JWT, not the body.
 */
@RestController
@RequestMapping("/v1/payer-rules")
public class PayerRuleController {

    private final PayerRuleQueryService service;

    public PayerRuleController(PayerRuleQueryService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<PayerRuleView>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String payer_id,
            @RequestParam String plan_id,
            @RequestParam("cpt_code") String cptCode,
            @RequestParam(required = false, defaultValue = "active") String status) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        List<PayerRule> rules = service.search(tenantId, payer_id, plan_id, cptCode, status);
        return ResponseEntity.ok(rules.stream().map(PayerRuleView::of).toList());
    }

    public record PayerRuleView(
        UUID id,
        String payer_id,
        String plan_id,
        String cpt_code,
        boolean pa_required,
        String document_checklist,
        String medical_necessity_criteria,
        String submission_method,
        Integer turnaround_days,
        int version,
        String status) {

        public static PayerRuleView of(PayerRule r) {
            return new PayerRuleView(
                r.getId(),
                r.getPayerId(),
                r.getPlanId(),
                r.getCptCode(),
                r.isPaRequired(),
                r.getDocumentChecklistJson(),
                r.getMedicalNecessityCriteria(),
                r.getSubmissionMethod().name(),
                r.getTurnaroundDays(),
                r.getVersion(),
                r.getStatus().name());
        }
    }
}
