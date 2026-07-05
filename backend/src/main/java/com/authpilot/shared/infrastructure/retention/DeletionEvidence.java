package com.authpilot.shared.infrastructure.retention;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "deletion_evidence")
public class DeletionEvidence {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "table_name", nullable = false)
    private String tableName;

    @Column(name = "purged_ids_hash", nullable = false)
    private String purgedIdsHash;

    @Column(name = "purged_count", nullable = false)
    private int purgedCount;

    @Column(name = "purged_at", nullable = false)
    private OffsetDateTime purgedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public String getTableName() { return tableName; }
    public void setTableName(String s) { this.tableName = s; }
    public String getPurgedIdsHash() { return purgedIdsHash; }
    public void setPurgedIdsHash(String s) { this.purgedIdsHash = s; }
    public int getPurgedCount() { return purgedCount; }
    public void setPurgedCount(int n) { this.purgedCount = n; }
    public OffsetDateTime getPurgedAt() { return purgedAt; }
    public void setPurgedAt(OffsetDateTime t) { this.purgedAt = t; }
}
