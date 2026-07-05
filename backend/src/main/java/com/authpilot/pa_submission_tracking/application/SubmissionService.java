package com.authpilot.pa_submission_tracking.application;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.domain.PriorAuthStatus;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_submission_tracking.domain.Submission;
import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import com.authpilot.pa_submission_tracking.infrastructure.SubmissionRepository;
import com.authpilot.shared.application.AuditService;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Implements FR-007 (submit) and FR-018 (optimistic locking). The controller
 * catches {@link ObjectOptimisticLockingFailureException} and returns 409.
 */
@Service
public class SubmissionService {

    private final PriorAuthRepository priorAuthRepository;
    private final SubmissionRepository submissionRepository;
    private final ClearinghouseAdapter adapter;
    private final AuditService auditService;

    public SubmissionService(PriorAuthRepository priorAuthRepository,
                             SubmissionRepository submissionRepository,
                             ClearinghouseAdapter adapter,
                             AuditService auditService) {
        this.priorAuthRepository = priorAuthRepository;
        this.submissionRepository = submissionRepository;
        this.adapter = adapter;
        this.auditService = auditService;
    }

    @Transactional
    public Submission submit(UUID tenantId, UUID actorId, UUID priorAuthId) {
        PriorAuth pa = priorAuthRepository.findById(priorAuthId)
            .orElseThrow(() -> new java.util.NoSuchElementException("prior_auth not found: " + priorAuthId));
        if (pa.getStatus() != PriorAuthStatus.assembled) {
            throw new IllegalStateException("cannot submit from status " + pa.getStatus());
        }
        byte[] payload = ("pa:" + priorAuthId).getBytes();
        ClearinghouseAdapter.SubmitResult result = adapter.submit(tenantId, priorAuthId, payload);

        Submission s = new Submission();
        s.setId(UUID.randomUUID());
        s.setPriorAuthId(priorAuthId);
        s.setTenantId(tenantId);
        s.setChannel(Submission.Channel.clearinghouse_rest);
        s.setClearinghouseReference(result.reference());
        s.setSubmittedBy(actorId);
        s.setSubmittedAt(OffsetDateTime.now());
        s.setPayloadHash(result.payloadHash());
        submissionRepository.save(s);

        pa.setStatus(PriorAuthStatus.submitted);
        pa.setSubmittedAt(OffsetDateTime.now());
        pa.setUpdatedAt(OffsetDateTime.now());
        priorAuthRepository.save(pa);

        auditService.record(tenantId, actorId, null, "pa.submitted",
            "prior_auth", priorAuthId, priorAuthId,
            String.format("{\"reference\":\"%s\"}", result.reference()));
        return s;
    }
}
