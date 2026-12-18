"""Automated tests for dataset upload and validation using synthetic fixtures."""

from __future__ import annotations

import io

import pandas as pd
from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.main import create_application
from app.ml.preprocessing import CANONICAL_FEATURES
from app.services.file_service import upload_store


def _build_synthetic_dataframe(rows: int = 2) -> pd.DataFrame:
    """Synthetic fixture for software testing only (not clinical data)."""
    data = {
        feat: [float(idx + 1) * 0.5 + row * 0.1 for row in range(rows)]
        for idx, feat in enumerate(CANONICAL_FEATURES)
    }
    return pd.DataFrame(data)


def _to_csv_bytes(df: pd.DataFrame) -> bytes:
    return df.to_csv(index=False).encode("utf-8")


def _to_xlsx_bytes(df: pd.DataFrame) -> bytes:
    buf = io.BytesIO()
    with pd.ExcelWriter(buf, engine="openpyxl") as writer:
        df.to_excel(writer, index=False)
    return buf.getvalue()


def test_valid_csv_upload_with_missing_and_duplicate_reporting(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_upload_csv.db"))
    get_settings.cache_clear()
    upload_store.clear()

    df = _build_synthetic_dataframe(rows=2)
    # Duplicate row 0 as row 2, and introduce 1 missing value in row 1
    df = pd.concat([df, df.iloc[[0]]], ignore_index=True)
    df.loc[1, "mean_radius"] = None

    app = create_application()
    with TestClient(app) as client:
        resp = client.post(
            "/api/upload",
            files={"file": ("synthetic_patient.csv", _to_csv_bytes(df), "text/csv")},
        )
        assert resp.status_code == 200
        body = resp.json()
        assert body["success"] is True
        data = body["data"]
        assert data["file_format"] == "CSV"
        assert data["row_count"] == 3
        assert data["column_count"] == 30
        assert data["missing_value_summary"]["total_missing_values"] == 1
        assert data["missing_value_summary"]["columns_with_missing"] == {"mean_radius": 1}
        assert data["duplicate_row_count"] == 1
        assert data["validation_status"] == "valid_with_warnings"
        assert len(data["upload_reference_id"]) > 10


def test_valid_excel_upload(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_upload_xlsx.db"))
    get_settings.cache_clear()
    upload_store.clear()

    df = _build_synthetic_dataframe(rows=2)
    xlsx_bytes = _to_xlsx_bytes(df)

    app = create_application()
    with TestClient(app) as client:
        resp = client.post(
            "/api/upload",
            files={
                "file": (
                    "synthetic_patient.xlsx",
                    xlsx_bytes,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                )
            },
        )
        assert resp.status_code == 200
        body = resp.json()
        assert body["success"] is True
        assert body["data"]["file_format"] == "XLSX"
        assert body["data"]["row_count"] == 2
        assert body["data"]["validation_status"] == "valid"


def test_invalid_file_extension_and_spoofed_signature(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_invalid_file.db"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        bad_ext = client.post(
            "/api/upload",
            files={"file": ("malware.exe", b"MZdummy", "application/octet-stream")},
        )
        assert bad_ext.status_code == 415
        assert bad_ext.json()["success"] is False
        assert bad_ext.json()["error_code"] == "UNSUPPORTED_FILE_FORMAT"

        spoofed_xlsx = client.post(
            "/api/upload",
            files={"file": ("fake.xlsx", b"not-a-zip-archive", "application/octet-stream")},
        )
        assert spoofed_xlsx.status_code == 400
        assert spoofed_xlsx.json()["error_code"] == "INVALID_FILE_SIGNATURE"


def test_missing_feature_columns(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_missing_cols.db"))
    get_settings.cache_clear()

    df = _build_synthetic_dataframe(rows=2).drop(columns=["mean_radius", "worst_area"])
    app = create_application()
    with TestClient(app) as client:
        resp = client.post(
            "/api/upload",
            files={"file": ("missing_cols.csv", _to_csv_bytes(df), "text/csv")},
        )
        assert resp.status_code == 400
        body = resp.json()
        assert body["success"] is False
        assert body["error_code"] == "MISSING_FEATURE_COLUMNS"
        assert "mean_radius" in body["details"][0]["missing_columns"]


def test_incorrect_data_types(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_bad_types.db"))
    get_settings.cache_clear()

    df = _build_synthetic_dataframe(rows=2).astype(object)
    df.loc[0, "mean_texture"] = "not_a_number"

    app = create_application()
    with TestClient(app) as client:
        resp = client.post(
            "/api/upload",
            files={"file": ("bad_types.csv", _to_csv_bytes(df), "text/csv")},
        )
        assert resp.status_code == 400
        body = resp.json()
        assert body["success"] is False
        assert body["error_code"] == "INVALID_DATA_TYPES"


def test_empty_dataset_rejection(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_empty.db"))
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        zero_bytes = client.post(
            "/api/upload",
            files={"file": ("empty.csv", b"", "text/csv")},
        )
        assert zero_bytes.status_code == 400
        assert zero_bytes.json()["error_code"] == "EMPTY_FILE"

        headers_only = (",".join(CANONICAL_FEATURES) + "\n").encode("utf-8")
        no_rows = client.post(
            "/api/upload",
            files={"file": ("headers_only.csv", headers_only, "text/csv")},
        )
        assert no_rows.status_code == 400
        assert no_rows.json()["error_code"] == "EMPTY_DATASET"


def test_large_dataset_and_file_size_rejection(tmp_path, monkeypatch) -> None:
    monkeypatch.setenv("DATABASE_URL", str(tmp_path / "test_large.db"))
    monkeypatch.setenv("MAX_DATASET_ROWS", "5")
    monkeypatch.setenv("MAX_UPLOAD_SIZE_MB", "1")
    get_settings.cache_clear()

    app = create_application()
    with TestClient(app) as client:
        # Exceeds MAX_DATASET_ROWS (5)
        df_too_many = _build_synthetic_dataframe(rows=6)
        resp_rows = client.post(
            "/api/upload",
            files={"file": ("too_many_rows.csv", _to_csv_bytes(df_too_many), "text/csv")},
        )
        assert resp_rows.status_code == 413
        assert resp_rows.json()["error_code"] == "DATASET_TOO_LARGE"

        # Exceeds MAX_UPLOAD_SIZE_MB (1 MB)
        oversized_bytes = b"a" * (1024 * 1024 + 64)
        resp_size = client.post(
            "/api/upload",
            files={"file": ("oversized.csv", oversized_bytes, "text/csv")},
        )
        assert resp_size.status_code == 413
        assert resp_size.json()["error_code"] == "FILE_TOO_LARGE"

    get_settings.cache_clear()
