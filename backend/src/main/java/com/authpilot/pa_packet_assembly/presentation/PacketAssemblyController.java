package com.authpilot.pa_packet_assembly.presentation;

import com.authpilot.pa_packet_assembly.application.PacketAssemblyService;
import com.authpilot.pa_packet_assembly.domain.Packet;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/prior-auths")
public class PacketAssemblyController {

    private final PacketAssemblyService service;

    public PacketAssemblyController(PacketAssemblyService service) {
        this.service = service;
    }

    @PostMapping("/{id}/assemble")
    public ResponseEntity<?> assemble(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        UUID actorId = UUID.fromString(jwt.getSubject());
        try {
            Packet packet = service.assemble(tenantId, actorId, id);
            return ResponseEntity.ok().eTag(String.valueOf(packet.getId().hashCode())).body(packet);
        } catch (ObjectOptimisticLockingFailureException ex) {
            return ResponseEntity.status(409)
                .body(new ErrorBody("pa_version_mismatch", "Prior auth was modified by another user. Please reload."));
        }
    }

    public record ErrorBody(String code, String message) {}
}
