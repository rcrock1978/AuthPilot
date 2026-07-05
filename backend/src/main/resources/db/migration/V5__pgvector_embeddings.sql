-- V5__pgvector_embeddings.sql
-- Add pgvector extension and embedding column for retrieval-augmented drafting.

CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE packet_item ADD COLUMN embedding vector(1536);
CREATE INDEX idx_packet_item_embedding ON packet_item USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
