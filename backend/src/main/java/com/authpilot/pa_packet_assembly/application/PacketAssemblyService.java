package com.authpilot.pa_packet_assembly.application;

import com.authpilot.pa_payer_rules.application.PayerRuleQueryService;
import com.authpilot.pa_packet_assembly.domain.*;
import com.authpilot.pa_packet_assembly.infrastructure.PacketRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_packet_assembly.infrastructure.fhir.ResilientFhirClient;
import com.authpilot.shared.application.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hl7.fhir.r4.model.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PacketAssemblyService {

    private final PriorAuthRepository priorAuthRepository;
    private final PacketRepository packetRepository;
    private final ResilientFhirClient fhirClient;
    private final PayerRuleQueryService ruleService;
    private final GapDetector gapDetector;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PacketAssemblyService(PriorAuthRepository priorAuthRepository,
                                 PacketRepository packetRepository,
                                 ResilientFhirClient fhirClient,
                                 PayerRuleQueryService ruleService,
                                 GapDetector gapDetector,
                                 AuditService auditService,
                                 ObjectMapper objectMapper) {
        this.priorAuthRepository = priorAuthRepository;
        this.packetRepository = packetRepository;
        this.fhirClient = fhirClient;
        this.ruleService = ruleService;
        this.gapDetector = gapDetector;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Packet assemble(UUID tenantId, UUID actorId, UUID priorAuthId) {
        PriorAuth pa = priorAuthRepository.findById(priorAuthId)
            .orElseThrow(() -> new NoSuchElementException("prior_auth not found: " + priorAuthId));
        if (pa.getStatus() != PriorAuthStatus.draft && pa.getStatus() != PriorAuthStatus.gap_blocked) {
            throw new IllegalStateException("cannot assemble from status " + pa.getStatus());
        }
        pa.setStatus(PriorAuthStatus.assembling);
        pa.setUpdatedAt(OffsetDateTime.now());
        priorAuthRepository.save(pa);

        List<Resource> docs = fhirClient.fetchByPatient(pa.getPatientFhirId(), Resource.class);
        Set<String> covered = docs.stream()
            .map(r -> r.fhirType() + ":" + r.getIdElement().getIdPart())
            .collect(Collectors.toSet());

        var result = gapDetector.detect(tenantId, pa.getPayerId(), pa.getPlanId(), pa.getCptCode(), covered);

        Packet packet = packetRepository.findByPriorAuthId(priorAuthId).orElseGet(Packet::new);
        packet.setId(packet.getId() == null ? UUID.randomUUID() : packet.getId());
        packet.setPriorAuthId(priorAuthId);
        packet.setTenantId(tenantId);
        packet.setAssembledAt(OffsetDateTime.now());
        packet.setGapStatus(result.status());
        try {
            packet.setGapReportJson(objectMapper.writeValueAsString(result.gaps()));
        } catch (Exception e) {
            packet.setGapReportJson("[]");
        }
        packet = packetRepository.save(packet);

        pa.setStatus(result.status() == Packet.GapStatus.blocked
            ? PriorAuthStatus.gap_blocked
            : PriorAuthStatus.assembled);
        priorAuthRepository.save(pa);

        auditService.record(tenantId, actorId, null, "pa.assemble.completed",
            "prior_auth", priorAuthId, priorAuthId,
            String.format("{\"gap_status\":\"%s\",\"gaps\":%d}", result.status(), result.gaps().size()));
        return packet;
    }
}
