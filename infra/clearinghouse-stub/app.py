"""Local-dev clearinghouse stub.

Implements the same REST surface as the production clearinghouse so the
AuthPilot Makefile target `clearinghouse-decide` and the integration tests
can drive decisions without an external dependency.

Endpoints (all unauthenticated on the loopback):
  POST /submissions            → returns a stub reference
  GET  /decisions?since=...    → returns queued decisions and drains the queue
  POST /decisions              → enqueue a decision (the make target uses this)
  POST /reset                  → drop the in-memory queue (test helper)
"""
from __future__ import annotations

import os
import secrets
import threading
import time
import uuid
from datetime import datetime, timezone
from typing import Any

from fastapi import FastAPI, HTTPException, Query
from pydantic import BaseModel

app = FastAPI(title="AuthPilot Clearinghouse Stub", version="0.1.0")

# In-memory state guarded by a lock. Replaced by a real broker in production.
_lock = threading.Lock()
_queue: list[dict[str, Any]] = []


class SubmitPayload(BaseModel):
    pa_id: str
    payload: str


class SubmitResponse(BaseModel):
    reference: str


class DecisionPayload(BaseModel):
    pa_id: str
    status: str
    reason: str | None = None
    source: str = "stub"
    mapped_status: str | None = None


class DecisionUpdate(BaseModel):
    pa_id: str
    raw_status: str
    mapped_status: str
    occurred_at: datetime


def _map_status(raw: str) -> str:
    """Mirror the production clearinghouse's status mapping (see WorklistController)."""
    table = {
        "APPROVED": "approved",
        "DENIED": "denied",
        "IN_REVIEW": "in_review",
        "ADDITIONAL_INFO_REQUIRED": "additional_info_required",
    }
    return table.get(raw.upper(), "in_review")


@app.post("/submissions", response_model=SubmitResponse)
async def submit(p: SubmitPayload) -> SubmitResponse:
    return SubmitResponse(reference=f"STUB-{p.pa_id}-{secrets.token_hex(4)}")


@app.get("/decisions")
async def list_decisions(since: str | None = Query(default=None)) -> dict[str, list[dict[str, Any]]]:
    """Return and drain decisions newer than `since` (ISO-8601)."""
    with _lock:
        if since:
            try:
                cutoff = datetime.fromisoformat(since.replace("Z", "+00:00"))
            except ValueError:
                raise HTTPException(status_code=400, detail="invalid since timestamp")
            due = [d for d in _queue if d["occurred_at"] >= cutoff]
        else:
            due = list(_queue)
        _queue.clear()
    return {"updates": due}


@app.post("/decisions")
async def enqueue_decision(p: DecisionPayload) -> dict[str, Any]:
    mapped = p.mapped_status or _map_status(p.status)
    record = {
        "pa_id": p.pa_id,
        "raw_status": p.status,
        "mapped_status": mapped,
        "occurred_at": datetime.now(timezone.utc),
    }
    with _lock:
        _queue.append(record)
    return record


@app.post("/reset")
async def reset() -> dict[str, Any]:
    with _lock:
        _queue.clear()
    return {"ok": True, "queue_size": 0}


@app.get("/health")
async def health() -> dict[str, Any]:
    with _lock:
        size = len(_queue)
    return {"status": "ok", "queue_size": size, "now": time.time()}
