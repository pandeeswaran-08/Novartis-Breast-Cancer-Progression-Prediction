"""Model metadata and provenance inspection endpoint."""

from __future__ import annotations

from fastapi import APIRouter

from app.ml.model_loader import model_loader
from app.schemas.upload_schema import ErrorResponse
from app.services.prediction_service import MEDICAL_DISCLAIMER
from app.utils.response_handler import success_response

router = APIRouter(prefix="/api", tags=["Model Information"])


@router.get(
    "/model/info",
    responses={503: {"model": ErrorResponse}},
    summary="Return active model metadata, supported features, and validation metrics",
)
async def get_model_info() -> dict:
    """Expose loaded ML model metadata, feature schema, and clinical scope disclaimer."""
    bundle = model_loader.get()
    return success_response(
        message="Model metadata retrieved",
        data={
            "model_name": bundle.model_name,
            "model_version": bundle.model_version,
            "prediction_category": bundle.prediction_category,
            "target_description": bundle.target_description,
            "is_clinical_progression_model": bundle.is_clinical_progression_model,
            "dataset_name": bundle.dataset_name,
            "dataset_source": bundle.dataset_source,
            "supports_probability": bundle.supports_probability,
            "class_labels": bundle.class_labels,
            "supported_features_count": len(bundle.feature_names),
            "supported_features": bundle.feature_names,
            "trained_at": bundle.trained_at,
            "cv_metrics": bundle.cv_metrics,
            "test_metrics": bundle.test_metrics,
            "disclaimer": MEDICAL_DISCLAIMER,
        },
    )
