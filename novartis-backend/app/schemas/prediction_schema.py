"""Pydantic schemas for prediction requests, results, and history records."""

from __future__ import annotations

from typing import Any

from pydantic import BaseModel, Field


class PredictRequest(BaseModel):
    upload_reference_id: str = Field(
        ...,
        description="UUID reference returned by POST /api/upload",
        min_length=32,
        max_length=64,
    )


class RecordPredictionItem(BaseModel):
    row_index: int = Field(..., ge=0)
    predicted_class: str
    probability: float | None = None
    class_probabilities: dict[str, float] | None = None


class PredictionResultData(BaseModel):
    prediction_id: str
    prediction_category: str
    predicted_class: str
    probability: float | None = None
    class_probabilities: dict[str, float] | None = None
    probability_note: str | None = None
    row_count: int = Field(..., ge=1)
    class_distribution: dict[str, int] = Field(default_factory=dict)
    predictions: list[RecordPredictionItem] = Field(default_factory=list)
    model_name: str
    model_version: str
    processing_status: str
    timestamp: str
    disclaimer: str


class StandardPredictionResponse(BaseModel):
    success: bool = True
    message: str
    data: PredictionResultData


class PredictionHistoryData(BaseModel):
    prediction_id: str
    prediction_category: str
    predicted_class: str
    probability: float | None = None
    row_count: int
    model_name: str
    model_version: str
    processing_status: str
    timestamp: str
    predictions: list[dict[str, Any]] = Field(default_factory=list)
    disclaimer: str


class StandardPredictionHistoryResponse(BaseModel):
    success: bool = True
    message: str
    data: PredictionHistoryData
