"""Ragas eval unit test for the narrative agent (T078)."""
from __future__ import annotations

from src.evals.ragas_runner import score


def test_groundedness_above_threshold_for_grounded_answer() -> None:
    question = "Why is CPT 73721 medically necessary?"
    answer = "CPT 73721 is medically necessary because the patient has knee pain unresponsive to conservative therapy. Imaging confirms meniscal tear."
    contexts = [
        "ACR appropriateness criteria: MRI of the knee is indicated for suspected meniscal tear after failure of conservative therapy.",
        "Clinical guidelines recommend MRI for internal derangement of the knee.",
    ]
    out = score(question, answer, contexts)
    assert out["groundedness"] >= 0.7, out
    assert out["faithfulness"] >= 0.7, out


def test_no_contexts_returns_zeros() -> None:
    out = score("q", "a", [])
    assert out["groundedness"] == 0.0
    assert out["faithfulness"] == 0.0
    assert out["relevance"] == 0.0
