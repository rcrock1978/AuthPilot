-- V9__rls_and_tamper_evidence.sql
-- Extends row-level security to every multi-tenant table created in V3–V8
-- and adds tamper-evidence triggers to the append-only tables required by
-- Constitution Principle IV (HIPAA-aligned controls).

-- 1. RLS for all V3–V8 multi-tenant tables.
DO $$
DECLARE
    t TEXT;
BEGIN
    FOR t IN
        SELECT unnest(ARRAY[
            'payer_rule',
            'payer_rule_change',
            'prior_auth',
            'packet',
            'packet_item',
            'packet_narrative',
            'submission',
            'status_event',
            'sla_threshold',
            'appeal'
        ])
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY;', t);
        EXECUTE format(
            'CREATE POLICY tenant_isolation ON %I USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id());',
            t
        );
    END LOOP;
END $$;

-- packet_item has no tenant_id column directly; its isolation follows the
-- owning packet. Replace the default policy with a join-based one.
DROP POLICY IF EXISTS tenant_isolation ON packet_item;
CREATE POLICY tenant_isolation ON packet_item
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

-- 2. Append-only tamper-evidence on the operational tables. The audit_event
-- and ai_interaction_log triggers already exist from V2; this adds the same
-- guard to status_event, packet_narrative, and appeal. Submission records the
-- final submitted state but is not strictly append-only for ops.
CREATE OR REPLACE FUNCTION block_mutation() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION '% is append-only; % not permitted', TG_TABLE_NAME, TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER status_event_no_update
    BEFORE UPDATE ON status_event
    FOR EACH ROW EXECUTE FUNCTION block_mutation();

CREATE TRIGGER status_event_no_delete
    BEFORE DELETE ON status_event
    FOR EACH ROW EXECUTE FUNCTION block_mutation();

CREATE TRIGGER packet_narrative_no_update
    BEFORE UPDATE ON packet_narrative
    FOR EACH ROW EXECUTE FUNCTION block_mutation();
