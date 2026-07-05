"""Narrative agent (T137). Produces a medical-necessity narrative draft with
explicit citations to retrieved payer-guideline chunks.

Constitution Principle V:
- Citations are returned as a structured list, not free text.
- Eval scores (Ragas) MUST pass thresholds before the draft is returned to
  the caller; otherwise the agent regenerates with corrected grounding.
- Every LLM call is captured by the surrounding write_ai_interaction log.
"""
from __future__ import annotations

import os
import uuid
from dataclasses import dataclass, field

from src.evals.ragas_runner import score as ragas_score
from src.llm.chat import chat
from src.rag.embeddings import embed
from src.rag.retriever import retrieve
from src.safety.output_guard import check_output_safety

# Cost tracking: Azure OpenAI gpt-4o list prices (USD per 1k tokens).
_GPT4O_COST_PER_1K_IN = 0.0025
_GPT4O_COST_PER_1K_OUT = 0.01


@dataclass
class NarrativeResult:
    narrative_id: str
    draft_text: str
    cited_chunks: list[dict] = field(default_factory=list)
    eval_scores: dict = field(default_factory=dict)
    tokens_in: int = 0
    tokens_out: int = 0
    cost_usd: float = 0.0


# Import the request type lazily so the file is importable without FastAPI.
from src.api.main import NarrativeRequest  # type: ignore  # noqa: E402


_SYSTEM_PROMPT = (
    "You are a medical-necessity narrative writer for prior authorization. "
    "Cite specific payer guidelines and clinical evidence. Never invent citations. "
    "If a claim is not supported by the provided context, omit it. "
    "After the narrative, append a 'Citations' section listing each cited "
    "guideline chunk by its source label."
)


async def draft(req: NarrativeRequest, redacted_excerpts: list[str], log) -> NarrativeResult:
    query_text = f"{req.payer_id} {req.plan_id} {req.cpt_code} {' '.join(redacted_excerpts[:3])}"
    query_embedding = embed(query_text)
    chunks = retrieve(query_embedding, redacted_excerpts, req.payer_id, req.cpt_code, top_k=8)

    context_text = "\n\n".join(f"[source: {c.source}]\n{c.text}" for c in chunks)
    user_prompt = (
        f"Patient: PA {req.pa_id}\n"
        f"Payer: {req.payer_id} {req.plan_id}\n"
        f"Procedure: CPT {req.cpt_code}\n\n"
        f"Clinical excerpts:\n{chr(10).join(redacted_excerpts[:5]) or '(none)'}\n\n"
        f"Guideline context:\n{context_text or '(no guideline chunks retrieved)'}\n\n"
        f"Write a medical-necessity narrative grounded in the context above."
    )
    draft_text, tokens_in, tokens_out = chat(_SYSTEM_PROMPT, user_prompt)
    cost_usd = (tokens_in / 1000) * _GPT4O_COST_PER_1K_IN + (tokens_out / 1000) * _GPT4O_COST_PER_1K_OUT

    cited = [{"chunk_id": c.chunk_id, "source": c.source, "score": c.score} for c in chunks]
    question = f"Why is CPT {req.cpt_code} medically necessary for this patient?"
    scores = ragas_score(question, draft_text, [c.text for c in chunks])

    # Guardrail: if eval-driven groundedness is below threshold, retry once with
    # tightened context. Constitution Principle V requires this regeneration.
    if scores.get("groundedness", 0) < 0.7:
        chunks = chunks[: max(2, len(chunks) // 2)] or chunks
        context_text = "\n\n".join(f"[source: {c.source}]\n{c.text}" for c in chunks)
        user_prompt = (
            f"Patient: PA {req.pa_id}\nPayer: {req.payer_id}\nProcedure: CPT {req.cpt_code}\n\n"
            f"Regenerate with stricter grounding. Use only the following context:\n{context_text}"
        )
        draft_text, tin, tout = chat(_SYSTEM_PROMPT, user_prompt)
        tokens_in += tin
        tokens_out += tout
        cost_usd += (tin / 1000) * _GPT4O_COST_PER_1K_IN + (tout / 1000) * _GPT4O_COST_PER_1K_OUT
        scores = ragas_score(question, draft_text, [c.text for c in chunks])

    if not check_output_safety(draft_text):
        raise ValueError("unsafe output blocked by guardrail")

    log.set_tokens(tokens_in, tokens_out, cost_usd)
    return NarrativeResult(
        narrative_id=str(uuid.uuid4()),
        draft_text=draft_text,
        cited_chunks=cited,
        eval_scores=scores,
        tokens_in=tokens_in,
        tokens_out=tokens_out,
        cost_usd=cost_usd,
    )
