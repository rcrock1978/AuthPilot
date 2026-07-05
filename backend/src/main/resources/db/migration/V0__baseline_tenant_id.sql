-- V0__baseline_tenant_id.sql
-- Establishes the tenant_id convention. Every multi-tenant table must include a
-- NOT NULL tenant_id column with an index and an RLS policy (see V2).

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
