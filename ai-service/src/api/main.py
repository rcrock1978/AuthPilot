"""FastAPI app skeleton for the AuthPilot AI service.

Constitution Principle V (AI Quality & Observability) requires:
- OIDC-validated service-to-service auth
- PII redaction before every model call
- Output safety guardrails before any draft is returned
- Per-interaction logging to ai_interaction_log

This module wires the public surface only. Domain logic lives in agents/.
"""
from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from jose import JWTError, jwt
from opentelemetry.instrumentation.fastapi import FastAPIInstrumentor
from pydantic import BaseModel, Field

from src.observability import configure_logging, configure_tracing
from src.observability.ai_log_writer import write_ai_interaction
from src.safety.pii_redactor import redact_pii
from src.safety.output_guard import check_output_safety

logger = logging.getLogger(__name__)


class Settings(BaseModel):
    """Pydantic settings loaded from env at startup."""

    oidc_issuer: str = Field(default="https://auth.authpilot.example.com")
    oidc_audience: str = Field(default="authpilot-ai")
    internal_api_token: str = Field(default="dev-internal-token")
    azure_openai_endpoint: str = Field(default="")
    azure_openai_deployment: str = Field(default="gpt-4o")
    db_url: str = Field(default="postgresql://authpilot:authpilot@localhost:5432/authpilot")


settings = Settings()


bearer = HTTPBearer()


async def require_service_token(
    credentials: HTTPAuthorizationCredentials = Depends(bearer),
) -> None:
    """Validate the internal API token used by the Java backend."""
    if credentials.scheme.lower() != "bearer":
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="invalid scheme")
    if credentials.credentials != settings.internal_api_token:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="invalid token")


@asynccontextmanager
async def lifespan(_: FastAPI):
    configure_logging()
    configure_tracing("authpilot-ai")
    logger.info("ai-service starting")
    yield
    logger.info("ai-service stopping")


app = FastAPI(
    title="AuthPilot AI",
    version="0.1.0",
    lifespan=lifespan,
    dependencies=[Depends(require_service_token)],
)
FastAPIInstrumentor.instrument_app(app)


class NarrativeRequest(BaseModel):
    pa_id: str
    payer_id: str
    plan_id: str
    cpt_code: str
    clinical_excerpts: list[str]
    guideline_chunks: list[dict] = Field(default_factory=list)


class NarrativeResponse(BaseModel):
    narrative_id: str
    draft_text: str
    cited_chunks: list[dict]
    eval_scores: dict


class AppealRequest(BaseModel):
    pa_id: str
    denial_reason: str
    clinical_excerpts: list[str]


class AppealResponse(BaseModel):
    appeal_id: str
    draft_letter: str
    cited_evidence: list[dict]
    eval_scores: dict


@app.post("/narrative", response_model=NarrativeResponse)
async def draft_narrative(req: NarrativeRequest) -> NarrativeResponse:
    """Draft a medical-necessity narrative. Implementation lives in
    src/agents/narrative_agent.py (T068). This skeleton enforces the safety
    contract end-to-end: redact → agent → guardrail → log."""
    from src.agents.narrative_agent import draft as agent_draft

    redacted = [redact_pii(x) for x in req.clinical_excerpts]
    with write_ai_interaction(req.pa_id, "narrative_draft", settings.azure_openai_deployment) as log:
        result = await agent_draft(req, redacted, log)
        log.set_prompt_redacted("\n".join(redacted))
        log.set_response_redacted(result.draft_text)
        log.set_cited_chunks(result.cited_chunks)
        log.set_eval_scores(result.eval_scores)
    if not check_output_safety(result.draft_text):
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="unsafe output blocked")
    return result


@app.post("/appeal", response_model=AppealResponse)
async def draft_appeal(req: AppealRequest) -> AppealResponse:
    """Draft a denial appeal. Implementation lives in src/agents/appeal_agent.py
    (T102). Same safety contract as /narrative."""
    from src.agents.appeal_agent import draft as agent_draft

    redacted = [redact_pii(x) for x in req.clinical_excerpts]
    with write_ai_interaction(req.pa_id, "appeal_draft", settings.azure_openai_deployment) as log:
        result = await agent_draft(req, redacted, log)
        log.set_prompt_redacted("\n".join(redacted))
        log.set_response_redacted(result.draft_letter)
        log.set_cited_evidence(result.cited_evidence)
        log.set_eval_scores(result.eval_scores)
    if not check_output_safety(result.draft_letter):
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="unsafe output blocked")
    return result
