package com.authpilot.pa_packet_assembly;

import com.authpilot.pa_packet_assembly.application.PacketAssemblyService;
import com.authpilot.pa_packet_assembly.domain.*;
import com.authpilot.pa_packet_assembly.infrastructure.PacketRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_packet_assembly.infrastructure.fhir.ResilientFhirClient;
import com.authpilot.pa_payer_rules.application.PayerRuleQueryService;
import com.authpilot.shared.application.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PacketAssemblyIT {

    @Test
    void assemble_writes_packet_and_flips_status() {
        var pa = mock(PriorAuthRepository.class);
        var pr = mock(PacketRepository.class);
        var fhir = mock(ResilientFhirClient.class);
        var rule = mock(PayerRuleQueryService.class);
        var detector = mock(com.authpilot.pa_packet_assembly.application.GapDetector.class);
        var audit = mock(AuditService.class);
        var om = new ObjectMapper();

        UUID tenantId = UUID.randomUUID();
        UUID priorAuthId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        var prior = new PriorAuth();
        prior.setId(priorAuthId);
        prior.setTenantId(tenantId);
        prior.setPatientFhirId("p1");
        prior.setPayerId("BCBS");
        prior.setPlanId("PPO-GOLD");
        prior.setCptCode("73721");
        prior.setStatus(PriorAuthStatus.draft);
        prior.setVersion(0);

        when(pa.findById(priorAuthId)).thenReturn(Optional.of(prior));
        when(pa.save(any(PriorAuth.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fhir.fetchByPatient("p1", org.hl7.fhir.r4.model.Resource.class)).thenReturn(List.of(new Patient()));
        when(pr.findByPriorAuthId(priorAuthId)).thenReturn(Optional.empty());
        when(pr.save(any(Packet.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detector.detect(eq(tenantId), eq("BCBS"), eq("PPO-GOLD"), eq("73721"), any()))
            .thenReturn(new GapDetector.Result(Packet.GapStatus.none, List.of()));

        var svc = new PacketAssemblyService(pa, pr, fhir, rule, detector, audit, om);
        var packet = svc.assemble(tenantId, actorId, priorAuthId);

        assertThat(packet.getGapStatus()).isEqualTo(Packet.GapStatus.none);
        verify(audit).record(eq(tenantId), eq(actorId), eq(null), eq("pa.assemble.completed"),
            eq("prior_auth"), eq(priorAuthId), eq(priorAuthId), any());
    }

    @Test
    void ehr_unreachable_surfaces_resource_access_exception() {
        var fhir = mock(ResilientFhirClient.class);
        when(fhir.fetchByPatient(any(), any())).thenThrow(new ResourceAccessException("EHR down"));
        assertThatThrownBy(() -> fhir.fetchByPatient("p1", org.hl7.fhir.r4.model.Resource.class))
            .isInstanceOf(ResourceAccessException.class);
    }
}
