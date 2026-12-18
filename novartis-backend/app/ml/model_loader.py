"""Singleton model artifact loader for startup initialization and inference."""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Any

import joblib

from app.core.exceptions import ModelNotLoadedException


@dataclass(frozen=True)
class ModelBundle:
    """Loaded ML pipeline and provenance metadata."""

    pipeline: Any
    model_name: str
    model_version: str
    feature_names: list[str]
    class_labels: dict[int, str]
    prediction_category: str
    target_description: str
    dataset_name: str
    dataset_source: str
    is_clinical_progression_model: bool
    supports_probability: bool
    trained_at: str
    cv_metrics: dict[str, Any]
    test_metrics: dict[str, Any]


class ModelLoader:
    """Manages loading and accessing the trained Joblib model pipeline."""

    def __init__(self) -> None:
        self._bundle: ModelBundle | None = None
        self._load_error: str | None = None

    def load(self, model_path: Path) -> ModelBundle:
        """Load the trained pipeline once from disk and validate its contents."""
        if not model_path.exists():
            self._bundle = None
            self._load_error = f"Model artifact not found at configured path: {model_path.name}"
            raise ModelNotLoadedException(self._load_error)

        try:
            raw = joblib.load(model_path)
        except Exception as exc:
            self._bundle = None
            self._load_error = f"Failed to deserialize model artifact: {type(exc).__name__}"
            raise ModelNotLoadedException(self._load_error) from exc

        required_keys = {"pipeline", "model_name", "model_version", "feature_names", "class_labels"}
        if not isinstance(raw, dict) or not required_keys.issubset(raw.keys()):
            self._bundle = None
            self._load_error = "Model artifact is missing required metadata keys"
            raise ModelNotLoadedException(self._load_error)

        self._bundle = ModelBundle(
            pipeline=raw["pipeline"],
            model_name=str(raw["model_name"]),
            model_version=str(raw["model_version"]),
            feature_names=list(raw["feature_names"]),
            class_labels={int(k): str(v) for k, v in raw["class_labels"].items()},
            prediction_category=str(raw.get("prediction_category", "diagnostic_classification_demo")),
            target_description=str(raw.get("target_description", "")),
            dataset_name=str(raw.get("dataset_name", "Unknown")),
            dataset_source=str(raw.get("dataset_source", "Unknown")),
            is_clinical_progression_model=bool(raw.get("is_clinical_progression_model", False)),
            supports_probability=bool(
                raw.get("supports_probability", hasattr(raw["pipeline"], "predict_proba"))
            ),
            trained_at=str(raw.get("trained_at", "")),
            cv_metrics=dict(raw.get("cv_metrics", {})),
            test_metrics=dict(raw.get("test_metrics", {})),
        )
        self._load_error = None
        return self._bundle

    def get(self) -> ModelBundle:
        """Return the active ModelBundle or raise ModelNotLoadedException."""
        if self._bundle is None:
            raise ModelNotLoadedException(self._load_error or "Model has not been loaded")
        return self._bundle

    def is_loaded(self) -> bool:
        return self._bundle is not None

    @property
    def load_error(self) -> str | None:
        return self._load_error

    def unload(self) -> None:
        self._bundle = None
        self._load_error = "Model unloaded"


model_loader = ModelLoader()
