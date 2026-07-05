-- V8__appeals.sql
-- Denial appeal lifecycle (FR-009).

CREATE TABLE appeal (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    prior_auth_id   UUID            NOT NULL REFERENCES prior_auth(id) ON DELETE CASCADE,
    tenant_id       UUID            NOT NULL,
    denial_reason   TEXT            NOT NULL,
    draft_letter    TEXT,
    cited_evidence  JSONB,
    status          TEXT            NOT NULL DEFAULT 'drafting' CHECK (status IN (
        'drafting','awaiting_review','submitted','approved','denied','withdrawn'
    )),
    submitted_at    TIMESTAMPTZ,
    created_by      UUID,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_appeal_pa ON appeal(prior_auth_id);
CREATE INDEX idx_appeal_tenant_status ON appeal(tenant_id, status);

ALTER TABLE appeal ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_appeal ON appeal
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());
