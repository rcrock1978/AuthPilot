"""PHI/PII redaction. Presidio for NER + custom regexes for HIPAA-relevant patterns.

Used before every model call (Constitution Principle IV). The redacted string is
the only form sent to the LLM; the raw clinical text never leaves the trusted zone.
"""
from __future__ import annotations

import re
from typing import Iterable

from presidio_analyzer import AnalyzerEngine, Pattern, PatternRecognizer

# Patterns common in clinical notes that Presidio's default recognizers miss.
_SSN = Pattern(name="us_ssn", regex=r"\b\d{3}-\d{2}-\d{4}\b", score=0.9)
_MRN = Pattern(name="mrn", regex=r"\bMRN[-:\s]?\d{6,10}\b", score=0.85)
_NPI = Pattern(name="npi", regex=r"\bNPI[-:\s]?(\d{10})\b", score=0.85)
_PHONE = Pattern(name="us_phone", regex=r"\b\(?\d{3}\)?[-.\s]?\d{3}[-.\s]?\d{4}\b", score=0.7)

_engine: AnalyzerEngine | None = None


def _get_engine() -> AnalyzerEngine:
    global _engine
    if _engine is None:
        _engine = AnalyzerEngine()
        for p in (_SSN, _MRN, _NPI, _PHONE):
            _engine.registry.add_recognizer(PatternRecognizer(supported_entity=p.name, patterns=[p]))
    return _engine


_REDACT_TOKEN = "[REDACTED]"


def _quick_redact(text: str) -> str:
    """Cheap regex pass before the slower Presidio NER."""
    text = re.sub(r"\b\d{3}-\d{2}-\d{4}\b", _REDACT_TOKEN, text)
    text = re.sub(r"\bMRN[-:\s]?\d{6,10}\b", _REDACT_TOKEN, text, flags=re.IGNORECASE)
    text = re.sub(r"\bNPI[-:\s]?\d{10}\b", _REDACT_TOKEN, text, flags=re.IGNORECASE)
    return text


def redact_pii(text: str, entities: Iterable[str] | None = None) -> str:
    """Return the text with PHI/PII replaced by [REDACTED].

    `entities` defaults to US-relevant HIPAA categories.
    """
    if not text:
        return text
    text = _quick_redact(text)
    engine = _get_engine()
    targets = list(entities) if entities else [
        "PERSON", "US_SSN", "US_DRIVER_LICENSE", "CREDIT_CARD", "EMAIL_ADDRESS",
        "PHONE_NUMBER", "LOCATION", "DATE_TIME", "US_PASSPORT", "IP_ADDRESS",
    ]
    results = engine.analyze(text=text, language="en", entities=targets)
    out = text
    for r in sorted(results, key=lambda x: x.start, reverse=True):
        out = out[: r.start] + _REDACT_TOKEN + out[r.end :]
    return out
