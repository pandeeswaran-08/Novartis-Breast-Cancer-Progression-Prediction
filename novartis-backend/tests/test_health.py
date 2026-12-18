"""Automated tests for backend startup, health check, model info, and Swagger docs."""

from __future__ import annotations

from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.main import create_application
from app.ml.model_loader import model_loader


def test_backend_startup_and_health_endpoint(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_health.db"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        root_resp = client.get("/")
        assert root_resp.status_code == 200
        assert root_resp.json()["success"] is True

        response = client.get("/health")
        assert response.status_code == 200
        body = response.json()
        assert body["success"] is True
        assert body["data"]["status"] == "healthy"
        assert body["data"]["model_loaded"] is True
        assert body["data"]["history_enabled"] is True


def test_model_info_and_swagger_docs(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_info.db"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        info_resp = client.get("/api/model/info")
        assert info_resp.status_code == 200
        info_body = info_resp.json()
        assert info_body["success"] is True
        assert info_body["data"]["is_clinical_progression_model"] is False
        assert info_body["data"]["supported_features_count"] == 30
        assert "disclaimer" in info_body["data"]

        docs_resp = client.get("/docs")
        assert docs_resp.status_code == 200


def test_health_when_model_fails_to_load(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_no_model.db"))
    monkeypatch.setenv("MODEL_PATH", str(tmp_path / "nonexistent_model.joblib"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        root_resp = client.get("/")
        assert root_resp.status_code == 200
        assert root_resp.json()["success"] is True

        response = client.get("/health")
        assert response.status_code == 200
        body = response.json()
        assert body["success"] is True
        assert body["data"]["status"] == "degraded"
        assert body["data"]["model_loaded"] is False

        info_resp = client.get("/api/model/info")
        assert info_resp.status_code == 503
        assert info_resp.json()["error_code"] == "MODEL_NOT_LOADED"

    model_loader.unload()
    get_settings.cache_clear()
