"""Prediction orchestration service."""

from __future__ import annotations

import uuid
from datetime import datetime, timezone
from typing import Any

from app.core.config import Settings
from app.core.exceptions import HistoryDisabledException, PredictionNotFoundException
from app.database.prediction_repository import PredictionRepository
from app.ml.model_loader import ModelLoader
from app.ml.predict import run_inference
from app.services.file_service import InMemoryUploadStore
from app.services.preprocessing_service import preprocess_for_inference
from app.utils.validators import validate_uuid

MEDICAL_DISCLAIMER = (
    "Research and decision-support prototype only. This model is trained on diagnostic "
    "Wisconsin Diagnostic Breast Cancer (WDBC) cytology features (benign vs. malignant) "
    "and is NOT a clinically validated cancer progression predictor. Model probabilities "
    "do not represent a patient's actual clinical risk. All outputs must be reviewed by "
    "qualified healthcare professionals."
)

PROBABILITY_NOTE = (
    "Model classifier confidence score only; does not represent actual medical risk or prognosis."
)


class PredictionService:
    """Coordinates dataset lookup, schema preprocessing, inference, and optional history logging."""

    def __init__(
        self,
        settings: Settings,
        loader: ModelLoader,
        store: InMemoryUploadStore,
        repository: PredictionRepository | None = None,
    ) -> None:
        self.settings = settings
        self.loader = loader
        self.store = store
        self.repository = repository

    def predict_from_upload(self, upload_reference_id: str) -> dict[str, Any]:
        """Run ML prediction for a previously uploaded and validated dataset reference."""
        valid_ref_id = validate_uuid(upload_reference_id, field_name="upload_reference_id")
        bundle = self.loader.get()
        cached = self.store.get(valid_ref_id, ttl_seconds=self.settings.UPLOAD_TTL_SECONDS)

        features_df = preprocess_for_inference(cached.dataframe, bundle.feature_names)
        inference_output = run_inference(bundle, features_df)

        prediction_id = str(uuid.uuid4())
        timestamp = datetime.now(timezone.utc).isoformat()

        result = {
            "prediction_id": prediction_id,
            "prediction_category": bundle.prediction_category,
            "predicted_class": inference_output["predicted_class"],
            "probability": inference_output["probability"],
            "class_probabilities": inference_output["class_probabilities"],
            "probability_note": PROBABILITY_NOTE if bundle.supports_probability else None,
            "row_count": inference_output["row_count"],
            "class_distribution": inference_output["class_distribution"],
            "predictions": inference_output["predictions"],
            "model_name": bundle.model_name,
            "model_version": bundle.model_version,
            "processing_status": "completed",
            "timestamp": timestamp,
            "disclaimer": MEDICAL_DISCLAIMER,
        }

        if self.settings.ENABLE_PREDICTION_HISTORY and self.repository is not None:
            self.repository.save_prediction(result)

        return result

    def get_prediction_history(self, prediction_id: str) -> dict[str, Any]:
        """Retrieve stored prediction metadata by ID when history is enabled."""
        if not self.settings.ENABLE_PREDICTION_HISTORY or self.repository is None:
            raise HistoryDisabledException()

        valid_id = validate_uuid(prediction_id, field_name="prediction_id")
        record = self.repository.get_prediction(valid_id)
        if record is None:
            raise PredictionNotFoundException(valid_id)
        return record

    def delete_prediction_history(self, prediction_id: str) -> bool:
        """Delete a stored prediction record by ID when history is enabled."""
        if not self.settings.ENABLE_PREDICTION_HISTORY or self.repository is None:
            raise HistoryDisabledException()

        valid_id = validate_uuid(prediction_id, field_name="prediction_id")
        deleted = self.repository.delete_prediction(valid_id)
        if not deleted:
            raise PredictionNotFoundException(valid_id)
        return True
