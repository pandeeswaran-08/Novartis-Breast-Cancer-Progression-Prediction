"""Gunicorn configuration for running FastAPI ASGI workers on Render."""

from __future__ import annotations

import os

bind = f"0.0.0.0:{os.getenv('PORT', '8000')}"
worker_class = "uvicorn.workers.UvicornWorker"
workers = int(os.getenv("WEB_CONCURRENCY", "1"))
timeout = 120
keepalive = 5
accesslog = "-"
errorlog = "-"
