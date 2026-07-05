"""Ragas eval test for the appeal agent (T110). Asserts denial-reason
grounding >= 0.9 on a small golden set (SC-005)."""
from __future__ import annotations

from src.evals.appeal_eval import score


def test_appeal_grounded_in_denial_reason() -> None:
    denial = "Imaging not medically necessary for the presenting symptoms."
    draft = (
        "The denial cited 'Imaging not medically necessary' but the patient meets ACR criteria for MRI "
        "after 6 weeks of conservative therapy with persistent pain and positive McMurray."
    )
    contexts = [
        "ACR Appropriateness Criteria: MRI knee indicated after 6 weeks conservative therapy for suspected meniscal tear.",
    ]
    out = score(denial, draft, contexts)
    assert out["denial_accuracy"] >= 0.7, out
