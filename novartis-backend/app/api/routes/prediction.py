"""Prediction execution and prediction history endpoints."""

from __future__ import annotations

from fastapi import APIRouter

from app.core.config import get_settings
from app.database.prediction_repository import PredictionRepository
from app.ml.model_loader import model_loader
from app.schemas.prediction_schema import (
    PredictRequest,
    StandardPredictionHistoryResponse,
    StandardPredictionResponse,
)
from app.schemas.upload_schema import ErrorResponse
from app.services.file_service import upload_store
from app.services.prediction_service import PredictionService
from app.utils.response_handler import success_response

router = APIRouter(prefix="/api", tags=["Prediction"])


def _build_prediction_service() -> PredictionService:
    settings = get_settings()
    repository = (
        PredictionRepository(db_path=settings.resolved_database_path)
        if settings.ENABLE_PREDICTION_HISTORY
        else None
    )
    return PredictionService(
        settings=settings,
        loader=model_loader,
        store=upload_store,
        repository=repository,
    )


@router.post(
    "/predict",
    response_model=StandardPredictionResponse,
    responses={
        400: {"model": ErrorResponse},
        404: {"model": ErrorResponse},
        503: {"model": ErrorResponse},
    },
    summary="Generate ML prediction from a validated uploaded dataset",
)
async def create_prediction(payload: PredictRequest) -> dict:
    """Run inference on an uploaded dataset reference using the trained ML pipeline."""
    service = _build_prediction_service()
    result = service.predict_from_upload(payload.upload_reference_id)
    return success_response(
        message="Prediction completed",
        data=result,
    )


@router.get(
    "/predictions/{prediction_id}",
    response_model=StandardPredictionHistoryResponse,
    responses={
        400: {"model": ErrorResponse},
        404: {"model": ErrorResponse},
    },
    summary="Retrieve a stored prediction summary by ID",
)
async def get_prediction_by_id(prediction_id: str) -> dict:
    """Retrieve stored prediction metadata (no raw patient data is stored)."""
    service = _build_prediction_service()
    record = service.get_prediction_history(prediction_id)
    return success_response(
        message="Prediction record retrieved",
        data=record,
    )


@router.delete(
    "/predictions/{prediction_id}",
    responses={
        400: {"model": ErrorResponse},
        404: {"model": ErrorResponse},
    },
    summary="Delete a stored prediction summary by ID",
)
async def delete_prediction_by_id(prediction_id: str) -> dict:
    """Delete a stored prediction summary record from SQLite history."""
    service = _build_prediction_service()
    service.delete_prediction_history(prediction_id)
    return success_response(
        message="Prediction record deleted",
        data={"prediction_id": prediction_id, "deleted": True},
    )
