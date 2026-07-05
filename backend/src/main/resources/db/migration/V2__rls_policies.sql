-- V2__rls_policies.sql
-- Enforces multi-tenant isolation at the DB level. Hibernate filters provide
-- defense in depth, but RLS is the canonical boundary (Constitution Principle IV).

-- Helper: current tenant from the session variable. The app sets this on
-- every connection via Hibernate filter / Spring's ConnectionHolder.
CREATE OR REPLACE FUNCTION current_tenant_id() RETURNS UUID AS $$
    SELECT NULLIF(current_setting('app.current_tenant', TRUE), '')::UUID;
$$ LANGUAGE SQL STABLE;

-- Enable RLS on all multi-tenant tables in V1. Each table gets a policy that
-- only returns rows where tenant_id matches the session variable.

DO $$
DECLARE
    t TEXT;
BEGIN
    FOR t IN
        SELECT unnest(ARRAY[
            'app_user',
            'provider_account',
            'notification',
            'audit_event',
            'ai_interaction_log',
            'deletion_evidence'
        ])
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY;', t);
        EXECUTE format(
            'CREATE POLICY tenant_isolation ON %I USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());',
            t
        );
    END LOOP;
END $$;

-- notification_preference is keyed by user_id; tenant scoping is via app_user.
ALTER TABLE notification_preference ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_notification_preference ON notification_preference
    USING (
        EXISTS (SELECT 1 FROM app_user u
                WHERE u.id = notification_preference.user_id
                  AND u.tenant_id = current_tenant_id())
    )
    WITH CHECK (
        EXISTS (SELECT 1 FROM app_user u
                WHERE u.id = notification_preference.user_id
                  AND u.tenant_id = current_tenant_id())
    );

-- Block UPDATE and DELETE on audit_event (append-only). The audit writer only inserts.
CREATE OR REPLACE FUNCTION block_mutation() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_event is append-only; % not permitted', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_event_no_update
    BEFORE UPDATE ON audit_event
    FOR EACH ROW EXECUTE FUNCTION block_mutation();

CREATE TRIGGER audit_event_no_delete
    BEFORE DELETE ON audit_event
    FOR EACH ROW EXECUTE FUNCTION block_mutation();

CREATE TRIGGER ai_interaction_log_no_update
    BEFORE UPDATE ON ai_interaction_log
    FOR EACH ROW EXECUTE FUNCTION block_mutation();

CREATE TRIGGER ai_interaction_log_no_delete
    BEFORE DELETE ON ai_interaction_log
    FOR EACH ROW EXECUTE FUNCTION block_mutation();
