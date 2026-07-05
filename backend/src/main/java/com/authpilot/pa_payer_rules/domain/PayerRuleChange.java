package com.authpilot.pa_payer_rules.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "payer_rule_change")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PayerRuleChange {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "payer_rule_id")
    private UUID payerRuleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_class", nullable = false)
    private RiskClass riskClass;

    @Column(nullable = false, columnDefinition = "jsonb")
    private String diff;

    @Column(name = "auto_applied", nullable = false)
    private boolean autoApplied;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "applied_at")
    private OffsetDateTime appliedAt;

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Enumerated(EnumType.STRING)
    private Decision decision;

    public enum RiskClass { low, high }
    public enum Decision { approved, rejected }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public UUID getPayerRuleId() { return payerRuleId; }
    public void setPayerRuleId(UUID id) { this.payerRuleId = id; }
    public RiskClass getRiskClass() { return riskClass; }
    public void setRiskClass(RiskClass r) { this.riskClass = r; }
    public String getDiff() { return diff; }
    public void setDiff(String d) { this.diff = d; }
    public boolean isAutoApplied() { return autoApplied; }
    public void setAutoApplied(boolean a) { this.autoApplied = a; }
    public OffsetDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(OffsetDateTime t) { this.receivedAt = t; }
    public OffsetDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(OffsetDateTime t) { this.appliedAt = t; }
    public UUID getDecidedBy() { return decidedBy; }
    public void setDecidedBy(UUID d) { this.decidedBy = d; }
    public Decision getDecision() { return decision; }
    public void setDecision(Decision d) { this.decision = d; }
}
