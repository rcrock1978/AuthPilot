package com.authpilot.pa_payer_rules.infrastructure;

import com.authpilot.pa_payer_rules.domain.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Manual JSON ingest for MVP. The production path will be triggered by a
 * webhook from the clearinghouse; for local dev the seed loader pushes
 * records through here.
 */
@Component
public class ClearinghouseFeedIngestor {

    private final PayerRuleRepository repository;
    private final RuleRiskClassifier classifier;
    private final ObjectMapper objectMapper;

    public ClearinghouseFeedIngestor(PayerRuleRepository repository,
                                     RuleRiskClassifier classifier,
                                     ObjectMapper objectMapper) {
        this.repository = repository;
        this.classifier = classifier;
        this.objectMapper = objectMapper;
    }

    public PayerRuleChange ingest(UUID tenantId, PayerRule incoming, String diffJson) {
        RuleRiskClassifier.RiskAssessment assessment = classifier.assess(diffJson);
        PayerRuleChange change = new PayerRuleChange();
        change.setId(UUID.randomUUID());
        change.setTenantId(tenantId);
        change.setRiskClass(assessment.risk());
        change.setDiff(diffJson);
        change.setReceivedAt(OffsetDateTime.now());
        change.setAutoApplied(false);

        if (assessment.risk() == PayerRuleChange.RiskClass.low) {
            applyInPlace(tenantId, incoming);
            change.setAutoApplied(true);
            change.setAppliedAt(OffsetDateTime.now());
        } else {
            incoming.setStatus(PayerRuleStatus.pending_approval);
            repository.save(incoming);
            change.setPayerRuleId(incoming.getId());
        }
        return change;
    }

    private void applyInPlace(UUID tenantId, PayerRule incoming) {
        repository.findTopByTenantIdAndPayerIdAndPlanIdAndCptCodeAndStatusOrderByVersionDesc(
                tenantId, incoming.getPayerId(), incoming.getPlanId(), incoming.getCptCode(), "active")
            .ifPresentOrElse(
                prev -> {
                    incoming.setId(null);
                    incoming.setTenantId(tenantId);
                    incoming.setVersion(prev.getVersion() + 1);
                    incoming.setStatus(PayerRuleStatus.active);
                    incoming.setCreatedAt(prev.getCreatedAt());
                    incoming.setUpdatedAt(OffsetDateTime.now());
                    repository.save(incoming);
                },
                () -> {
                    incoming.setId(null);
                    incoming.setTenantId(tenantId);
                    incoming.setVersion(1);
                    incoming.setStatus(PayerRuleStatus.active);
                    incoming.setCreatedAt(OffsetDateTime.now());
                    incoming.setUpdatedAt(OffsetDateTime.now());
                    repository.save(incoming);
                });
    }
}
