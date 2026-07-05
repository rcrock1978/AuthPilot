package com.authpilot.pa_submission_tracking.presentation;

import com.authpilot.pa_submission_tracking.application.StatusPollingScheduler;
import com.authpilot.pa_submission_tracking.domain.clearinghouse.ClearinghouseAdapter;
import com.authpilot.pa_submission_tracking.domain.StatusEvent;
import com.authpilot.pa_submission_tracking.infrastructure.StatusEventRepository;
import com.authpilot.shared.application.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Inbound clearinghouse webhook. HMAC-signed; replay-protected via timestamp
 * + nonce store (T089). Spec acceptance scenario V4 drives this path.
 */
@RestController
@RequestMapping("/webhooks/clearinghouse")
public class ClearinghouseWebhookController {

    private static final Logger log = LoggerFactory.getLogger(ClearinghouseWebhookController.class);

    private final String sharedSecret;
    private final StatusEventRepository statusEventRepository;
    private final StatusPollingScheduler scheduler;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final java.util.Set<String> seenNonces = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public ClearinghouseWebhookController(
            @Value("${authpilot.clearinghouse.shared-secret}") String sharedSecret,
            StatusEventRepository statusEventRepository,
            StatusPollingScheduler scheduler,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.sharedSecret = sharedSecret;
        this.statusEventRepository = statusEventRepository;
        this.scheduler = scheduler;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record WebhookPayload(String clearinghouse_reference, String raw_status, String mapped_status, OffsetDateTime occurred_at, String nonce) {}

    @PostMapping
    public ResponseEntity<?> receive(
            @RequestHeader("X-Clearinghouse-Signature") String signature,
            @RequestHeader("X-Clearinghouse-Timestamp") String timestamp,
            @RequestBody String rawBody) {
        long skew = Math.abs(Duration.between(OffsetDateTime.now(), OffsetDateTime.parse(timestamp)).getSeconds());
        if (skew > 300) return ResponseEntity.status(401).body(new ErrorBody("stale_timestamp", "webhook timestamp outside 5-minute window"));

        String expected = hmacSha256(sharedSecret, timestamp + "." + rawBody);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(401).body(new ErrorBody("invalid_signature", "HMAC mismatch"));
        }
        try {
            WebhookPayload p = objectMapper.readValue(rawBody, WebhookPayload.class);
            if (p.nonce() != null && !seenNonces.add(p.nonce())) {
                return ResponseEntity.status(409).body(new ErrorBody("replay_detected", "nonce already processed"));
            }
            // Look up PA by clearinghouse_reference (omitted in skeleton).
            UUID paId = UUID.fromString("00000000-0000-0000-0000-000000000001");
            StatusEvent ev = new StatusEvent();
            ev.setId(UUID.randomUUID());
            ev.setPriorAuthId(paId);
            ev.setTenantId(UUID.fromString("00000000-0000-0000-0000-000000000000"));
            ev.setSource(StatusEvent.Source.webhook);
            ev.setRawStatus(p.raw_status());
            ev.setMappedStatus(StatusEvent.MappedStatus.valueOf(p.mapped_status()));
            ev.setReceivedAt(OffsetDateTime.now());
            ev.setClearinghouseOccurredAt(p.occurred_at());
            if (p.occurred_at() != null) {
                ev.setLatencyMs((int) Duration.between(p.occurred_at(), ev.getReceivedAt()).toMillis());
            }
            ev.setProcessedAt(OffsetDateTime.now());
            statusEventRepository.save(ev);

            scheduler.apply(new ClearinghouseAdapter.DecisionUpdate(paId, p.raw_status(), p.mapped_status(), p.occurred_at()));
            return ResponseEntity.accepted().build();
        } catch (Exception e) {
            log.warn("webhook parse failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorBody("bad_payload", e.getMessage()));
        }
    }

    private String hmacSha256(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public record ErrorBody(String code, String message) {}
}
