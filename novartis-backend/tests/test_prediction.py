"""Automated tests for prediction inference, model failure, and history retrieval."""

from __future__ import annotations

import uuid

import pandas as pd
from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.main import create_application
from app.ml.model_loader import model_loader
from app.ml.preprocessing import CANONICAL_FEATURES
from app.services.file_service import upload_store


def _build_synthetic_csv_bytes(rows: int = 1) -> bytes:
    """Synthetic fixture for software testing only (not clinical data)."""
    data = {
        feat: [10.0 + idx * 0.2 + row * 0.5 for row in range(rows)]
        for idx, feat in enumerate(CANONICAL_FEATURES)
    }
    return pd.DataFrame(data).to_csv(index=False).encode("utf-8")


def test_valid_prediction_and_history_retrieval(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_predict.db"))
    monkeypatch.setenv("ENABLE_PREDICTION_HISTORY", "true")
    get_settings.cache_clear()
    upload_store.clear()

    app = create_application()
    with TestClient(app) as client:
        upload_resp = client.post(
            "/api/upload",
            files={"file": ("synthetic_single.csv", _build_synthetic_csv_bytes(rows=1), "text/csv")},
        )
        assert upload_resp.status_code == 200
        ref_id = upload_resp.json()["data"]["upload_reference_id"]

        pred_resp = client.post("/api/predict", json={"upload_reference_id": ref_id})
        assert pred_resp.status_code == 200
        pred_body = pred_resp.json()
        assert pred_body["success"] is True

        pred_data = pred_body["data"]
        prediction_id = pred_data["prediction_id"]
        assert pred_data["predicted_class"] in {"malignant", "benign"}
        assert pred_data["probability"] is not None
        assert 0.0 <= pred_data["probability"] <= 1.0
        assert pred_data["model_name"]
        assert pred_data["model_version"] == "1.0.0"
        assert pred_data["processing_status"] == "completed"
        assert pred_data["prediction_category"] == "diagnostic_classification_demo"
        assert "disclaimer" in pred_data

        # History retrieval
        hist_resp = client.get(f"/api/predictions/{prediction_id}")
        assert hist_resp.status_code == 200
        hist_body = hist_resp.json()
        assert hist_body["success"] is True
        assert hist_body["data"]["prediction_id"] == prediction_id
        assert hist_body["data"]["predicted_class"] == pred_data["predicted_class"]

        # Deletion support
        del_resp = client.delete(f"/api/predictions/{prediction_id}")
        assert del_resp.status_code == 200
        after_del = client.get(f"/api/predictions/{prediction_id}")
        assert after_del.status_code == 404
        assert after_del.json()["error_code"] == "PREDICTION_NOT_FOUND"


def test_invalid_prediction_id_and_missing_reference(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_invalid_pred_id.db"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        bad_id = client.get("/api/predictions/not-a-valid-uuid")
        assert bad_id.status_code == 400
        assert bad_id.json()["error_code"] == "INVALID_IDENTIFIER"

        unknown_id = client.get(f"/api/predictions/{uuid.uuid4()}")
        assert unknown_id.status_code == 404
        assert unknown_id.json()["error_code"] == "PREDICTION_NOT_FOUND"

        unknown_ref = client.post(
            "/api/predict",
            json={"upload_reference_id": str(uuid.uuid4())},
        )
        assert unknown_ref.status_code == 404
        assert unknown_ref.json()["error_code"] == "UPLOAD_REFERENCE_NOT_FOUND"


def test_prediction_fails_when_model_not_loaded(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_model_fail.db"))
    monkeypatch.setenv("MODEL_PATH", str(tmp_path / "missing_model.joblib"))
    get_settings.cache_clear()
    upload_store.clear()

    app = create_application()
    with TestClient(app) as client:
        upload_resp = client.post(
            "/api/upload",
            files={"file": ("synthetic_single.csv", _build_synthetic_csv_bytes(rows=1), "text/csv")},
        )
        assert upload_resp.status_code == 200
        ref_id = upload_resp.json()["data"]["upload_reference_id"]

        pred_resp = client.post("/api/predict", json={"upload_reference_id": ref_id})
        assert pred_resp.status_code == 503
        assert pred_resp.json()["success"] is False
        assert pred_resp.json()["error_code"] == "MODEL_NOT_LOADED"

    model_loader.unload()
    get_settings.cache_clear()
