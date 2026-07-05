package com.authpilot.shared.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Common envelope for all async events published on Service Bus topics.
 * Documented in {@code contracts/events.md}.
 *
 * Fields:
 *  - event_id: stable UUID for idempotency
 *  - event_type: e.g. {@code pa.status.changed}
 *  - tenant_id: multi-tenant scoping
 *  - occurred_at: producer-side timestamp (UTC)
 *  - traceparent: W3C trace context for cross-service correlation
 *  - data: event-specific payload (subclass-defined)
 */
public final class EventEnvelope<T> {

    @JsonProperty("event_id")
    private UUID eventId;

    @JsonProperty("event_type")
    private String eventType;

    @JsonProperty("tenant_id")
    private UUID tenantId;

    @JsonProperty("occurred_at")
    private OffsetDateTime occurredAt;

    @JsonProperty("traceparent")
    private String traceparent;

    @JsonProperty("data")
    private T data;

    public EventEnvelope() {}

    public EventEnvelope(String eventType, UUID tenantId, T data) {
        this.eventId = UUID.randomUUID();
        this.eventType = eventType;
        this.tenantId = tenantId;
        this.occurredAt = OffsetDateTime.now();
        this.data = data;
    }

    public Message<EventEnvelope<T>> toMessage() {
        return MessageBuilder.withPayload(this)
            .setHeader("event_id", eventId.toString())
            .setHeader("event_type", eventType)
            .setHeader("tenant_id", tenantId.toString())
            .build();
    }

    public UUID getEventId() { return eventId; }
    public void setEventId(UUID eventId) { this.eventId = eventId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(OffsetDateTime occurredAt) { this.occurredAt = occurredAt; }
    public String getTraceparent() { return traceparent; }
    public void setTraceparent(String traceparent) { this.traceparent = traceparent; }
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
}
