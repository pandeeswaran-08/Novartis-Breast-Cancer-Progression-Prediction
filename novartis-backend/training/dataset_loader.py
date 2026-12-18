"""Genuine dataset loader for model training and evaluation.

Dataset: Wisconsin Diagnostic Breast Cancer (WDBC) provided via
scikit-learn's `load_breast_cancer` (UCI Machine Learning Repository).

IMPORTANT CLINICAL DISTINCTION:
This dataset contains fine-needle aspirate (FNA) cell-nuclei measurements
with binary *diagnosis* labels (malignant vs. benign). It does NOT contain
longitudinal recurrence or progression outcomes, so any model trained on it
is strictly a diagnostic classification demonstration prototype and NOT a
validated clinical progression predictor.
"""

from __future__ import annotations

from typing import Tuple

import pandas as pd
from sklearn.datasets import load_breast_cancer
from sklearn.model_selection import train_test_split

from app.ml.preprocessing import CANONICAL_FEATURES, normalize_feature_name

DATASET_NAME = "Wisconsin Diagnostic Breast Cancer (WDBC)"
DATASET_SOURCE = "scikit-learn load_breast_cancer (UCI ML Repository)"
PREDICTION_CATEGORY = "diagnostic_classification_demo"
TARGET_DESCRIPTION = (
    "Binary breast mass diagnosis (malignant vs benign) from FNA cytology features. "
    "Demonstration model only; not a validated clinical recurrence or progression predictor."
)
CLASS_LABELS: dict[int, str] = {
    0: "malignant",
    1: "benign",
}


def load_wdbc_dataframe() -> tuple[pd.DataFrame, pd.Series]:
    """Load the WDBC dataset with canonical snake_case feature names."""
    bunch = load_breast_cancer(as_frame=True)
    X: pd.DataFrame = bunch.data.copy()
    X.columns = [normalize_feature_name(col) for col in X.columns]
    if list(X.columns) != CANONICAL_FEATURES:
        X = X[CANONICAL_FEATURES]
    y: pd.Series = bunch.target.copy()
    return X, y


def load_and_split_dataset(
    test_size: float = 0.2,
    random_state: int = 42,
) -> Tuple[pd.DataFrame, pd.DataFrame, pd.Series, pd.Series, list[str]]:
    """Load WDBC data and perform a stratified train/test split prior to preprocessing."""
    X, y = load_wdbc_dataframe()
    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=test_size,
        random_state=random_state,
        stratify=y,
    )
    return X_train, X_test, y_train, y_test, list(X.columns)
