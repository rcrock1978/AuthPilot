package com.authpilot.pa_packet_assembly.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Prior authorization aggregate. {@code @Version} drives FR-018 optimistic
 * locking — conflicting writes raise {@link org.springframework.orm.ObjectOptimisticLockingFailureException}
 * and the controller maps it to HTTP 409.
 */
@Entity
@Table(name = "prior_auth")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PriorAuth {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "patient_fhir_id", nullable = false)
    private String patientFhirId;

    @Column(name = "provider_id")
    private UUID providerId;

    @Column(name = "payer_id", nullable = false)
    private String payerId;

    @Column(name = "plan_id", nullable = false)
    private String planId;

    @Column(name = "cpt_code", nullable = false)
    private String cptCode;

    @Column(name = "payer_rule_id")
    private UUID payerRuleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PriorAuthStatus status;

    @Version
    @Column(nullable = false)
    private int version;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "decision_at")
    private OffsetDateTime decisionAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public PriorAuth() { this.status = PriorAuthStatus.draft; }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID t) { this.tenantId = t; }
    public String getPatientFhirId() { return patientFhirId; }
    public void setPatientFhirId(String s) { this.patientFhirId = s; }
    public UUID getProviderId() { return providerId; }
    public void setProviderId(UUID id) { this.providerId = id; }
    public String getPayerId() { return payerId; }
    public void setPayerId(String s) { this.payerId = s; }
    public String getPlanId() { return planId; }
    public void setPlanId(String s) { this.planId = s; }
    public String getCptCode() { return cptCode; }
    public void setCptCode(String s) { this.cptCode = s; }
    public UUID getPayerRuleId() { return payerRuleId; }
    public void setPayerRuleId(UUID id) { this.payerRuleId = id; }
    public PriorAuthStatus getStatus() { return status; }
    public void setStatus(PriorAuthStatus s) { this.status = s; }
    public int getVersion() { return version; }
    public void setVersion(int v) { this.version = v; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime t) { this.submittedAt = t; }
    public OffsetDateTime getDecisionAt() { return decisionAt; }
    public void setDecisionAt(OffsetDateTime t) { this.decisionAt = t; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID id) { this.createdBy = id; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime t) { this.createdAt = t; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime t) { this.updatedAt = t; }
}
