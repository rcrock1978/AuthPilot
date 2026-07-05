package com.authpilot.shared;

import com.authpilot.pa_appeals.infrastructure.AppealRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PacketNarrativeRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PacketRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_payer_rules.infrastructure.PayerRuleRepository;
import com.authpilot.pa_submission_tracking.infrastructure.StatusEventRepository;
import com.authpilot.pa_submission_tracking.infrastructure.SubmissionRepository;
import com.authpilot.shared.application.RetentionPurgeJob;
import com.authpilot.shared.infrastructure.notification.NotificationRepository;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;

class RetentionPurgeIT {

    @Test
    void purge_runs_without_exception_against_empty_repositories() {
        var pa = mock(PriorAuthRepository.class);
        var pkt = mock(PacketRepository.class);
        var narr = mock(PacketNarrativeRepository.class);
        var appeal = mock(AppealRepository.class);
        var sub = mock(SubmissionRepository.class);
        var se = mock(StatusEventRepository.class);
        var notif = mock(NotificationRepository.class);
        var rule = mock(PayerRuleRepository.class);

        var job = new RetentionPurgeJob(pa, pkt, narr, appeal, sub, se, notif, rule, 10);
        job.purge();  // smoke
    }
}
