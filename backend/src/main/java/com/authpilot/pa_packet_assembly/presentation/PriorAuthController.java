package com.authpilot.pa_packet_assembly.presentation;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.domain.PriorAuthStatus;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/v1/prior-auths")
public class PriorAuthController {

    private final PriorAuthRepository repository;

    public PriorAuthController(PriorAuthRepository repository) {
        this.repository = repository;
    }

    public record CreateRequest(String patient_fhir_id, String payer_id, String plan_id, String cpt_code, UUID provider_id) {}

    @PostMapping
    public ResponseEntity<PriorAuth> create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreateRequest body) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());

        PriorAuth pa = new PriorAuth();
        pa.setId(UUID.randomUUID());
        pa.setTenantId(tenantId);
        pa.setPatientFhirId(body.patient_fhir_id());
        pa.setPayerId(body.payer_id());
        pa.setPlanId(body.plan_id());
        pa.setCptCode(body.cpt_code());
        pa.setProviderId(body.provider_id());
        pa.setStatus(PriorAuthStatus.draft);
        pa.setCreatedBy(actorId);
        pa.setCreatedAt(OffsetDateTime.now());
        pa.setUpdatedAt(OffsetDateTime.now());
        return ResponseEntity.status(201).body(repository.save(pa));
    }
}
