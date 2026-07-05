"""Payer-guideline ingestion (T067). Reads guideline documents (PDF/HTML) and
chunks them into the `guideline_chunk` table. Each chunk is embedded using
the configured model and stored with payer_id + cpt_code metadata."""
from __future__ import annotations

import os
import uuid
from dataclasses import dataclass

import psycopg

from src.rag.embeddings import embed


@dataclass
class IngestedChunk:
    id: str
    source: str
    text: str


def chunk_text(text: str, max_chars: int = 1500, overlap: int = 150) -> list[str]:
    out: list[str] = []
    i = 0
    while i < len(text):
        out.append(text[i : i + max_chars])
        i += max_chars - overlap
    return [c.strip() for c in out if c.strip()]


def ingest(source_path: str, payer_id: str, cpt_code: str) -> int:
    with open(source_path, encoding="utf-8") as f:
        text = f.read()
    chunks = chunk_text(text)
    db_url = os.getenv("DB_URL", "postgresql://authpilot:authpilot@localhost:5432/authpilot")
    written = 0
    with psycopg.connect(db_url) as conn:
        with conn.cursor() as cur:
            for ch in chunks:
                vec = embed(ch)
                cur.execute(
                    """
                    INSERT INTO guideline_chunk(id, payer_id, cpt_code, source, text, embedding)
                    VALUES (%s, %s, %s, %s, %s, %s::vector)
                    """,
                    (str(uuid.uuid4()), payer_id, cpt_code, source_path, ch, vec),
                )
                written += 1
        conn.commit()
    return written
