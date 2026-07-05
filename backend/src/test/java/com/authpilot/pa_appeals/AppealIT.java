package com.authpilot.pa_appeals;

import com.authpilot.pa_appeals.application.AppealService;
import com.authpilot.pa_appeals.domain.Appeal;
import com.authpilot.pa_appeals.infrastructure.AppealRepository;
import com.authpilot.pa_packet_assembly.infrastructure.ai.AiServiceClient;
import com.authpilot.shared.application.AuditService;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppealIT {

    @Test
    void draft_persists_appeal_with_awaiting_review_status() {
        var repo = mock(AppealRepository.class);
        var ai = mock(AiServiceClient.class);
        var audit = mock(AuditService.class);
        when(repo.save(any(Appeal.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ai.draftAppeal(any(), any())).thenReturn(new AiServiceClient.AppealDraftResponse("aid", "letter text", "[]", "{}"));

        var svc = new AppealService(repo, ai, audit);
        Appeal out = svc.draft(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Insufficient justification");
        assertThat(out.getStatus()).isEqualTo(Appeal.Status.awaiting_review);
        assertThat(out.getDraftLetter()).isEqualTo("letter text");
        verify(audit).record(any(), any(), any(), eq("pa.appeal.drafted"), eq("appeal"), any(), any(), any());
    }
}
