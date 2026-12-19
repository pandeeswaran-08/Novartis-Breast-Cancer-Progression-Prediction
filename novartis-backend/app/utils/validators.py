"""Security and input sanitization validators for uploads and identifiers."""

from __future__ import annotations

import os
import re
import uuid

from app.core.exceptions import DatasetValidationException, InvalidFileException

ALLOWED_EXTENSIONS = {".csv", ".xlsx", ".xls", ".json"}

_ZIP_MAGIC = b"PK\x03\x04"
_OLE2_MAGIC = b"\xd0\xcf\x11\xe0\xa1\xb1\x1a\xe1"
_DISALLOWED_BINARY_PREFIXES = (
    b"MZ",        # Windows PE/EXE
    b"\x7fELF",   # Linux ELF
    b"%PDF-",     # PDF
    b"\x89PNG",   # PNG
    b"\xff\xd8\xff",  # JPEG
)


def sanitize_filename(filename: str | None) -> str:
    """Sanitize uploaded filename to prevent path traversal and log injection."""
    if not filename:
        return "uploaded_dataset"
    base = os.path.basename(filename.replace("\\", "/"))
    cleaned = re.sub(r"[^A-Za-z0-9._\- ]+", "_", base).strip()
    return cleaned or "uploaded_dataset"


def extract_and_validate_extension(filename: str) -> str:
    """Validate file extension against allowed tabular formats."""
    _, ext = os.path.splitext(filename.lower())
    if ext not in ALLOWED_EXTENSIONS:
        raise InvalidFileException(
            message=f"Unsupported file extension '{ext or 'none'}'. Allowed: .csv, .xlsx, .xls, .json",
            error_code="UNSUPPORTED_FILE_FORMAT",
            status_code=415,
            details=[{"allowed_extensions": sorted(ALLOWED_EXTENSIONS)}],
        )
    return ext


def validate_file_magic_bytes(raw_bytes: bytes, extension: str) -> None:
    """Verify actual binary/text file signature matches the declared extension."""
    if not raw_bytes:
        raise InvalidFileException(
            message="Uploaded file is empty",
            error_code="EMPTY_FILE",
            status_code=400,
        )

    if extension == ".xlsx":
        if not raw_bytes.startswith(_ZIP_MAGIC):
            raise InvalidFileException(
                message="File content does not match valid XLSX format",
                error_code="INVALID_FILE_SIGNATURE",
                status_code=400,
            )
    elif extension == ".xls":
        if not raw_bytes.startswith(_OLE2_MAGIC):
            raise InvalidFileException(
                message="File content does not match valid XLS format",
                error_code="INVALID_FILE_SIGNATURE",
                status_code=400,
            )
    elif extension == ".csv":
        if raw_bytes.startswith(_ZIP_MAGIC) or raw_bytes.startswith(_OLE2_MAGIC):
            raise InvalidFileException(
                message="Binary archive content uploaded with .csv extension",
                error_code="INVALID_FILE_SIGNATURE",
                status_code=400,
            )
        for prefix in _DISALLOWED_BINARY_PREFIXES:
            if raw_bytes.startswith(prefix):
                raise InvalidFileException(
                    message="Disallowed binary content uploaded with .csv extension",
                    error_code="INVALID_FILE_SIGNATURE",
                    status_code=400,
                )
        if b"\x00" in raw_bytes[:4096]:
            raise InvalidFileException(
                message="CSV file appears to contain binary null bytes",
                error_code="INVALID_FILE_SIGNATURE",
                status_code=400,
            )
    elif extension == ".json":
        stripped = raw_bytes.lstrip()
        if not (stripped.startswith(b"[") or stripped.startswith(b"{")):
            raise InvalidFileException(
                message="File content does not match valid JSON format",
                error_code="INVALID_FILE_SIGNATURE",
                status_code=400,
            )


def validate_uuid(value: str, field_name: str = "id") -> str:
    """Validate UUID string format to sanitize path/request identifiers."""
    try:
        parsed = uuid.UUID(str(value).strip())
    except (ValueError, AttributeError) as exc:
        raise DatasetValidationException(
            message=f"Invalid {field_name} format; expected UUID",
            error_code="INVALID_IDENTIFIER",
            status_code=400,
            details=[{"field": field_name}],
        ) from exc
    return str(parsed)
