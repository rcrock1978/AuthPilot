package com.authpilot.shared.application;

import com.authpilot.shared.domain.NotificationCategory;
import com.authpilot.shared.infrastructure.notification.NotificationEntity;
import com.authpilot.shared.infrastructure.notification.NotificationPreferenceRepository;
import com.authpilot.shared.infrastructure.notification.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Fan-out to in-app and email honoring per-user NotificationPreferences (FR-016).
 */
@Service
public class NotificationDispatcher {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final EmailSender emailSender;

    public NotificationDispatcher(NotificationRepository notificationRepository,
                                  NotificationPreferenceRepository preferenceRepository,
                                  EmailSender emailSender) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.emailSender = emailSender;
    }

    @Transactional
    public void send(List<UUID> userIds, NotificationCategory category, String subject, String body, UUID priorAuthId) {
        for (UUID userId : userIds) {
            var prefs = preferenceRepository.findById(userId);
            boolean inApp = prefs.map(p -> p.inAppEnabledFor(category)).orElse(true);
            boolean email = prefs.map(p -> p.emailEnabledFor(category)).orElse(true);

            if (inApp) {
                NotificationEntity n = new NotificationEntity();
                n.setId(UUID.randomUUID());
                n.setUserId(userId);
                n.setCategory(category);
                n.setChannel(NotificationEntity.Channel.in_app);
                n.setSubject(subject);
                n.setBody(body);
                n.setPriorAuthId(priorAuthId);
                n.setSentAt(OffsetDateTime.now());
                notificationRepository.save(n);
            }
            if (email) {
                emailSender.send(userId, subject, body);
                NotificationEntity n = new NotificationEntity();
                n.setId(UUID.randomUUID());
                n.setUserId(userId);
                n.setCategory(category);
                n.setChannel(NotificationEntity.Channel.email);
                n.setSubject(subject);
                n.setBody(body);
                n.setPriorAuthId(priorAuthId);
                n.setSentAt(OffsetDateTime.now());
                notificationRepository.save(n);
            }
        }
    }
}
