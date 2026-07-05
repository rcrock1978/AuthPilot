package com.authpilot.shared.infrastructure.notification;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification")
public class NotificationEntity {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    private String subject;
    private String body;

    @Column(name = "prior_auth_id")
    private UUID priorAuthId;

    @Column(name = "sent_at", nullable = false)
    private OffsetDateTime sentAt;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    public enum Category { sla_warning, sla_breach, status_change, gap_blocked, appeal_prompt, rule_pending_approval }
    public enum Channel { in_app, email }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID id) { this.userId = id; }
    public Category getCategory() { return category; }
    public void setCategory(Category c) { this.category = c; }
    public Channel getChannel() { return channel; }
    public void setChannel(Channel c) { this.channel = c; }
    public String getSubject() { return subject; }
    public void setSubject(String s) { this.subject = s; }
    public String getBody() { return body; }
    public void setBody(String s) { this.body = s; }
    public UUID getPriorAuthId() { return priorAuthId; }
    public void setPriorAuthId(UUID id) { this.priorAuthId = id; }
    public OffsetDateTime getSentAt() { return sentAt; }
    public void setSentAt(OffsetDateTime t) { this.sentAt = t; }
    public OffsetDateTime getReadAt() { return readAt; }
    public void setReadAt(OffsetDateTime t) { this.readAt = t; }
}
