"""Pydantic schemas for dataset upload and validation responses."""

from __future__ import annotations

from typing import Any

from pydantic import BaseModel, Field


class MissingValueSummary(BaseModel):
    total_missing_values: int = Field(..., ge=0)
    columns_with_missing: dict[str, int] = Field(default_factory=dict)


class UploadValidationData(BaseModel):
    upload_reference_id: str
    filename: str
    file_format: str
    upload_status: str
    validation_status: str
    row_count: int = Field(..., ge=1)
    column_count: int = Field(..., ge=1)
    validated_feature_names: list[str]
    missing_value_summary: MissingValueSummary
    duplicate_row_count: int = Field(..., ge=0)
    warnings: list[str] = Field(default_factory=list)
    expires_in_seconds: int = Field(..., gt=0)


class StandardUploadResponse(BaseModel):
    success: bool = True
    message: str
    data: UploadValidationData


class ErrorResponse(BaseModel):
    success: bool = False
    message: str
    error_code: str
    details: list[Any] = Field(default_factory=list)
