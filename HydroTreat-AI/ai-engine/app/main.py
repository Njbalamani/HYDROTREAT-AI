"""HYDROTREAT AI FastAPI service."""
from __future__ import annotations

import os
from contextlib import asynccontextmanager
from typing import Any

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from .predictor import PREDICTORS, predict
from .registry import registry


@asynccontextmanager
async def lifespan(_: FastAPI):
    registry.ensure_loaded()
    yield


app = FastAPI(
    title="HYDROTREAT AI",
    version="1.0.0",
    description=(
        "Synthetic-data research service for wastewater treatment decision support. "
        "Outputs are not certified compliance determinations or automatic control commands."
    ),
    lifespan=lifespan,
)

origins = [
    origin.strip()
    for origin in os.getenv(
        "CORS_ORIGINS",
        "http://localhost:5173,http://localhost:4173,http://localhost:3000",
    ).split(",")
    if origin.strip()
]
app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_credentials=True,
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["*"],
)


class PredictRequest(BaseModel):
    plantId: int
    stageId: int | None = None
    horizonMinutes: int = Field(default=60, ge=15, le=1440)
    features: dict[str, Any] = Field(default_factory=dict)
    requestedBy: str | None = None


@app.get("/health")
def health() -> dict[str, Any]:
    registry.ensure_loaded()
    return {
        "status": "ok",
        "service": "hydrotreat-ai",
        "version": "1.0.0",
        "modelsLoaded": sorted(registry._artifacts),  # noqa: SLF001 - deliberate health detail
        "dataSource": "synthetic",
        "disclaimer": "Research/decision-support only. Not a certified compliance model.",
    }


@app.get("/v1/models")
def models() -> dict[str, Any]:
    return {
        "version": "1.0.0",
        "predictionTypes": sorted(PREDICTORS),
        "modelCard": registry.card(),
        "dataSource": "deterministic synthetic generator",
        "disclaimer": "Synthetic-data research models; not certified for regulatory use.",
    }


@app.post("/v1/predict/{prediction_type}")
def run_prediction(prediction_type: str, request: PredictRequest) -> dict[str, Any]:
    if prediction_type not in PREDICTORS:
        raise HTTPException(
            status_code=404,
            detail=f"Unknown prediction type '{prediction_type}'. Supported: {sorted(PREDICTORS)}",
        )
    try:
        result = predict(prediction_type, request.features, request.horizonMinutes)
    except KeyError:
        raise HTTPException(status_code=404, detail="Unknown prediction type")
    except Exception as exc:  # pragma: no cover - converted to a safe API error
        raise HTTPException(status_code=500, detail=f"Prediction failed: {exc}") from exc
    result["request"] = {
        "plantId": request.plantId,
        "stageId": request.stageId,
        "requestedBy": request.requestedBy,
    }
    return result
