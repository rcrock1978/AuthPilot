-- V6__narratives.sql
-- Medical-necessity narrative drafts (FR-005, FR-006, FR-014).

CREATE TABLE packet_narrative (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    packet_id       UUID            NOT NULL REFERENCES packet(id) ON DELETE CASCADE,
    tenant_id       UUID            NOT NULL,
    draft_text      TEXT,
    cited_chunks    JSONB,
    eval_scores     JSONB,
    status          TEXT            NOT NULL DEFAULT 'drafting' CHECK (status IN (
        'drafting','awaiting_review','approved','rejected','revising'
    )),
    revision_count  INTEGER         NOT NULL DEFAULT 0,
    approved_by     UUID,
    approved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_narrative_packet ON packet_narrative(packet_id);
CREATE INDEX idx_narrative_tenant_status ON packet_narrative(tenant_id, status);

ALTER TABLE packet_narrative ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_narrative ON packet_narrative
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());
