"""Custom domain exceptions and structured error handlers."""

from __future__ import annotations

from typing import Any

from fastapi import FastAPI, HTTPException, Request, status
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.utils.response_handler import error_response


class AppException(Exception):
    """Base application exception rendered in the standard JSON envelope."""

    def __init__(
        self,
        message: str,
        error_code: str,
        status_code: int = status.HTTP_400_BAD_REQUEST,
        details: list[Any] | None = None,
    ) -> None:
        super().__init__(message)
        self.message = message
        self.error_code = error_code
        self.status_code = status_code
        self.details = details or []


class InvalidFileException(AppException):
    def __init__(
        self,
        message: str = "Unsupported or corrupted file",
        error_code: str = "INVALID_FILE",
        status_code: int = status.HTTP_400_BAD_REQUEST,
        details: list[Any] | None = None,
    ) -> None:
        super().__init__(message, error_code, status_code, details)


class FileTooLargeException(AppException):
    def __init__(
        self,
        message: str = "Uploaded file exceeds maximum allowed size",
        details: list[Any] | None = None,
    ) -> None:
        super().__init__(
            message=message,
            error_code="FILE_TOO_LARGE",
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            details=details,
        )


class DatasetValidationException(AppException):
    def __init__(
        self,
        message: str = "Dataset validation failed",
        error_code: str = "INVALID_DATASET",
        status_code: int = status.HTTP_400_BAD_REQUEST,
        details: list[Any] | None = None,
    ) -> None:
        super().__init__(message, error_code, status_code, details)


class UploadReferenceNotFoundException(AppException):
    def __init__(self, upload_reference_id: str) -> None:
        super().__init__(
            message="Uploaded dataset reference was not found or has expired",
            error_code="UPLOAD_REFERENCE_NOT_FOUND",
            status_code=status.HTTP_404_NOT_FOUND,
            details=[{"upload_reference_id": upload_reference_id}],
        )


class ModelNotLoadedException(AppException):
    def __init__(self, message: str = "Machine learning model is not loaded") -> None:
        super().__init__(
            message=message,
            error_code="MODEL_NOT_LOADED",
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            details=[],
        )


class PredictionNotFoundException(AppException):
    def __init__(self, prediction_id: str) -> None:
        super().__init__(
            message="Prediction record not found",
            error_code="PREDICTION_NOT_FOUND",
            status_code=status.HTTP_404_NOT_FOUND,
            details=[{"prediction_id": prediction_id}],
        )


class HistoryDisabledException(AppException):
    def __init__(self) -> None:
        super().__init__(
            message="Prediction history storage is disabled",
            error_code="HISTORY_DISABLED",
            status_code=status.HTTP_404_NOT_FOUND,
            details=[],
        )


def register_exception_handlers(app: FastAPI) -> None:
    """Register global FastAPI exception handlers returning consistent JSON envelopes."""

    @app.exception_handler(AppException)
    async def handle_app_exception(_request: Request, exc: AppException) -> JSONResponse:
        return JSONResponse(
            status_code=exc.status_code,
            content=error_response(
                message=exc.message,
                error_code=exc.error_code,
                details=exc.details,
            ),
        )

    @app.exception_handler(RequestValidationError)
    async def handle_validation_exception(
        _request: Request, exc: RequestValidationError
    ) -> JSONResponse:
        safe_details = [
            {
                "field": ".".join(str(loc) for loc in err.get("loc", [])),
                "issue": err.get("msg", "Invalid input"),
            }
            for err in exc.errors()
        ]
        return JSONResponse(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            content=error_response(
                message="Request validation failed",
                error_code="VALIDATION_ERROR",
                details=safe_details,
            ),
        )

    @app.exception_handler(HTTPException)
    async def handle_http_exception(_request: Request, exc: HTTPException) -> JSONResponse:
        return JSONResponse(
            status_code=exc.status_code,
            content=error_response(
                message=str(exc.detail),
                error_code="HTTP_ERROR",
                details=[],
            ),
        )

    @app.exception_handler(Exception)
    async def handle_unexpected_exception(_request: Request, _exc: Exception) -> JSONResponse:
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content=error_response(
                message="An internal server error occurred",
                error_code="INTERNAL_SERVER_ERROR",
                details=[],
            ),
        )
