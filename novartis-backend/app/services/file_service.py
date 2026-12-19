"""Secure in-memory file ingestion, parsing, and TTL cache for uploaded datasets."""

from __future__ import annotations

import io
import json
import threading
import time
import uuid
from dataclasses import dataclass
from typing import Dict

import pandas as pd
from fastapi import UploadFile

from app.core.config import Settings
from app.core.exceptions import (
    FileTooLargeException,
    InvalidFileException,
    UploadReferenceNotFoundException,
)
from app.utils.validators import (
    extract_and_validate_extension,
    sanitize_filename,
    validate_file_magic_bytes,
)


@dataclass
class CachedUpload:
    """Ephemeral in-memory representation of a validated uploaded dataset."""

    upload_reference_id: str
    filename: str
    file_format: str
    dataframe: pd.DataFrame
    created_at: float


class InMemoryUploadStore:
    """Thread-safe ephemeral in-memory store with TTL expiration and size cap."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._store: Dict[str, CachedUpload] = {}

    def _prune_locked(self, ttl_seconds: int) -> None:
        now = time.time()
        expired_keys = [
            key for key, item in self._store.items() if (now - item.created_at) > ttl_seconds
        ]
        for key in expired_keys:
            del self._store[key]

    def put(
        self,
        dataframe: pd.DataFrame,
        filename: str,
        file_format: str,
        ttl_seconds: int,
        max_entries: int,
    ) -> str:
        reference_id = str(uuid.uuid4())
        with self._lock:
            self._prune_locked(ttl_seconds)
            while len(self._store) >= max_entries:
                oldest_key = next(iter(self._store))
                del self._store[oldest_key]
            self._store[reference_id] = CachedUpload(
                upload_reference_id=reference_id,
                filename=filename,
                file_format=file_format,
                dataframe=dataframe,
                created_at=time.time(),
            )
        return reference_id

    def get(self, reference_id: str, ttl_seconds: int) -> CachedUpload:
        with self._lock:
            self._prune_locked(ttl_seconds)
            item = self._store.get(reference_id)
            if item is None:
                raise UploadReferenceNotFoundException(reference_id)
            return item

    def delete(self, reference_id: str) -> None:
        with self._lock:
            self._store.pop(reference_id, None)

    def clear(self) -> None:
        with self._lock:
            self._store.clear()


upload_store = InMemoryUploadStore()


async def read_upload_bytes_safely(upload_file: UploadFile, settings: Settings) -> tuple[str, str, bytes]:
    """Read uploaded bytes in memory while enforcing filename, extension, signature, and size limits."""
    safe_name = sanitize_filename(upload_file.filename)
    extension = extract_and_validate_extension(safe_name)

    max_bytes = settings.max_upload_size_bytes
    chunks: list[bytes] = []
    total_size = 0
    chunk_size = 64 * 1024

    while True:
        chunk = await upload_file.read(chunk_size)
        if not chunk:
            break
        total_size += len(chunk)
        if total_size > max_bytes:
            raise FileTooLargeException(
                message=(
                    f"Uploaded file exceeds maximum allowed size of "
                    f"{settings.MAX_UPLOAD_SIZE_MB} MB"
                ),
                details=[{"max_size_bytes": max_bytes}],
            )
        chunks.append(chunk)

    raw_bytes = b"".join(chunks)
    validate_file_magic_bytes(raw_bytes, extension)
    return safe_name, extension, raw_bytes


def parse_tabular_bytes(raw_bytes: bytes, extension: str) -> pd.DataFrame:
    """Parse CSV, XLSX, or XLS bytes in memory without modifying cell values."""
    buffer = io.BytesIO(raw_bytes)
    try:
        if extension == ".csv":
            try:
                text = raw_bytes.decode("utf-8-sig")
            except UnicodeDecodeError:
                text = raw_bytes.decode("latin-1")
            df = pd.read_csv(
                io.StringIO(text),
                dtype=str,
                keep_default_na=False,
                skipinitialspace=True,
            )
        elif extension == ".xlsx":
            df = pd.read_excel(
                buffer,
                engine="openpyxl",
                dtype=str,
                keep_default_na=False,
            )
        elif extension == ".xls":
            df = pd.read_excel(
                buffer,
                engine="xlrd",
                dtype=str,
                keep_default_na=False,
            )
        elif extension == ".json":
            try:
                payload = json.loads(raw_bytes.decode("utf-8-sig"))
            except (UnicodeDecodeError, json.JSONDecodeError) as exc:
                raise InvalidFileException(
                    message="Uploaded JSON file is corrupted or invalid JSON",
                    error_code="CORRUPTED_FILE",
                    status_code=400,
                ) from exc
            if isinstance(payload, dict):
                for key in ("data", "records", "rows"):
                    if isinstance(payload.get(key), list):
                        payload = payload[key]
                        break
                else:
                    payload = [payload]
            if not isinstance(payload, list) or not all(isinstance(row, dict) for row in payload):
                raise InvalidFileException(
                    message="JSON dataset must be an array of record objects",
                    error_code="INVALID_DATASET",
                    status_code=400,
                )
            df = pd.DataFrame(payload).fillna("").astype(str)
        else:
            raise InvalidFileException(
                message=f"Unsupported file format: {extension}",
                error_code="UNSUPPORTED_FILE_FORMAT",
                status_code=415,
            )
    except InvalidFileException:
        raise
    except pd.errors.EmptyDataError as exc:
        raise InvalidFileException(
            message="Uploaded dataset file contains no tabular data",
            error_code="EMPTY_DATASET",
            status_code=400,
        ) from exc
    except Exception as exc:
        raise InvalidFileException(
            message="Uploaded file is corrupted or cannot be parsed as a valid dataset",
            error_code="CORRUPTED_FILE",
            status_code=400,
            details=[{"parser_error": type(exc).__name__}],
        ) from exc

    return df
