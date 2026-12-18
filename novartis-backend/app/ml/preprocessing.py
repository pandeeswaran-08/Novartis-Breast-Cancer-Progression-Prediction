"""Canonical feature schema and training-consistent preprocessing utilities."""

from __future__ import annotations

import re
from typing import Iterable

import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.impute import SimpleImputer
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

CANONICAL_FEATURES: list[str] = [
    "mean_radius",
    "mean_texture",
    "mean_perimeter",
    "mean_area",
    "mean_smoothness",
    "mean_compactness",
    "mean_concavity",
    "mean_concave_points",
    "mean_symmetry",
    "mean_fractal_dimension",
    "radius_error",
    "texture_error",
    "perimeter_error",
    "area_error",
    "smoothness_error",
    "compactness_error",
    "concavity_error",
    "concave_points_error",
    "symmetry_error",
    "fractal_dimension_error",
    "worst_radius",
    "worst_texture",
    "worst_perimeter",
    "worst_area",
    "worst_smoothness",
    "worst_compactness",
    "worst_concavity",
    "worst_concave_points",
    "worst_symmetry",
    "worst_fractal_dimension",
]


def normalize_feature_name(name: str) -> str:
    """Normalize a column header to canonical snake_case."""
    cleaned = str(name).strip().lower()
    cleaned = re.sub(r"[\s\-]+", "_", cleaned)
    cleaned = re.sub(r"_+", "_", cleaned)
    return cleaned.strip("_")


def map_columns_to_canonical(columns: Iterable[str]) -> dict[str, str]:
    """Return mapping from original column name to canonical name."""
    return {col: normalize_feature_name(col) for col in columns}


def build_preprocessor(feature_names: list[str] | None = None) -> ColumnTransformer:
    """Build an unfitted Scikit-learn preprocessing ColumnTransformer.

    Must only be fitted inside a training Pipeline on the training split to
    prevent data leakage.
    """
    features = feature_names or CANONICAL_FEATURES
    numeric_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="median")),
            ("scaler", StandardScaler()),
        ]
    )
    return ColumnTransformer(
        transformers=[("numeric", numeric_pipeline, features)],
        remainder="drop",
        verbose_feature_names_out=False,
    )


def prepare_inference_dataframe(
    df: pd.DataFrame,
    expected_features: list[str],
) -> pd.DataFrame:
    """Align DataFrame columns to the exact schema expected by the fitted model.

    Does not fit or apply any new scaler or imputer; simply normalizes column
    names, validates schema presence, and selects expected features in order.
    """
    renamed_df = df.copy()
    renamed_df.columns = [normalize_feature_name(col) for col in renamed_df.columns]

    missing = [feat for feat in expected_features if feat not in renamed_df.columns]
    if missing:
        raise ValueError(f"Missing required feature columns: {missing}")

    selected = renamed_df[expected_features].copy()
    for col in expected_features:
        selected[col] = pd.to_numeric(selected[col], errors="raise")
    return selected
