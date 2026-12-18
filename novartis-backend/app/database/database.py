"""SQLite connection management and schema initialization."""

from __future__ import annotations

import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator

from app.core.config import get_settings

CREATE_PREDICTIONS_TABLE_SQL = """
CREATE TABLE IF NOT EXISTS prediction_history (
    prediction_id TEXT PRIMARY KEY,
    timestamp TEXT NOT NULL,
    model_name TEXT NOT NULL,
    model_version TEXT NOT NULL,
    prediction_category TEXT NOT NULL,
    predicted_class TEXT NOT NULL,
    probability REAL,
    row_count INTEGER NOT NULL,
    processing_status TEXT NOT NULL,
    predictions_json TEXT NOT NULL,
    disclaimer TEXT NOT NULL,
    created_at_epoch INTEGER NOT NULL
);
"""


def get_db_path() -> Path:
    settings = get_settings()
    db_path = settings.resolved_database_path
    db_path.parent.mkdir(parents=True, exist_ok=True)
    return db_path


def init_database(db_path: Path | None = None) -> None:
    """Initialize SQLite schema if history storage is enabled."""
    target_path = db_path or get_db_path()
    target_path.parent.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(str(target_path), timeout=10.0) as conn:
        conn.execute("PRAGMA journal_mode=WAL;")
        conn.execute(CREATE_PREDICTIONS_TABLE_SQL)
        conn.commit()


@contextmanager
def get_db_connection(db_path: Path | None = None) -> Iterator[sqlite3.Connection]:
    """Provide a scoped SQLite connection with row factory enabled."""
    target_path = db_path or get_db_path()
    conn = sqlite3.connect(str(target_path), timeout=10.0, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    try:
        yield conn
    finally:
        conn.close()
