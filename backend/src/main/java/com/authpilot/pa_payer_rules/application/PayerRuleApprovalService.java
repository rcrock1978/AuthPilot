package com.authpilot.pa_payer_rules.application;

import com.authpilot.pa_payer_rules.domain.*;
import com.authpilot.pa_payer_rules.infrastructure.PayerRuleRepository;
import com.authpilot.shared.application.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class PayerRuleApprovalService {

    private final PayerRuleRepository ruleRepository;
    private final AuditService auditService;

    public PayerRuleApprovalService(PayerRuleRepository ruleRepository, AuditService auditService) {
        this.ruleRepository = ruleRepository;
        this.auditService = auditService;
    }

    @Transactional
    public PayerRuleChange decide(UUID tenantId,
                                  UUID actorId,
                                  UUID changeId,
                                  PayerRuleChange.Decision decision,
                                  OffsetDateTime now) {
        // The change record is fetched via a dedicated repository in a fuller impl;
        // for the MVP skeleton we mutate the rule directly and write the audit row.
        PayerRule rule = ruleRepository.findById(changeId)
            .orElseThrow(() -> new NoSuchElementException("payer rule not found: " + changeId));
        if (decision == PayerRuleChange.Decision.approved) {
            rule.setStatus(PayerRuleStatus.active);
            rule.setUpdatedAt(now);
            ruleRepository.save(rule);
        } else {
            rule.setStatus(PayerRuleStatus.archived);
            rule.setUpdatedAt(now);
            ruleRepository.save(rule);
        }
        auditService.record(tenantId, actorId, "billing_manager",
            "rule." + decision.name(), "payer_rule", rule.getId(), null,
            String.format("{\"rule_id\":\"%s\",\"decision\":\"%s\"}", rule.getId(), decision));

        PayerRuleChange change = new PayerRuleChange();
        change.setId(UUID.randomUUID());
        change.setTenantId(tenantId);
        change.setPayerRuleId(rule.getId());
        change.setRiskClass(PayerRuleChange.RiskClass.high);
        change.setDiff("{}");
        change.setAutoApplied(false);
        change.setReceivedAt(now);
        change.setDecidedBy(actorId);
        change.setDecision(decision);
        change.setAppliedAt(now);
        return change;
    }
}
