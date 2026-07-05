-- V10__guideline_chunk.sql
-- RAG retrieval store for payer-guideline citations (FR-005, FR-009).
-- Referenced by ai-service/src/rag/{retriever,guideline_ingestor}.py.

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE guideline_chunk (
    id          UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    payer_id    TEXT            NOT NULL,
    cpt_code    TEXT            NOT NULL,
    source      TEXT            NOT NULL,
    text        TEXT            NOT NULL,
    embedding   vector(1536),
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_guideline_chunk_payer_cpt ON guideline_chunk(payer_id, cpt_code);
CREATE INDEX idx_guideline_chunk_embedding ON guideline_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

-- Tenancy is implicit (guideline chunks are shared across tenants); however
-- the table still goes through the standard defenses for hygiene.
ALTER TABLE guideline_chunk ENABLE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation_guideline_chunk ON guideline_chunk
    USING (true) WITH CHECK (true);
