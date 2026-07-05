"""Embedding helper. Swappable across providers; for MVP uses Azure OpenAI."""
from __future__ import annotations

import os

_client = None


def _get_client():
    global _client
    if _client is None:
        from openai import AzureOpenAI
        _client = AzureOpenAI(
            api_key=os.getenv("AZURE_OPENAI_API_KEY", ""),
            api_version="2024-08-01-preview",
            azure_endpoint=os.getenv("AZURE_OPENAI_ENDPOINT", ""),
        )
    return _client


def embed(text: str) -> list[float]:
    client = _get_client()
    deployment = os.getenv("AZURE_OPENAI_EMBED_DEPLOYMENT", "text-embedding-3-small")
    resp = client.embeddings.create(input=[text], model=deployment)
    return resp.data[0].embedding
