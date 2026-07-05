package com.authpilot.pa_submission_tracking.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "status_event")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class StatusEvent {

    @Id
    private UUID id;

    @Column(name = "prior_auth_id", nullable = false)
    private UUID priorAuthId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Source source;

    @Column(name = "raw_status", nullable = false)
    private String rawStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "mapped_status")
    private MappedStatus mappedStatus;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "clearinghouse_occurred_at")
    private OffsetDateTime clearinghouseOccurredAt;

    public enum Source { polling, webhook }
    public enum MappedStatus { in_review, approved, denied, additional_info_required }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPriorAuthId() { return priorAuthId; }
    public void setPriorAuthId(UUID id) { this.priorAuthId = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public Source getSource() { return source; }
    public void setSource(Source s) { this.source = s; }
    public String getRawStatus() { return rawStatus; }
    public void setRawStatus(String s) { this.rawStatus = s; }
    public MappedStatus getMappedStatus() { return mappedStatus; }
    public void setMappedStatus(MappedStatus s) { this.mappedStatus = s; }
    public OffsetDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(OffsetDateTime t) { this.receivedAt = t; }
    public OffsetDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(OffsetDateTime t) { this.processedAt = t; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer n) { this.latencyMs = n; }
    public OffsetDateTime getClearinghouseOccurredAt() { return clearinghouseOccurredAt; }
    public void setClearinghouseOccurredAt(OffsetDateTime t) { this.clearinghouseOccurredAt = t; }
}
