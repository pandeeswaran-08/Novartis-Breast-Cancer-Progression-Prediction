"""FastAPI application entrypoint."""

from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware

from app.api.routes import health, model_info, prediction, upload
from app.core.config import get_settings
from app.core.exceptions import ModelNotLoadedException, register_exception_handlers
from app.database.prediction_repository import PredictionRepository
from app.ml.model_loader import model_loader

_initial_settings = get_settings()

logging.basicConfig(
    level=getattr(logging, _initial_settings.LOG_LEVEL.upper(), logging.INFO),
    format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
)
logger = logging.getLogger("novartis_backend")


@asynccontextmanager
async def lifespan(_app: FastAPI):
    """Load the ML pipeline once on startup and maintain SQLite retention policy."""
    settings = get_settings()
    try:
        bundle = model_loader.load(settings.resolved_model_path)
        logger.info(
            "Loaded ML model '%s' (version=%s, category=%s)",
            bundle.model_name,
            bundle.model_version,
            bundle.prediction_category,
        )
    except ModelNotLoadedException as exc:
        logger.warning("Startup model load skipped/failed: %s", exc.message)

    if settings.ENABLE_PREDICTION_HISTORY:
        repo = PredictionRepository(db_path=settings.resolved_database_path)
        purged = repo.purge_expired(settings.PREDICTION_RETENTION_DAYS)
        if purged > 0:
            logger.info("Purged %d expired prediction history record(s)", purged)

    yield

    model_loader.unload()


def create_application() -> FastAPI:
    """Construct and configure the FastAPI application instance."""
    settings = get_settings()
    app = FastAPI(
        title=settings.APP_NAME,
        version=settings.APP_VERSION,
        description=(
            "Lightweight CPU-only FastAPI + Scikit-learn backend for validating structured "
            "patient datasets and generating breast cancer diagnostic demonstration predictions."
        ),
        docs_url="/docs",
        redoc_url="/redoc",
        openapi_url="/openapi.json",
        lifespan=lifespan,
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.allowed_origins_list,
        allow_credentials=False,
        allow_methods=["GET", "POST", "DELETE", "OPTIONS"],
        allow_headers=["*"],
    )

    @app.middleware("http")
    async def add_security_headers(request: Request, call_next):
        response = await call_next(request)
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["Referrer-Policy"] = "no-referrer"
        response.headers["Cache-Control"] = "no-store"
        return response

    register_exception_handlers(app)

    app.include_router(health.router)
    app.include_router(upload.router)
    app.include_router(prediction.router)
    app.include_router(model_info.router)

    return app


app = create_application()
