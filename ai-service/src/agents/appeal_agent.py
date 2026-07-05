"""Appeal agent (T137). Drafts a denial-appeal letter that addresses each
denial reason with supporting clinical evidence. Citations are returned as a
structured list.

Constitution Principle V: eval scores are required before a draft is returned.
"""
from __future__ import annotations

import uuid
from dataclasses import dataclass, field

from src.evals.appeal_eval import score as appeal_score
from src.llm.chat import chat
from src.rag.embeddings import embed
from src.rag.retriever import retrieve
from src.safety.output_guard import check_output_safety

_GPT4O_COST_PER_1K_IN = 0.0025
_GPT4O_COST_PER_1K_OUT = 0.01


@dataclass
class AppealResult:
    appeal_id: str
    draft_letter: str
    cited_evidence: list[dict] = field(default_factory=list)
    eval_scores: dict = field(default_factory=dict)
    tokens_in: int = 0
    tokens_out: int = 0
    cost_usd: float = 0.0


from src.api.main import AppealRequest  # type: ignore  # noqa: E402


_SYSTEM_PROMPT = (
    "You are a denial-appeal letter writer. Address each denial reason with "
    "specific clinical evidence and payer guidelines. Never invent citations. "
    "After the body, append a 'Citations' section listing each cited "
    "guideline chunk by its source label."
)


async def draft(req: AppealRequest, redacted_excerpts: list[str], log) -> AppealResult:
    query_embedding = embed(f"{req.denial_reason} {' '.join(redacted_excerpts[:3])}")
    chunks = retrieve(query_embedding, redacted_excerpts, payer_id="", cpt_code="", top_k=8)

    context_text = "\n\n".join(f"[source: {c.source}]\n{c.text}" for c in chunks)
    user_prompt = (
        f"Appeal for PA {req.pa_id}.\nDenial reason: {req.denial_reason}\n\n"
        f"Clinical evidence:\n{chr(10).join(redacted_excerpts[:5]) or '(none)'}\n\n"
        f"Guideline context:\n{context_text or '(no guideline chunks retrieved)'}\n\n"
        f"Write a denial-appeal letter that addresses the denial reason with the evidence above."
    )
    body, tokens_in, tokens_out = chat(_SYSTEM_PROMPT, user_prompt)
    cost_usd = (tokens_in / 1000) * _GPT4O_COST_PER_1K_IN + (tokens_out / 1000) * _GPT4O_COST_PER_1K_OUT

    cited = [{"evidence_id": c.chunk_id, "source": c.source, "score": c.score} for c in chunks]
    scores = appeal_score(req.denial_reason, body, [c.text for c in chunks])
    if not check_output_safety(body):
        raise ValueError("unsafe output blocked by guardrail")

    log.set_tokens(tokens_in, tokens_out, cost_usd)
    return AppealResult(
        appeal_id=str(uuid.uuid4()),
        draft_letter=body,
        cited_evidence=cited,
        eval_scores=scores,
        tokens_in=tokens_in,
        tokens_out=tokens_out,
        cost_usd=cost_usd,
    )
