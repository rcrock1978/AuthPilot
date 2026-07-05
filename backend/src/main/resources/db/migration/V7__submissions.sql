-- V7__submissions.sql
-- Submission, status events, SLA thresholds (FR-007, FR-008, FR-016).

CREATE TABLE submission (
    id                      UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    prior_auth_id           UUID            NOT NULL REFERENCES prior_auth(id) ON DELETE CASCADE,
    tenant_id               UUID            NOT NULL,
    channel                 TEXT            NOT NULL CHECK (channel IN ('clearinghouse_rest','fax')),
    clearinghouse_reference TEXT,
    submitted_by            UUID,
    submitted_at            TIMESTAMPTZ     NOT NULL DEFAULT now(),
    payload_hash            TEXT            NOT NULL
);
CREATE INDEX idx_submission_pa ON submission(prior_auth_id);

ALTER TABLE submission ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_submission ON submission
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());

CREATE TABLE status_event (
    id                          UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    prior_auth_id               UUID            NOT NULL REFERENCES prior_auth(id) ON DELETE CASCADE,
    tenant_id                   UUID            NOT NULL,
    source                      TEXT            NOT NULL CHECK (source IN ('polling','webhook')),
    raw_status                  TEXT            NOT NULL,
    mapped_status               TEXT            CHECK (mapped_status IN ('in_review','approved','denied','additional_info_required')),
    received_at                 TIMESTAMPTZ     NOT NULL DEFAULT now(),
    processed_at                TIMESTAMPTZ,
    latency_ms                  INTEGER,
    clearinghouse_occurred_at   TIMESTAMPTZ
);
CREATE INDEX idx_status_event_pa ON status_event(prior_auth_id, received_at DESC);
CREATE INDEX idx_status_event_tenant_received ON status_event(tenant_id, received_at DESC);

ALTER TABLE status_event ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_status_event ON status_event
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());

CREATE TABLE sla_threshold (
    id                  UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id           UUID        NOT NULL,
    payer_rule_id       UUID,
    warn_at_days        SMALLINT    NOT NULL,
    breach_at_days      SMALLINT    NOT NULL,
    notify_user_ids     UUID[]
);

ALTER TABLE sla_threshold ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_sla_threshold ON sla_threshold
    USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());
