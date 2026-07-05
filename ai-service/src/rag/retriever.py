"""RAG retriever (T066). Combines pgvector cosine similarity with a lexical
filter over the cited payer-guideline chunks.

Constitution Principle V: every retrieval MUST be traceable — returned chunks
carry an id and a source so the agent can cite them.
"""
from __future__ import annotations

import os
from dataclasses import dataclass

import psycopg


@dataclass(frozen=True)
class RetrievedChunk:
    chunk_id: str
    source: str
    text: str
    score: float


def retrieve(query_embedding: list[float],
             clinical_excerpts: list[str],
             payer_id: str,
             cpt_code: str,
             top_k: int = 8) -> list[RetrievedChunk]:
    """Hybrid retrieval: vector similarity over the guideline table, then a
    lightweight lexical reranker that prefers chunks whose text contains any
    of the redacted clinical excerpts (as a proxy for relevance)."""
    if not query_embedding:
        return []
    db_url = os.getenv("DB_URL", "postgresql://authpilot:authpilot@localhost:5432/authpilot")
    sql = """
        SELECT id, source, text, 1 - (embedding <=> %s::vector) AS score
        FROM guideline_chunk
        WHERE payer_id = %s AND cpt_code = %s
        ORDER BY embedding <=> %s::vector
        LIMIT %s
    """
    with psycopg.connect(db_url) as conn:
        with conn.cursor() as cur:
            cur.execute(sql, (query_embedding, payer_id, cpt_code, query_embedding, top_k))
            rows = cur.fetchall()
    chunks = [RetrievedChunk(str(r[0]), r[1], r[2], float(r[3])) for r in rows]
    if not clinical_excerpts:
        return chunks
    # Lexical reranker: boost chunks that contain a clinical excerpt keyword.
    keywords = {w.lower() for ex in clinical_excerpts for w in ex.split() if len(w) > 4}
    scored = sorted(
        chunks,
        key=lambda c: c.score + sum(0.05 for k in keywords if k in c.text.lower()),
        reverse=True,
    )
    return scored
