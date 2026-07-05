package com.authpilot.pa_packet_assembly.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "packet_narrative")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PacketNarrative {

    @Id
    private UUID id;

    @Column(name = "packet_id", nullable = false)
    private UUID packetId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "draft_text", columnDefinition = "text")
    private String draftText;

    @Column(name = "cited_chunks", columnDefinition = "jsonb")
    private String citedChunksJson;

    @Column(name = "eval_scores", columnDefinition = "jsonb")
    private String evalScoresJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "revision_count", nullable = false)
    private int revisionCount;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public enum Status { drafting, awaiting_review, approved, rejected, revising }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPacketId() { return packetId; }
    public void setPacketId(UUID id) { this.packetId = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public String getDraftText() { return draftText; }
    public void setDraftText(String s) { this.draftText = s; }
    public String getCitedChunksJson() { return citedChunksJson; }
    public void setCitedChunksJson(String s) { this.citedChunksJson = s; }
    public String getEvalScoresJson() { return evalScoresJson; }
    public void setEvalScoresJson(String s) { this.evalScoresJson = s; }
    public Status getStatus() { return status; }
    public void setStatus(Status s) { this.status = s; }
    public int getRevisionCount() { return revisionCount; }
    public void setRevisionCount(int n) { this.revisionCount = n; }
    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID id) { this.approvedBy = id; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(OffsetDateTime t) { this.approvedAt = t; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime t) { this.createdAt = t; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime t) { this.updatedAt = t; }
}
