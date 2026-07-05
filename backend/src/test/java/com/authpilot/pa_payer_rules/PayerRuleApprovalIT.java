package com.authpilot.pa_payer_rules;

import com.authpilot.pa_payer_rules.application.PayerRuleApprovalService;
import com.authpilot.pa_payer_rules.application.RuleRiskClassifier;
import com.authpilot.pa_payer_rules.domain.*;
import com.authpilot.pa_payer_rules.infrastructure.PayerRuleRepository;
import com.authpilot.shared.application.AuditService;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PayerRuleApprovalIT {

    @Test
    void low_risk_turnaround_change_is_classified_low() {
        var classifier = new RuleRiskClassifier(new com.fasterxml.jackson.databind.ObjectMapper());
        var assessment = classifier.assess("{\"turnaround_days\": 14}");
        assertThat(assessment.risk()).isEqualTo("low");
    }

    @Test
    void high_risk_document_checklist_change_is_classified_high() {
        var classifier = new RuleRiskClassifier(new com.fasterxml.jackson.databind.ObjectMapper());
        var assessment = classifier.assess("{\"document_checklist\": {\"added\":[\"imaging_report\"]}}");
        assertThat(assessment.risk()).isEqualTo("high");
    }

    @Test
    void approval_flips_status_to_active_and_writes_audit() {
        var repo = mock(PayerRuleRepository.class);
        var audit = mock(AuditService.class);
        UUID ruleId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        PayerRule rule = new PayerRule();
        rule.setId(ruleId);
        rule.setTenantId(tenantId);
        rule.setStatus(PayerRuleStatus.pending_approval);
        when(repo.findById(ruleId)).thenReturn(Optional.of(rule));
        when(repo.save(any(PayerRule.class))).thenAnswer(inv -> inv.getArgument(0));

        var svc = new PayerRuleApprovalService(repo, audit);
        var out = svc.decide(tenantId, actorId, ruleId, PayerRuleChange.Decision.approved, OffsetDateTime.now());

        assertThat(out.getDecision()).isEqualTo(PayerRuleChange.Decision.approved);
        assertThat(rule.getStatus()).isEqualTo(PayerRuleStatus.active);
        verify(audit).record(eq(tenantId), eq(actorId), eq("billing_manager"), eq("rule.approved"),
            eq("payer_rule"), eq(ruleId), eq(null), any());
    }
}
