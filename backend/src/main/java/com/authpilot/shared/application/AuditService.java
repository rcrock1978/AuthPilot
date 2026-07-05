package com.authpilot.shared.application;

import com.authpilot.shared.infrastructure.audit.AuditEvent;
import com.authpilot.shared.infrastructure.audit.AuditEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(UUID tenantId,
                       UUID actorUserId,
                       String actorRole,
                       String action,
                       String subjectType,
                       UUID subjectId,
                       UUID priorAuthId,
                       String diffJson) {
        String prevHash = repository.findTopByTenantIdOrderByOccurredAtDesc(tenantId)
            .map(AuditEvent::getRowHash)
            .orElse(null);

        String rowHash = hash(prevHash, action, subjectId.toString(), diffJson, OffsetDateTime.now().toString());

        AuditEvent event = new AuditEvent();
        event.setTenantId(tenantId);
        event.setActorUserId(actorUserId);
        event.setActorRole(actorRole);
        event.setAction(action);
        event.setSubjectType(subjectType);
        event.setSubjectId(subjectId);
        event.setPriorAuthId(priorAuthId);
        event.setDiff(diffJson);
        event.setPrevHash(prevHash);
        event.setRowHash(rowHash);
        repository.save(event);
    }

    private String hash(String... parts) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (String p : parts) {
                if (p != null) md.update(p.getBytes(StandardCharsets.UTF_8));
                md.update((byte) 0);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
