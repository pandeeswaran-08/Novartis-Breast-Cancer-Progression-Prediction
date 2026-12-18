"""CPU-only machine learning inference execution."""

from __future__ import annotations

from collections import Counter
from typing import Any

import pandas as pd

from app.ml.model_loader import ModelBundle


def run_inference(bundle: ModelBundle, features_df: pd.DataFrame) -> dict[str, Any]:
    """Execute prediction using the pre-loaded fitted Scikit-learn pipeline."""
    raw_preds = bundle.pipeline.predict(features_df)

    probabilities = None
    pipeline_classes: list[int] = []
    if bundle.supports_probability and hasattr(bundle.pipeline, "predict_proba"):
        probabilities = bundle.pipeline.predict_proba(features_df)
        pipeline_classes = [int(c) for c in bundle.pipeline.classes_]

    record_predictions: list[dict[str, Any]] = []
    class_counts: Counter[str] = Counter()

    for idx, raw_label in enumerate(raw_preds):
        label_int = int(raw_label)
        label_name = bundle.class_labels.get(label_int, str(label_int))
        class_counts[label_name] += 1

        prob_value: float | None = None
        class_probs: dict[str, float] | None = None
        if probabilities is not None:
            row_probs = probabilities[idx]
            class_probs = {
                bundle.class_labels.get(cls_id, str(cls_id)): round(float(prob), 4)
                for cls_id, prob in zip(pipeline_classes, row_probs)
            }
            if label_int in pipeline_classes:
                cls_pos = pipeline_classes.index(label_int)
                prob_value = round(float(row_probs[cls_pos]), 4)

        record_predictions.append(
            {
                "row_index": idx,
                "predicted_class": label_name,
                "probability": prob_value,
                "class_probabilities": class_probs,
            }
        )

    row_count = len(record_predictions)
    if row_count == 1:
        summary_class = record_predictions[0]["predicted_class"]
        summary_probability = record_predictions[0]["probability"]
        summary_class_probs = record_predictions[0]["class_probabilities"]
    else:
        summary_class = class_counts.most_common(1)[0][0]
        summary_probability = None
        summary_class_probs = None

    return {
        "predicted_class": summary_class,
        "probability": summary_probability,
        "class_probabilities": summary_class_probs,
        "row_count": row_count,
        "class_distribution": dict(class_counts),
        "predictions": record_predictions,
    }
