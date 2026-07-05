package com.authpilot.pa_submission_tracking.presentation;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Worklist endpoint (T091) + SSE stream (T095) for real-time dashboard updates.
 * SC-006: < 5s event-to-display.
 */
@RestController
@RequestMapping("/v1/worklist")
public class WorklistController {

    private final PriorAuthRepository repository;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public WorklistController(PriorAuthRepository repository) {
        this.repository = repository;
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(this::heartbeat, 15, 15, TimeUnit.SECONDS);
    }

    @GetMapping
    public ResponseEntity<List<Row>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit) {
        UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        List<PriorAuth> items = repository.findAll().stream()
            .filter(pa -> pa.getTenantId().equals(tenantId))
            .filter(pa -> status == null || pa.getStatus().name().equals(status))
            .sorted((a, b) -> Long.compare(remainingDays(a), remainingDays(b)))
            .limit(limit)
            .toList();
        return ResponseEntity.ok(items.stream().map(this::toRow).toList());
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        return emitter;
    }

    public void broadcast(PriorAuth pa) {
        for (SseEmitter e : emitters) {
            try {
                e.send(SseEmitter.event().name("pa.updated").data(toRow(pa)));
            } catch (IOException ex) {
                emitters.remove(e);
            }
        }
    }

    private void heartbeat() {
        for (SseEmitter e : emitters) {
            try { e.send(SseEmitter.event().comment("keep-alive")); } catch (IOException ignored) {}
        }
    }

    private long remainingDays(PriorAuth pa) {
        if (pa.getSubmittedAt() == null) return Long.MAX_VALUE;
        long days = Duration.between(pa.getSubmittedAt(), OffsetDateTime.now()).toDays();
        return 7 - days;
    }

    private String slaState(PriorAuth pa) {
        long rem = remainingDays(pa);
        if (rem < 0) return "breach";
        if (rem <= 2) return "warn";
        return "on_track";
    }

    private Row toRow(PriorAuth pa) {
        long age = pa.getSubmittedAt() == null ? 0
            : Duration.between(pa.getSubmittedAt(), OffsetDateTime.now()).toDays();
        return new Row(pa.getId(), pa.getPayerId(), pa.getCptCode(), pa.getStatus().name(),
            age, slaState(pa), remainingDays(pa));
    }

    public record Row(UUID prior_auth_id, String payer_id, String cpt_code, String status,
                      long age_days, String sla_state, long sla_remaining_days) {}
}
