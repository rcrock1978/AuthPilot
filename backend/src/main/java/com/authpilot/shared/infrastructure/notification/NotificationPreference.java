package com.authpilot.shared.infrastructure.notification;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_preference")
@IdClass(NotificationPreference.PrefId.class)
public class NotificationPreference {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Id
    @Enumerated(EnumType.STRING)
    private NotificationEntity.Category category;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    public boolean emailEnabledFor(NotificationEntity.Category c) { return emailEnabled; }
    public boolean inAppEnabledFor(NotificationEntity.Category c) { return inAppEnabled; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID u) { this.userId = u; }
    public NotificationEntity.Category getCategory() { return category; }
    public void setCategory(NotificationEntity.Category c) { this.category = c; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(boolean v) { this.emailEnabled = v; }
    public boolean isInAppEnabled() { return inAppEnabled; }
    public void setInAppEnabled(boolean v) { this.inAppEnabled = v; }

    public static class PrefId implements Serializable {
        private UUID userId;
        private NotificationEntity.Category category;
        public PrefId() {}
        public PrefId(UUID u, NotificationEntity.Category c) { this.userId = u; this.category = c; }
        @Override public boolean equals(Object o) {
            if (!(o instanceof PrefId p)) return false;
            return Objects.equals(userId, p.userId) && category == p.category;
        }
        @Override public int hashCode() { return Objects.hash(userId, category); }
    }
}
