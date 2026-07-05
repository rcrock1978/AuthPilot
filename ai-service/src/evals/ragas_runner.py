"""Ragas eval harness (T069). Computes groundedness, faithfulness, and answer
relevance for a narrative draft against its cited chunks.

Constitution Principle V: AI outputs MUST pass evaluation thresholds before
being surfaced to users.
"""
from __future__ import annotations

import os
from typing import Any

from datasets import Dataset
from ragas import evaluate
from ragas.metrics import answer_relevancy, faithfulness, context_precision

from src.rag.embeddings import embed


def build_dataset(question: str, answer: str, contexts: list[str]) -> Dataset:
    return Dataset.from_dict({
        "question": [question],
        "answer": [answer],
        "contexts": [contexts],
    })


def score(question: str, answer: str, contexts: list[str]) -> dict[str, Any]:
    if not contexts:
        return {"groundedness": 0.0, "faithfulness": 0.0, "relevance": 0.0}
    ds = build_dataset(question, answer, contexts)
    result = evaluate(
        ds,
        metrics=[faithfulness, context_precision, answer_relevancy],
    )
    return {
        "groundedness": float(result["context_precision"]),
        "faithfulness": float(result["faithfulness"]),
        "relevance": float(result["answer_relevancy"]),
    }
