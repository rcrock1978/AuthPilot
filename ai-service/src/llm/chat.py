"""Azure OpenAI Chat Completions helper.

Constitution Principle V: every LLM call MUST be traced and logged.
The trace_id from the surrounding span is recorded alongside the
interaction in ai_interaction_log (see observability/ai_log_writer.py).
"""
from __future__ import annotations

import os

from openai import AzureOpenAI

_client: AzureOpenAI | None = None


def _get_client() -> AzureOpenAI:
    global _client
    if _client is None:
        _client = AzureOpenAI(
            api_key=os.getenv("AZURE_OPENAI_API_KEY", ""),
            api_version="2024-08-01-preview",
            azure_endpoint=os.getenv("AZURE_OPENAI_ENDPOINT", ""),
        )
    return _client


def chat(system: str, user: str, deployment: str | None = None) -> tuple[str, int, int]:
    """Invoke Azure OpenAI Chat Completions. Returns (text, tokens_in, tokens_out)."""
    dep = deployment or os.getenv("AZURE_OPENAI_DEPLOYMENT", "gpt-4o")
    client = _get_client()
    resp = client.chat.completions.create(
        model=dep,
        messages=[
            {"role": "system", "content": system},
            {"role": "user", "content": user},
        ],
        temperature=0.2,
    )
    text = resp.choices[0].message.content or ""
    usage = resp.usage
    return text, int(usage.prompt_tokens or 0), int(usage.completion_tokens or 0)
