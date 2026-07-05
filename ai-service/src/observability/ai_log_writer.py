"""Context manager that writes one row to ai_interaction_log on exit.

Usage:
    with write_ai_interaction(pa_id, "narrative_draft", "gpt-4o") as log:
        ...
        log.set_prompt_redacted("...")
        log.set_response_redacted("...")
"""
from __future__ import annotations

import os
import time
import uuid
from contextlib import contextmanager
from typing import Iterator

import psycopg
from opentelemetry import trace


class _AiLog:
    def __init__(self, pa_id: str, purpose: str, model: str) -> None:
        self.pa_id = pa_id
        self.purpose = purpose
        self.model = model
        self.model_version = os.getenv("MODEL_VERSION", "")
        self.prompt_redacted = ""
        self.response_redacted = ""
        self.cited_chunks: list[str] = []
        self.cited_evidence: list[str] = []
        self.eval_scores: dict = {}
        self.tokens_in = 0
        self.tokens_out = 0
        self.cost_usd = 0.0
        self._t0 = time.perf_counter()
        self._span = trace.get_current_span()

    def set_prompt_redacted(self, v: str) -> None: self.prompt_redacted = v
    def set_response_redacted(self, v: str) -> None: self.response_redacted = v
    def set_cited_chunks(self, v: list[dict]) -> None: self.cited_chunks = [c.get("chunk_id") for c in v if c.get("chunk_id")]
    def set_cited_evidence(self, v: list[dict]) -> None: self.cited_evidence = [e.get("evidence_id") for e in v if e.get("evidence_id")]
    def set_eval_scores(self, v: dict) -> None: self.eval_scores = v
    def set_tokens(self, tok_in: int, tok_out: int, cost: float) -> None:
        self.tokens_in = tok_in
        self.tokens_out = tok_out
        self.cost_usd = cost


@contextmanager
def write_ai_interaction(pa_id: str, purpose: str, model: str) -> Iterator[_AiLog]:
    log = _AiLog(pa_id, purpose, model)
    try:
        yield log
    finally:
        latency_ms = int((time.perf_counter() - log._t0) * 1000)
        trace_id = format(log._span.get_span_context().trace_id, "032x") if log._span else None
        try:
            with psycopg.connect(os.getenv("DB_URL", "postgresql://authpilot:authpilot@localhost:5432/authpilot")) as conn:
                with conn.cursor() as cur:
                    cur.execute(
                        """
                        INSERT INTO ai_interaction_log (
                            id, tenant_id, purpose, model, model_version,
                            prompt_redacted, response_redacted, cited_chunk_ids,
                            eval_scores, latency_ms, tokens_in, tokens_out, cost_usd, trace_id
                        ) VALUES (
                            %s, NULLIF(current_setting('app.current_tenant', TRUE), '')::UUID,
                            %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s
                        )
                        """,
                        (
                            str(uuid.uuid4()),
                            log.purpose,
                            log.model,
                            log.model_version,
                            log.prompt_redacted,
                            log.response_redacted,
                            log.cited_chunks or None,
                            psycopg.types.json.Json(log.eval_scores) if log.eval_scores else None,
                            latency_ms,
                            log.tokens_in,
                            log.tokens_out,
                            log.cost_usd,
                            trace_id,
                        ),
                    )
        except Exception:  # never let observability break the request
            pass
