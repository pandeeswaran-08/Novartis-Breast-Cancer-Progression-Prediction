"""Evaluate the persisted breast cancer model artifact on the held-out test split."""

from __future__ import annotations

import json
import sys
from pathlib import Path

import joblib

BACKEND_ROOT = Path(__file__).resolve().parent.parent
if str(BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(BACKEND_ROOT))

from app.ml.evaluation import compute_classification_metrics
from training.dataset_loader import load_and_split_dataset
from training.train import MODEL_OUTPUT_PATH


def evaluate_saved_model(model_path: Path = MODEL_OUTPUT_PATH) -> dict:
    """Load saved pipeline artifact and evaluate it on the held-out test split."""
    if not model_path.exists():
        raise FileNotFoundError(
            f"Model artifact not found at {model_path}. Run `python -m training.train` first."
        )

    artifact = joblib.load(model_path)
    pipeline = artifact["pipeline"]

    _, X_test, _, y_test, _ = load_and_split_dataset(test_size=0.2, random_state=42)
    y_pred = pipeline.predict(X_test)
    y_prob = (
        pipeline.predict_proba(X_test)[:, 1]
        if hasattr(pipeline, "predict_proba")
        else None
    )
    metrics = compute_classification_metrics(y_test.to_numpy(), y_pred, y_prob)

    return {
        "model_name": artifact["model_name"],
        "model_version": artifact["model_version"],
        "dataset_name": artifact["dataset_name"],
        "prediction_category": artifact["prediction_category"],
        "test_sample_count": len(X_test),
        "metrics": metrics,
    }


def main() -> None:
    report = evaluate_saved_model()
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
