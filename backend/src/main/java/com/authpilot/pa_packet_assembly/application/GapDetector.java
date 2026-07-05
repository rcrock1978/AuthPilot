package com.authpilot.pa_packet_assembly.application;

import com.authpilot.pa_payer_rules.application.PayerRuleQueryService;
import com.authpilot.pa_payer_rules.domain.PayerRule;
import com.authpilot.pa_packet_assembly.domain.Packet;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Compares the assembled packet's items against the active payer rule's
 * {@code document_checklist} and emits a structured gap report. FR-004.
 */
@Component
public class GapDetector {

    private final PayerRuleQueryService ruleService;
    private final ObjectMapper objectMapper;

    public GapDetector(PayerRuleQueryService ruleService, ObjectMapper objectMapper) {
        this.ruleService = ruleService;
        this.objectMapper = objectMapper;
    }

    public Result detect(UUID tenantId, String payerId, String planId, String cptCode, Set<String> coveredRequirementCodes) {
        Optional<PayerRule> rule = ruleService.latestActive(tenantId, payerId, planId, cptCode);
        if (rule.isEmpty()) {
            return new Result(Packet.GapStatus.blocked, List.of(new Gap("no_active_rule", "No active payer rule for " + payerId + "/" + planId + "/" + cptCode)));
        }
        try {
            JsonNode checklist = objectMapper.readTree(rule.get().getDocumentChecklistJson());
            List<Gap> gaps = new ArrayList<>();
            for (JsonNode item : checklist) {
                String code = item.path("code").asText();
                boolean optional = item.path("optional").asBoolean(false);
                if (optional) continue;
                if (!coveredRequirementCodes.contains(code)) {
                    gaps.add(new Gap(code, item.path("label").asText("missing required document")));
                }
            }
            if (gaps.isEmpty()) return new Result(Packet.GapStatus.none, List.of());
            return new Result(Packet.GapStatus.has_gaps, gaps);
        } catch (Exception e) {
            return new Result(Packet.GapStatus.blocked, List.of(new Gap("checklist_parse", e.getMessage())));
        }
    }

    public record Gap(String code, String label) {}
    public record Result(Packet.GapStatus status, List<Gap> gaps) {}
}
