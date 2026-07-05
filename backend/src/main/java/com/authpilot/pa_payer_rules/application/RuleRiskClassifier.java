package com.authpilot.pa_payer_rules.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Classifies a payer-rule diff as low or high risk per FR-017.
 *
 * Low-risk changes auto-apply; high-risk changes require billing-manager
 * approval. The classification lives here so the policy is testable in
 * isolation and audit-friendly.
 */
@Component
public class RuleRiskClassifier {

    private static final Set<String> HIGH_RISK_FIELDS = Set.of(
        "document_checklist",
        "medical_necessity_criteria",
        "submission_method"
    );

    private static final Set<String> LOW_RISK_FIELDS = Set.of(
        "turnaround_days",
        "description",
        "notes"
    );

    private final ObjectMapper objectMapper;

    public RuleRiskClassifier(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RiskAssessment assess(String diffJson) {
        try {
            JsonNode diff = objectMapper.readTree(diffJson);
            for (String high : HIGH_RISK_FIELDS) {
                if (diff.has(high)) {
                    return new RiskAssessment("high", "field changed: " + high);
                }
            }
            for (String low : LOW_RISK_FIELDS) {
                if (diff.has(low)) {
                    return new RiskAssessment("low", "field changed: " + low);
                }
            }
            // Default: anything we don't recognize goes to high-risk for safety.
            return new RiskAssessment("high", "unrecognized diff keys");
        } catch (Exception e) {
            return new RiskAssessment("high", "diff not parseable: " + e.getMessage());
        }
    }

    public record RiskAssessment(String risk, String reason) {
        public com.authpilot.pa_payer_rules.domain.PayerRuleChange.RiskClass toEnum() {
            return com.authpilot.pa_payer_rules.domain.PayerRuleChange.RiskClass.valueOf(risk);
        }
    }
}
