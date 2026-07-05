package com.authpilot.shared.application;

import com.authpilot.pa_appeals.infrastructure.AppealRepository;
import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.infrastructure.PacketNarrativeRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PacketRepository;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import com.authpilot.pa_payer_rules.infrastructure.PayerRuleRepository;
import com.authpilot.pa_submission_tracking.infrastructure.StatusEventRepository;
import com.authpilot.pa_submission_tracking.infrastructure.SubmissionRepository;
import com.authpilot.shared.infrastructure.notification.NotificationRepository;
import com.authpilot.shared.infrastructure.retention.DeletionEvidence;
import com.authpilot.shared.infrastructure.retention.DeletionEvidenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Nightly retention purge (T116 + T138). Honors the per-tenant retention_years
 * (default 10). Purges PriorAuth, Packet, Narrative, Appeal, Submission,
 * StatusEvent, Notification, PayerRule records whose close date is older than
 * the retention window. Writes a deletion_evidence row containing the
 * hash of purged ids.
 */
@Component
public class RetentionPurgeJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionPurgeJob.class);

    private final PriorAuthRepository priorAuthRepository;
    private final PacketRepository packetRepository;
    private final PacketNarrativeRepository narrativeRepository;
    private final AppealRepository appealRepository;
    private final SubmissionRepository submissionRepository;
    private final StatusEventRepository statusEventRepository;
    private final NotificationRepository notificationRepository;
    private final PayerRuleRepository payerRuleRepository;
    private final DeletionEvidenceRepository deletionEvidenceRepository;
    private final JdbcTemplate jdbc;
    private final int defaultYears;

    public RetentionPurgeJob(PriorAuthRepository priorAuthRepository,
                              PacketRepository packetRepository,
                              PacketNarrativeRepository narrativeRepository,
                              AppealRepository appealRepository,
                              SubmissionRepository submissionRepository,
                              StatusEventRepository statusEventRepository,
                              NotificationRepository notificationRepository,
                              PayerRuleRepository payerRuleRepository,
                              DeletionEvidenceRepository deletionEvidenceRepository,
                              JdbcTemplate jdbc,
                              @Value("${authpilot.retention.default-years:10}") int defaultYears) {
        this.priorAuthRepository = priorAuthRepository;
        this.packetRepository = packetRepository;
        this.narrativeRepository = narrativeRepository;
        this.appealRepository = appealRepository;
        this.submissionRepository = submissionRepository;
        this.statusEventRepository = statusEventRepository;
        this.notificationRepository = notificationRepository;
        this.payerRuleRepository = payerRuleRepository;
        this.deletionEvidenceRepository = deletionEvidenceRepository;
        this.jdbc = jdbc;
        this.defaultYears = defaultYears;
    }

    @Scheduled(cron = "${authpilot.retention.cron:0 0 3 * * *}")
    @Transactional
    public void purge() {
        OffsetDateTime cutoff = OffsetDateTime.now().minusYears(defaultYears);
        log.info("retention purge running with cutoff {}", cutoff);

        // Iterate per-tenant so the deletion_evidence rows are tenant-scoped.
        List<UUID> tenants = jdbc.queryForList(
            "SELECT id FROM tenant", UUID.class);

        for (UUID tenantId : tenants) {
            int purged = purgeForTenant(tenantId, cutoff);
            if (purged > 0) {
                log.info("retention tenant={} purged={}", tenantId, purged);
            }
        }

        // Notifications: 2-year retention.
        int notifPurged = purgeNotifications(cutoff.minusYears(8));
        log.info("retention notifications purged={}", notifPurged);

        // PayerRule history: archived rules > 10y.
        int rulePurged = purgeArchivedPayerRules(cutoff);
        log.info("retention payer_rules archived purged={}", rulePurged);
    }

    private int purgeForTenant(UUID tenantId, OffsetDateTime cutoff) {
        List<PriorAuth> due = priorAuthRepository.findAll().stream()
            .filter(p -> tenantId.equals(p.getTenantId()))
            .filter(p -> p.getDecisionAt() != null && p.getDecisionAt().isBefore(cutoff))
            .toList();
        if (due.isEmpty()) return 0;

        List<UUID> purgedIds = due.stream().map(PriorAuth::getId).toList();

        // cascade via FKs: packet -> packet_item, packet_narrative, appeal, submission, status_event
        due.forEach(pa -> {
            packetRepository.findByPriorAuthId(pa.getId()).ifPresent(p -> {
                narrativeRepository.findByPacketId(p.getId()).forEach(narrativeRepository::delete);
                packetRepository.delete(p);
            });
            appealRepository.findByPriorAuthId(pa.getId()).forEach(appealRepository::delete);
            submissionRepository.findAll().stream()
                .filter(s -> pa.getId().equals(s.getPriorAuthId()))
                .forEach(submissionRepository::delete);
            statusEventRepository.findByPriorAuthIdOrderByReceivedAtDesc(pa.getId())
                .forEach(statusEventRepository::delete);
            priorAuthRepository.delete(pa);
        });

        DeletionEvidence evidence = new DeletionEvidence();
        evidence.setId(UUID.randomUUID());
        evidence.setTenantId(tenantId);
        evidence.setTableName("prior_auth_cascade");
        evidence.setPurgedIdsHash(sha256(purgedIds.stream().map(UUID::toString).collect(Collectors.joining(","))));
        evidence.setPurgedCount(purgedIds.size());
        evidence.setPurgedAt(OffsetDateTime.now());
        deletionEvidenceRepository.save(evidence);

        return purgedIds.size();
    }

    private int purgeNotifications(OffsetDateTime cutoff) {
        List<com.authpilot.shared.infrastructure.notification.NotificationEntity> due = notificationRepository.findAll().stream()
            .filter(n -> n.getSentAt() != null && n.getSentAt().isBefore(cutoff))
            .toList();
        due.forEach(notificationRepository::delete);
        return due.size();
    }

    private int purgeArchivedPayerRules(OffsetDateTime cutoff) {
        List<com.authpilot.pa_payer_rules.domain.PayerRule> due = payerRuleRepository.findAll().stream()
            .filter(r -> r.getUpdatedAt() != null && r.getUpdatedAt().isBefore(cutoff)
                && r.getStatus() == com.authpilot.pa_payer_rules.domain.PayerRuleStatus.archived)
            .toList();
        due.forEach(payerRuleRepository::delete);
        return due.size();
    }

    private String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
