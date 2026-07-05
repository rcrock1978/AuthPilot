package com.authpilot.pa_submission_tracking.application;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.domain.PriorAuthStatus;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_submission_tracking.domain.StatusEvent;
import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import com.authpilot.pa_submission_tracking.infrastructure.StatusEventRepository;
import com.authpilot.shared.application.AuditService;
import com.authpilot.shared.messaging.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Polls the clearinghouse REST API on a configurable interval (default 4h).
 * FR-008: webhook + polling both feed the same status pipeline.
 */
@Component
public class StatusPollingScheduler {

    private static final Logger log = LoggerFactory.getLogger(StatusPollingScheduler.class);

    private final ClearinghouseAdapter adapter;
    private final StatusEventRepository statusEventRepository;
    private final PriorAuthRepository priorAuthRepository;
    private final AuditService auditService;

    public StatusPollingScheduler(ClearinghouseAdapter adapter,
                                  StatusEventRepository statusEventRepository,
                                  PriorAuthRepository priorAuthRepository,
                                  AuditService auditService) {
        this.adapter = adapter;
        this.statusEventRepository = statusEventRepository;
        this.priorAuthRepository = priorAuthRepository;
        this.auditService = auditService;
    }

    @Scheduled(fixedDelayString = "${authpilot.clearinghouse.poll-interval-ms:14400000}")
    public void poll() {
        OffsetDateTime since = OffsetDateTime.now().minus(Duration.ofMinutes(15));
        // Per-tenant pagination in the production impl; skeleton uses a sentinel tenant.
        ClearinghouseAdapter.PollPage page = adapter.poll(UUID.fromString("00000000-0000-0000-0000-000000000000"), since);
        for (ClearinghouseAdapter.DecisionUpdate u : page.updates()) {
            apply(u);
        }
        log.info("polling complete: {} decisions processed", page.updates().size());
    }

    public void apply(ClearinghouseAdapter.DecisionUpdate u) {
        StatusEvent ev = new StatusEvent();
        ev.setId(UUID.randomUUID());
        ev.setPriorAuthId(u.priorAuthId());
        ev.setTenantId(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        ev.setSource(StatusEvent.Source.polling);
        ev.setRawStatus(u.rawStatus());
        ev.setMappedStatus(StatusEvent.MappedStatus.valueOf(u.mappedStatus()));
        ev.setReceivedAt(OffsetDateTime.now());
        ev.setProcessedAt(OffsetDateTime.now());
        ev.setClearinghouseOccurredAt(u.occurredAt());
        if (u.occurredAt() != null) {
            ev.setLatencyMs((int) Duration.between(u.occurredAt(), ev.getReceivedAt()).toMillis());
        }
        statusEventRepository.save(ev);

        priorAuthRepository.findById(u.priorAuthId()).ifPresent(pa -> {
            PriorAuthStatus mapped = mapStatus(u.mappedStatus());
            if (mapped != null) {
                pa.setStatus(mapped);
                pa.setDecisionAt(ev.getReceivedAt());
                pa.setUpdatedAt(OffsetDateTime.now());
                priorAuthRepository.save(pa);
            }
        });
    }

    private PriorAuthStatus mapStatus(String s) {
        if (s == null) return null;
        return switch (s) {
            case "in_review" -> PriorAuthStatus.in_review;
            case "approved" -> PriorAuthStatus.approved;
            case "denied" -> PriorAuthStatus.denied;
            default -> null;
        };
    }
}
