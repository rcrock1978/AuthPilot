package com.authpilot.pa_submission_tracking;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.domain.PriorAuthStatus;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_submission_tracking.application.SubmissionService;
import com.authpilot.pa_submission_tracking.domain.Submission;
import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import com.authpilot.pa_submission_tracking.infrastructure.SubmissionRepository;
import com.authpilot.shared.application.AuditService;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SubmissionIT {

    @Test
    void first_submit_wins_second_returns_optimistic_lock() {
        var pa = mock(PriorAuthRepository.class);
        var sub = mock(SubmissionRepository.class);
        var adapter = mock(ClearinghouseAdapter.class);
        var audit = mock(AuditService.class);

        UUID tenantId = UUID.randomUUID();
        UUID priorAuthId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        PriorAuth entity = new PriorAuth();
        entity.setId(priorAuthId);
        entity.setTenantId(tenantId);
        entity.setStatus(PriorAuthStatus.assembled);
        when(pa.findById(priorAuthId)).thenReturn(Optional.of(entity));
        when(adapter.submit(eq(tenantId), eq(priorAuthId), any())).thenReturn(
            new ClearinghouseAdapter.SubmitResult("REF-1", "hash1"));
        when(sub.save(any(Submission.class))).thenAnswer(inv -> inv.getArgument(0));

        // First call succeeds; subsequent calls bump version and a second save
        // raises the optimistic lock exception.
        when(pa.save(any(PriorAuth.class)))
            .thenAnswer(inv -> inv.getArgument(0))
            .thenThrow(new ObjectOptimisticLockingFailureException(PriorAuth.class, priorAuthId));

        var svc = new SubmissionService(pa, sub, adapter, audit);
        Submission s = svc.submit(tenantId, actorId, priorAuthId);
        assertThat(s.getClearinghouseReference()).isEqualTo("REF-1");
        assertThatThrownBy(() -> svc.submit(tenantId, actorId, priorAuthId))
            .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }
}
