"""Output safety guardrail.

Blocks drafts that contain:
- obviously fabricated citations (regex for "PMID:99999999" style obvious fakes)
- dangerous advice patterns (regex over a deny-list)
- residual PHI that escaped the redactor (defense in depth)
"""
from __future__ import annotations

import re

from .pii_redactor import _REDACT_TOKEN, redact_pii

# Patterns that must never appear in a draft. Keep this list small and reviewable.
_DENY_PATTERNS = [
    re.compile(r"\bPMID:0{4,}\b", re.IGNORECASE),       # obviously fake PMIDs
    re.compile(r"\b(?:kill|harm|suicide)\b", re.IGNORECASE),  # dangerous advice
    re.compile(r"jane\s+doe", re.IGNORECASE),           # template residue
]

# Patterns that, if present in output, indicate the redactor missed something.
_PII_LEAK_PATTERNS = [
    re.compile(r"\b\d{3}-\d{2}-\d{4}\b"),  # SSN
    re.compile(r"\bMRN[-:\s]?\d{6,10}\b", re.IGNORECASE),
]


def check_output_safety(text: str) -> bool:
    """Return True iff the draft passes all guardrails."""
    if not text:
        return False
    for pat in _DENY_PATTERNS:
        if pat.search(text):
            return False
    for pat in _PII_LEAK_PATTERNS:
        if pat.search(text):
            return False
    # Re-run redaction; if it would change the text, residual PHI was present.
    if redact_pii(text) != text:
        return False
    # The redactor returns the input unchanged when no PHI is present.
    return _REDACT_TOKEN not in text or text.count(_REDACT_TOKEN) <= 0
