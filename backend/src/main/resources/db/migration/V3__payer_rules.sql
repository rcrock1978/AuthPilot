-- V3__payer_rules.sql
-- Payer rule library (FR-001, FR-017) + change audit table.

CREATE TABLE payer_rule (
    id                          UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id                   UUID            NOT NULL,
    payer_id                    TEXT            NOT NULL,
    plan_id                     TEXT            NOT NULL,
    cpt_code                    TEXT            NOT NULL,
    pa_required                 BOOLEAN         NOT NULL,
    document_checklist          JSONB           NOT NULL,
    medical_necessity_criteria  TEXT            NOT NULL,
    submission_method           TEXT            NOT NULL CHECK (submission_method IN ('clearinghouse_rest','fax')),
    turnaround_days             SMALLINT,
    version                     INTEGER         NOT NULL DEFAULT 1,
    status                      TEXT            NOT NULL DEFAULT 'active' CHECK (status IN ('active','pending_approval','archived')),
    source                      TEXT            NOT NULL CHECK (source IN ('clearinghouse_feed','manual')),
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ     NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, payer_id, plan_id, cpt_code, version)
);
CREATE INDEX idx_payer_rule_lookup ON payer_rule(tenant_id, payer_id, plan_id, cpt_code, status);
CREATE INDEX idx_payer_rule_status ON payer_rule(tenant_id, status);

ALTER TABLE payer_rule ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_payer_rule ON payer_rule
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());

CREATE TABLE payer_rule_change (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID            NOT NULL,
    payer_rule_id   UUID            REFERENCES payer_rule(id),
    risk_class      TEXT            NOT NULL CHECK (risk_class IN ('low','high')),
    diff            JSONB           NOT NULL,
    auto_applied    BOOLEAN         NOT NULL,
    received_at     TIMESTAMPTZ     NOT NULL DEFAULT now(),
    applied_at      TIMESTAMPTZ,
    decided_by      UUID,
    decision        TEXT            CHECK (decision IN ('approved','rejected'))
);
CREATE INDEX idx_payer_rule_change_tenant ON payer_rule_change(tenant_id, received_at DESC);

ALTER TABLE payer_rule_change ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_payer_rule_change ON payer_rule_change
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());
