-- V1__core_schema.sql
-- Cross-cutting tables: tenant, app_user, provider_account, notification,
-- notification_preference, audit_event, ai_interaction_log.
-- Every table carries a NOT NULL tenant_id; RLS policies are added in V2.

CREATE TABLE tenant (
    id                          UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    name                        TEXT            NOT NULL,
    external_id                 TEXT            NOT NULL UNIQUE,
    clearinghouse_account_ref   TEXT,
    notification_sender_email   TEXT,
    retention_years             SMALLINT        NOT NULL DEFAULT 10,
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE TABLE app_user (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID            NOT NULL REFERENCES tenant(id),
    external_id     TEXT            NOT NULL,
    email           TEXT            NOT NULL,
    display_name    TEXT,
    role            TEXT            NOT NULL CHECK (role IN ('billing_manager','prior_auth_specialist','clinic_admin')),
    status          TEXT            NOT NULL DEFAULT 'active' CHECK (status IN ('active','invited','disabled')),
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, external_id)
);
CREATE INDEX idx_app_user_tenant ON app_user(tenant_id);

CREATE TABLE provider_account (
    id                  UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id           UUID        NOT NULL REFERENCES tenant(id),
    npi                 TEXT        NOT NULL,
    legal_name          TEXT        NOT NULL,
    payer_contracts     JSONB,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, npi)
);
CREATE INDEX idx_provider_account_tenant ON provider_account(tenant_id);

CREATE TABLE notification (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID            NOT NULL,
    user_id         UUID            NOT NULL REFERENCES app_user(id),
    category        TEXT            NOT NULL CHECK (category IN (
        'sla_warning','sla_breach','status_change','gap_blocked','appeal_prompt','rule_pending_approval'
    )),
    channel         TEXT            NOT NULL CHECK (channel IN ('in_app','email')),
    subject         TEXT            NOT NULL,
    body            TEXT            NOT NULL,
    prior_auth_id   UUID,
    sent_at         TIMESTAMPTZ     NOT NULL DEFAULT now(),
    read_at         TIMESTAMPTZ
);
CREATE INDEX idx_notification_user_sent ON notification(tenant_id, user_id, sent_at DESC);
CREATE INDEX idx_notification_pa ON notification(prior_auth_id);

CREATE TABLE notification_preference (
    user_id         UUID    NOT NULL REFERENCES app_user(id),
    category        TEXT    NOT NULL CHECK (category IN (
        'sla_warning','sla_breach','status_change','gap_blocked','appeal_prompt','rule_pending_approval'
    )),
    email_enabled   BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled  BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (user_id, category)
);

-- Append-only audit chain. Updates and deletes are blocked by triggers (V2).
CREATE TABLE audit_event (
    id              UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID            NOT NULL,
    actor_user_id   UUID,
    actor_role      TEXT,
    action          TEXT            NOT NULL,
    subject_type    TEXT            NOT NULL,
    subject_id      UUID            NOT NULL,
    prior_auth_id   UUID,
    diff            JSONB,
    occurred_at     TIMESTAMPTZ     NOT NULL DEFAULT now(),
    prev_hash       TEXT,
    row_hash        TEXT            NOT NULL
);
CREATE INDEX idx_audit_tenant_occurred ON audit_event(tenant_id, occurred_at DESC);
CREATE INDEX idx_audit_subject ON audit_event(subject_type, subject_id, occurred_at DESC);
CREATE INDEX idx_audit_pa ON audit_event(prior_auth_id);

-- AI interaction log. prompt_redacted and response_redacted MUST be PHI-free.
CREATE TABLE ai_interaction_log (
    id                  UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id           UUID            NOT NULL,
    purpose             TEXT            NOT NULL,
    model               TEXT            NOT NULL,
    model_version       TEXT,
    prompt_template_id  TEXT,
    prompt_redacted     TEXT            NOT NULL,
    response_redacted   TEXT            NOT NULL,
    cited_chunk_ids     UUID[],
    eval_scores         JSONB,
    guardrail_flags     JSONB,
    latency_ms          INTEGER,
    tokens_in           INTEGER,
    tokens_out          INTEGER,
    cost_usd            NUMERIC(10,6),
    trace_id            TEXT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_ai_log_tenant_created ON ai_interaction_log(tenant_id, created_at DESC);
CREATE INDEX idx_ai_log_purpose ON ai_interaction_log(purpose, created_at DESC);

-- Deletion evidence: hash of purged record ids. Written by the retention job.
CREATE TABLE deletion_evidence (
    id              UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id       UUID        NOT NULL,
    table_name      TEXT        NOT NULL,
    purged_ids_hash TEXT        NOT NULL,
    purged_count    INTEGER     NOT NULL,
    purged_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_deletion_evidence_tenant ON deletion_evidence(tenant_id, purged_at DESC);
