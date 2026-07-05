package com.authpilot.pa_appeals.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "appeal")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class Appeal {

    @Id
    private UUID id;

    @Column(name = "prior_auth_id", nullable = false)
    private UUID priorAuthId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "denial_reason", nullable = false)
    private String denialReason;

    @Column(name = "draft_letter", columnDefinition = "text")
    private String draftLetter;

    @Column(name = "cited_evidence", columnDefinition = "jsonb")
    private String citedEvidenceJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public enum Status { drafting, awaiting_review, submitted, approved, denied, withdrawn }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPriorAuthId() { return priorAuthId; }
    public void setPriorAuthId(UUID id) { this.priorAuthId = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public String getDenialReason() { return denialReason; }
    public void setDenialReason(String s) { this.denialReason = s; }
    public String getDraftLetter() { return draftLetter; }
    public void setDraftLetter(String s) { this.draftLetter = s; }
    public String getCitedEvidenceJson() { return citedEvidenceJson; }
    public void setCitedEvidenceJson(String s) { this.citedEvidenceJson = s; }
    public Status getStatus() { return status; }
    public void setStatus(Status s) { this.status = s; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime t) { this.submittedAt = t; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID id) { this.createdBy = id; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime t) { this.createdAt = t; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime t) { this.updatedAt = t; }
}
