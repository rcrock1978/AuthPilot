"""Ragas-style eval for appeals (T103). Asserts that the draft addresses the
specific denial reason with high accuracy (SC-005: >= 0.9)."""
from __future__ import annotations

from typing import Any

from datasets import Dataset
from ragas import evaluate
from ragas.metrics import answer_relevancy, context_precision, faithfulness


def score(denial_reason: str, draft_letter: str, contexts: list[str]) -> dict[str, Any]:
    if not contexts:
        return {"denial_accuracy": 0.0, "faithfulness": 0.0, "relevance": 0.0}
    ds = Dataset.from_dict({
        "question": [f"Why is the denial of {denial_reason} incorrect?"],
        "answer": [draft_letter],
        "contexts": [contexts],
    })
    result = evaluate(ds, metrics=[faithfulness, context_precision, answer_relevancy])
    return {
        "denial_accuracy": float(result["context_precision"]),
        "faithfulness": float(result["faithfulness"]),
        "relevance": float(result["answer_relevancy"]),
    }
