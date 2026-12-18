"""Inference preprocessing service ensuring schema consistency with training."""

from __future__ import annotations

import pandas as pd

from app.core.exceptions import DatasetValidationException
from app.ml.preprocessing import prepare_inference_dataframe


def preprocess_for_inference(
    df: pd.DataFrame,
    expected_features: list[str],
) -> pd.DataFrame:
    """Align validated dataset features to the exact schema expected by the trained pipeline.

    Never fits a new scaler, imputer, or encoder during inference.
    """
    try:
        return prepare_inference_dataframe(df, expected_features)
    except ValueError as exc:
        raise DatasetValidationException(
            message=str(exc),
            error_code="SCHEMA_MISMATCH",
            status_code=400,
        ) from exc
