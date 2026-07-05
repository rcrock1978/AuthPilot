package com.authpilot.pa_payer_rules.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Payer rule aggregate (FR-001, FR-017).
 *
 * The {@code @FilterDef} named {@code tenantFilter} is enabled per-session by
 * {@code com.authpilot.shared.infrastructure.tenant.TenantFilter}.
 */
@Entity
@Table(name = "payer_rule")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PayerRule {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "payer_id", nullable = false)
    private String payerId;

    @Column(name = "plan_id", nullable = false)
    private String planId;

    @Column(name = "cpt_code", nullable = false)
    private String cptCode;

    @Column(name = "pa_required", nullable = false)
    private boolean paRequired;

    @Column(name = "document_checklist", nullable = false, columnDefinition = "jsonb")
    private String documentChecklistJson;

    @Column(name = "medical_necessity_criteria", nullable = false)
    private String medicalNecessityCriteria;

    @Enumerated(EnumType.STRING)
    @Column(name = "submission_method", nullable = false)
    private SubmissionMethod submissionMethod;

    @Column(name = "turnaround_days")
    private Integer turnaroundDays;

    @Column(nullable = false)
    private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayerRuleStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayerRuleSource source;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public String getPayerId() { return payerId; }
    public void setPayerId(String payerId) { this.payerId = payerId; }
    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId; }
    public String getCptCode() { return cptCode; }
    public void setCptCode(String cptCode) { this.cptCode = cptCode; }
    public boolean isPaRequired() { return paRequired; }
    public void setPaRequired(boolean paRequired) { this.paRequired = paRequired; }
    public String getDocumentChecklistJson() { return documentChecklistJson; }
    public void setDocumentChecklistJson(String json) { this.documentChecklistJson = json; }
    public String getMedicalNecessityCriteria() { return medicalNecessityCriteria; }
    public void setMedicalNecessityCriteria(String s) { this.medicalNecessityCriteria = s; }
    public SubmissionMethod getSubmissionMethod() { return submissionMethod; }
    public void setSubmissionMethod(SubmissionMethod m) { this.submissionMethod = m; }
    public Integer getTurnaroundDays() { return turnaroundDays; }
    public void setTurnaroundDays(Integer d) { this.turnaroundDays = d; }
    public int getVersion() { return version; }
    public void setVersion(int v) { this.version = v; }
    public PayerRuleStatus getStatus() { return status; }
    public void setStatus(PayerRuleStatus s) { this.status = s; }
    public PayerRuleSource getSource() { return source; }
    public void setSource(PayerRuleSource s) { this.source = s; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime t) { this.createdAt = t; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime t) { this.updatedAt = t; }
}
