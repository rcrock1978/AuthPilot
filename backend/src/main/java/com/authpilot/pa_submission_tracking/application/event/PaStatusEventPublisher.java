package com.authpilot.pa_submission_tracking.application.event;

import com.authpilot.pa_submission_tracking.domain.StatusEvent;
import com.authpilot.pa_submission_tracking.infrastructure.StatusEventRepository;
import com.authpilot.shared.messaging.EventEnvelope;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Publishes status events to the {@code pa.status.v1} topic. The Spring Cloud
 * Stream binder (configured in application.yml) routes them to Azure Service
 * Bus; the SSE broadcaster in WorklistController subscribes via the in-process
 * bus for sub-second dashboard updates.
 */
@Component
public class PaStatusEventPublisher {

    private final ApplicationEventPublisher publisher;

    public PaStatusEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publish(StatusEvent ev) {
        EventEnvelope<StatusChangedData> envelope = new EventEnvelope<>(
            "pa.status.changed",
            ev.getTenantId(),
            new StatusChangedData(
                ev.getPriorAuthId(),
                ev.getSource().name(),
                ev.getRawStatus(),
                ev.getMappedStatus() == null ? null : ev.getMappedStatus().name(),
                ev.getClearinghouseOccurredAt(),
                ev.getReceivedAt(),
                ev.getLatencyMs() == null ? 0 : ev.getLatencyMs()));
        publisher.publishEvent(envelope);
    }

    public record StatusChangedData(
        UUID prior_auth_id,
        String source,
        String raw_status,
        String mapped_status,
        OffsetDateTime clearinghouse_occurred_at,
        OffsetDateTime authpilot_received_at,
        int latency_ms) {}
}
