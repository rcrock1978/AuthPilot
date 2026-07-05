package com.authpilot.pa_submission_tracking.application;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.shared.application.NotificationDispatcher;
import com.authpilot.shared.domain.NotificationCategory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Walks the worklist and triggers SLA notifications (FR-016). Sends both
 * warn and breach notifications; persists nothing itself.
 */
@Component
public class SlaEvaluator {

    private final PriorAuthRepository priorAuthRepository;
    private final NotificationDispatcher dispatcher;

    public SlaEvaluator(PriorAuthRepository priorAuthRepository, NotificationDispatcher dispatcher) {
        this.priorAuthRepository = priorAuthRepository;
        this.dispatcher = dispatcher;
    }

    public void evaluateAll() {
        OffsetDateTime now = OffsetDateTime.now();
        for (PriorAuth pa : priorAuthRepository.findAll()) {
            if (pa.getSubmittedAt() == null) continue;
            long days = Duration.between(pa.getSubmittedAt(), now).toDays();
            if (days >= 7) {
                dispatcher.send(List.of(pa.getCreatedBy()), NotificationCategory.sla_breach,
                    "PA " + pa.getId() + " is in breach of payer SLA",
                    "This prior authorization has exceeded the 7-day SLA window.", pa.getId());
            } else if (days >= 5) {
                dispatcher.send(List.of(pa.getCreatedBy()), NotificationCategory.sla_warning,
                    "PA " + pa.getId() + " is approaching payer deadline",
                    "This prior authorization is within 2 days of the payer deadline.", pa.getId());
            }
        }
    }
}
