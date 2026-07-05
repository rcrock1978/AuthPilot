package com.authpilot.pa_packet_assembly.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "packet")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class Packet {

    @Id
    private UUID id;

    @Column(name = "prior_auth_id", nullable = false, unique = true)
    private UUID priorAuthId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "assembled_at")
    private OffsetDateTime assembledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "gap_status", nullable = false)
    private GapStatus gapStatus;

    @Column(name = "gap_report", columnDefinition = "jsonb")
    private String gapReportJson;

    @Column(name = "narrative_id")
    private UUID narrativeId;

    public enum GapStatus { none, has_gaps, blocked }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPriorAuthId() { return priorAuthId; }
    public void setPriorAuthId(UUID id) { this.priorAuthId = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public OffsetDateTime getAssembledAt() { return assembledAt; }
    public void setAssembledAt(OffsetDateTime t) { this.assembledAt = t; }
    public GapStatus getGapStatus() { return gapStatus; }
    public void setGapStatus(GapStatus s) { this.gapStatus = s; }
    public String getGapReportJson() { return gapReportJson; }
    public void setGapReportJson(String s) { this.gapReportJson = s; }
    public UUID getNarrativeId() { return narrativeId; }
    public void setNarrativeId(UUID id) { this.narrativeId = id; }
}
