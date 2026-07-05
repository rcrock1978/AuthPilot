package com.authpilot.pa_packet_assembly;

import com.authpilot.pa_packet_assembly.application.GapDetector;
import com.authpilot.pa_packet_assembly.domain.Packet;
import com.authpilot.pa_payer_rules.application.PayerRuleQueryService;
import com.authpilot.pa_payer_rules.domain.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PacketMappingTest {

    @Test
    void every_required_checklist_entry_appears_in_result_when_uncovered() {
        var query = mock(PayerRuleQueryService.class);
        var om = new ObjectMapper();
        UUID tenantId = UUID.randomUUID();
        PayerRule rule = new PayerRule();
        rule.setPayerId("BCBS");
        rule.setPlanId("PPO-GOLD");
        rule.setCptCode("73721");
        rule.setDocumentChecklistJson("[{\"code\":\"clinical_notes\",\"label\":\"Clinical notes\"},{\"code\":\"imaging_report\",\"label\":\"Imaging\",\"optional\":true}]");
        rule.setSubmissionMethod(SubmissionMethod.clearinghouse_rest);
        rule.setStatus(PayerRuleStatus.active);
        rule.setSource(PayerRuleSource.manual);
        when(query.latestActive(tenantId, "BCBS", "PPO-GOLD", "73721")).thenReturn(Optional.of(rule));

        var detector = new GapDetector(query, om);
        var result = detector.detect(tenantId, "BCBS", "PPO-GOLD", "73721", Set.of());
        assertThat(result.status()).isEqualTo(Packet.GapStatus.has_gaps);
        assertThat(result.gaps()).hasSize(1);
        assertThat(result.gaps().get(0).code()).isEqualTo("clinical_notes");
    }
}
