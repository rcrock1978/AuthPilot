package com.authpilot.pa_submission_tracking.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "submission")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class Submission {

    @Id
    private UUID id;

    @Column(name = "prior_auth_id", nullable = false)
    private UUID priorAuthId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(name = "clearinghouse_reference")
    private String clearinghouseReference;

    @Column(name = "submitted_by")
    private UUID submittedBy;

    @Column(name = "submitted_at", nullable = false)
    private OffsetDateTime submittedAt;

    @Column(name = "payload_hash", nullable = false)
    private String payloadHash;

    public enum Channel { clearinghouse_rest, fax }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPriorAuthId() { return priorAuthId; }
    public void setPriorAuthId(UUID id) { this.priorAuthId = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public Channel getChannel() { return channel; }
    public void setChannel(Channel c) { this.channel = c; }
    public String getClearinghouseReference() { return clearinghouseReference; }
    public void setClearinghouseReference(String s) { this.clearinghouseReference = s; }
    public UUID getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(UUID id) { this.submittedBy = id; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime t) { this.submittedAt = t; }
    public String getPayloadHash() { return payloadHash; }
    public void setPayloadHash(String s) { this.payloadHash = s; }
}
