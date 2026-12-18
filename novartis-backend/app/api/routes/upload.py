"""Dataset upload and validation endpoint."""

from __future__ import annotations

from fastapi import APIRouter, File, UploadFile

from app.core.config import get_settings
from app.ml.model_loader import model_loader
from app.ml.preprocessing import CANONICAL_FEATURES
from app.schemas.upload_schema import (
    ErrorResponse,
    MissingValueSummary,
    StandardUploadResponse,
    UploadValidationData,
)
from app.services.file_service import (
    parse_tabular_bytes,
    read_upload_bytes_safely,
    upload_store,
)
from app.services.validation_service import validate_uploaded_dataframe
from app.utils.response_handler import success_response

router = APIRouter(prefix="/api", tags=["Dataset Upload"])


@router.post(
    "/upload",
    response_model=StandardUploadResponse,
    responses={
        400: {"model": ErrorResponse},
        413: {"model": ErrorResponse},
        415: {"model": ErrorResponse},
    },
    summary="Upload and validate an existing patient dataset (CSV, XLSX, XLS)",
)
async def upload_dataset(file: UploadFile = File(...)) -> dict:
    """Validate file format, schema, data types, missing values, and duplicates in memory."""
    settings = get_settings()
    safe_name, extension, raw_bytes = await read_upload_bytes_safely(file, settings)
    raw_df = parse_tabular_bytes(raw_bytes, extension)

    expected_features = (
        model_loader.get().feature_names if model_loader.is_loaded() else CANONICAL_FEATURES
    )

    validation = validate_uploaded_dataframe(
        raw_df=raw_df,
        expected_features=expected_features,
        settings=settings,
    )

    file_format = extension.lstrip(".").upper()
    reference_id = upload_store.put(
        dataframe=validation.numeric_df,
        filename=safe_name,
        file_format=file_format,
        ttl_seconds=settings.UPLOAD_TTL_SECONDS,
        max_entries=settings.MAX_CACHED_UPLOADS,
    )

    data = UploadValidationData(
        upload_reference_id=reference_id,
        filename=safe_name,
        file_format=file_format,
        upload_status="uploaded",
        validation_status=validation.validation_status,
        row_count=validation.row_count,
        column_count=validation.column_count,
        validated_feature_names=validation.validated_feature_names,
        missing_value_summary=MissingValueSummary(
            total_missing_values=validation.total_missing_values,
            columns_with_missing=validation.columns_with_missing,
        ),
        duplicate_row_count=validation.duplicate_row_count,
        warnings=validation.warnings,
        expires_in_seconds=settings.UPLOAD_TTL_SECONDS,
    )

    return success_response(
        message="Dataset uploaded and validated successfully",
        data=data.model_dump(),
    )
