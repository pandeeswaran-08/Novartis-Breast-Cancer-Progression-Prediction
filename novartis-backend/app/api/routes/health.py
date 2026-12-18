"""Health check endpoint."""

from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter

from app.core.config import get_settings
from app.ml.model_loader import model_loader
from app.utils.response_handler import success_response

router = APIRouter(tags=["Health"])


@router.get("/", summary="Root service overview")
async def root_status() -> dict:
    """Provide basic service status and documentation links on the root path."""
    settings = get_settings()
    return success_response(
        message="Novartis Breast Cancer Prediction Backend is running",
        data={
            "app_name": settings.APP_NAME,
            "app_version": settings.APP_VERSION,
            "model_loaded": model_loader.is_loaded(),
            "health_url": "/health",
            "docs_url": "/docs",
        },
    )


@router.get("/health", summary="Check backend and model health")
async def health_check() -> dict:
    """Return service health, model readiness, and non-sensitive configuration status."""
    settings = get_settings()
    loaded = model_loader.is_loaded()
    status_label = "healthy" if loaded else "degraded"

    return success_response(
        message="Service is operational" if loaded else "Service is running without a loaded model",
        data={
            "status": status_label,
            "app_name": settings.APP_NAME,
            "app_version": settings.APP_VERSION,
            "environment": settings.ENVIRONMENT,
            "model_loaded": loaded,
            "history_enabled": settings.ENABLE_PREDICTION_HISTORY,
            "timestamp": datetime.now(timezone.utc).isoformat(),
        },
    )
