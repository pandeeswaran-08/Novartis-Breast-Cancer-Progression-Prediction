"""Dataset schema, type, missing-value, and duplicate validation service."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any

import numpy as np
import pandas as pd

from app.core.config import Settings
from app.core.exceptions import DatasetValidationException
from app.ml.preprocessing import normalize_feature_name


@dataclass
class ValidatedDatasetResult:
    """Validation report and parsed numeric DataFrame (without altering patient values)."""

    numeric_df: pd.DataFrame
    row_count: int
    column_count: int
    validated_feature_names: list[str]
    total_missing_values: int
    columns_with_missing: dict[str, int]
    duplicate_row_count: int
    validation_status: str
    warnings: list[str]


def validate_uploaded_dataframe(
    raw_df: pd.DataFrame,
    expected_features: list[str],
    settings: Settings,
) -> ValidatedDatasetResult:
    """Validate structure, schema, data types, row limits, missing values, and duplicates."""
    if raw_df is None or raw_df.columns.empty or raw_df.shape[0] == 0:
        raise DatasetValidationException(
            message="Uploaded dataset is empty or contains no data rows",
            error_code="EMPTY_DATASET",
            status_code=400,
        )

    if len(raw_df) > settings.MAX_DATASET_ROWS:
        raise DatasetValidationException(
            message=(
                f"Dataset contains {len(raw_df)} rows, exceeding the maximum allowed "
                f"limit of {settings.MAX_DATASET_ROWS} rows"
            ),
            error_code="DATASET_TOO_LARGE",
            status_code=413,
            details=[
                {
                    "row_count": int(len(raw_df)),
                    "max_rows": settings.MAX_DATASET_ROWS,
                }
            ],
        )

    normalized_headers = [normalize_feature_name(col) for col in raw_df.columns]
    if len(set(normalized_headers)) != len(normalized_headers):
        seen: set[str] = set()
        dup_cols: list[str] = []
        for col in normalized_headers:
            if col in seen and col not in dup_cols:
                dup_cols.append(col)
            seen.add(col)
        raise DatasetValidationException(
            message="Dataset contains duplicate column names after normalization",
            error_code="DUPLICATE_COLUMNS",
            status_code=400,
            details=[{"duplicate_columns": dup_cols}],
        )

    working_df = raw_df.copy()
    working_df.columns = normalized_headers

    missing_columns = [feat for feat in expected_features if feat not in working_df.columns]
    if missing_columns:
        raise DatasetValidationException(
            message="Dataset is missing required feature columns",
            error_code="MISSING_FEATURE_COLUMNS",
            status_code=400,
            details=[
                {
                    "missing_columns": missing_columns,
                    "missing_count": len(missing_columns),
                }
            ],
        )

    feature_df = working_df[expected_features].copy()
    invalid_type_details: list[dict[str, Any]] = []
    columns_with_missing: dict[str, int] = {}
    parsed_columns: dict[str, pd.Series] = {}

    for col in expected_features:
        raw_series = feature_df[col].astype(str).str.strip()
        is_blank = raw_series.eq("") | raw_series.str.lower().isin({"nan", "none"})
        missing_count = int(is_blank.sum())
        if missing_count > 0:
            columns_with_missing[col] = missing_count

        numeric_series = pd.to_numeric(raw_series.mask(is_blank, np.nan), errors="coerce")
        non_numeric_mask = (~is_blank) & numeric_series.isna()
        if non_numeric_mask.any():
            bad_indices = [int(i) for i in feature_df.index[non_numeric_mask][:5]]
            invalid_type_details.append(
                {
                    "column": col,
                    "invalid_row_indices": bad_indices,
                    "invalid_count": int(non_numeric_mask.sum()),
                }
            )
            continue

        non_finite_mask = (~numeric_series.isna()) & (~np.isfinite(numeric_series))
        if non_finite_mask.any():
            bad_indices = [int(i) for i in feature_df.index[non_finite_mask][:5]]
            invalid_type_details.append(
                {
                    "column": col,
                    "issue": "Non-finite numerical value (Inf/-Inf)",
                    "invalid_row_indices": bad_indices,
                    "invalid_count": int(non_finite_mask.sum()),
                }
            )
            continue

        parsed_columns[col] = numeric_series.astype(float)

    if invalid_type_details:
        raise DatasetValidationException(
            message="Dataset contains invalid numerical values in required feature columns",
            error_code="INVALID_DATA_TYPES",
            status_code=400,
            details=invalid_type_details,
        )

    numeric_df = pd.DataFrame(parsed_columns, columns=expected_features)

    # Reject completely empty rows where all expected features are missing
    all_missing_rows = numeric_df.isna().all(axis=1)
    if all_missing_rows.any():
        bad_rows = [int(i) for i in numeric_df.index[all_missing_rows][:5]]
        raise DatasetValidationException(
            message="Dataset contains rows with all required feature values missing",
            error_code="EMPTY_FEATURE_ROWS",
            status_code=400,
            details=[{"empty_row_indices": bad_rows}],
        )

    total_missing = sum(columns_with_missing.values())
    duplicate_row_count = int(numeric_df.duplicated().sum())

    warnings: list[str] = []
    if total_missing > 0:
        warnings.append(
            f"Detected {total_missing} missing value(s) across {len(columns_with_missing)} column(s). "
            "Original values were preserved; the training-fitted imputer will handle them at prediction time."
        )
    if duplicate_row_count > 0:
        warnings.append(f"Detected {duplicate_row_count} duplicate feature row(s).")

    extra_columns = [col for col in working_df.columns if col not in expected_features]
    if extra_columns:
        warnings.append(
            f"Ignored {len(extra_columns)} extra non-model column(s)."
        )

    validation_status = "valid_with_warnings" if warnings else "valid"

    return ValidatedDatasetResult(
        numeric_df=numeric_df,
        row_count=int(raw_df.shape[0]),
        column_count=int(raw_df.shape[1]),
        validated_feature_names=list(expected_features),
        total_missing_values=total_missing,
        columns_with_missing=columns_with_missing,
        duplicate_row_count=duplicate_row_count,
        validation_status=validation_status,
        warnings=warnings,
    )
