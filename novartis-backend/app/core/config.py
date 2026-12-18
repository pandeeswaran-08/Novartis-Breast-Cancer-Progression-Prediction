"""Application settings loaded from environment variables."""

from __future__ import annotations

from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BACKEND_ROOT = Path(__file__).resolve().parent.parent.parent


class Settings(BaseSettings):
    """Centralized environment-driven backend configuration."""

    APP_NAME: str = "Novartis Breast Cancer Prediction Backend"
    APP_VERSION: str = "1.0.0"
    ENVIRONMENT: str = "development"
    DEBUG: bool = False
    LOG_LEVEL: str = "INFO"

    HOST: str = "0.0.0.0"
    PORT: int = 8000
    ALLOWED_ORIGINS: str = "http://localhost:3000,http://localhost:8080,http://10.0.2.2:8000"

    MAX_UPLOAD_SIZE_MB: int = 5
    MAX_DATASET_ROWS: int = 1000
    UPLOAD_TTL_SECONDS: int = 900
    MAX_CACHED_UPLOADS: int = 100

    MODEL_PATH: str = "app/models/breast_cancer_model.joblib"
    MODEL_VERSION: str = "1.0.0"

    ENABLE_PREDICTION_HISTORY: bool = True
    DATABASE_URL: str = "app/database/predictions.db"
    PREDICTION_RETENTION_DAYS: int = 30

    model_config = SettingsConfigDict(
        env_file=str(BACKEND_ROOT / ".env"),
        env_file_encoding="utf-8",
        extra="ignore",
    )

    @property
    def max_upload_size_bytes(self) -> int:
        return self.MAX_UPLOAD_SIZE_MB * 1024 * 1024

    @property
    def allowed_origins_list(self) -> list[str]:
        origins = [item.strip() for item in self.ALLOWED_ORIGINS.split(",") if item.strip()]
        return origins or ["http://localhost:3000"]

    def resolve_path(self, raw_path: str) -> Path:
        path = Path(raw_path)
        if path.is_absolute():
            return path
        return BACKEND_ROOT / path

    @property
    def resolved_model_path(self) -> Path:
        return self.resolve_path(self.MODEL_PATH)

    @property
    def resolved_database_path(self) -> Path:
        return self.resolve_path(self.DATABASE_URL)


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    """Return cached application settings instance."""
    return Settings()
