package com.authpilot.pa_appeals.application;

import com.authpilot.pa_appeals.domain.Appeal;
import com.authpilot.pa_appeals.infrastructure.AppealRepository;
import com.authpilot.pa_packet_assembly.infrastructure.ai.AiServiceClient;
import com.authpilot.shared.application.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class AppealService {

    private final AppealRepository repository;
    private final AiServiceClient aiClient;
    private final AuditService auditService;

    public AppealService(AppealRepository repository, AiServiceClient aiClient, AuditService auditService) {
        this.repository = repository;
        this.aiClient = aiClient;
        this.auditService = auditService;
    }

    @Transactional
    public Appeal draft(UUID tenantId, UUID actorId, UUID priorAuthId, String denialReason) {
        var aiResp = aiClient.draftAppeal(priorAuthId, denialReason);

        Appeal appeal = new Appeal();
        appeal.setId(UUID.randomUUID());
        appeal.setPriorAuthId(priorAuthId);
        appeal.setTenantId(tenantId);
        appeal.setDenialReason(denialReason);
        appeal.setDraftLetter(aiResp.draftText());
        appeal.setCitedEvidenceJson(aiResp.citedEvidenceJson());
        appeal.setStatus(Appeal.Status.awaiting_review);
        appeal.setCreatedBy(actorId);
        appeal.setCreatedAt(OffsetDateTime.now());
        appeal.setUpdatedAt(OffsetDateTime.now());
        repository.save(appeal);

        auditService.record(tenantId, actorId, null, "pa.appeal.drafted",
            "appeal", appeal.getId(), priorAuthId, null);
        return appeal;
    }
}
