"""Repository for storing, retrieving, and purging non-PII prediction metadata."""

from __future__ import annotations

import json
import time
from pathlib import Path
from typing import Any

from app.database.database import get_db_connection, init_database


class PredictionRepository:
    """SQLite persistence for prediction summaries (never stores raw datasets)."""

    def __init__(self, db_path: Path | None = None) -> None:
        self.db_path = db_path
        init_database(self.db_path)

    def save_prediction(self, record: dict[str, Any]) -> None:
        sql = """
        INSERT INTO prediction_history (
            prediction_id,
            timestamp,
            model_name,
            model_version,
            prediction_category,
            predicted_class,
            probability,
            row_count,
            processing_status,
            predictions_json,
            disclaimer,
            created_at_epoch
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """
        with get_db_connection(self.db_path) as conn:
            conn.execute(
                sql,
                (
                    record["prediction_id"],
                    record["timestamp"],
                    record["model_name"],
                    record["model_version"],
                    record["prediction_category"],
                    record["predicted_class"],
                    record.get("probability"),
                    record["row_count"],
                    record["processing_status"],
                    json.dumps(record.get("predictions", [])),
                    record["disclaimer"],
                    int(time.time()),
                ),
            )
            conn.commit()

    def get_prediction(self, prediction_id: str) -> dict[str, Any] | None:
        sql = """
        SELECT
            prediction_id,
            timestamp,
            model_name,
            model_version,
            prediction_category,
            predicted_class,
            probability,
            row_count,
            processing_status,
            predictions_json,
            disclaimer
        FROM prediction_history
        WHERE prediction_id = ?
        """
        with get_db_connection(self.db_path) as conn:
            row = conn.execute(sql, (prediction_id,)).fetchone()
            if row is None:
                return None
            return {
                "prediction_id": row["prediction_id"],
                "timestamp": row["timestamp"],
                "model_name": row["model_name"],
                "model_version": row["model_version"],
                "prediction_category": row["prediction_category"],
                "predicted_class": row["predicted_class"],
                "probability": row["probability"],
                "row_count": row["row_count"],
                "processing_status": row["processing_status"],
                "predictions": json.loads(row["predictions_json"]),
                "disclaimer": row["disclaimer"],
            }

    def delete_prediction(self, prediction_id: str) -> bool:
        with get_db_connection(self.db_path) as conn:
            cursor = conn.execute(
                "DELETE FROM prediction_history WHERE prediction_id = ?",
                (prediction_id,),
            )
            conn.commit()
            return cursor.rowcount > 0

    def purge_expired(self, retention_days: int) -> int:
        if retention_days <= 0:
            return 0
        cutoff_epoch = int(time.time()) - (retention_days * 86400)
        with get_db_connection(self.db_path) as conn:
            cursor = conn.execute(
                "DELETE FROM prediction_history WHERE created_at_epoch < ?",
                (cutoff_epoch,),
            )
            conn.commit()
            return cursor.rowcount
