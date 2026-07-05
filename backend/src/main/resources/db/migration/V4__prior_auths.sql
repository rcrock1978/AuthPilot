-- V4__prior_auths.sql
-- Prior authorization aggregate, packet, packet items (FR-002, FR-003, FR-004, FR-018).

CREATE TABLE prior_auth (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID            NOT NULL,
    patient_fhir_id TEXT            NOT NULL,
    provider_id     UUID,
    payer_id        TEXT            NOT NULL,
    plan_id         TEXT            NOT NULL,
    cpt_code        TEXT            NOT NULL,
    payer_rule_id   UUID,
    status          TEXT            NOT NULL DEFAULT 'draft' CHECK (status IN (
        'draft','assembling','assembled','gap_blocked','submitted','in_review',
        'approved','denied','appealed','appeal_approved','appeal_denied','withdrawn','closed'
    )),
    version         INTEGER         NOT NULL DEFAULT 0,
    submitted_at    TIMESTAMPTZ,
    decision_at     TIMESTAMPTZ,
    created_by      UUID,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_prior_auth_worklist ON prior_auth(tenant_id, status, submitted_at DESC);
CREATE INDEX idx_prior_auth_payer ON prior_auth(tenant_id, payer_id, plan_id, cpt_code);

ALTER TABLE prior_auth ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_prior_auth ON prior_auth
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());

CREATE TABLE packet (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    prior_auth_id   UUID            NOT NULL UNIQUE REFERENCES prior_auth(id) ON DELETE CASCADE,
    tenant_id       UUID            NOT NULL,
    assembled_at    TIMESTAMPTZ,
    gap_status      TEXT            NOT NULL DEFAULT 'none' CHECK (gap_status IN ('none','has_gaps','blocked')),
    gap_report      JSONB,
    narrative_id    UUID
);
CREATE INDEX idx_packet_pa ON packet(prior_auth_id);

ALTER TABLE packet ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_packet ON packet
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());

CREATE TABLE packet_item (
    id                  UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    packet_id           UUID            NOT NULL REFERENCES packet(id) ON DELETE CASCADE,
    requirement_code    TEXT            NOT NULL,
    fhir_resource_type  TEXT            NOT NULL,
    fhir_resource_id    TEXT            NOT NULL,
    redacted_excerpt    TEXT
);
CREATE INDEX idx_packet_item_packet ON packet_item(packet_id);

ALTER TABLE packet_item ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_packet_item ON packet_item
    USING (
        EXISTS (SELECT 1 FROM packet p
                WHERE p.id = packet_item.packet_id
                  AND p.tenant_id = current_tenant_id())
    )
    WITH CHECK (
        EXISTS (SELECT 1 FROM packet p
                WHERE p.id = packet_item.packet_id
                  AND p.tenant_id = current_tenant_id())
    );
