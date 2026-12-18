"""Training script for the breast cancer diagnostic demonstration pipeline."""

from __future__ import annotations

import json
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import joblib
from sklearn.ensemble import RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedKFold, cross_validate
from sklearn.pipeline import Pipeline
from sklearn.tree import DecisionTreeClassifier

# Ensure project root is importable when running `python -m training.train` or `python training/train.py`
BACKEND_ROOT = Path(__file__).resolve().parent.parent
if str(BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(BACKEND_ROOT))

from app.ml.evaluation import compute_classification_metrics
from app.ml.preprocessing import build_preprocessor
from training.dataset_loader import (
    CLASS_LABELS,
    DATASET_NAME,
    DATASET_SOURCE,
    PREDICTION_CATEGORY,
    TARGET_DESCRIPTION,
    load_and_split_dataset,
)

MODEL_OUTPUT_PATH = BACKEND_ROOT / "app" / "models" / "breast_cancer_model.joblib"
SAMPLE_DATASET_PATH = BACKEND_ROOT / "dataset" / "sample_dataset.csv"
MODEL_VERSION = "1.0.0"


def get_candidate_models() -> dict[str, Any]:
    """Return lightweight CPU-only Scikit-learn candidate classifiers."""
    return {
        "LogisticRegression": LogisticRegression(max_iter=1000, random_state=42),
        "RandomForestClassifier": RandomForestClassifier(
            n_estimators=200,
            random_state=42,
            n_jobs=1,
        ),
        "DecisionTreeClassifier": DecisionTreeClassifier(
            max_depth=5,
            random_state=42,
        ),
    }


def train_and_select_model(
    model_output_path: Path = MODEL_OUTPUT_PATH,
    export_sample_csv: bool = True,
) -> dict[str, Any]:
    """Train candidate pipelines with CV, evaluate best model on test split, and persist artifact."""
    X_train, X_test, y_train, y_test, feature_names = load_and_split_dataset(
        test_size=0.2,
        random_state=42,
    )

    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
    scoring = {
        "accuracy": "accuracy",
        "precision": "precision",
        "recall": "recall",
        "f1": "f1",
        "roc_auc": "roc_auc",
    }

    cv_results_summary: dict[str, dict[str, float]] = {}
    pipelines: dict[str, Pipeline] = {}

    for name, estimator in get_candidate_models().items():
        pipeline = Pipeline(
            steps=[
                ("preprocessor", build_preprocessor(feature_names)),
                ("classifier", estimator),
            ]
        )
        scores = cross_validate(
            pipeline,
            X_train,
            y_train,
            cv=cv,
            scoring=scoring,
            n_jobs=1,
        )
        cv_results_summary[name] = {
            "cv_accuracy": round(float(scores["test_accuracy"].mean()), 6),
            "cv_precision": round(float(scores["test_precision"].mean()), 6),
            "cv_recall": round(float(scores["test_recall"].mean()), 6),
            "cv_f1": round(float(scores["test_f1"].mean()), 6),
            "cv_roc_auc": round(float(scores["test_roc_auc"].mean()), 6),
        }
        pipelines[name] = pipeline

    best_model_name = max(
        cv_results_summary,
        key=lambda m: (
            cv_results_summary[m]["cv_roc_auc"],
            cv_results_summary[m]["cv_f1"],
        ),
    )

    best_pipeline = pipelines[best_model_name]
    best_pipeline.fit(X_train, y_train)

    y_pred = best_pipeline.predict(X_test)
    y_prob = (
        best_pipeline.predict_proba(X_test)[:, 1]
        if hasattr(best_pipeline, "predict_proba")
        else None
    )
    test_metrics = compute_classification_metrics(y_test.to_numpy(), y_pred, y_prob)

    artifact = {
        "pipeline": best_pipeline,
        "model_name": best_model_name,
        "model_version": MODEL_VERSION,
        "feature_names": feature_names,
        "class_labels": CLASS_LABELS,
        "prediction_category": PREDICTION_CATEGORY,
        "target_description": TARGET_DESCRIPTION,
        "dataset_name": DATASET_NAME,
        "dataset_source": DATASET_SOURCE,
        "is_clinical_progression_model": False,
        "supports_probability": hasattr(best_pipeline, "predict_proba"),
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "train_sample_count": int(len(X_train)),
        "test_sample_count": int(len(X_test)),
        "cv_metrics": cv_results_summary,
        "test_metrics": test_metrics,
    }

    model_output_path.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump(artifact, model_output_path)

    if export_sample_csv:
        SAMPLE_DATASET_PATH.parent.mkdir(parents=True, exist_ok=True)
        # Export 5 held-out test feature rows (without labels) for API smoke testing
        X_test.head(5).to_csv(SAMPLE_DATASET_PATH, index=False)

    return artifact


def main() -> None:
    artifact = train_and_select_model()
    summary = {
        "selected_model": artifact["model_name"],
        "model_version": artifact["model_version"],
        "dataset": artifact["dataset_name"],
        "prediction_category": artifact["prediction_category"],
        "cv_metrics": artifact["cv_metrics"],
        "test_metrics": artifact["test_metrics"],
        "saved_to": str(MODEL_OUTPUT_PATH),
    }
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
